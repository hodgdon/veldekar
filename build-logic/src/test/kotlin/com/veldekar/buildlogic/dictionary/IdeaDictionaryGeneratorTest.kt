package com.veldekar.buildlogic.dictionary

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IdeaDictionaryGeneratorTest {
    @Test
    fun testExtractWordsIncludesCanonicalMacronsAliasesAndSeasons() {
        val csv = """
            canonical_spelling,category,misspellings,also_known_as,notes
            Vwālen,ladikor_city,Wālen|Vwâlêr,,Confirmed from hardcopy
            Mōdmir,ladikor_city,Modmir,,Ladikor dwarven city
            Lorūt,ladikor_city,Lorut,,Ladikor dwarven city
            Donchōr,ladikor_city,Donchor,,Ladikor dwarven city
            Bondōvriar,country_city,Bondovriar,,Free City
            Lady Aventary,npc,,,"Member of The Roving Peers from Kalladāga, Bardifroth"
            Bigglesworth,pc,,Bigs,Tabaxi party member
        """.trimIndent()

        val words = IdeaDictionaryGenerator.extractWords(
            canonicalSpellingsCsvText = csv,
            veldekarGeoJsonText = """{"type":"FeatureCollection","features":[]}""",
            godsJsonText = "[]",
            guildsJsonText = "[]",
        )

        assertContains(words, "vwālen")
        assertContains(words, "mōdmir")
        assertContains(words, "lorūt")
        assertContains(words, "donchōr")
        assertContains(words, "bondōvriar")
        assertContains(words, "aventary")
        assertContains(words, "bigglesworth")
        assertContains(words, "bigs")
        assertContains(words, "newgrowth")
        assertContains(words, "shimmer")
        assertEquals(words.sorted(), words)
    }

    @Test
    fun testExtractWordsHandlesPossessivesApostrophesAndQuotedCsvNotes() {
        val csv = """
            canonical_spelling,category,misspellings,also_known_as,notes
            Freeman's Lake,location,Freemans Lake,,"Frozen lake, east of Dwarvenpass"
            Graz'zt,deity_demon,Grazzt,,"Demon lord, connected to Pent"
            Captain Leah L'Seth,npc,Leah LSeth,Leah|Captain L'Seth|Leah L'Seth,"Drow captain, notes"
        """.trimIndent()

        val words = IdeaDictionaryGenerator.extractWords(
            canonicalSpellingsCsvText = csv,
            veldekarGeoJsonText = """{"type":"FeatureCollection","features":[]}""",
            godsJsonText = "[]",
            guildsJsonText = "[]",
        )

        assertContains(words, "freeman")
        assertContains(words, "lake")
        assertContains(words, "graz'zt")
        assertContains(words, "graz")
        assertContains(words, "zt")
        assertContains(words, "captain")
        assertContains(words, "leah")
        assertContains(words, "l'seth")
        assertContains(words, "seth")
        assertFalse("l" in words)
        assertFalse("notes" in words)
        assertFalse("freemans" in words)
        assertFalse("grazzt" in words)
        assertFalse("lseth" in words)
    }

    @Test
    fun testExtractWordsExcludesMisspellingTokensEvenIfInJsonSourcesAndKeepsSharedTokens() {
        val csv = """
            canonical_spelling,category,misspellings,also_known_as,notes
            Midrack Vorkun,npc,Midrack Volkun|Midrack Vulkun|Amidrack Vulcoon,,Dwarven member
            Gideon Forest,forest,Girolion Forest|Gidion Forest|Geolian Forest,,Remote forest
            Goram,pc,Gorem,,Party member
            Kalrak,ladikor_city,Kalrack,,Dwarven city
        """.trimIndent()

        val geoJson = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": {
                    "name": "Corrigan Province",
                    "capital": "Toadbottom",
                    "leader": "Archduke Malibu Go"
                  },
                  "geometry": {"type": "Point", "coordinates": [0, 0]}
                },
                {
                  "type": "Feature",
                  "properties": {
                    "name": "Nirten Province",
                    "capital": "Girolion"
                  },
                  "geometry": {"type": "Point", "coordinates": [1, 1]}
                }
              ]
            }
        """.trimIndent()

        val godsJson = """
            [
              {"alignment": "good", "name": "Idril", "title": "Goddess of Nature"},
              {"alignment": "evil", "name": "Gorem", "title": "Typo God"}
            ]
        """.trimIndent()

        val guildsJson = """
            [
              {"guildType": "magic", "magicType": "illusionists", "name": "The Naked Eye", "headquarters": "Squapindorton, Kalarfinigolastigan"}
            ]
        """.trimIndent()

        val words = IdeaDictionaryGenerator.extractWords(
            canonicalSpellingsCsvText = csv,
            veldekarGeoJsonText = geoJson,
            godsJsonText = godsJson,
            guildsJsonText = guildsJson,
        )

        // Shared valid tokens from multi-word misspellings are kept
        assertContains(words, "midrack")
        assertContains(words, "vorkun")
        assertContains(words, "gideon")
        assertContains(words, "forest")

        // GeoJSON, gods, and guilds tokens are included
        assertContains(words, "corrigan")
        assertContains(words, "nirten")
        assertContains(words, "toadbottom")
        assertContains(words, "malibu")
        assertContains(words, "idril")
        assertContains(words, "squapindorton")
        assertContains(words, "kalarfinigolastigan")

        // Misspelling-only tokens are excluded even if echoed in JSON
        assertFalse("volkun" in words)
        assertFalse("vulkun" in words)
        assertFalse("amidrack" in words)
        assertFalse("vulcoon" in words)
        assertFalse("girolion" in words)
        assertFalse("gidion" in words)
        assertFalse("geolian" in words)
        assertFalse("gorem" in words)
        assertFalse("kalrack" in words)
    }

    @Test
    fun testGenerateWritesDictionaryFileWithTrailingNewline() {
        val tempDir = Files.createTempDirectory("idea-dict-test")
        try {
            val csvFile = tempDir.resolve("canonical_spellings.csv").toFile().apply {
                writeText("canonical_spelling,category,misspellings,also_known_as,notes\nVwālen,ladikor_city,Wālen,,\n")
            }
            val geoFile = tempDir.resolve("veldekar.geojson").toFile().apply {
                writeText(
                    """
                    {
                      "type": "FeatureCollection",
                      "features": [
                        {
                          "type": "Feature",
                          "properties": {"name": "Corrigan Province"},
                          "geometry": {"type": "Point", "coordinates": [0, 0]}
                        }
                      ]
                    }
                    """.trimIndent()
                )
            }
            val godsFile = tempDir.resolve("gods.json").toFile().apply {
                writeText("""[{"alignment":"good","name":"Idril","title":"Goddess"}]""")
            }
            val guildsFile = tempDir.resolve("guilds.json").toFile().apply {
                writeText("""[{"guildType":"trade","name":"Silver Star","headquarters":"Inan"}]""")
            }
            val outputFile = tempDir.resolve("nested/veldekar.dic").toFile()

            IdeaDictionaryGenerator.generate(csvFile, geoFile, godsFile, guildsFile, outputFile)

            assertTrue(outputFile.exists())
            val lines = outputFile.readText(Charsets.UTF_8).lines().dropLast(1)
            assertTrue(outputFile.readText(Charsets.UTF_8).endsWith("\n"))
            assertContains(lines, "vwālen")
            assertContains(lines, "corrigan")
            assertContains(lines, "idril")
            assertContains(lines, "inan")
            assertFalse("wālen" in lines)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
