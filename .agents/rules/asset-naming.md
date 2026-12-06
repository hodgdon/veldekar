# Asset Naming Conventions

All published web assets under `site/src/jsMain/resources/public/`, `site/src/svg/`, and `site/src/tiles/`, as well as source artwork under `images/`, must follow **all-lowercase ASCII `kebab-case`** naming:

1. **Format:**
   - Filenames and directory names must match `^[a-z0-9]+(?:-[a-z0-9]+)*\.[a-z0-9]+$` (lowercase letters, digits, hyphens, and lowercase extensions — no uppercase, underscores, spaces, or diacritics).
2. **Variant Roles:**
   - **Primary / full-resolution asset:** bare name with no extra qualifier (e.g., `images/workshop-happy.gif`, `images/umbraxus-mop.webp`, `images/footsmeller-coat-of-arms.svg`).
   - **Smaller inline variant:** `-small` suffix (e.g., `images/workshop-happy-small.gif`, `images/covered-wagon-small.webp`, `images/remaining-shards-small.webp`).
   - **1200×630 social / OpenGraph preview crop:** `-preview` suffix (e.g., `images/too-much-gold-preview.webp`, `images/cardigan-of-defense-preview.webp`, `ai/home-preview.webp`).
   - **Build-generated 520px card thumbnails:** `smallImagePath()` appends `-small` automatically (`*-small.webp`). Do not put `-small` on `ogImage` crops to avoid `*-small-small.webp` double-thumbnails.
3. **No Process/Export Jargon:**
   - Never use `-optimized`, `-plain`, `-crop`, `-resize`, `-transparent`, or `%` / `percent` suffixes on published filenames.
4. **Source SVGs (`images/`):**
   - Omit `_inkscape` / `-inkscape` unless both a plain SVG and an Inkscape SVG coexist (`sundered-shield.svg` and `sundered-shield-inkscape.svg`).
   - When renaming or adding files in `images/`, keep all `xlink:href` and `inkscape:export-filename` references lowercase `kebab-case` and in sync.
5. **Exceptions:**
   - Standard root hosting/crawler files (`CNAME`, `.nojekyll`, `robots.txt`), third-party `leaflet/Leaflet.CountrySelect.js`, and build-generated `worldTiles/` / `zoneTiles/`.
6. **Verification:**
   - Run `./gradlew :site:validateAssetNames` (also wired into `:site:validateLogAssets`, `:site:jsProcessResources`, `:site:check`, and `:site:build`) whenever adding or renaming assets.
