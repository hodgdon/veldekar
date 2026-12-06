package com.veldekar.buildlogic.places

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.intellij.lang.annotations.Language
import java.io.File
import java.nio.file.Files
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeoJsonReaderTest {
    private lateinit var json: Json
    private lateinit var jsonReader: GeoJsonReader

    @BeforeTest
    fun setup() {
        json = Json {
            ignoreUnknownKeys = false
        }
        jsonReader = GeoJsonReader(json)
    }

    @Test
    fun whenGeoJsonOrgExampleParsed_expectedModel() {
        @Language("JSON")
        val text = """
            {
              "type": "Feature",
              "geometry": {
                "type": "Point",
                "coordinates": [125.6, 10.1]
              },
              "properties": {
                "name": "Dinagat Islands"
              }
            }
        """
        val actual = jsonReader.parseGeoJsonText(text)
        assertEquals(
            GeoJson.Feature(
                properties = mapOf("name" to JsonPrimitive("Dinagat Islands")),
                geometry = GeoJson.Geometry.Point(coordinates = GeoJson.Coordinate(listOf(125.6, 10.1)))
            ),
            actual,
        )
    }

    @Test
    fun whenFeatureCollectionWithExtraPropertiesParsed_expectedModel() {
        @Language("JSON")
        val text = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "ASI",
                  "properties": {
                    "category": "country",
                    "name": "Asil",
                    "flag": "Asil.svg",
                    "population": 50000
                  },
                  "geometry": {
                    "type": "Polygon",
                    "coordinates": [[[0.0, 0.0], [1.0, 0.0], [1.0, 1.0], [0.0, 0.0]]]
                  }
                }
              ]
            }
        """
        val collection = jsonReader.parseGeoJsonFeatureCollectionText(text)
        assertEquals(1, collection.countryFeatures().size)
        val feature = collection.features.single()
        assertEquals("ASI", feature.id)
        assertEquals("Asil", feature.stringProperty("name"))
        assertEquals("Asil.svg", feature.stringProperty("flag"))
    }

    @Test
    fun whenSiteVeldekarGeoJsonParsed_validAndGeneratesSvg() {
        val candidates = listOf(
            File("site/src/json/veldekar.geojson"),
            File("../site/src/json/veldekar.geojson"),
            File("../../site/src/json/veldekar.geojson"),
        )
        val geoJsonFile = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate site/src/json/veldekar.geojson from ${File(".").absolutePath}")

        val collection = jsonReader.parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
        val countries = collection.countryFeatures()
        assertEquals(28, countries.size)
        assertTrue(countries.all { !it.stringProperty("capital").isNullOrBlank() })
        CountryDataGenerator().validateFeatures(collection)
        assertTrue(countries.any { it.id == "BON" && it.stringProperty("name") == "Bondōvriar" })

        val svgFile = Files.createTempFile("veldekar-labels", ".svg").toFile()
        try {
            MapLabelsSvgGenerator().generate(geoJsonFile, svgFile)
            val svg = svgFile.readText()
            assertTrue(svg.contains("""<g id="labels-water">"""))
            assertTrue(svg.contains("""<g id="labels-terrain">"""))
            assertTrue(svg.contains("""<g id="labels-countries">"""))
            assertTrue(svg.contains("""<g id="labels-city-markers">"""))
            assertTrue(svg.contains("""<g id="labels-cities">"""))
            assertTrue(svg.contains("""Manon&#x27;s"""))
        } finally {
            svgFile.delete()
        }
    }
}
