# Veldekar Canonical Spellings & Proper Nouns

When writing, editing, transcribing, or reviewing Veldekar campaign content—including session logs (`site/src/json/log.json`, `site/src/json/log-ai.json`), lore and spell data (`site/src/json/{veldekar.geojson,guilds.json,gods.json,history.json,bookmarks.json,spells.json}`), map labels (`map/`), or Discord recaps:

1. **Consult the Canonical Reference:**
   Whenever you encounter a Veldekar proper noun (PC, NPC, companion, city, country, river, forest, desert, location, deity/demon, or artifact) or are unsure of its exact spelling or diacritics, check [`docs/canonical_spellings.csv`](../../docs/canonical_spellings.csv).
   - You can also run `python3 scripts/check_spellings.py` (or `--apply` to fix) to scan repository content for known `misspellings`.

2. **How to Interpret the Columns:**
   - **`canonical_spelling`**: The authoritative, DM-verified full spelling.
   - **`category`**: Entity type (`ladikor_city`, `country`, `city`, `location`, `npc`, `pc`, `companion`, `artifact`, etc.).
   - **`misspellings`**: Pipe-delimited (`|`) list of known typos, transcription errors, or missing diacritics (e.g., `Gorem` → `Goram`, `Freiburg` → `Freeburg`, `Wālen|Vwâlêr` → `Vwālen`, `Dwarven Pass` → `Dwarvenpass`). **Always correct these to `canonical_spelling`.**
   - **`also_known_as`**: Pipe-delimited (`|`) list of valid first names, surnames, titles, nicknames, or former names (e.g., `Annette` for `Annette Dazzlecraft`, `Bigs` for `Bigglesworth`, `Lord Pent` for `Verudis Pent`, `Deepwell` for `Morak Deepwell`, `Dragstone` for `Sir Sorlon Dragstone`, `Asta` as the original name of `Aloysius`). **These are valid in context—do NOT auto-replace them as typos.**
   - **`notes`**: Disambiguation context and lore details.

3. **Diacritics & Apostrophes:**
   - Preserve canonical macrons where required (`Vwālen`, `Mōdmir`, `Lorūt`, `Donchōr`, `Bondōvriar`).
   - Both straight ASCII apostrophes (`'`) and typographic curly apostrophes (`’`) are acceptable (match the surrounding file's style, e.g., `Graz'zt` or `Graz’zt`), but omitting the apostrophe (`Grazzt`, `Leah LSeth`, `Freemans Lake`, `Vors Desert`) is a misspelling.
