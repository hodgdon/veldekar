# AGENTS.md

This file provides guidance for AI coding agents working in this repository.

## Project Overview

This is a **Kobweb** (Kotlin/JS + Compose HTML) static site called **Veldekar** — a D&D campaign log, lore archive, spell reference, and interactive world map. It is a frontend-only site exported as static HTML/JS and deployed to a static web server.

## Common Commands

### Fast Verification vs. Full Build (run from repo root)

Prefer targeted Gradle tasks during iteration. A full `:site:build` compiles the Kotlin/JS production webpack bundle (~50s), whereas `build-logic` tests and codegen tasks finish in a few seconds:

```bash
# Fast unit tests across build-logic
./gradlew :build-logic:test

# Fast asset validation, SVG checks, naming guard & Kotlin data/Markdown codegen verification (no webpack)
./gradlew :site:validateAssetNames :site:validateSvgs :site:validateLogAssets :site:generateLogData :site:generateSrdData :site:generateLoreData :site:generateCountries :site:generateMapPreview

# Configure git hooks (one-time per clone: sets core.hooksPath=.githooks)
./gradlew :site:installGitHooks

# Regenerate IntelliJ custom spellchecker dictionary (.idea/dictionaries/veldekar.dic)
./gradlew :site:generateIdeaDictionary

# Resource packaging check (includes ImageMagick *-small.webp thumbnail generation)
./gradlew :site:jsProcessResources

# Global Detekt static analysis across site/ and build-logic/
./gradlew :site:detektAll

# Static-site reachability & size audit (analyzes site/.kobweb/site/)
./gradlew :site:analyzeSiteReachability

# R8-style keep-chain query for a specific exported file, glob, or substring
./gradlew :site:whyKeep -Ptarget=images/remaining-shards-small.webp

# Audit OpenGraph/Twitter/Discord tags across exported HTML (site/.kobweb/site) & generate preview gallery
./gradlew :site:auditOpenGraph

# Crawl live sitemap.xml as Discordbot/2.0, verify pages/images, & generate live preview gallery
./gradlew :site:auditOpenGraphLive

# Full production build (codegen, resources, tests, JS compile, webpack)
./gradlew :site:build

# Playwright browser E2E tests for the interactive map (uses productionExecutable by default)
./gradlew :e2e:test

# Playwright E2E tests against an already-exported static site directory
./gradlew :e2e:test -PsiteDir=site/.kobweb/site

# Check for dependency updates
./gradlew :site:dependencyUpdates
```

### Kobweb Dev Server & Static Export (run from `site/`)

```bash
cd site

# Stop running server (useful when export fails due to port conflict)
./gradlew :site:kobwebStop

# Development server (live reload at http://localhost:8080)
kobweb run

# Export for production (static layout -> site/.kobweb/site)
kobweb export --layout static

# Test exported output locally
kobweb run --env prod --layout static
```

Press `Q` in the terminal to stop the Kobweb server.

### External CLI Dependencies

- **`magick` (ImageMagick)** — Required on `PATH` for `generateSmallLogImages`, `generateSmallSpellImages`, `generateCountriesOgImage` (which also uses an SVG delegate such as `inkscape` when rasterizing flag SVGs), `generateMapPreview`, `generateChartCode`, `generateZoneTiles`, and `generateWorldTiles`.
- **`svgo`** — Optional for `optimizeSvgs` (`site/src/svg/**/*.svg`); falls back to copying unoptimized SVGs if unavailable.

## Architecture

### Multi-module Gradle Structure

```
veldekar/
├── site/                       # Kobweb app (Kotlin/JS frontend)
│   └── src/
│       ├── jsMain/
│       │   ├── kotlin/         # Hand-authored pages, layouts, widgets, models
│       │   └── resources/public/ # Static images, AI images, videos, map assets (non-SVG)
│       ├── svg/                # Checked-in deployable SVGs (Style B formatted; optimized by :site:optimizeSvgs)
│       │                       # Includes flags/, images/, local-maps/, favicon.svg, veldekar-*.svg
│       ├── tiles/              # Raster tile build inputs (world-tiles.webp and zone-tiles/a1.jpg..d6.jpg in Git LFS)
│       └── json/               # Source data: log.json, log-ai.json, images.json,
│                               # bookmarks.json, history.json, gods.json, guilds.json,
│                               # veldekar.geojson, spells.json, spells-ai.json,
│                               # site-keep-rules.json
├── config/                     # SVGO configuration files (svgo-default.mjs, svgo-preserve.mjs)
├── build-logic/                # Included Gradle build (JVM build-time plugins & generators)
│   └── src/main/kotlin/com/veldekar/buildlogic/
│       ├── audit/              # SiteAuditPlugin, reachability analyzer, and R8-style whyKeep formatter
│       ├── calendar/           # In-world VeldekarDate and real-world RealWorldSeason models
│       ├── convention/         # KmpConventionPlugin, HtmlPostProcessPlugin, SiteIndexingPlugin
│       ├── dictionary/         # IntelliJ custom spellchecker dictionary generator (veldekar.dic)
│       ├── image/              # BaseGenerateSmallImagesTask, MeasureImageDimensionsTask, SvgPlugin, OptimizeSvgsTask, ValidateSvgsTask
│       ├── log/                # LogPlugin, session log/chart/bookmark models, tasks & generators
│       ├── lore/               # LorePlugin, History/Gods/Guilds models, tasks & markdown generators
│       ├── places/             # PlacesPlugin, GeoJSON models/readers, map preview & map label tasks/generators
│       ├── srd/                # SrdPlugin, 5e SRD spell models, tasks & generators
│       └── tile/               # TileGenerationPlugin and world/zone map tile generators
└── images/                     # Source artwork (Inkscape masters): flags-scan/, flags.svg, ai/ (ignored), veldekar-layers.xcf (Git LFS, never downloaded by CI)
```

### Code Generation Pipeline & Route Map

Content is authored in `site/src/json/` and converted at build time into Markdown and Kotlin composables under `site/build/generated/` (never edit generated files directly):

| Source Data | Gradle Task | Generated Output (`site/build/generated/`) | Resulting Route(s) |
|---|---|---|---|
| `log.json` + `log-ai.json` + `images.json` | `generateLogData` | `logData/kotlin/com/veldekar/data/LogData.kt` and `pages/log/SessionRoutes.kt` | `/` (`SessionListLinks.kt`), `/<YYYY-MM-DD>` (`SessionDetailPage`), `/log` (`Log.kt`) |
| `log.json` + `images.json` | `generateFullChronicleMarkdown` | `fullChronicleMarkdown/resources/public/log.md` | `/log.md` (clean Markdown Full Chronicle for LLMs) |
| `log.json` | `generateChartCode` | `chartCode/kotlin/` + `chartCode/resources/public/images/` | `/session-chart`, `/session-heatmap` |
| `bookmarks.json` | `generateBookmarks` | `generateBookmarks/kotlin/` (`TimelineData.kt`) | Consumed by timeline/map UI |
| `history.json`, `gods.json`, `guilds.json`, `veldekar.geojson` | `generateLoreData` | `loreData/kotlin/com/veldekar/data/LoreData.kt` | `/history`, `/gods`, `/guilds` (`History.kt`, `Gods.kt`, `Guilds.kt`) |
| `history.json`, `gods.json`, `guilds.json`, `veldekar.geojson` | `generateLorePublicMarkdown` | `lorePublicMarkdown/resources/public/{history,gods,guilds}.md` | `/history.md`, `/gods.md`, `/guilds.md` |
| `site/src/svg/**` + `config/svgo-*.mjs` | `optimizeSvgs` | `optimizedSvgs/resources/public/**` | All deployed SVGs (`/favicon.svg`, `/flags/*.svg`, `/images/*.svg`, `/local-maps/freeburg.svg`, `/veldekar-*.svg`) |
| `site/src/svg/veldekar-{outline,land-cover}.svg` | `generateMapPreview` | `mapPreview/resources/public/images/veldekar-map-preview.webp` | `/map` OpenGraph social preview (`1200×630`) |
| `veldekar.geojson` + `site/src/svg/flags/` | `generateCountries`, `generateCountriesJs`, `generateCountriesOgImage`, `generateMapLabelsSvg` | `generateCountries/kotlin/` (`CountryData.kt`), `countriesJs/`, `countriesOgImage/`, `mapLabelsSvg/` | `/places` (`Places.kt`) and `/map` (`Map.kt`) |
| `leaflet` in `gradle/libs.versions.toml` (`npm("leaflet", ...)`) | `copyLeafletAssets`, `generateLeafletConfig` | `leafletAssets/resources/public/leaflet/{leaflet.css,leaflet-global.js}`, `leafletConfig/kotlin/` (`LeafletConfig.kt`) | `/map` (`Map.kt`, lazy-loaded and self-hosted) |
| `site/src/tiles/world-tiles.webp` + `site/src/tiles/zone-tiles/a1.jpg..d6.jpg` | `generateWorldTiles`, `generateZoneTiles` | `worldTiles/resources/public/worldTiles/`, `zoneTiles/resources/public/zoneTiles/` | `/map` (`Map.kt`) |
| `veldekar.geojson` | `generatePlacesMarkdown` | `placesMarkdown/resources/public/places.md` | `/places.md` (clean Markdown table of places for LLMs) |
| `spells.json` + `spells-ai.json` + `srd-database` in `gradle/libs.versions.toml` | `downloadSrdData`, `generateSrdData` | `srdData/`, `srd/kotlin/` (`SpellRepository.kt`, `SpellRoutes.kt`) | `/spells` and `/spell-<index>` (`Spells.kt`) |
| Kobweb routes | `generateSiteIndexFiles` | `siteIndexFiles/resources/public/{sitemap.xml,llms.txt}` | `/sitemap.xml` and `/llms.txt` |

### Two-Tier Hand-Curated + AI Fallback Pattern (`*-ai.json`)

Both session logs and spells separate hand-curated metadata from AI-generated fallbacks:

- **Sessions (`log.json` + `log-ai.json`)**: `LogJsonReader.parseLogText` in `build-logic` (`log` package) merges entries by `date`. Note the field-name mapping: `log.json` uses `ogTitle`, `ogDescription`, and `ogImage`, whereas `log-ai.json` (`JsonLogAiEntry`) uses `title`, `description`, and `image`. Base fields in `log.json` always take precedence (`session.ogImage ?: aiEntry.image`). When a field comes from `log-ai.json`, `isAiText` or `isAiImage` becomes `true`, rendering a `✨` badge on the session card.
- **Spells (`spells.json` + `spells-ai.json`)**: `SrdJsonReader.loadSpells` in `build-logic` (`srd` package) merges entries by `index`. If `spells.json` has a null/blank `image`, it falls back to `spells-ai.json` and sets `isAiImage = true`.

### The Four Session Image Roles

Session images live in four distinct places with different behaviors:

1. **`log.json` `ogImage` / `log-ai.json` `image`** — Dual purpose: populates `<meta property="og:image">` on `/<YYYY-MM-DD>`, and is resized to `*-small.webp` for the homepage (`/`) session card thumbnail. It is **not** rendered inside the `/<YYYY-MM-DD>` session page body.
2. **`log.json` `images[]` (`{ image, linkImage, video }`)** — Rendered inline at the bottom of `/<YYYY-MM-DD>` and `/log` via `SessionMediaItem`.
3. **`log.json` `days[].cardImage.src`** — Rendered beside a specific in-world day header via `SessionDayHeader`.
4. **`site/src/json/images.json`** (`JsonImage`) — Lookup table keyed by `image` (or `altImages`) supplying `description` (alt text and fallback session card description), `ocrText`, and `invertForDarkMode`.

### Thumbnail Resizing & Build-Time Image Dimension Measurement

- `generateSmallLogImages` (`GenerateSmallLogImagesTask`) and `generateSmallSpellImages` (`GenerateSmallSpellImagesTask`) both extend `BaseGenerateSmallImagesTask` in `build-logic`'s `image` package, using `smallImagePath()` and ImageMagick to generate `520px`-wide `*-small.webp` thumbnails under `site/build/generated/{smallLogImages,smallSpellImages}/resources/public/`.
- `MeasureImageDimensionsTask` (`measureLogImageDimensions` and `measurePlacesImageDimensions`) scans original asset directories and generated thumbnail/flag directories to write `site/build/image-dimensions-log.json` and `site/build/image-dimensions-places.json`, letting generated composables emit explicit `width` and `height` attributes.
- `KmpConventionPlugin` configures `ProcessResources` tasks with `DuplicatesStrategy.EXCLUDE` so the same image (e.g., `ai/conjure-woodland-beings.webp`) can be shared between `log-ai.json` and `spells-ai.json` without failing `:site:jsProcessResources`.

### Frontend Structure (`site/src/jsMain/kotlin/com/veldekar/`)

- **`AppEntry.kt`** — Root `@App` composable; initializes light/dark color mode from `ColorMode.systemPreference` and syncs live via `prefers-color-scheme` media query.
- **`SiteTheme.kt`** — Site-specific `SitePalette` (light/dark colors), accessed via `ColorMode.toSitePalette()`.
- **`AppStyles.kt`** — Global CSS styles.
- **`components/layouts/PageLayout.kt`** — Shared layout wrapping pages; sets localized `<title>` and OpenGraph `<meta>` tags, and renders `NavHeader`/`Footer`.
- **`components/layouts/MarkdownLayout.kt`** — Extended layout (`LoreMarkdownLayout`) and `LogPageContent` / `AllSessionsContent` styles for lore and session log pages.
- **`components/layouts/SessionPageLayout.kt`** — Layout wrapper used by `/<YYYY-MM-DD>` session pages (`SessionDetailPage` in `components/log/SessionContent.kt`).
- **`components/log/SessionListLinks.kt`** — Hand-written composable that consumes generated `LogData.sessions` (`LogData.kt`) to render the homepage session list.
- **`pages/`** — Hand-written `@Page`-annotated composables (`Index.kt`, `Log.kt`, `History.kt`, `Gods.kt`, `Guilds.kt`, `Spells.kt`, `Map.kt`, `Places.kt`, `SessionChart.kt`, `SessionHeatmap.kt`).

### Page Data Pattern

Hand-written pages pass metadata to `PageLayout` using Kobweb's `InitRoute` mechanism:

```kotlin
@InitRoute
fun initPage(ctx: InitRouteContext) {
    ctx.data.add(PageLayoutData("My Page Title"))
}

@Page
@Layout(".components.layouts.PageLayout")
@Composable
fun MyPage() { ... }
```

`PageLayoutData` carries the page title, optional ISO date (for localized `<title>`), modal options, and OpenGraph fields.

### Session Dates & Veldekar Date System

- **Real-world session dates**: `log.json` and `log-ai.json` use ISO-8601 `"YYYY-MM-DD"` (e.g., `"2023-01-14"`), matching session routes (`/<YYYY-MM-DD>`) and AI preview images (`ai/<YYYY-MM-DD>.webp`). Generated session route functions use underscores (`Log_<YYYY_MM_DD>` in `SessionRoutes.kt`).
- **Real-world seasons vs. in-world seasons**: `RealWorldSeason` (`WINTER`, `SPRING`, `SUMMER`, `FALL` in `build-logic/src/main/kotlin/com/veldekar/buildlogic/calendar/RealWorldSeason.kt`) buckets real-world play dates for `/session-chart` and `/session-heatmap`. It is separate from the in-world calendar below.
- **Veldekar in-world calendar**: Defined in `build-logic/src/main/kotlin/com/veldekar/buildlogic/calendar/VeldekarDate.kt`, the in-world calendar uses two seasons: `Newgrowth` (Fall analog) and `Shimmer` (Summer analog).
  - In `log.json` (`days[].date`), dates are authored as `"<Season> <dayOfSeason>"` (e.g., `"Newgrowth 8"`, `"Shimmer 5"`).
  - `VeldekarDate.toAnchorId()` generates lowercase hyphenated anchor IDs (e.g., `"newgrowth-8"`, `"shimmer-5"`), used by `SessionDayHeader` and homepage session links.

### `veldekar.geojson` & Map Conventions

- **Pixel coordinate space (`7200×4861`, top-left origin `(0, 0)`)**: `site/src/json/veldekar.geojson` and `veldekar-labels.svg` store `[x, y]` pixel coordinates (GeoJSON standard `[horizontal, vertical]`). Leaflet's `L.geoJson(...)` converts GeoJSON `[x, y]` to `LatLng` automatically, whereas direct Leaflet calls in `site/src/jsMain/kotlin/com/veldekar/pages/Map.kt` (`L.marker([y, x])`, `L.circleMarker([city.y, city.x])`, `bounds = [[y1, x1], [y2, x2]]`) expect `[y, x]`.
- **Dual-feature free cities**: Free cities (e.g., `Freeburg`) appear twice in `veldekar.geojson`—once as a `category: "country"` polygon (for `/places` and the map's country dropdown) and once as a `category: "free_city"` point (for map markers and labels).
- **Strict 1:1 flag validation**: `CountryDataGenerator` fails the build if a `category: "country"` feature's `flag` SVG is missing from `site/src/svg/flags/`, or if any `.svg` in `site/src/svg/flags/` is not referenced in `veldekar.geojson`.

### Asset Pipelines & Git-Ignored Directories

- **`site/src/svg/**/*.svg`** → Checked-in as diff-friendly Style B XML (validated by `.githooks/pre-commit` / `scripts/check_svgs.py` and `:site:validateSvgs`), then optimized (if `svgo` is installed) at build time by `:site:optimizeSvgs` into `site/build/generated/optimizedSvgs/resources/public/` (using `config/svgo-preserve.mjs` for `local-maps/freeburg.svg` and `config/svgo-default.mjs` for everything else). Never commit deployable SVGs directly into `site/src/jsMain/resources/public/`.
- **Inkscape masters (`images/*.svg`)** — Left in Inkscape's native XML formatting so Inkscape edits don't churn, while still checked by `scripts/check_svgs.py` and `:site:validateSvgs` to block embedded bitmaps (`data:image/`), `<script>`, and absolute/`file://` links.
- **`images/ai/`** (git-ignored) → Raw AI illustrations center-cropped to `1200×630` `.webp` under `site/src/jsMain/resources/public/ai/` via `python3 scripts/convert_ai_spell_images.py`.
- **Map tiles & vector layers**: All Gradle tile inputs live under `site/src/tiles/` (`world-tiles.webp` and `zone-tiles/a1.jpg..d6.jpg`). Raster images (`.png`, `.jpg`, `.jpeg`, `.webp`, `.gif`), `.mp4`, `.pdf`, and `.xcf` files are tracked via Git LFS. GitHub Actions runs `git lfs pull --include="site/src/**"` so CI builds download only `site/src/**` assets and avoid downloading local master files in `images/` (`veldekar-layers.xcf`, raster scans, etc.; `veldekar-layers.xcf` is read locally by `scripts/generate_vector_map.py`). `generateWorldTiles` (`z-3..z0`, 44 WebPs) and `generateZoneTiles` (`z0..z1`, 120 WebPs) run automatically as cached build-time tasks outputting into `site/build/generated/{worldTiles,zoneTiles}/resources/public/`.

### Canonical Spellings

[`docs/canonical_spellings.csv`](docs/canonical_spellings.csv) is the DM-verified source of truth for Veldekar proper nouns (cities, countries, locations, PCs, NPCs, companions, deities, and artifacts), distinguishing `misspellings` (typos, transcription errors, and missing diacritics to fix) from `also_known_as` (valid short names, titles, nicknames, and former names that should not be auto-replaced) and required macrons (e.g., `Vwālen`, `Mōdmir`, `Lorūt`, `Donchōr`, `Bondōvriar`). Consult it when editing campaign content in `site/src/json/` or `docs/`, and run `python3 scripts/check_spellings.py` to check for known misspellings. After updating `docs/canonical_spellings.csv` (or `veldekar.geojson`, `gods.json`, `guilds.json`), run `./gradlew :site:generateIdeaDictionary` to refresh [`.idea/dictionaries/veldekar.dic`](.idea/dictionaries/veldekar.dic). See [`.agents/rules/canonical-spellings.md`](.agents/rules/canonical-spellings.md).

### Build Plugins Registered in `build-logic/`

| Plugin ID | Class | Purpose |
|---|---|---|
| `com.veldekar.kmp` | `KmpConventionPlugin` | Shared KMP compiler options & `ProcessResources` duplicate handling |
| `com.veldekar.log` | `LogPlugin` | Log data/route generation (`generateLogData`), full chronicle, chart, bookmark, and log thumbnail tasks |
| `com.veldekar.lore` | `LorePlugin` | History/Gods/Guilds data (`generateLoreData`), public Markdown (`generateLorePublicMarkdown`), and `generateIdeaDictionary` tasks |
| `com.veldekar.places` | `PlacesPlugin` | GeoJSON places data, flags optimization/OG montage, map label SVG, and `places.md` tasks |
| `com.veldekar.srd` | `SrdPlugin` | 5e SRD spell data/route generation (`generateSrdData`) and spell thumbnail tasks |
| `com.veldekar.svg` | `SvgPlugin` | SVG validation (`validateSvgs`), SVGO optimization (`optimizeSvgs`), and `installGitHooks` |
| `com.veldekar.tile-generation` | `TileGenerationPlugin` | World & zone map tile generation |
| `com.veldekar.html-post-process` | `HtmlPostProcessPlugin` | Post-processes exported HTML (`veldekar.js` SHA-256 cache-busting, `defer`, and LCP/Leaflet preloads) |
| `com.veldekar.site-indexing` | `SiteIndexingPlugin` | Generates `sitemap.xml` and `llms.txt` as `jsMain` public resources |
| `com.veldekar.site-audit` | `SiteAuditPlugin` | Static-site reachability report (`analyzeSiteReachability`), `whyKeep` queries, and OpenGraph/Discord preview audits (`auditOpenGraph`, `auditOpenGraphLive`) |

### Asset Naming Conventions & Validation

- **Naming Convention (`.agents/rules/asset-naming.md`)**: All published web assets under `site/src/jsMain/resources/public/` and source artwork under `images/` must use **all-lowercase ASCII `kebab-case`** filenames and lowercase extensions (`workshop-happy.gif`, `veldekar-outline.svg`, `asil.svg`). Use the bare name for primary assets, `-small` for smaller inline variants, and `-preview` for 1200×630 social/OpenGraph preview crops (never `-optimized`, `-plain`, `-crop`, `-resize`, `-transparent`, or `%`/`percent`). Exceptions: `robots.txt`, `leaflet/Leaflet.CountrySelect.js`, and build-generated `worldTiles/` / `zoneTiles/`.
- `ValidateAssetNamesTask` (`:site:validateAssetNames`) enforces this convention on `site/src/jsMain/resources/public/`, `site/src/svg/`, `site/src/tiles/`, and `images/` and runs automatically before `:site:validateLogAssets`, `:site:optimizeSvgs`, `:site:jsProcessResources`, and `:site:check` (so `:site:build` and Kobweb exports fail immediately on badly named files).
- `ValidateSvgsTask` (`:site:validateSvgs`) and `.githooks/pre-commit` (`scripts/check_svgs.py`) block embedded bitmaps (`data:image/`), base64 data URIs, `<script>` tags, absolute/`file://` paths, malformed XML, and stray SVGs in `public/`.
- `ValidateLogAssetsTask` (`:site:validateLogAssets`) runs before `generateLogData` and `generateSmallLogImages`, checks that every asset path referenced in `log.json` and `log-ai.json` (`image`, `linkImage`, `video`, `ogImage`, `cardImage.src`) exists under `site/src/jsMain/resources/public/` (or `optimizeSvgs` output), and verifies that every session `ogImage` is exactly `1200×630`. Builds fail with a clear list of missing or non-conformant assets.
- `ValidateSrdAssetsTask` (`:site:validateSrdAssets`) runs before `generateSrdData` and `generateSmallSpellImages`, checks that every spell in `spells.json` + `spells-ai.json` has an existing `1200×630` `image`, and verifies that all `additionalImages` exist under `site/src/jsMain/resources/public/` (or `optimizeSvgs` output). Builds fail with a clear list of missing or non-conformant spell assets.

### Tests & Code Style

- Unit tests live in `build-logic/src/test/kotlin/` (there are no frontend JS tests).
- Playwright browser E2E tests for `/map` live in `e2e/src/test/kotlin/com/veldekar/e2e/` (`:e2e:test`).
- Kotlin style is enforced by Detekt (`detekt.yml` and `:site:detektAll`). Avoid star (`*`) imports in Kotlin files.
- **Commit Messages (`.agents/rules/git-commits.md`)**: Commit subjects and PR titles must start with an official [Gitmoji](https://gitmoji.dev/) Unicode emoji, enforced locally by `.githooks/commit-msg` (`scripts/check_commit_msg.py`).
- **GitHub Posts (`.agents/rules/github-posts.md`)**: Whenever an agent creates or comments on a Pull Request, PR review, Issue, or Discussion, it must clearly identify itself as an AI agent and include a work-safe joke about AI, agents, computers, or robots — bonus points for Dungeons & Dragons, Software Engineering, or Veldekar Chronicle references, and extra bonus points for tying the joke into the current work.
