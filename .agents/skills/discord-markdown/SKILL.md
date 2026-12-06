---
name: discord-markdown
description: >-
  Reformats standard Markdown, GitHub-Flavored Markdown (GFM), or Veldekar
  session logs from site/src/json/log.json into Discord-compatible Markdown.
  Use when the user asks to format, convert, or prepare session logs, recaps,
  or Markdown text for pasting into Discord.
---

# Discord Markdown Formatting Skill

This skill guides you through converting standard Markdown—and specifically D&D session logs from [`site/src/json/log.json`](../../../site/src/json/log.json)—into Discord's restricted Markdown subset so that it renders cleanly when pasted into a Discord channel or DM.

## Reference Documentation

Before performing a conversion, read the full conversion rules and examples in:
- **[`docs/discord_markdown_reference.md`](../../../docs/discord_markdown_reference.md)**

Also see [`docs/discord_preview_guide.md`](../../../docs/discord_preview_guide.md) if the user is testing or troubleshooting OpenGraph link previews on Discord.

---

## Execution Steps

1. **Read the Reference & Source Material:**
   - Read [`docs/discord_markdown_reference.md`](../../../docs/discord_markdown_reference.md) to ensure all Discord-specific syntax rules are applied accurately.
   - If the user specifies a session date or entry from [`site/src/json/log.json`](../../../site/src/json/log.json), locate that session object and extract its `date`, `ogTitle`, `ogDescription`, and `days` (`date` + `text`).

2. **Apply Structural Formatting:**
   - **Headings:** Cap headings at 3 levels (`#`, `##`, `###`), always at the start of a line followed by a space.
     - For `log.json` sessions, format the session title as `# <ogTitle>` (with optional `-# <ogDescription>` subtext below it) and each in-world day as `## <Veldekar Date>` (e.g., `## Shimmer 44`).
   - **Callouts (`[!QUOTE]`, `[!NOTE]`, `[!DND]`):** Discord does not support `[!TYPE]` callouts and prints them as literal text.
     - `> [!QUOTE]` → Remove the `> [!QUOTE]` header line and keep the body lines prefixed with `> `.
     - `> [!NOTE]` → Convert to `> 📝 **Note:** <text>` (or `-# 📝 Note: <text>` for brief footnotes).
     - `> [!DND "Title"]` → Convert the header line to `> 🎲 **Title**` and prefix every body line with `> `.
     - Other GFM alerts (`[!TIP]`, `[!WARNING]`, `[!IMPORTANT]`, `[!CAUTION]`) → Convert to `> 💡 **Tip:**`, `> ⚠️ **Warning:**`, `> ❗ **Important:**`, `> 🚨 **Caution:**`.
   - **Blockquotes:** Ensure **every** line of a multi-line blockquote starts with `> ` (Discord does not support lazy multi-line continuation). Only use `>>> ` if the quote extends to the very end of the message.

3. **Convert Unsupported Elements (Tables, Links, Lists):**
   - **Tables with links, bold, or strikethrough:** Convert into a **bulleted list** (e.g., `* **Source**: [Item](<url>) → **Who**`). Never put Markdown links or `~~strikethrough~~` inside a ` ``` ` code block.
   - **Plain-text tables:** Convert into either a bulleted list or a space-padded ` ```text ` code block (keeping lines under ~45 chars for mobile readability).
   - **Links & Embed Suppression:** Wrap secondary/reference URLs in angle brackets inside masked links (`[Text](<https://...>)`) or raw URLs (`<https://...>`) so Discord does not spam OpenGraph preview cards for every D&D Beyond reference. Leave the primary `https://veldekar.com/...` session URL unbracketed if a session preview card is desired.
   - **Bold vs. Underline:** Use `**bold**` for bold (`__text__` renders as underline in Discord).
   - **Lists & Spacing:** Ensure a space follows every `-`, `*`, or `1.` marker (fixing any `*Item` typos). Remove extra blank lines between headings/lead-in lines and list items, since Discord renders blank lines as wide literal vertical gaps.

4. **Verify Character Limits & Split If Needed:**
   - Count the exact character length of the formatted Discord output.
   - **Standard limit:** `2,000` characters per message (`4,000` if the user specifies Discord Nitro).
   - If the output exceeds the limit, split it into numbered parts (`Part 1/N`, `Part 2/N`, ...) at day boundaries (`## <Veldekar Date>`) or paragraph breaks—never mid-code-block, mid-blockquote, or mid-link.

5. **Deliver Copy-Pasteable Output:**
   - Present each message chunk inside a fenced code block (` ````markdown ... ```` `) so the user can copy-paste the raw Discord Markdown directly into Discord with a single click.
