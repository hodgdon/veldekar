# Build Logic

This single-module included Gradle build provides plugins, tasks, and code generators for the Veldekar project.

## Structure

All sources live under `src/main/kotlin/com/veldekar/buildlogic/` (and tests under `src/test/kotlin/com/veldekar/buildlogic/`), organized by domain:

- `calendar/` — In-world `VeldekarDate` and real-world `RealWorldSeason` models
- `convention/` — `KmpConventionPlugin`, `HtmlPostProcessPlugin`, `SiteIndexingPlugin`
- `dictionary/` — `IdeaDictionaryGenerator` and `GenerateIdeaDictionaryTask` (`.idea/dictionaries/veldekar.dic`)
- `image/` — `BaseGenerateSmallImagesTask`, `MeasureImageDimensionsTask`, `smallImagePath()`, `findMagickPath()`
- `log/` — `LogPlugin`, session log, full chronicle, timeline bookmarks, and session chart tasks/generators
- `lore/` — `LorePlugin`, History/Gods/Guilds models, tasks, and markdown generators
- `places/` — `PlacesPlugin`, GeoJSON models/reader, country data, flags optimization/OG montage, and map labels SVG
- `srd/` — `SrdPlugin`, 5e SRD spell models, tasks, and generators
- `tile/` — `TileGenerationPlugin`, `GenerateZoneTilesTask`, `GenerateWorldTilesTask`, `TileComputer`

## Development

1. Add or update classes in `src/main/kotlin/com/veldekar/buildlogic/<domain>/`
2. If adding a new plugin, register it in `build.gradle.kts` (`gradlePlugin { plugins { ... } }`) and `../gradle/libs.versions.toml`
3. Run unit tests: `./gradlew :build-logic:test`

This project reuses the version catalog from the main project at `../gradle/libs.versions.toml`.

## Tile Generator Usage

Tile inputs live under `site/src/tiles/`:
- `site/src/tiles/world-tiles.webp` (Git LFS lossless WebP) → `generateWorldTiles` (`z-3..z0`)
- `site/src/tiles/zone-tiles/a1.jpg..d6.jpg` → `generateZoneTiles` (`z0..z1`)

Outputs are written to `site/build/generated/worldTiles/resources/public/worldTiles/` and `site/build/generated/zoneTiles/resources/public/zoneTiles/`.

### Prerequisites
- ImageMagick (`magick` command must be in `PATH`):
  - macOS: `brew install imagemagick`
  - Ubuntu: `sudo apt-get install imagemagick`

### Commands

```bash
# Zone tiles from site/src/tiles/zone-tiles/a1.jpg..d6.jpg (z0..z1)
./gradlew :site:generateZoneTiles

# World tiles from site/src/tiles/world-tiles.webp (z-3..z0)
./gradlew :site:generateWorldTiles

# All zone and world tiles (lower CPU priority recommended)
nice -n 10 ./gradlew :site:generateAllTiles --parallel
```
