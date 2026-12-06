# Discord Markdown Conversion Reference

This reference document describes what Markdown syntax Discord supports, what standard/GitHub-Flavored Markdown (GFM) and Kobweb/Silk extensions it **does not** support, and the exact rules for reformatting Markdown content—specifically session logs from [`site/src/json/log.json`](../site/src/json/log.json)—so that it renders cleanly when pasted into Discord.

---

## 1. Existing Standards & Prior Art

Discord uses a custom, chat-oriented Markdown parser (based on Khan Academy's `simple-markdown` with Discord-specific rules) rather than a full CommonMark or GFM parser. The rules in this guide synthesize:

1. **[Discord's Official "Markdown Text 101" Specification](https://support.discord.com/hc/en-us/articles/210298617-Markdown-Text-101-Chat-Formatting-Bold-Italic-Underline)**: Defines Discord's supported inline styles, headers (`#`–`###`), subtext (`-#`), masked links, lists, code blocks, blockquotes (`>` and `>>>`), and spoiler tags (`||`).
2. **[`doggy8088/discord-markdown-converter`](https://github.com/doggy8088/discord-markdown-converter)**: An open-source Agent Skill and rule set for converting GFM to Discord Markdown (capping headings at H3, flattening tables to lists, removing unsupported horizontal rules, tightening vertical whitespace, and splitting around Discord's 2,000-character message limit).
3. **Veldekar (`log.json`) Conventions**: Specific transformations for Kobweb/Silk callouts (`> [!NOTE]`, `> [!QUOTE]`, `> [!DND "..."]`), D&D Beyond masked links, combat/damage tables, and multi-day session structures.

---

## 2. Feature Support & Conversion Matrix

| Feature | Standard / `log.json` Syntax | Discord Support | Discord Target Syntax / Conversion Rule |
| :--- | :--- | :--- | :--- |
| **Italic** | `*text*` or `_text_` | ✅ Native | Keep `*text*` or `_text_`. |
| **Bold** | `**text**` or `__text__` | ⚠️ Partial | **Always use `**text**`**. In Discord, `__text__` renders as <u>underline</u>, not bold. |
| **Underline** | `<u>text</u>` | ✅ Native (`__`) | Convert `<u>text</u>` to `__text__`. |
| **Bold + Italic** | `***text***` | ✅ Native | Keep `***text***`. |
| **Strikethrough** | `~~text~~` | ✅ Native | Keep `~~text~~`. |
| **Inline Code** | `` `text` `` | ✅ Native | Keep `` `text` ``. |
| **Code Blocks** | ` ``` ... ``` ` | ✅ Native | Keep ` ``` ... ``` ` (supports language tags like `text`, `ansi`, `json`). |
| **Spoilers** | N/A | ✅ Native (Discord extra) | Wrap hidden text in `||spoiler||`. |
| **Subtext** | `<small>text</small>` | ✅ Native (Discord extra) | Start a new line with `-# text` (renders small, muted gray text). |
| **Headers (H1–H3)** | `#`, `##`, `###` | ✅ Native | Must start at column 1 followed by a space (`# Title`). |
| **Headers (H4–H6)** | `####` to `######` | ❌ Unsupported | Downgrade to `###` or convert to bold line `**Heading**`. |
| **Unordered Lists** | `* item` or `- item` | ✅ Native | Keep `- item` or `* item`. **Must** have a space after `-`/`*`. Indent nested items by 2 spaces. |
| **Ordered Lists** | `1. item` | ✅ Native | Keep `1. item` (space after period required). |
| **Single-Line Quote** | `> text` | ✅ Native | Keep `> text`. **Every** quoted line must start with `> ` (no lazy continuation). |
| **Multi-Line Quote** | `> line 1\n> line 2` | ✅ Native | Prefix every line with `> `, or use `>>> ` only if quoting the **entire remainder** of the message. |
| **Callout: Quote** | `> [!QUOTE]\n> text` | ❌ Renders literally | Strip the `> [!QUOTE]` line; keep `> text` (or `> *"text"*`). |
| **Callout: Note** | `> [!NOTE]\n> text` | ❌ Renders literally | Convert to `> 📝 **Note:** text` (or `-# Note: text` for brief footnotes). |
| **Callout: D&D** | `> [!DND "Title"]\n> ...` | ❌ Renders literally | Convert header line to `> 🎲 **Title**` and keep `> ` on all body lines. |
| **Other Callouts** | `> [!TIP]`, `[!WARNING]`, etc. | ❌ Renders literally | Convert to `> 💡 **Tip:**`, `> ⚠️ **Warning:**`, `> ❗ **Important:**`, `> 🚨 **Caution:**`. |
| **Masked Links** | `[Text](https://...)` | ✅ Native | Use `[Text](<https://...>)` (angle brackets suppress unwanted link preview embeds). |
| **Raw URLs** | `https://...` | ✅ Native | Wrap in `<https://...>` unless you explicitly want Discord's OpenGraph preview card. |
| **Tables (Plain)** | `\| Col A \| Col B \|` | ❌ Unsupported | Convert to a padded monospace code block (` ```text `) **or** a bulleted list. |
| **Tables (With Links/Formatting)** | `\| [Item](url) \| ~~Old~~ \|` | ❌ Unsupported | **Must convert to a bulleted list** (code blocks break links, bold, and strikethrough). |
| **Horizontal Rules** | `---` or `***` | ❌ Unsupported | Remove, or replace with a blank line (inside ` ``` ` code blocks, `---` is fine as literal text). |
| **Images / Videos** | `![alt](url)` or JSON `images` | ❌ Unsupported | Upload media as native Discord attachments or rely on the session URL's OpenGraph preview. |
| **HTML Tags / Entities** | `<br>`, `&lt;`, `<aside>` | ❌ Unsupported | Strip HTML tags; use literal characters (`<`, `>`) instead of HTML entities. |

---

## 3. Detailed Conversion Rules for `log.json`

### 3.1 Session and Day Structure

In `site/src/json/log.json`, each session entry has a real-world `date`, optional `ogTitle` / `ogDescription`, and an array of in-world `days` (each with a Veldekar `date` like `"Shimmer 44"` and Markdown `text`).

When formatting a session for Discord:
1. **Session Title (H1)**: Use `# <ogTitle>` (or `# Session: <date>` if `ogTitle` is absent). Optionally place `ogDescription` right below using subtext (`-# <ogDescription>`) or italics.
2. **In-World Day Headers (H2)**: Format each day's `date` as `## <Veldekar Date>` (e.g., `## Shimmer 44`).
3. **Session Link**: If linking to the live Veldekar page (e.g., `https://veldekar.com/log/2026-10-24`), leave **only** the main `veldekar.com` URL without `<...>` brackets so Discord generates its OpenGraph preview card, while wrapping all secondary URLs (such as D&D Beyond links) in `<...>`.

---

### 3.2 Callouts & Blockquotes (`[!QUOTE]`, `[!NOTE]`, `[!DND]`)

`log.json` uses GitHub/Silk callout syntax configured in `site/build.gradle.kts` (`SilkCalloutBlockquoteHandler`), which Discord does not recognize.

#### Rule A: `> [!QUOTE]`
In `log.json`, `> [!QUOTE]` is used for spoken dialogue (e.g., Umbraxus, Merrow, Elrovir, Korvis). Because Discord's `> ` already styles text as a quote block, `[!QUOTE]` is redundant and renders as ugly literal text in Discord.
- **Transformation**: Remove the `> [!QUOTE]` line completely and keep the quoted lines prefixed with `> `.

*`log.json` Input:*
```markdown
> [!QUOTE]
> Umbraxus has arrived. Abandon your mission!
```

*Discord Output:*
```markdown
> Umbraxus has arrived. Abandon your mission!
```

#### Rule B: `> [!NOTE]`
In `log.json`, `> [!NOTE]` is used for out-of-character explanations, etymology notes, and table-talk jokes.
- **Transformation**: Merge into the blockquote as `> 📝 **Note:** <content>` (or for short single-line asides, use Discord subtext `-# 📝 Note: <content>`).

*`log.json` Input:*
```markdown
> [!NOTE]
> When Dirk said he takes cover “behind the cart again,” Caper misheard him saying “being the cardigan.”
```

*Discord Output:*
```markdown
> 📝 **Note:** When Dirk said he takes cover “behind the cart again,” Caper misheard him saying “being the cardigan.”
```

#### Rule C: `> [!DND "..."]`
In `log.json`, `> [!DND "Title"]` renders a custom firebrick-red D20 mechanics callout box on the website.
- **Transformation**: Replace `> [!DND "Title"]` with `> 🎲 **Title**` (or `> 🎲 **D&D Mechanics**` if no custom title is provided). Ensure every subsequent line inside the callout starts with `> `, including blank separator lines (`>`).

*`log.json` Input:*
```markdown
> [!DND "D&D Mechanics: Troll Regeneration"]
> **One-Tap Model**: Taking 1+ point of the required damage type turns off the troll's 10 HP regeneration for its next turn, and it dies if it starts its turn at 0 HP without regenerating.
> - **Standard Elements (Fire/Acid)**: [Standard Trolls](https://www.dndbeyond.com/monsters/5195241-troll) and [Venom Trolls](https://www.aidedd.org/dnd/monstres.php?vo=venom-troll)
>
> **Two-Tap Model**: Taking the required damage type while standing only halves regeneration (from 10 HP down to 5 HP) rather than disabling it.
> - [Dire Trolls](https://dr-eigenvalue.github.io/bestiary/creature/dire-troll)
```

*Discord Output:*
```markdown
> 🎲 **D&D Mechanics: Troll Regeneration**
> **One-Tap Model**: Taking 1+ point of the required damage type turns off the troll's 10 HP regeneration for its next turn, and it dies if it starts its turn at 0 HP without regenerating.
> - **Standard Elements (Fire/Acid)**: [Standard Trolls](<https://www.dndbeyond.com/monsters/5195241-troll>) and [Venom Trolls](<https://www.aidedd.org/dnd/monstres.php?vo=venom-troll>)
> 
> **Two-Tap Model**: Taking the required damage type while standing only halves regeneration (from 10 HP down to 5 HP) rather than disabling it.
> - [Dire Trolls](<https://dr-eigenvalue.github.io/bestiary/creature/dire-troll>)
```

#### Rule D: Multi-Line Blockquotes Without `>` on Every Line ("Lazy Continuation")
Standard Markdown allows a multi-line blockquote where only the first line starts with `>`. Discord **does not**; lines without `>` immediately break out of the quote.
- **Transformation**: Add `> ` to the start of every line that belongs to the quote. (Do **not** use `>>>` unless the quote is at the very end of the Discord message, because `>>>` traps all remaining text in the message inside the blockquote).

*`log.json` Input (Shimmer 8):*
```markdown
> Dear Friends of the Forest,
Please attend my beautiful bastion. If you are willing to wait, I’d love to receive you.
— Thradoris Fox
P.S. Arthur was very persuasive.
```

*Discord Output:*
```markdown
> Dear Friends of the Forest,
> Please attend my beautiful bastion. If you are willing to wait, I’d love to receive you.
> — Thradoris Fox
> P.S. Arthur was very persuasive.
```

---

### 3.3 Tables

Discord has no table parser; pipe tables (`| Col 1 | Col 2 |`) render as broken raw text. Choose the conversion method based on whether the table cells contain Markdown formatting (links, strikethrough, bold/italics):

#### Case 1: Tables Containing Links or Rich Formatting → Convert to Bulleted List
Because Discord disables Markdown parsing inside ` ``` ` code blocks, any table containing `[Masked Links](url)`, `~~strikethrough~~`, or `**bold**` **must** be converted into a bulleted list.

*`log.json` Input (Shimmer 31 Drow Loot):*
```markdown
| Source | Item | Who |
| :--- | :--- | :--- |
| Tressa | [Holy Avenger](https://www.dndbeyond.com/magic-items/5389-holy-avenger) Long Sword | Annette |
| Vargas | Razorwrath, sentient [Vorpal](https://www.dndbeyond.com/magic-items/5397-vorpal-sword) Longsword +4 | Bigglesworth |
| Vargas | Longsword +3 | ~~Bag of Holding~~ Goram |
```

*Discord Output:*
```markdown
* **Tressa**: [Holy Avenger](<https://www.dndbeyond.com/magic-items/5389-holy-avenger>) Long Sword → **Annette**
* **Vargas**: Razorwrath, sentient [Vorpal](<https://www.dndbeyond.com/magic-items/5397-vorpal-sword>) Longsword +4 → **Bigglesworth**
* **Vargas**: Longsword +3 → ~~Bag of Holding~~ **Goram**
```

#### Case 2: Plain-Text Data Tables → Convert to Monospace Code Block (or Compact List)
When a table contains only short, plain-text columns (no links or strikethrough), convert it into a space-padded ` ```text ` code block (keep total line width under ~45 characters so it does not wrap on mobile Discord clients) or a bulleted list.

*`log.json` Input (Shimmer 31 Spirit Troll Vulnerabilities):*
```markdown
| Damage Type | Vulnerability | Source                 |
|--------------|---------------|------------------------|
| Magic Weapon | Full          | Bigglesworth's sword   |
| Fire         | ½             | Tuesday's Chaos Bolt   |
| Force        | Full          | Annette's Ant Cannon   |
```

*Discord Output (Option A — Code Block):*
````markdown
```text
Damage Type  | Vuln | Source
-------------|------|-----------------------
Magic Weapon | Full | Bigglesworth's sword
Fire         | ½    | Tuesday's Chaos Bolt
Force        | Full | Annette's Ant Cannon
```
````

*Discord Output (Option B — Bulleted List, safer on narrow mobile screens):*
```markdown
* **Magic Weapon**: Full (*Bigglesworth's sword*)
* **Fire**: ½ (*Tuesday's Chaos Bolt*)
* **Force**: Full (*Annette's Ant Cannon*)
```

---

### 3.4 Links & Embed Preview Suppression

1. **Masked Links**: Discord supports `[Anchor Text](https://example.com)` in normal messages.
2. **Suppressing Link Previews**: By default, Discord crawls every URL in a message and appends an OpenGraph embed preview box below the message. When a log entry links to reference pages (like D&D Beyond items/monsters or Aidedd stat blocks), wrap the URL in angle brackets `<>` inside the parentheses so Discord renders the clickable link without cluttering the chat with external embeds:
   - Masked link without preview: `[Amulet of the Planes](<https://www.dndbeyond.com/magic-items/4570-amulet-of-the-planes>)`
   - Raw URL without preview: `<https://www.dndbeyond.com/monsters/17047-vrock>`

---

### 3.5 Lists & Whitespace Quirks

1. **Mandatory Space After Bullet/Number**:
   - In `log.json`, occasional typos like `*Droo, the half Orc male;` (missing space after `*`) will fail to render as a bullet in Discord and instead display literal `*` or trigger accidental italics if paired with another `*` on the same line.
   - Always normalize list markers to `- ` or `* ` with a single space after the marker.
2. **Nested List Indentation**:
   - Standardize nested list indentation to **2 spaces** (or 4 spaces) per level before `- ` or `* `.
3. **Avoid Hash-Number Collisions at Start of Line**:
   - `#8 Annette` (no space after `#`) renders as literal text `#8 Annette` in Discord (safe), whereas `# 8 Annette` becomes a massive H1 heading. If a line begins with `#` and is not meant to be a heading, escape it as `\#` or keep no space after `#`.
4. **Paragraph & List Spacing**:
   - Unlike HTML/Web Markdown—which collapses extra blank lines into standard CSS margins—Discord renders every newline literally.
   - Do not insert a blank line between a list lead-in sentence and the first bullet item, or between a heading (`## Shimmer 44`) and the paragraph below it.

---

### 3.6 Fenced Code Blocks & ASCII/Emoji Diagrams

`log.json` occasionally uses fenced code blocks (` ``` `) for visual battle layouts or aligned gift lists:
````markdown
```
⚔️ Vargas (the leader)
🧪 Ramadath (Cleric or Bard)
---
😾 Bigglesworth
🦸‍♀️ Caper
```
````
- **Rule**: Keep these fenced code blocks intact. Discord natively supports fenced code blocks, and emojis + `---` dividers inside ` ``` ` blocks render cleanly.

---

### 3.7 Character Limits & Message Splitting

Discord enforces strict per-message character limits (counting all raw Markdown characters, URLs, and whitespace):
- **Standard Discord Account**: **2,000 characters** max per message.
- **Discord Nitro Account**: **4,000 characters** max per message.

When a formatted session log exceeds the target limit (default **2,000 characters** unless the user specifies Nitro):
1. **Split by In-World Day (`## <Veldekar Date>`) first** if the session spans multiple days.
2. If a single day exceeds 2,000 characters, **split at a natural paragraph or scene break**.
3. **Never split inside**:
   - A fenced code block (` ``` `) — or close the block with ` ``` ` at the end of Part 1 and reopen ` ``` ` at the start of Part 2.
   - A multi-line blockquote (`> `) — repeat `> ` on the first line of the next message if needed.
   - A masked link `[Text](<URL>)`.
4. Label each chunk clearly (e.g., `**Part 1/2**`, `**Part 2/2**`) for easy copy-pasting.
