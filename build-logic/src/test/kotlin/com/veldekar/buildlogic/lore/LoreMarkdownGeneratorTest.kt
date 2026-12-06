package com.veldekar.buildlogic.lore

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoreMarkdownGeneratorTest {
    private fun locateSiteJsonDir(): File {
        val candidates = listOf(
            File("site/src/json"),
            File("../site/src/json"),
            File("../../site/src/json"),
        )
        return candidates.firstOrNull { File(it, "veldekar.geojson").isFile }
            ?: error("Could not locate site/src/json from ${File(".").absolutePath}")
    }

    @Test
    fun formatsGuildHeadquartersWithCityAndCountryLinks() {
        val knownCities = setOf("Viben", "Dorvid", "Bondōvriar", "Freeburg")
        val knownCountries = setOf(
            "Ninesh",
            "Dorvidian Empire",
            "Freeburg",
            "Kalarfinigolastigan",
        )
        val freeCities = setOf("Freeburg", "Bondōvriar")

        assertEquals(
            "[Viben](/map?city=Viben), [Ninesh](/map?country=Ninesh), Veldekar",
            formatGuildHeadquarters("Viben, Ninesh, Veldekar", knownCities, knownCountries, freeCities),
        )
        assertEquals(
            "[Dorvid](/map?city=Dorvid), [Dorvidian Empire](/map?country=Dorvidian%20Empire), Western Veldekar",
            formatGuildHeadquarters("Dorvid, Dorvidian Empire, Western Veldekar", knownCities, knownCountries, freeCities),
        )
        assertEquals(
            "[Bondōvriar](/map?country=Bond%C5%8Dvriar), Free City, Veldekar",
            formatGuildHeadquarters("Bondōvriar, Free City, Veldekar", knownCities, knownCountries, freeCities),
        )
        assertEquals(
            "Squapindorton, [Kalarfinigolastigan](/map?country=Kalarfinigolastigan), Veldekar",
            formatGuildHeadquarters("Squapindorton, Kalarfinigolastigan, Veldekar", knownCities, knownCountries, freeCities),
        )
        assertEquals(
            "None",
            formatGuildHeadquarters("None", knownCities, knownCountries, freeCities),
        )
    }

    @Test
    fun generatesSplitHistoryGodsAndGuildsMarkdownFiles() {
        val jsonDir = locateSiteJsonDir()
        val outputDir = Files.createTempDirectory("lore-split").toFile()
        val staleAboutFile = File(outputDir, "About.md").apply { writeText("stale") }
        try {
            generateLoreMarkdown(
                historyFile = File(jsonDir, "history.json"),
                godsFile = File(jsonDir, "gods.json"),
                guildsFile = File(jsonDir, "guilds.json"),
                veldekarGeoJsonFile = File(jsonDir, "veldekar.geojson"),
                outputDir = outputDir,
            )

            assertTrue(!staleAboutFile.exists(), "Expected stale About.md to be removed")

            val historyFile = File(outputDir, "History.md")
            val godsFile = File(outputDir, "Gods.md")
            val guildsFile = File(outputDir, "Guilds.md")
            assertTrue(historyFile.isFile, "Expected History.md to be generated")
            assertTrue(godsFile.isFile, "Expected Gods.md to be generated")
            assertTrue(guildsFile.isFile, "Expected Guilds.md to be generated")

            val historyContent = historyFile.readText()
            assertTrue(historyContent.contains("layout: .components.layouts.LoreMarkdownLayout"))
            assertTrue(historyContent.contains("title: History"))
            assertTrue(historyContent.contains("ogImage: ai/history-preview.webp"))
            assertTrue(historyContent.contains("## First Age"))

            val godsContent = godsFile.readText()
            assertTrue(godsContent.contains("layout: .components.layouts.LoreMarkdownLayout"))
            assertTrue(godsContent.contains("title: Gods"))
            assertTrue(godsContent.contains("ogImage: ai/gods-preview.webp"))
            assertTrue(godsContent.contains("| Alignment | Name | Title |"))

            val guildsContent = guildsFile.readText()
            assertTrue(guildsContent.contains("layout: .components.layouts.LoreMarkdownLayout"))
            assertTrue(guildsContent.contains("title: Guilds"))
            assertTrue(guildsContent.contains("ogImage: ai/guilds-preview.webp"))
            assertTrue(guildsContent.contains("[Viben](/map?city=Viben), [Ninesh](/map?country=Ninesh), Veldekar"))
            assertTrue(
                guildsContent.contains(
                    "[Dorvid](/map?city=Dorvid), [Dorvidian Empire](/map?country=Dorvidian%20Empire), Western Veldekar"
                )
            )
            assertTrue(
                guildsContent.contains(
                    "[Adom](/map?city=Adom), [Nirten Province](/map?country=Nirten%20Province), Veldekar"
                )
            )
            assertTrue(
                guildsContent.contains(
                    "[Toadbottom](/map?city=Toadbottom), [Corrigan Province](/map?country=Corrigan%20Province), Veldekar"
                )
            )
        } finally {
            outputDir.deleteRecursively()
        }
    }

    @Test
    fun generatesPublicHistoryGodsAndGuildsMarkdownWithoutFrontmatter() {
        val jsonDir = locateSiteJsonDir()
        val outputDir = Files.createTempDirectory("lore-public").toFile()
        val staleFile = File(outputDir, "stale.md").apply { writeText("stale") }
        try {
            generatePublicLoreMarkdown(
                historyFile = File(jsonDir, "history.json"),
                godsFile = File(jsonDir, "gods.json"),
                guildsFile = File(jsonDir, "guilds.json"),
                veldekarGeoJsonFile = File(jsonDir, "veldekar.geojson"),
                outputDir = outputDir,
            )

            assertFalse(staleFile.exists(), "Expected stale.md to be removed")

            val historyFile = File(outputDir, "history.md")
            val godsFile = File(outputDir, "gods.md")
            val guildsFile = File(outputDir, "guilds.md")
            assertTrue(historyFile.isFile, "Expected history.md to be generated")
            assertTrue(godsFile.isFile, "Expected gods.md to be generated")
            assertTrue(guildsFile.isFile, "Expected guilds.md to be generated")

            val historyContent = historyFile.readText()
            assertTrue(historyContent.startsWith("# History\n\n"))
            assertFalse(historyContent.contains("layout:"))
            assertFalse(historyContent.startsWith("---"))
            assertTrue(historyContent.contains("## First Age"))

            val godsContent = godsFile.readText()
            assertTrue(godsContent.startsWith("# Gods\n\n"))
            assertFalse(godsContent.contains("layout:"))
            assertFalse(godsContent.startsWith("---"))
            assertTrue(godsContent.contains("| Alignment | Name | Title |"))

            val guildsContent = guildsFile.readText()
            assertTrue(guildsContent.startsWith("# Guilds\n\n"))
            assertFalse(guildsContent.contains("layout:"))
            assertFalse(guildsContent.startsWith("---"))
            assertTrue(guildsContent.contains("## Magic Guilds"))
            assertTrue(guildsContent.contains("[Viben](/map?city=Viben), [Ninesh](/map?country=Ninesh), Veldekar"))
        } finally {
            outputDir.deleteRecursively()
        }
    }
}
