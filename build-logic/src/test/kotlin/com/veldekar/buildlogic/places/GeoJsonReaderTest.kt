package com.veldekar.buildlogic.places

import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
    fun whenFeatureCollectionWithExtraPropertiesParsed_expectedModel() {
        val collection = jsonReader.parseGeoJsonFeatureCollectionText(
            """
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
        )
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

    @Test
    fun whenPlacesGeneratedFromSyntheticGeoJson_deduplicatesFormatsAndExpandsSearchTerms() {
        val collection = jsonReader.parseGeoJsonFeatureCollectionText(
            """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "id": "FRE",
                  "properties": { "category": "country", "name": "Freeburg", "flag": "freeburg.svg" },
                  "geometry": { "type": "Polygon", "coordinates": [[[0.0, 0.0], [10.0, 0.0], [10.0, 10.0], [0.0, 0.0]]] }
                },
                {
                  "type": "Feature",
                  "id": "city-freeburg",
                  "properties": { "category": "free_city", "name": "Freeburg", "country": "Freeburg" },
                  "geometry": { "type": "Point", "coordinates": [5.0, 6.0] }
                },
                {
                  "type": "Feature",
                  "id": "city-haven",
                  "properties": { "category": "city", "name": "Haven" },
                  "geometry": { "type": "Point", "coordinates": [100.0, 200.0] }
                },
                {
                  "type": "Feature",
                  "id": "river-zenashir-north",
                  "properties": { "category": "river", "name": "Zenashir River" },
                  "geometry": { "type": "Point", "coordinates": [1430.0, 2665.0] }
                },
                {
                  "type": "Feature",
                  "id": "river-zenashir-south",
                  "properties": { "category": "river", "name": "Zenashir River" },
                  "geometry": { "type": "Point", "coordinates": [1445.0, 3295.0] }
                },
                {
                  "type": "Feature",
                  "id": "river-bok",
                  "properties": { "category": "river", "name": "R. Bok" },
                  "geometry": { "type": "Point", "coordinates": [300.0, 400.0] }
                },
                {
                  "type": "Feature",
                  "id": "river-krenan",
                  "properties": { "category": "river", "name": "Krenan R." },
                  "geometry": { "type": "Point", "coordinates": [350.0, 450.0] }
                },
                {
                  "type": "Feature",
                  "id": "lake-ennison",
                  "properties": { "category": "lake", "name": "L. Ennison" },
                  "geometry": { "type": "Point", "coordinates": [500.0, 600.0] }
                },
                {
                  "type": "Feature",
                  "id": "lake-big",
                  "properties": { "category": "lake", "name": "Big L." },
                  "geometry": { "type": "Point", "coordinates": [550.0, 650.0] }
                },
                {
                  "type": "Feature",
                  "id": "ocean-indifference",
                  "properties": { "category": "ocean", "name": "SEA OF INDIFFERENCE" },
                  "geometry": { "type": "Point", "coordinates": [1705.0, 925.0] }
                },
                {
                  "type": "Feature",
                  "id": "ocean-dorvidia",
                  "properties": { "category": "ocean", "name": "OCEAN OF DORVIDIA" },
                  "geometry": { "type": "Point", "coordinates": [485.0, 2675.0] }
                },
                {
                  "type": "Feature",
                  "id": "overlay-ignored",
                  "properties": { "category": "campaign_overlay", "layer": "Test", "popup": "Ignored" },
                  "geometry": { "type": "Point", "coordinates": [1.0, 2.0] }
                }
              ]
            }
            """
        )

        val placesJson = jsonReader.toLeafletPlacesJsonText(collection)
        val places = json.decodeFromString<List<LeafletPlace>>(placesJson)

        val freeburgs = places.filter { place -> place.name == "Freeburg" }
        assertEquals(1, freeburgs.size)
        val freeburg = freeburgs.single()
        assertEquals("free_city", freeburg.category)
        assertEquals("Free City", freeburg.subtitle)
        assertEquals("/flags/freeburg.svg", freeburg.flag)
        assertEquals(5.0, freeburg.x)
        assertEquals(6.0, freeburg.y)
        assertEquals(listOf("FRE"), freeburg.searchTerms)

        val haven = places.single { place -> place.name == "Haven" }
        assertEquals("City", haven.subtitle)
        assertNull(haven.country)

        val zenashir = places.single { place -> place.name == "Zenashir River" }
        assertEquals("river", zenashir.category)
        assertEquals(2, assertNotNull(zenashir.points).size)
        assertEquals(listOf(1430.0, 2665.0, 1445.0, 3295.0), zenashir.bounds)

        val bok = places.single { place -> place.name == "R. Bok" }
        assertEquals(listOf("River Bok", "Bok River"), bok.searchTerms)

        val krenan = places.single { place -> place.name == "Krenan R." }
        assertEquals(listOf("Krenan River", "River Krenan"), krenan.searchTerms)

        val ennison = places.single { place -> place.name == "L. Ennison" }
        assertEquals(listOf("Lake Ennison"), ennison.searchTerms)

        val bigL = places.single { place -> place.name == "Big L." }
        assertEquals(listOf("Big Lake"), bigL.searchTerms)

        val sea = places.single { place -> place.name == "Sea of Indifference" }
        assertEquals("ocean", sea.category)
        assertTrue(sea.searchTerms.isEmpty())

        val ocean = places.single { place -> place.name == "Ocean of Dorvidia" }
        assertEquals(listOf("sea"), ocean.searchTerms)

        assertTrue(places.none { place -> place.category == "campaign_overlay" })
    }

    @Test
    fun whenSiteVeldekarGeoJsonConvertedToPlaces_contains143UniquePlaces() {
        val candidates = listOf(
            File("site/src/json/veldekar.geojson"),
            File("../site/src/json/veldekar.geojson"),
            File("../../site/src/json/veldekar.geojson"),
        )
        val geoJsonFile = candidates.firstOrNull { file -> file.isFile }
            ?: error("Could not locate site/src/json/veldekar.geojson from ${File(".").absolutePath}")

        val collection = jsonReader.parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
        val placesJson = jsonReader.toLeafletPlacesJsonText(collection)
        val places = json.decodeFromString<List<LeafletPlace>>(placesJson)

        assertEquals(143, places.size)
        val uniquePairs = places.map { place -> place.category to place.name.lowercase(Locale.ROOT) }.toSet()
        assertEquals(places.size, uniquePairs.size)
        assertTrue(places.none { place -> place.category == "campaign_overlay" })

        val bondovriar = places.single { place -> place.name == "Bondōvriar" }
        assertEquals("free_city", bondovriar.category)
        assertEquals("/flags/bondovriar.svg", bondovriar.flag)

        val zenashir = places.single { place -> place.name == "Zenashir River" }
        assertEquals(2, assertNotNull(zenashir.points).size)
        assertEquals(4, assertNotNull(zenashir.bounds).size)
    }
}
