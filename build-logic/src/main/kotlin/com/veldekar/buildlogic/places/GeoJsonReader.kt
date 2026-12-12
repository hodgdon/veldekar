package com.veldekar.buildlogic.places

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.intellij.lang.annotations.Language

@Serializable
data class LeafletCity(
    val name: String,
    val country: String,
    val x: Double,
    val y: Double,
)

class GeoJsonReader(
    private val json: Json = Json { ignoreUnknownKeys = false },
) {
    companion object {
        private val SETTLEMENT_CATEGORIES = setOf("capital", "city", "free_city")

        fun readResourceFile(fileName: String): String? {
            val inputStream = this::class.java.classLoader.getResourceAsStream(fileName)
            return inputStream?.bufferedReader()?.use { it.readText() }
        }
    }

    fun parseGeoJsonText(@Language("JSON") text: String): GeoJson {
        return json.decodeFromString(text)
    }

    fun parseGeoJsonFeatureMapResourceFile(fileName: String): GeoJson.GeoJsonMap {
        val text = checkNotNull(readResourceFile(fileName)) {
            "Resource file not found: $fileName"
        }
        return parseGeoJsonFeatureMapText(text)
    }

    fun parseGeoJsonFeatureMapText(@Language("JSON") text: String): GeoJson.GeoJsonMap {
        return json.decodeFromString(text)
    }

    fun parseGeoJsonFeatureCollectionText(@Language("JSON") text: String): GeoJson.FeatureCollection {
        val geoJson = json.decodeFromString<GeoJson>(text)
        require(geoJson is GeoJson.FeatureCollection) {
            "Expected GeoJSON FeatureCollection, got ${geoJson::class.simpleName}"
        }
        return geoJson
    }

    fun toLeafletGeoJsonMap(featureCollection: GeoJson.FeatureCollection): GeoJson.GeoJsonMap {
        val map = featureCollection.countryFeatures().associate { feature ->
            val name = requireNotNull(feature.stringProperty("name")?.takeIf { it.isNotBlank() }) {
                "Country feature '${feature.id}' is missing a non-blank 'name' property"
            }
            val flag = requireNotNull(feature.stringProperty("flag")?.takeIf { it.isNotBlank() }) {
                "Country '$name' is missing a non-blank 'flag' property"
            }
            val filteredFeature = GeoJson.Feature(
                properties = mapOf(
                    "name" to JsonPrimitive(name),
                    "flag" to JsonPrimitive("/flags/$flag"),
                ),
                geometry = feature.geometry,
                id = feature.id,
            )
            name to filteredFeature
        }
        return GeoJson.GeoJsonMap(map)
    }

    private val citiesMapSerializer = MapSerializer(String.serializer(), LeafletCity.serializer())

    fun toLeafletCitiesJsonText(featureCollection: GeoJson.FeatureCollection): String {
        val cities = featureCollection.features
            .filter { it.category() in SETTLEMENT_CATEGORIES }
            .mapNotNull { feature ->
                val geometry = feature.geometry as? GeoJson.Geometry.Point ?: return@mapNotNull null
                val name = feature.stringProperty("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val coords = geometry.coordinates.lonLatMaybeElevation
                if (coords.size < 2) return@mapNotNull null
                name to LeafletCity(
                    name = name,
                    country = feature.stringProperty("country").orEmpty(),
                    x = coords[0],
                    y = coords[1],
                )
            }
            .toMap()
        return json.encodeToString(citiesMapSerializer, cities)
    }

    private val mapSerializer = MapSerializer(String.serializer(), GeoJson.serializer())

    fun toLeafletOverlaysJsonText(featureCollection: GeoJson.FeatureCollection): String {
        val overlays: Map<String, GeoJson> = featureCollection.features
            .filter { it.category() == "campaign_overlay" }
            .groupBy { feature ->
                requireNotNull(feature.stringProperty("layer")?.takeIf { it.isNotBlank() }) {
                    "Campaign overlay feature '${feature.id}' is missing a non-blank 'layer' property"
                }
            }
            .mapValues { (_, features) -> GeoJson.FeatureCollection(features) }
        return json.encodeToString(mapSerializer, overlays)
    }

    fun GeoJson.GeoJsonMap.toText(): String {
        return json.encodeToString(mapSerializer, value)
    }
}
