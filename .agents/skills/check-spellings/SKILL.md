---
name: check-spellings
description: >-
  Checks and fixes Veldekar proper-noun misspellings across campaign JSON logs,
  lore data, map labels, docs, and Kotlin UI strings using docs/canonical_spellings.csv
  and scripts/check_spellings.py. Use when verifying spelling consistency, cleaning up
  session logs, or after updating docs/canonical_spellings.csv.
---

# Check & Fix Veldekar Canonical Spellings

This skill guides you through checking and fixing known proper-noun misspellings defined in [`docs/canonical_spellings.csv`](../../../docs/canonical_spellings.csv) without altering valid short names/nicknames (`also_known_as`), ASCII entity IDs, or image asset paths.

## Execution Steps

1. **Run a Dry-Run Check:**
   From the repository root, run:
   ```bash
   python3 scripts/check_spellings.py
   ```
   *(Optionally pass specific file paths to restrict the scan.)*
   The script inspects content fields in `site/src/json/*.json` and `site/src/json/*.geojson` (excluding `*.schema.json`), `docs/*.md`, `TODO.md`, `README.md`, and `site/src/jsMain/kotlin/**/*.kt`. It exits `0` when clean or `1` with line numbers and snippets when misspellings are found.

2. **Review Matches in Context:**
   Inspect the dry-run output to confirm none of the flagged occurrences are intentional quotes, URLs, or asset identifiers.

3. **Apply Fixes:**
   Run the script with `--apply`:
   ```bash
   python3 scripts/check_spellings.py --apply
   ```

4. **Regenerate Derived Map Assets (If `veldekar.geojson` Changed):**
   Check `git diff --name-only`. If `site/src/json/veldekar.geojson` was modified, regenerate `veldekar-labels.svg` and `CountryData.kt`:
   ```bash
   ./gradlew :site:generateMapLabelsSvg :site:generateCountries
   ```

5. **Verify & Refresh IDE Dictionary:**
   - Re-run `python3 scripts/check_spellings.py` to confirm `0` misspellings remain.
   - Review `git diff` to ensure only expected human-facing text changed.
   - If `docs/canonical_spellings.csv` (or `veldekar.geojson`, `gods.json`, `guilds.json`) changed, run `./gradlew :site:generateIdeaDictionary` to update `.idea/dictionaries/veldekar.dic`.
   - If JSON or Kotlin files changed, run `./gradlew :build-logic:test :site:generateLogMarkdown :site:generateLoreMarkdown` to verify generated site content builds cleanly.
