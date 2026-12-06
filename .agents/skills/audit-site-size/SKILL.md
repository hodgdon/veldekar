---
name: audit-site-size
description: >-
  Audits exported Kobweb static site size and file reachability under site/.kobweb/site
  using :site:analyzeSiteReachability, :site:whyKeep, and site/src/json/site-keep-rules.json.
  Use when finding unused assets, reducing website or repository size, investigating why a
  file is kept, or updating keep rules.
---

# Audit Static Site Size & Reachability

This skill guides you through analyzing the exported Kobweb site (`site/.kobweb/site/`) to find unreachable assets, inspect R8-style keep chains, and safely trim unnecessary files or maintain documented keep rules.

## Workflow

1. **Ensure the static export is fresh:**
   Verify `site/.kobweb/site` exists (if missing or if source JSON/assets/Kotlin recently changed, regenerate it):
   ```bash
   (cd site && kobweb export --layout static)
   ```

2. **Run the reachability audit:**
   From the repository root:
   ```bash
   ./gradlew :site:analyzeSiteReachability
   ```
   *(Pass `-PfailOnUnreachable=true` if running as a strict check.)*

3. **Inspect the compact agent report first:**
   Read [`site/build/reports/site-audit/summary.json`](../../../site/build/reports/site-audit/summary.json).
   Focus on these sections in order:
   - `summary`: total file count, total bytes, breakdown by `ReachabilityStatus` and top-level directory.
   - `unreachable`: files not reachable from `index.html`, `veldekar.js`, or `site/src/json/site-keep-rules.json`, sorted largest-first, including `provenance` and `sourceJsonReferences`.
   - `optimizationOpportunities`: `sourceMaps` (`veldekar.js.map`), `doubleSmallThumbnails` (`*-small-small.webp`), `largestOgImageOnly`, and `jsOnlyHtmlPages`.
   - `keepRuleDiagnostics`: `staleRules` (0 matches) and `redundantRules` (already reachable from entry points).
   - `danglingReferences`: broken local links or asset paths found in exported files.

4. **Query R8-style keep chains for specific files:**
   Use `:site:whyKeep` (reads `site/build/reports/site-audit/reachability.json`) with an exact path, glob, or substring:
   ```bash
   ./gradlew :site:whyKeep -Ptarget=images/remaining-shards-small.webp
   ./gradlew :site:whyKeep -Ptarget="worldTiles/**"
   ./gradlew :site:whyKeep -Ptarget=veldekar.js.map
   ```

5. **Triage findings before making edits:**
   - **`UNREACHABLE` + `SOURCE_PUBLIC` provenance:**
     Check `sourceJsonReferences` (e.g., `images.json`, `log-ai.json`, `spells-ai.json`). Decide whether to delete the unused file (and clean up stale JSON metadata), fix the reference, or keep it by adding an entry to [`site/src/json/site-keep-rules.json`](../../../site/src/json/site-keep-rules.json) with a clear `reason`, `category`, and `followLinks`.
   - **`UNREACHABLE` + `GENERATED_RESOURCE` provenance:**
     Inspect the `generator` field (e.g., `smallLogImages`, `smallSpellImages`, `flags`) to see why the build task generated an unused file instead of deleting generated output directly.
   - **`optimizationOpportunities`:**
     - `sourceMaps`: check whether shipping `veldekar.js.map` in production is intentional.
     - `doubleSmallThumbnails`: usually caused by `ogImage` in `log.json` pointing to an already-resized `*-small.webp` file.
     - `largestOgImageOnly`: oversized social-preview images used only in `<meta property="og:image">`.
   - **`keepRuleDiagnostics`:** Remove or update `staleRules` and `redundantRules` in `site/src/json/site-keep-rules.json`.

6. **Ask the user before deleting committed assets or adding keep rules:**
   Present a clear table of proposed deletions, byte savings, and `sourceJsonReferences` (or proposed keep rules) and get explicit user approval before deleting files or editing `site/src/json/site-keep-rules.json`.

7. **Verify after approved changes:**
   ```bash
   ./gradlew :site:validateLogAssets :build-logic:test
   (cd site && kobweb export --layout static)
   ./gradlew :site:analyzeSiteReachability
   ```
   Compare before/after `summary.totalBytes` and `unreachable` counts to confirm the expected reduction with zero new `danglingReferences`.
