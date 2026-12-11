package com.veldekar.buildlogic.lore

import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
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

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "Viben, Ninesh, Veldekar | [Viben](/map?city=Viben), [Ninesh](/map?country=Ninesh), Veldekar",
            "Dorvid, Dorvidian Empire, Western Veldekar | [Dorvid](/map?city=Dorvid), [Dorvidian Empire](/map?country=Dorvidian%20Empire), Western Veldekar",
            "Bondōvriar, Free City, Veldekar | [Bondōvriar](/map?country=Bond%C5%8Dvriar), Free City, Veldekar",
            "Squapindorton, Kalarfinigolastigan, Veldekar | Squapindorton, [Kalarfinigolastigan](/map?country=Kalarfinigolastigan), Veldekar",
            "None | None",
        ],
    )
    fun formatsGuildHeadquartersWithCityAndCountryLinks(input: String, expected: String) {
        val knownCities = setOf("Viben", "Dorvid", "Bondōvriar", "Freeburg")
        val knownCountries = setOf(
            "Ninesh",
            "Dorvidian Empire",
            "Freeburg",
            "Kalarfinigolastigan",
        )
        val freeCities = setOf("Freeburg", "Bondōvriar")

        assertEquals(expected, formatGuildHeadquarters(input, knownCities, knownCountries, freeCities))
    }

    @Test
    fun generatesLoreDataWithHistoryGodsAndGuildMapLinks(@TempDir outputDir: File) {
        val jsonDir = locateSiteJsonDir()
        LoreDataGenerator.generate(
            historyFile = File(jsonDir, "history.json"),
            godsFile = File(jsonDir, "gods.json"),
            guildsFile = File(jsonDir, "guilds.json"),
            veldekarGeoJsonFile = File(jsonDir, "veldekar.geojson"),
            outputDir = outputDir,
        )

        val loreDataFile = File(outputDir, "com/veldekar/data/LoreData.kt")
        assertTrue(loreDataFile.isFile, "Expected LoreData.kt to be generated")

        val content = loreDataFile.readText()
        assertTrue(content.contains("id = \"first-age\""))
        assertTrue(content.contains("title = \"First Age\""))
        assertTrue(content.contains("GodRow(alignment = \"Good\", name = \"Idril\""))
        assertTrue(content.contains("id = \"magic-guilds\""))
        assertTrue(content.contains("GuildHqSegment(\"Viben\", \"/map?city=Viben\")"))
        assertTrue(content.contains("GuildHqSegment(\"Ninesh\", \"/map?country=Ninesh\")"))
        assertTrue(content.contains("GuildHqSegment(\"Dorvidian Empire\", \"/map?country=Dorvidian%20Empire\")"))
        assertTrue(content.contains("GuildHqSegment(\"Adom\", \"/map?city=Adom\")"))
        assertTrue(content.contains("GuildHqSegment(\"Nirten Province\", \"/map?country=Nirten%20Province\")"))
        assertTrue(content.contains("GuildHqSegment(\"Toadbottom\", \"/map?city=Toadbottom\")"))
        assertTrue(content.contains("GuildHqSegment(\"Corrigan Province\", \"/map?country=Corrigan%20Province\")"))
    }

    @Test
    fun generatesPublicHistoryGodsAndGuildsMarkdownWithoutFrontmatter(@TempDir outputDir: File) {
        val jsonDir = locateSiteJsonDir()
        val staleFile = File(outputDir, "stale.md").apply { writeText("stale") }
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
    }
}
