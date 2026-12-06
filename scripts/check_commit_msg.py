#!/usr/bin/env python3
"""Validate that commit subjects start with an official Gitmoji Unicode emoji."""

from __future__ import annotations

import sys
from pathlib import Path

OFFICIAL_GITMOJIS: tuple[str, ...] = (
    "🎨",
    "⚡️",
    "🔥",
    "🐛",
    "🚑️",
    "✨",
    "📝",
    "🚀",
    "💄",
    "🎉",
    "✅",
    "🔒️",
    "🔐",
    "🔖",
    "🚨",
    "🚧",
    "💚",
    "⬇️",
    "⬆️",
    "📌",
    "👷",
    "📈",
    "♻️",
    "➕",
    "➖",
    "🔧",
    "🔨",
    "🌐",
    "✏️",
    "💩",
    "⏪️",
    "🔀",
    "📦️",
    "👽️",
    "🚚",
    "📄",
    "💥",
    "🍱",
    "♿️",
    "💡",
    "🍻",
    "💬",
    "🗃️",
    "🔊",
    "🔇",
    "👥",
    "🚸",
    "🏗️",
    "📱",
    "🤡",
    "🥚",
    "🙈",
    "📸",
    "⚗️",
    "🔍️",
    "🏷️",
    "🌱",
    "🚩",
    "🥅",
    "💫",
    "🗑️",
    "🛂",
    "🩹",
    "🧐",
    "⚰️",
    "🧪",
    "👔",
    "🩺",
    "🧱",
    "🧑‍💻",
    "💸",
    "🧵",
    "🦺",
    "✈️",
)

NORMALIZED_GITMOJIS: tuple[str, ...] = tuple(
    sorted({emoji.replace("\ufe0f", "") for emoji in OFFICIAL_GITMOJIS}, key=len, reverse=True)
)

EXEMPT_PREFIXES: tuple[str, ...] = (
    "Merge ",
    "Revert ",
    "fixup! ",
    "squash! ",
    "amend! ",
)

QUICK_REFERENCE = """\
Veldekar Top 10 Gitmojis (+ 🎉):
  🍱  Add or update assets (maps, flags, SVGs, art, memes)
  ✨  Introduce new features (pages, map controls, generators)
  📝  Add or update documentation & session logs (log.json + session media, lore)
  ♻️  Refactor code
  💄  Add or update UI and styles
  🔧  Add or update configuration files
  🐛  Fix a bug
  🔥  Remove code or files
  ⬆️  Upgrade dependencies
  ✏️  Fix typos & canonical spellings
  🎉  Begin a project (initial commit)
"""


def extract_subject(commit_msg_text: str) -> str:
    for raw_line in commit_msg_text.splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#"):
            continue
        return line
    return ""


def is_valid_subject(subject: str) -> bool:
    if not subject:
        return False
    if subject.startswith(EXEMPT_PREFIXES):
        return True

    normalized = subject.replace("\ufe0f", "")
    for emoji in NORMALIZED_GITMOJIS:
        if normalized.startswith(emoji):
            rest = normalized[len(emoji) :]
            return rest.startswith(" ") and bool(rest.strip())
    return False


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(f"Usage: {argv[0]} <commit-msg-file>", file=sys.stderr)
        return 2

    msg_path = Path(argv[1])
    try:
        content = msg_path.read_text(encoding="utf-8")
    except OSError as exc:
        print(f"Error reading commit message file '{msg_path}': {exc}", file=sys.stderr)
        return 2

    subject = extract_subject(content)
    if is_valid_subject(subject):
        return 0

    print(
        "ERROR: Commit subject must start with an official Gitmoji Unicode emoji "
        "followed by a space and summary (e.g. '📝 2026-12-06' or '✨ Add map filter').",
        file=sys.stderr,
    )
    print(f"Rejected subject: {subject!r}\n", file=sys.stderr)
    print(QUICK_REFERENCE, file=sys.stderr)
    print(
        "See .agents/rules/git-commits.md for details, or bypass in an emergency with "
        "'git commit --no-verify'.",
        file=sys.stderr,
    )
    return 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
