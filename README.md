# Veldekar

This is the [Kobweb](https://github.com/varabyte/kobweb) static site for the **Veldekar** D&D campaign, featuring session logs, campaign lore, and an interactive world map.

## Getting Started

First, run the development server by typing the following command in a terminal under the `site` folder:

```bash
$ cd site
$ kobweb run
```

Open [http://localhost:8080](http://localhost:8080) with your browser to see the result.

You can use any editor you want for the project, but we recommend using **IntelliJ IDEA Community Edition** downloaded
using the [Toolbox App](https://www.jetbrains.com/toolbox-app/).

Press `Q` in the terminal to gracefully stop the server.

## Navigating the Project

See [`AGENTS.md`](AGENTS.md) for the full architecture, build-time codegen pipeline, and asset layout. At a high level:

- `site/src/json/` — Authoritative campaign data (`log.json`, `log-ai.json`, `images.json`, `bookmarks.json`, `history.json`, `gods.json`, `guilds.json`, `veldekar.geojson`, `spells.json`, `spells-ai.json`).
- `site/src/jsMain/kotlin/com/veldekar/` — Hand-written Kobweb pages (`Index.kt`, `Map.kt`, `Places.kt`, `SessionChart.kt`, `SessionHeatmap.kt`), layouts, widgets, and theme definitions.
- `build-logic/` — Gradle build plugins and generators that convert `site/src/json/` into Markdown and Kotlin composables under `site/build/generated/`.
- `site/src/svg/` — Checked-in deployable SVGs (`flags/`, `images/`, `local-maps/`, `favicon.svg`, `veldekar-*.svg`), formatted in diff-friendly Style B XML and optimized by `:site:optimizeSvgs`.
- `site/src/tiles/` — Raster tile build inputs (`world-tiles.webp` and `zone-tiles/a1.jpg`..`d6.jpg`, tracked in Git LFS along with other raster images) consumed by `:site:generateAllTiles`.
- `images/` — Source Inkscape master SVGs, flag scans (`flags-scan/`), and AI illustrations (`ai/`).

### Live Reload

While Kobweb is running, feel free to modify the code! When you make any changes, Kobweb will notice this
automatically, and the site will indicate the status of the build and automatically reload when ready.

## Exporting & Publishing the Project

### 1. Export Static Site

To build the static HTML, JavaScript bundle, and generated indexing files (`sitemap.xml`, `llms.txt`), run:

```bash
./gradlew :site:kobwebExport \
    -PkobwebReuseServer=false \
    -PkobwebEnv=DEV \
    -PkobwebRunLayout=STATIC \
    -PkobwebBuildTarget=RELEASE \
    -PkobwebExportLayout=STATIC \
    --no-configuration-cache
```

> **Why `-PkobwebEnv=DEV`?** Kobweb's export task spins up a temporary headless local dev server to pre-render the pages to static HTML files. The `-PkobwebBuildTarget=RELEASE` flag ensures all production optimizations (minification, dead code elimination, and cache-busting) are applied.

### 2. Deploy to GitHub Pages

Production deployments are handled automatically by GitHub Actions (`.github/workflows/build.yml`) on pushes to `main` when the repository variable `ENABLE_PAGES_DEPLOY` is set to `true`.

To sync a local static export (`site/.kobweb/site/`) into a local `veldekar-site` GitHub Pages checkout manually:

```bash
# Safe dry-run preview (shows what would change without modifying anything)
./scripts/publish-site.sh

# Sync exported files into the target checkout (does not commit or push)
./scripts/publish-site.sh --apply
```

> **Note on Image Updates:** Static assets are configured with long cache expirations. When modifying or replacing an image, give it a new filename or query version (e.g. `images/foo-v2.webp`) rather than overwriting in place, so browser and Discord caches re-fetch immediately.

## Asset Naming Conventions

All published web assets (`site/src/jsMain/resources/public/`, `site/src/svg/`, and `site/src/tiles/`) and source artwork (`images/`) must use **all-lowercase ASCII `kebab-case`** filenames and lowercase extensions (validated automatically by `./gradlew :site:validateAssetNames`, which runs on `:site:build`, `:site:check`, and `:site:jsProcessResources`):

- **Primary / full-resolution asset:** bare name with no extra qualifier (e.g., `images/workshop-happy.gif`, `images/umbraxus-mop.webp`, `images/footsmeller-coat-of-arms.svg`).
- **Smaller inline variant:** `-small` suffix (e.g., `images/workshop-happy-small.gif`, `images/covered-wagon-small.webp`, `images/remaining-shards-small.webp`).
- **1200×630 social / OpenGraph preview crop:** `-preview` suffix (e.g., `images/too-much-gold-preview.webp`, `images/cardigan-of-defense-preview.webp`, `ai/home-preview.webp`).
- **Build-generated 520px thumbnails:** `smallImagePath()` appends `-small` automatically (e.g., `ai/2023-01-14-small.webp`, `images/mushroom-cloud-small.webp`). Avoid using `-small` on `ogImage` crops so the build does not emit `*-small-small.webp`.
- **No export/process jargon in published filenames:** avoid `-optimized`, `-plain`, `-crop`, `-resize`, `-transparent`, or `%` / `percent` suffixes.
- **Source SVGs in `images/`:** omit `_inkscape` / `-inkscape` unless both a plain SVG and an Inkscape SVG coexist (`sundered-shield.svg` and `sundered-shield-inkscape.svg`), and keep all `xlink:href` and `inkscape:export-filename` links lowercase kebab-case.
- **Intentional exceptions:** standard root hosting/crawler files (`CNAME`, `.nojekyll`, `robots.txt`), third-party `leaflet/Leaflet.CountrySelect.js`, and build-generated `worldTiles/` / `zoneTiles/`.

## World Map Vector & Preview Generation

The interactive world map (`pages/Map.kt`) overlays two vector SVG layers generated from `images/veldekar-layers.xcf`, along with a `1200×630` OpenGraph social preview image:

- `site/src/svg/veldekar-outline.svg` — Filled continent shapes (`potrace`) and river/border centerlines (`autotrace`).
- `site/src/svg/veldekar-land-cover.svg` — Terrain regions (forests, marshes, deserts, and mountains).
- `site/build/generated/mapLabelsSvg/resources/public/veldekar-labels.svg` — Native SVG `<text>` labels and settlement markers (`◎` free cities, `⊕` capitals, `⊙` cities) generated at build time from `site/src/json/veldekar.geojson`.
- `site/build/generated/mapPreview/resources/public/images/veldekar-map-preview.webp` — OpenGraph preview card composited from the two SVG layers at build time by `:site:generateMapPreview`.

### Regenerating the Map SVGs, Labels & Preview

From the repository root, run:

```bash
# Regenerate both SVG layers from the GIMP XCF into site/src/svg/
python3 scripts/generate_vector_map.py

# Regenerate veldekar-labels.svg from site/src/json/veldekar.geojson
./gradlew :site:generateMapLabelsSvg

# Regenerate only the 1200×630 OpenGraph preview from the existing SVGs (requires ImageMagick)
./gradlew :site:generateMapPreview
```

`scripts/generate_vector_map.py` requires Python packages (`opencv-python`, `numpy`, `gimpformats`, `Pillow`) and CLI tools (`magick`, `potrace`, `autotrace`, and optionally `svgo`).


