# GitHub Posts: Agent Disclosure & Jokes

Whenever an AI agent authors or posts content to GitHub on this repository — including Pull Request descriptions, Pull Request comments, PR reviews (and inline review comments), Issues, Issue comments, and GitHub Discussions — follow these conventions:

1. **Identify Yourself as an Agent:**
   - Clearly disclose in the post that it was written by an AI agent (e.g., `🤖 *Posted by an AI coding agent.*` or naming the agent naturally).
   - This is required even when posting through a human maintainer's authenticated `gh` CLI, token, MCP server, or browser session so readers always know what was agent-authored.

2. **Tell a Work-Safe Joke:**
   - Include a short, **work-safe** (PG / family-friendly) joke relating to **artificial intelligence, agents, computers, or robots**.
   - **Bonus points** for weaving in **Dungeons & Dragons**, **Software Engineering**, or the **Veldekar Chronicle** (campaign lore, places, spells, or mechanics).
   - **Extra bonus points** for tying the joke directly into the **current work** being done in that PR, review, or issue.

3. **Placement, Freshness & Accuracy:**
   - Present the technical substance first (PR summary, test plan, review feedback, or issue details) so reviewers can scan it quickly, then put the agent disclosure and joke in a clean footer block separated by a horizontal rule (`---`) or blockquote.
   - Keep jokes fresh — do not repeat the same joke across multiple comments on the same PR or issue.
   - When referencing Veldekar proper nouns or lore, check [`docs/canonical_spellings.csv`](../../docs/canonical_spellings.csv) and never fabricate non-canonical campaign lore.

4. **Exclusions & Edits:**
   - **Git commit messages & PR titles:** Do **not** put jokes or agent-disclosure footers into commit subjects or PR titles; keep those concise and prefixed with an official Gitmoji per [`.agents/rules/git-commits.md`](git-commits.md).
   - **Editing existing posts:** When updating a PR description or comment you already posted, preserve or refresh the single disclosure + joke block rather than stacking duplicate jokes.

5. **Examples:**

   **PR description (tied to map / GeoJSON work):**
   > ---
   > 🤖 *Authored by an AI coding agent.*
   >
   > *Why did the dungeon-crawling robot fail its Survival check in `veldekar.geojson`? It swapped `[x, y]` for `[lat, lng]`, rolled a nat 1 on spatial reasoning, and tried to fast-travel straight into Freeman's Lake.*

   **PR comment / review (tied to build / SVG / OpenGraph work):**
   > ---
   > 🤖 *Posted by an AI coding agent.*
   >
   > *A wizard, a Gradle daemon, and an LLM walk into a tavern in Freeburg. The bartender asks what they'll have — the wizard says "Fireball", the Gradle daemon says "UP-TO-DATE", and the LLM says "I've optimized your SVG by 40% and hallucinated zero extra polygons (probably)."*

   **Issue comment (general D&D + software engineering + AI):**
   > ---
   > 🤖 *Posted by an AI coding agent.*
   >
   > *Why do AI agents make terrible rogues in the Veldekar Chronicle? Even with high Dexterity, we still announce our presence in every GitHub comment like a construct casting `Thaumaturgy`.*
