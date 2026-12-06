#!/usr/bin/env python3
"""Check and optionally fix known Veldekar misspellings from docs/canonical_spellings.csv."""

from __future__ import annotations

import argparse
import csv
import json
from pathlib import Path
import re
import sys

REPO_ROOT = Path(__file__).resolve().parent.parent
CSV_PATH = REPO_ROOT / "docs" / "canonical_spellings.csv"
JSON_CONTENT_KEYS = (
    "text",
    "title",
    "headquarters",
    "name",
    "leader",
    "capital",
    "exports",
    "ogTitle",
    "ogDescription",
    "popup",
)
JSON_KEY_PATTERN = re.compile(
    r'"(?:' + "|".join(JSON_CONTENT_KEYS) + r')"\s*:\s*("(?:[^"\\]|\\.)*")'
)


def load_misspellings(csv_path: Path = CSV_PATH) -> list[tuple[str, str]]:
    """Return (misspelling, canonical_spelling) pairs sorted longest-first."""
    pairs: list[tuple[str, str]] = []
    with csv_path.open(encoding="utf-8", newline="") as handle:
        for row in csv.DictReader(handle):
            canonical = row["canonical_spelling"].strip()
            raw_misspellings = row.get("misspellings", "")
            for term in raw_misspellings.split("|"):
                cleaned = term.strip()
                if cleaned:
                    pairs.append((cleaned, canonical))
    pairs.sort(key=lambda pair: len(pair[0]), reverse=True)
    return pairs


def compile_json_rules(
    pairs: list[tuple[str, str]],
) -> list[tuple[str, str, re.Pattern[str]]]:
    """Compile case-sensitive word-boundary patterns allowing space or newline gaps."""
    rules: list[tuple[str, str, re.Pattern[str]]] = []
    for misspelling, canonical in pairs:
        words = misspelling.split(" ")
        if len(words) > 1:
            body = "".join(
                re.escape(word) + (r"([ \n]+)" if idx < len(words) - 1 else "")
                for idx, word in enumerate(words)
            )
        else:
            body = re.escape(misspelling)
        pattern = re.compile(rf"(?<![A-Za-z]){body}(?![A-Za-z])")
        rules.append((misspelling, canonical, pattern))
    return rules


def compile_text_rules(
    pairs: list[tuple[str, str]],
) -> list[tuple[str, str, re.Pattern[str]]]:
    """Compile case-sensitive prose/UI rules that skip asset filenames and paths."""
    rules: list[tuple[str, str, re.Pattern[str]]] = []
    for misspelling, canonical in pairs:
        pattern = re.compile(
            rf"(?<![A-Za-z/]){re.escape(misspelling)}(?![A-Za-z]|\.(?:svg|webp|png|jpg))"
        )
        rules.append((misspelling, canonical, pattern))
    return rules


def format_replacement(match: re.Match[str], canonical: str) -> str:
    """Preserve newline separators when replacing equal-word-count phrases."""
    captured_seps = match.groups()
    if not captured_seps or not any("\n" in sep for sep in captured_seps):
        return canonical
    canonical_words = canonical.split(" ")
    if len(canonical_words) != len(captured_seps) + 1:
        return canonical
    parts = [canonical_words[0]]
    for sep, word in zip(captured_seps, canonical_words[1:]):
        parts.append("\n" if "\n" in sep else " ")
        parts.append(word)
    return "".join(parts)


def replace_in_decoded_string(
    value: str,
    rules: list[tuple[str, str, re.Pattern[str]]],
) -> tuple[str, list[tuple[str, str, str]]]:
    """Apply spelling rules to a string and return (updated, [(matched, replacement, snippet)])."""
    findings: list[tuple[str, str, str]] = []
    updated = value
    for _, canonical, pattern in rules:
        def _sub(match: re.Match[str], target: str = canonical, source: str = updated) -> str:
            replacement = format_replacement(match, target)
            snippet = format_snippet(source, match.start(), match.end())
            findings.append((match.group(0), replacement, snippet))
            return replacement

        updated = pattern.sub(_sub, updated)
    return updated, findings


def format_snippet(text: str, start: int, end: int) -> str:
    """Return a compact single-line snippet centered around [start:end]."""
    left = max(0, start - 35)
    right = min(len(text), end + 35)
    prefix = "..." if left > 0 else ""
    suffix = "..." if right < len(text) else ""
    snippet = text[left:right].replace("\n", "\\n")
    return f"{prefix}{snippet}{suffix}"


def process_json_file(
    path: Path,
    rules: list[tuple[str, str, re.Pattern[str]]],
    apply: bool,
) -> list[str]:
    """Scan (and optionally update) content string values in a JSON file."""
    content = path.read_text(encoding="utf-8")
    rel_path = path.relative_to(REPO_ROOT)
    reports: list[str] = []

    def _replace_literal(match: re.Match[str]) -> str:
        raw_literal = match.group(1)
        decoded = json.loads(raw_literal)
        updated, findings = replace_in_decoded_string(decoded, rules)
        if not findings:
            return match.group(0)
        lineno = content.count("\n", 0, match.start(1)) + 1
        for found, target, snippet in findings:
            shown_found = found.replace("\n", "\\n")
            shown_target = target.replace("\n", "\\n")
            reports.append(f"{rel_path}:{lineno}: [{shown_found} -> {shown_target}] {snippet}")
        encoded = json.dumps(updated, ensure_ascii=False)
        return match.group(0).replace(raw_literal, encoded, 1)

    new_content = JSON_KEY_PATTERN.sub(_replace_literal, content)
    if apply and new_content != content:
        path.write_text(new_content, encoding="utf-8")
    return reports


def process_text_file(
    path: Path,
    rules: list[tuple[str, str, re.Pattern[str]]],
    apply: bool,
) -> list[str]:
    """Scan (and optionally update) a Markdown or Kotlin file."""
    content = path.read_text(encoding="utf-8")
    rel_path = path.relative_to(REPO_ROOT)
    reports: list[str] = []
    updated = content

    for _, canonical, pattern in rules:
        def _sub(match: re.Match[str], target: str = canonical, source: str = updated) -> str:
            lineno = source.count("\n", 0, match.start()) + 1
            snippet = format_snippet(source, match.start(), match.end())
            reports.append(f"{rel_path}:{lineno}: [{match.group(0)} -> {target}] {snippet}")
            return target

        updated = pattern.sub(_sub, updated)

    if apply and updated != content:
        path.write_text(updated, encoding="utf-8")
    return reports


def default_targets() -> list[Path]:
    """Collect default JSON, GeoJSON, Markdown, and Kotlin files to inspect."""
    targets: list[Path] = []
    json_dir = REPO_ROOT / "site" / "src" / "json"
    for json_path in sorted(list(json_dir.glob("*.json")) + list(json_dir.glob("*.geojson"))):
        if not json_path.name.endswith(".schema.json"):
            targets.append(json_path)
    for md_path in [REPO_ROOT / "TODO.md", REPO_ROOT / "README.md"]:
        if md_path.is_file():
            targets.append(md_path)
    targets.extend(sorted((REPO_ROOT / "docs").glob("*.md")))
    targets.extend(sorted((REPO_ROOT / "site" / "src" / "jsMain" / "kotlin").rglob("*.kt")))
    return targets


def resolve_targets(raw_paths: list[str]) -> list[Path]:
    """Resolve user-supplied paths relative to CWD/REPO_ROOT, or return defaults."""
    if not raw_paths:
        return default_targets()
    resolved: list[Path] = []
    for raw in raw_paths:
        candidate = Path(raw)
        if not candidate.is_absolute():
            cwd_path = Path.cwd() / candidate
            candidate = cwd_path if cwd_path.exists() else REPO_ROOT / candidate
        resolved.append(candidate.resolve())
    return resolved


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Check or fix Veldekar canonical spelling mistakes using docs/canonical_spellings.csv."
    )
    parser.add_argument(
        "--apply",
        action="store_true",
        help="Apply canonical spelling fixes in-place instead of dry-run reporting.",
    )
    parser.add_argument(
        "paths",
        nargs="*",
        help="Optional file paths to inspect (defaults to site/src/json, docs/*.md, TODO.md, README.md, and Kotlin pages).",
    )
    args = parser.parse_args(argv)

    pairs = load_misspellings()
    json_rules = compile_json_rules(pairs)
    text_rules = compile_text_rules(pairs)

    all_reports: list[str] = []
    for path in resolve_targets(args.paths):
        if path.resolve() == CSV_PATH.resolve() or not path.is_file():
            continue
        if path.suffix in {".json", ".geojson"} and not path.name.endswith(".schema.json"):
            all_reports.extend(process_json_file(path, json_rules, args.apply))
        elif path.suffix in {".md", ".kt"}:
            all_reports.extend(process_text_file(path, text_rules, args.apply))

    for line in all_reports:
        print(line)

    if args.apply:
        print(f"Applied {len(all_reports)} spelling fix(es).")
        return 0

    if all_reports:
        print(f"Found {len(all_reports)} misspelling(s). Re-run with --apply to fix.")
        return 1

    print("No misspellings found.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
