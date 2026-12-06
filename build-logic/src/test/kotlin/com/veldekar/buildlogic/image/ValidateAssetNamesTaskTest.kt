package com.veldekar.buildlogic.image

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidateAssetNamesTaskTest {

    @Test
    fun `suggestKebabCaseName converts camelCase underscores uppercase extensions and diacritics`() {
        assertEquals("workshop-happy.gif", suggestKebabCaseName("workshopHappy.gif"))
        assertEquals("remaining-shards.webp", suggestKebabCaseName("RemainingShards.webp"))
        assertEquals("footseller-note.webp", suggestKebabCaseName("Footseller_Note.webp"))
        assertEquals("meat-o-vision.webp", suggestKebabCaseName("meatOVision.webp"))
        assertEquals("robber-d20.webp", suggestKebabCaseName("robberD20.webp"))
        assertEquals("mushroom-cloud.png", suggestKebabCaseName("mushroomCloud.PNG"))
        assertEquals("bondovriar.jpg", suggestKebabCaseName("Bondōvriar.jpg"))
        assertEquals("d5-ybrallan-area.webp", suggestKebabCaseName("D5_Ybrallan_Area.webp"))
    }

    @Test
    fun `validateAssetTree accepts valid kebab-case files ignored paths and DS_Store`() {
        val root = Files.createTempDirectory("asset-names-valid").toFile()
        try {
            File(root, ".DS_Store").writeText("")
            File(root, "CNAME").writeText("veldekar.com\n")
            File(root, ".nojekyll").writeText("")
            File(root, "robots.txt").writeText("")
            File(root, "leaflet").mkdirs()
            File(root, "leaflet/Leaflet.CountrySelect.js").writeText("")
            File(root, "images").mkdirs()
            File(root, "images/workshop-happy.gif").writeText("")
            File(root, "images/workshop-happy-small.gif").writeText("")
            File(root, "images/too-much-gold-preview.webp").writeText("")
            File(root, "ai").mkdirs()
            File(root, "ai/2025-01-04.webp").writeText("")
            File(root, "ai/home-preview.webp").writeText("")
            File(root, "local-maps").mkdirs()
            File(root, "local-maps/freeburg.svg").writeText("")

            val violations = validateAssetTree(
                rootDir = root,
                displayPrefix = "site/src/jsMain/resources/public",
                ignoredRelativePaths = ValidateAssetNamesTask.DEFAULT_IGNORED_PUBLIC_PATHS,
                forbidExportJargon = true,
            )

            assertTrue(violations.isEmpty(), "Expected no violations, got: $violations")
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `validateAssetTree rejects camelCase PascalCase underscores uppercase extensions non-ASCII and jargon`() {
        val root = Files.createTempDirectory("asset-names-invalid").toFile()
        try {
            File(root, "images").mkdirs()
            File(root, "images/badCamel.webp").writeText("")
            File(root, "images/BadPascal.webp").writeText("")
            File(root, "images/bad_snake.webp").writeText("")
            File(root, "images/bad-ext.PNG").writeText("")
            File(root, "images/bondōvriar.jpg").writeText("")
            File(root, "images/workshop-happy-30percent-optimized.gif").writeText("")
            File(root, "images/footsmeller-plain.svg").writeText("")
            File(root, "badDir").mkdirs()
            File(root, "badDir/valid-file.webp").writeText("")

            val violations = validateAssetTree(
                rootDir = root,
                displayPrefix = "public",
                forbidExportJargon = true,
            )

            val paths = violations.map { it.path }.toSet()
            assertEquals(
                setOf(
                    "public/badDir/",
                    "public/images/badCamel.webp",
                    "public/images/BadPascal.webp",
                    "public/images/bad_snake.webp",
                    "public/images/bad-ext.PNG",
                    "public/images/bondōvriar.jpg",
                    "public/images/workshop-happy-30percent-optimized.gif",
                    "public/images/footsmeller-plain.svg",
                ),
                paths,
            )
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `validateAssetTree allows source images without export jargon check when forbidExportJargon is false`() {
        val root = Files.createTempDirectory("asset-names-source").toFile()
        try {
            File(root, "sundered-shield-inkscape.svg").writeText("")
            File(root, "bearforce-small.png").writeText("")

            val violations = validateAssetTree(
                rootDir = root,
                displayPrefix = "images",
                forbidExportJargon = false,
            )
            assertTrue(violations.isEmpty(), "Expected no violations, got: $violations")
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `validateSvgSourceTree checks site src svg with export jargon forbidden`() {
        val root = Files.createTempDirectory("asset-names-svg-src").toFile()
        try {
            File(root, "flags").mkdirs()
            File(root, "flags/jori-vaduk.svg").writeText("")
            File(root, "bad-optimized.svg").writeText("")

            val violations = validateSvgSourceTree(root)
            assertEquals(1, violations.size)
            assertEquals("site/src/svg/bad-optimized.svg", violations.first().path)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `validateTilesSourceTree checks site src tiles with export jargon forbidden`() {
        val root = Files.createTempDirectory("asset-names-tiles-src").toFile()
        try {
            File(root, "zone-tiles").mkdirs()
            File(root, "world-tiles.webp").writeText("")
            File(root, "zone-tiles/a1.jpg").writeText("")
            File(root, "zone-tiles/B1.jpg").writeText("")
            File(root, "world-tiles-crop.webp").writeText("")

            val violations = validateTilesSourceTree(root)
            assertEquals(
                setOf(
                    "site/src/tiles/zone-tiles/B1.jpg",
                    "site/src/tiles/world-tiles-crop.webp",
                ),
                violations.map { it.path }.toSet(),
            )
        } finally {
            root.deleteRecursively()
        }
    }
}
