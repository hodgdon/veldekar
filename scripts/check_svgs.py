#!/usr/bin/env python3
"""Validate SVGs across the repository and enforce canonical Style B formatting under site/src/svg/."""

from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import xml.dom.minidom as minidom
from pathlib import Path
from typing import Iterable
from xml.parsers.expat import ExpatError

DATA_IMAGE_RE = re.compile(r"data:image/", re.IGNORECASE)
DATA_BASE64_RE = re.compile(r"data:[^;\s\"']+;base64,", re.IGNORECASE)
ABS_PATH_RE = re.compile(r"^(file://|/|[A-Za-z]:\\)", re.IGNORECASE)
PUBLIC_SVG_PREFIX = "site/src/jsMain/resources/public/"
MANAGED_SVG_PREFIX = "site/src/svg/"


def escape_xml_text(text: str) -> str:
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def escape_xml_attr(value: str) -> str:
    return (
        value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )


def attr_sort_key(item: tuple[str, str]) -> tuple[int, int, str]:
    name = item[0]
    if name == "xmlns":
        return (0, 0, name)
    if name.startswith("xmlns:"):
        return (1, 0, name)
    if name == "id":
        return (2, 0, name)
    if name == "width":
        return (3, 0, name)
    if name == "height":
        return (3, 1, name)
    if name == "viewBox":
        return (3, 2, name)
    if name == "d":
        return (5, 0, name)
    return (4, 0, name)


def sorted_attributes(el: minidom.Element) -> list[tuple[str, str]]:
    attrs: list[tuple[str, str]] = []
    if el.attributes:
        for i in range(el.attributes.length):
            attr = el.attributes.item(i)
            attrs.append((attr.name, attr.value))
    return sorted(attrs, key=attr_sort_key)


def serialize_inline_node(node: minidom.Node) -> str:
    if node.nodeType == node.TEXT_NODE:
        return escape_xml_text(node.data)
    if node.nodeType == node.CDATA_SECTION_NODE:
        return f"<![CDATA[{node.data}]]>"
    if node.nodeType == node.COMMENT_NODE:
        return f"<!--{node.data}-->"
    if node.nodeType == node.PROCESSING_INSTRUCTION_NODE:
        return f"<?{node.target} {node.data}?>"
    if node.nodeType == node.ELEMENT_NODE:
        attrs = sorted_attributes(node)
        attr_str = "".join(f' {k}="{escape_xml_attr(v)}"' for k, v in attrs)
        if not node.childNodes:
            return f"<{node.tagName}{attr_str}/>"
        inner = "".join(serialize_inline_node(ch) for ch in node.childNodes)
        return f"<{node.tagName}{attr_str}>{inner}</{node.tagName}>"
    return ""


def serialize_element(el: minidom.Element, indent: int, lines: list[str]) -> None:
    pad = " " * indent
    attrs = sorted_attributes(el)

    child_elements_or_comments = [
        ch
        for ch in el.childNodes
        if ch.nodeType in (ch.ELEMENT_NODE, ch.COMMENT_NODE, ch.PROCESSING_INSTRUCTION_NODE)
    ]
    significant_text_nodes = [
        ch
        for ch in el.childNodes
        if ch.nodeType in (ch.TEXT_NODE, ch.CDATA_SECTION_NODE)
        and (ch.nodeType == ch.CDATA_SECTION_NODE or ch.data.strip() != "")
    ]

    has_children = bool(child_elements_or_comments or significant_text_nodes)
    has_mixed_content = bool(child_elements_or_comments and significant_text_nodes)

    if len(attrs) == 0:
        open_prefix = f"{pad}<{el.tagName}"
        multiline_open = False
    elif len(attrs) == 1:
        k, v = attrs[0]
        open_prefix = f'{pad}<{el.tagName} {k}="{escape_xml_attr(v)}"'
        multiline_open = False
    else:
        lines.append(f"{pad}<{el.tagName}")
        for k, v in attrs:
            lines.append(f'{pad}  {k}="{escape_xml_attr(v)}"')
        open_prefix = pad
        multiline_open = True

    if not has_children:
        if multiline_open:
            lines.append(f"{pad}/>")
        else:
            lines.append(f"{open_prefix}/>")
        return

    if not child_elements_or_comments or has_mixed_content:
        inner = "".join(serialize_inline_node(ch) for ch in el.childNodes)
        if multiline_open:
            lines.append(f"{pad}>{inner}</{el.tagName}>")
        else:
            lines.append(f"{open_prefix}>{inner}</{el.tagName}>")
        return

    if multiline_open:
        lines.append(f"{pad}>")
    else:
        lines.append(f"{open_prefix}>")

    for ch in el.childNodes:
        if ch.nodeType == ch.ELEMENT_NODE:
            serialize_element(ch, indent + 2, lines)
        elif ch.nodeType == ch.COMMENT_NODE:
            lines.append(f"{pad}  <!--{ch.data}-->")
        elif ch.nodeType == ch.PROCESSING_INSTRUCTION_NODE:
            lines.append(f"{pad}  <?{ch.target} {ch.data}?>")

    lines.append(f"{pad}</{el.tagName}>")


def format_svg_style_b(raw_text: str) -> str:
    doc = minidom.parseString(raw_text.encode("utf-8"))
    lines: list[str] = ['<?xml version="1.0" encoding="UTF-8"?>']
    for node in doc.childNodes:
        if node.nodeType == node.COMMENT_NODE:
            lines.append(f"<!--{node.data}-->")
        elif node.nodeType == node.PROCESSING_INSTRUCTION_NODE:
            lines.append(f"<?{node.target} {node.data}?>")
        elif node.nodeType == node.ELEMENT_NODE:
            serialize_element(node, 0, lines)
    return "\n".join(lines) + "\n"


def line_number_for_match(text: str, start_pos: int) -> int:
    return text.count("\n", 0, start_pos) + 1


def normalize_rel_path(path: str) -> str:
    return path.replace("\\", "/").lstrip("./")


def is_managed_svg(rel_path: str) -> bool:
    return normalize_rel_path(rel_path).startswith(MANAGED_SVG_PREFIX)


def validate_svg_bytes(rel_path: str, raw_bytes: bytes) -> list[str]:
    norm_path = normalize_rel_path(rel_path)
    errors: list[str] = []

    if norm_path.startswith(PUBLIC_SVG_PREFIX):
        errors.append(
            f"{rel_path}: deployable SVGs must live under '{MANAGED_SVG_PREFIX}' "
            f"(not '{PUBLIC_SVG_PREFIX}') so :site:optimizeSvgs optimizes them"
        )

    try:
        text = raw_bytes.decode("utf-8")
    except UnicodeDecodeError as exc:
        return errors + [f"{rel_path}: invalid UTF-8 ({exc})"]

    for m in DATA_IMAGE_RE.finditer(text):
        line_no = line_number_for_match(text, m.start())
        errors.append(
            f"{rel_path}:{line_no}: embedded bitmap 'data:image/' URI is forbidden; link an external image instead"
        )
        break

    for m in DATA_BASE64_RE.finditer(text):
        line_no = line_number_for_match(text, m.start())
        if not DATA_IMAGE_RE.match(m.group(0)):
            errors.append(
                f"{rel_path}:{line_no}: embedded base64 'data:' URI ({m.group(0)}) is forbidden"
            )
            break

    try:
        doc = minidom.parseString(raw_bytes)
    except ExpatError as exc:
        errors.append(f"{rel_path}:{exc.lineno}: malformed XML: {exc}")
        return errors

    for el in doc.getElementsByTagName("*"):
        local_name = (el.localName or el.tagName.split(":")[-1]).lower()
        if local_name == "script":
            errors.append(f"{rel_path}: <script> elements are forbidden in SVG files")
        if el.attributes:
            for i in range(el.attributes.length):
                attr = el.attributes.item(i)
                attr_local = (attr.localName or attr.name.split(":")[-1]).lower()
                if attr_local in ("href", "absref") and ABS_PATH_RE.match(attr.value.strip()):
                    errors.append(
                        f"{rel_path}: attribute {attr.name}='{attr.value}' uses an absolute or file:// path; "
                        "use a relative path instead"
                    )

    return errors


def git_output(args: list[str]) -> bytes:
    return subprocess.check_output(["git", *args])


def git_staged_svgs() -> list[str]:
    out = git_output(["diff", "--cached", "--name-only", "--diff-filter=ACMR", "--", "*.svg"])
    return [line for line in out.decode("utf-8").splitlines() if line.strip()]


def git_all_svgs() -> list[str]:
    out = git_output(["ls-files", "--cached", "--others", "--exclude-standard", "--", "*.svg"])
    deleted = set(git_output(["ls-files", "--deleted", "--", "*.svg"]).decode("utf-8").splitlines())
    return sorted(
        {
            line
            for line in out.decode("utf-8").splitlines()
            if line.strip() and line not in deleted
        }
    )


def has_unstaged_changes(rel_path: str) -> bool:
    result = subprocess.run(["git", "diff", "--quiet", "--", rel_path], check=False)
    return result.returncode != 0


def check_staged(auto_format: bool) -> int:
    staged = git_staged_svgs()
    if not staged:
        return 0

    all_errors: list[str] = []
    for rel_path in staged:
        raw_bytes = git_output(["show", f":{rel_path}"])
        errors = validate_svg_bytes(rel_path, raw_bytes)
        if errors:
            all_errors.extend(errors)
            continue

        if is_managed_svg(rel_path):
            text = raw_bytes.decode("utf-8")
            formatted = format_svg_style_b(text)
            if text != formatted:
                if auto_format:
                    if has_unstaged_changes(rel_path):
                        all_errors.append(
                            f"{rel_path}: SVG is not in canonical Style B format and has unstaged changes; "
                            f"finish staging or run `python3 scripts/check_svgs.py --fix {rel_path}`"
                        )
                    else:
                        Path(rel_path).write_bytes(formatted.encode("utf-8"))
                        subprocess.run(["git", "add", "--", rel_path], check=True)
                        print(f"Formatted and re-staged {rel_path}")
                else:
                    all_errors.append(
                        f"{rel_path}: SVG is not in canonical Style B format; "
                        f"run `python3 scripts/check_svgs.py --fix {rel_path}`"
                    )

    if all_errors:
        for err in all_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1
    return 0


def check_files(paths: Iterable[str], fix: bool) -> int:
    all_errors: list[str] = []
    for rel_path in paths:
        file_path = Path(rel_path)
        if not file_path.is_file():
            all_errors.append(f"{rel_path}: file not found")
            continue
        raw_bytes = file_path.read_bytes()
        errors = validate_svg_bytes(rel_path, raw_bytes)
        if errors:
            all_errors.extend(errors)
            continue

        if is_managed_svg(rel_path):
            text = raw_bytes.decode("utf-8")
            formatted = format_svg_style_b(text)
            if text != formatted:
                if fix:
                    file_path.write_bytes(formatted.encode("utf-8"))
                    print(f"Formatted {rel_path}")
                else:
                    all_errors.append(
                        f"{rel_path}: SVG is not in canonical Style B format; "
                        f"run `python3 scripts/check_svgs.py --fix {rel_path}`"
                    )

    if all_errors:
        for err in all_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--staged", action="store_true", help="Validate staged SVG files from the git index")
    parser.add_argument(
        "--auto-format",
        action="store_true",
        help="With --staged, auto-format fully staged site/src/svg/ files and re-stage them",
    )
    parser.add_argument("--all", action="store_true", help="Validate all git-tracked SVG files")
    parser.add_argument("--fix", action="store_true", help="Format site/src/svg/ files in-place using Style B")
    parser.add_argument("paths", nargs="*", help="Explicit SVG file paths to check or fix")
    args = parser.parse_args()

    if args.staged:
        return check_staged(auto_format=args.auto_format)

    if args.all:
        return check_files(git_all_svgs(), fix=args.fix)

    if args.paths:
        return check_files(args.paths, fix=args.fix)

    if args.fix:
        managed_root = Path(MANAGED_SVG_PREFIX)
        targets = sorted(str(p) for p in managed_root.rglob("*.svg")) if managed_root.is_dir() else []
        return check_files(targets, fix=True)

    parser.print_help()
    return 2


if __name__ == "__main__":
    sys.exit(main())
