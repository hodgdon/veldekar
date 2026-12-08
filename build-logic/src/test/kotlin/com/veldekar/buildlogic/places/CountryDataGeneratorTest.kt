package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.withTempDir
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CountryDataGeneratorTest {
    private fun createSampleGeoJsonFile(extraPropsJson: String = "", includeCity: Boolean = false): File {
        val cityFeature = if (includeCity) {
            """,
                {
                  "type": "Feature",
                  "id": "city-eblin",
                  "properties": {
                    "category": "capital",
                    "name": "Eblin",
                    "text": "Eblin",
                    "country": "Asil",
                    "leader": "Baron Eblin",
                    "labelX": 2200,
                    "labelY": 2300,
                    "rotation": 0
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [2200.0, 2300.0]
                  }
                },
                {
                  "type": "Feature",
                  "id": "city-dwarward",
                  "properties": {
                    "category": "city",
                    "name": "Dwarward",
                    "text": "Dwarward",
                    "country": "Asil",
                    "population": "12k",
                    "labelX": 2250,
                    "labelY": 2350,
                    "rotation": 0
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [2250.0, 2350.0]
                  }
                }
            """.trimIndent()
        } else {
            ""
        }
        val file = Files.createTempFile("countries-test", ".geojson").toFile()
        file.writeText(
            """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "BON",
                  "properties": {
                    "category": "country",
                    "name": "Bondōvriar",
                    "flag": "Bondovriar.svg"$extraPropsJson
                  },
                  "geometry": {
                    "type": "Polygon",
                    "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]]
                  }
                },
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": {
                    "category": "country",
                    "name": "Asil",
                    "flag": "Asil.svg",
                    "capital": "Eblin",
                    "leader": "King Test",
                    "population": "100k",
                    "exports": "Iron"
                  },
                  "geometry": {
                    "type": "Polygon",
                    "coordinates": [[[2.0, 2.0], [3.0, 2.0], [3.0, 3.0], [2.0, 2.0]]]
                  }
                }$cityFeature
              ]
            }
            """.trimIndent()
        )
        return file
    }

    private fun withPopulatedFlagsDir(block: (File) -> Unit) {
        withTempDir("flags-test") { dir ->
            File(dir, "Asil.svg").writeText("<svg width=\"800\" height=\"378\"/>")
            File(dir, "Bondovriar.svg").writeText("<svg width=\"780\" height=\"361\"/>")
            block(dir)
        }
    }

    private fun sampleDimensions(): Map<String, Pair<Int, Int>> = mapOf(
        "flags/Asil.svg" to (800 to 378),
        "flags/Bondovriar.svg" to (780 to 361),
    )

    @Test
    fun generatesCountryDataWhenAllFlagsExist() {
        val geoJsonFile = createSampleGeoJsonFile(includeCity = true)
        try {
            withPopulatedFlagsDir { flagsDir ->
                withTempDir("country-out") { outputDir ->
                    val generator = CountryDataGenerator()
                    generator.generate(geoJsonFile, flagsDir, sampleDimensions(), outputDir)

                    val generatedFile = File(outputDir, "com/veldekar/data/CountryData.kt")
                    assertTrue(generatedFile.exists(), "Expected CountryData.kt to be generated")

                    val content = generatedFile.readText()
                    assertTrue(content.contains("object CountryData"))
                    assertTrue(content.contains("name = \"Bondōvriar\""))
                    assertTrue(content.contains("flagPath = \"/flags/Bondovriar.svg\""))
                    assertTrue(content.contains("flagWidth = 800"))
                    assertTrue(content.contains("flagHeight = 378"))
                    assertTrue(content.contains("capital = \"Eblin\""))
                    assertTrue(content.contains("notableCities = listOf(\"Dwarward\")"))
                    assertTrue(content.contains("CountryNote(\"Leader\", \"King Test\")"))
                    assertTrue(content.contains("CountryNote(\"Population\", \"100k\")"))
                    assertTrue(content.contains("CountryNote(\"Exports\", \"Iron\")"))
                    assertTrue(content.contains("CountryNote(\"Eblin Leader\", \"Baron Eblin\")"))
                    assertTrue(content.contains("CountryNote(\"Dwarward Population\", \"12k\")"))
                    assertEquals(2, Regex("""CountryInfo\(""").findAll(content).count())
                }
            }
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun failsWhenCountryFlagSvgIsMissing() {
        val geoJsonFile = createSampleGeoJsonFile()
        try {
            withPopulatedFlagsDir { flagsDir ->
                File(flagsDir, "Asil.svg").delete()
                val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
                val error = assertFailsWith<IllegalStateException> {
                    CountryDataGenerator().validate(featureCollection, flagsDir, sampleDimensions())
                }
                assertTrue(error.message.orEmpty().contains("Asil.svg"))
            }
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun failsWhenUnmappedSvgExistsInFlagsDir() {
        val geoJsonFile = createSampleGeoJsonFile()
        try {
            withPopulatedFlagsDir { flagsDir ->
                File(flagsDir, "Atlantis.svg").writeText("<svg/>")
                val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
                val error = assertFailsWith<IllegalStateException> {
                    CountryDataGenerator().validate(featureCollection, flagsDir, sampleDimensions())
                }
                assertTrue(error.message.orEmpty().contains("Atlantis.svg"))
            }
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun failsWhenFlagDimensionsAreMissing() {
        val geoJsonFile = createSampleGeoJsonFile()
        try {
            withPopulatedFlagsDir { flagsDir ->
                val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
                val partialDimensions = mapOf("flags/Asil.svg" to (800 to 378))
                val error = assertFailsWith<IllegalStateException> {
                    CountryDataGenerator().validate(featureCollection, flagsDir, partialDimensions)
                }
                assertTrue(error.message.orEmpty().contains("Bondovriar.svg"))
            }
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun failsWhenCountryIdsAreNotUnique() {
        val geoJsonFile = Files.createTempFile("dup-id", ".geojson").toFile()
        geoJsonFile.writeText(
            """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": { "category": "country", "name": "Asil", "flag": "Asil.svg" },
                  "geometry": { "type": "Polygon", "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]] }
                },
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": { "category": "country", "name": "Asil Two", "flag": "Asil2.svg" },
                  "geometry": { "type": "Polygon", "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]] }
                }
              ]
            }
            """.trimIndent()
        )
        try {
            val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
            val error = assertFailsWith<IllegalStateException> {
                CountryDataGenerator().validateFeatures(featureCollection)
            }
            assertTrue(error.message.orEmpty().contains("Duplicate country id 'ASI'"))
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun failsWhenCityReferencesUnknownCountry() {
        val geoJsonFile = Files.createTempFile("unknown-city-country", ".geojson").toFile()
        geoJsonFile.writeText(
            """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": { "category": "country", "name": "Asil", "flag": "Asil.svg" },
                  "geometry": { "type": "Polygon", "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]] }
                },
                {
                  "type": "Feature",
                  "id": "city-orphan",
                  "properties": { "category": "city", "name": "Orphanville", "country": "Atlantis" },
                  "geometry": { "type": "Point", "coordinates": [10.0, 20.0] }
                }
              ]
            }
            """.trimIndent()
        )
        try {
            val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
            val error = assertFailsWith<IllegalStateException> {
                CountryDataGenerator().validateFeatures(featureCollection)
            }
            assertTrue(error.message.orEmpty().contains("City 'Orphanville' references unknown country 'Atlantis'"))
        } finally {
            geoJsonFile.delete()
        }
    }

    @Test
    fun generatesLeafletCountriesJsWithFilteredProperties() {
        val extraProps = """, "capital": "SomeCity", "population": 12345"""
        val geoJsonFile = createSampleGeoJsonFile(extraProps, includeCity = true)
        val outputFile = Files.createTempFile("countries-js", ".js").toFile()
        try {
            CountryDataGenerator().generateLeafletCountriesJs(geoJsonFile, outputFile)

            val content = outputFile.readText()
            assertTrue(content.contains("L.CountrySelect = L.CountrySelect || {};"))
            assertTrue(content.contains("L.CountrySelect.countries = {"))
            assertTrue(content.contains("L.CountrySelect.cities = {"))
            assertTrue(content.contains("L.CountrySelect.overlays = {}"))
            assertTrue(content.contains(""""Eblin":{"name":"Eblin","country":"Asil","x":2200.0,"y":2300.0}"""))
            assertTrue(content.contains(""""flag":"/flags/Bondovriar.svg""""))
            assertTrue(content.contains(""""flag":"/flags/Asil.svg""""))
            assertFalse(content.contains("capital"))
            assertFalse(content.contains("SomeCity"))
            assertFalse(content.contains("population"))
            assertFalse(content.contains("12345"))
        } finally {
            geoJsonFile.delete()
            outputFile.delete()
        }
    }

    @Test
    fun generatesLeafletOverlaysJsGroupedByLayer() {
        val geoJsonFile = Files.createTempFile("overlays-js", ".geojson").toFile()
        geoJsonFile.writeText(
            """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": { "category": "country", "name": "Asil", "flag": "Asil.svg" },
                  "geometry": { "type": "Polygon", "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]] }
                },
                {
                  "type": "Feature",
                  "id": "overlay-path",
                  "properties": { "category": "campaign_overlay", "layer": "Test Quest", "color": "pink" },
                  "geometry": { "type": "LineString", "coordinates": [[100.0, 200.0], [150.0, 250.0]] }
                },
                {
                  "type": "Feature",
                  "id": "overlay-point",
                  "properties": { "category": "campaign_overlay", "layer": "Test Quest", "popup": "Camp" },
                  "geometry": { "type": "Point", "coordinates": [150.0, 250.0] }
                }
              ]
            }
            """.trimIndent()
        )
        val outputFile = Files.createTempFile("countries-overlays", ".js").toFile()
        try {
            CountryDataGenerator().generateLeafletCountriesJs(geoJsonFile, outputFile)

            val content = outputFile.readText()
            assertTrue(content.contains("L.CountrySelect.overlays = {"))
            assertTrue(content.contains(""""Test Quest":{"type":"FeatureCollection","features":["""))
            assertTrue(content.contains(""""type":"LineString""""))
            assertTrue(content.contains(""""popup":"Camp""""))
        } finally {
            geoJsonFile.delete()
            outputFile.delete()
        }
    }

    @Test
    fun generatesPlacesMarkdownTable() {
        val geoJsonFile = createSampleGeoJsonFile(includeCity = true)
        val outputFile = Files.createTempFile("places-md", ".md").toFile()
        try {
            CountryDataGenerator().generatePlacesMarkdown(geoJsonFile, outputFile)

            val content = outputFile.readText()
            assertTrue(content.startsWith("# Places\n\n"))
            assertTrue(content.contains("| Country | Capital | Notable Cities | Notes |"))
            val expectedAsilNotes = "**Leader:** King Test • **Population:** 100k • " +
                "**Exports:** Iron • **Dwarward Population:** 12k • **Eblin Leader:** Baron Eblin"
            assertTrue(content.contains("| Asil | Eblin | Dwarward | $expectedAsilNotes |"))
            assertTrue(content.contains("| Bondōvriar |  |  |  |"))
        } finally {
            geoJsonFile.delete()
            outputFile.delete()
        }
    }
}
