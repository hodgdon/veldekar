package com.veldekar.buildlogic.places

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.intellij.lang.annotations.Language
import java.util.Locale

@Serializable
data class LeafletCity(
    val x: Double,
    val y: Double,
)

@Serializable
data class LeafletPlace(
    val id: String,
    val name: String,
    val category: String,
    val subtitle: String,
    val x: Double? = null,
    val y: Double? = null,
    val bounds: List<Double>? = null,
    val points: List<LeafletCity>? = null,
    val country: String? = null,
    val flag: String? = null,
    val searchTerms: List<String> = emptyList(),
)

class GeoJsonReader(
    private val json: Json = Json { ignoreUnknownKeys = false },
) {
    private val compactJson = Json { encodeDefaults = false }

    companion object {
        private val SETTLEMENT_CATEGORIES = setOf("capital", "city", "free_city")
        private val NATURAL_SUBTITLES = mapOf(
            "terrain" to "Terrain",
            "island" to "Island",
            "lake" to "Lake",
            "river" to "River",
            "ocean" to "Ocean",
        )
        private val CATEGORY_ORDER = listOf(
            "country",
            "free_city",
            "capital",
            "city",
            "terrain",
            "island",
            "lake",
            "river",
            "ocean",
        ).withIndex().associate { indexed -> indexed.value to indexed.index }
        private val LOWERCASE_TITLE_WORDS = setOf("of", "the", "and")
        private val WHITESPACE_REGEX = Regex("\\s+")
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
                    x = coords[0],
                    y = coords[1],
                )
            }
            .toMap()
        return json.encodeToString(citiesMapSerializer, cities)
    }

    private val mapSerializer = MapSerializer(String.serializer(), GeoJson.serializer())
    private val placesListSerializer = ListSerializer(LeafletPlace.serializer())

    fun toLeafletOverlaysJsonText(featureCollection: GeoJson.FeatureCollection): String {
        val overlays: Map<String, GeoJson> = featureCollection.features
            .filter { feature -> feature.category() == "campaign_overlay" }
            .groupBy { feature ->
                requireNotNull(feature.stringProperty("layer")?.takeIf { layer -> layer.isNotBlank() }) {
                    "Campaign overlay feature '${feature.id}' is missing a non-blank 'layer' property"
                }
            }
            .mapValues { entry -> GeoJson.FeatureCollection(entry.value) }
        return json.encodeToString(mapSerializer, overlays)
    }

    fun toLeafletPlacesJsonText(featureCollection: GeoJson.FeatureCollection): String {
        val countriesByName = featureCollection.countryFeatures().mapNotNull { feature ->
            val name = feature.stringProperty("name")?.takeIf { value -> value.isNotBlank() } ?: return@mapNotNull null
            name to feature
        }.toMap()

        val freeCityNames = featureCollection.features
            .filter { feature -> feature.category() == "free_city" && feature.geometry is GeoJson.Geometry.Point }
            .mapNotNull { feature -> feature.stringProperty("name")?.takeIf { value -> value.isNotBlank() } }
            .toSet()

        val places = mutableListOf<LeafletPlace>()

        countriesByName.values.forEach { feature ->
            val name = requireNotNull(feature.stringProperty("name")?.takeIf { value -> value.isNotBlank() })
            if (name !in freeCityNames) {
                val flagFile = feature.stringProperty("flag")?.takeIf { value -> value.isNotBlank() }
                val countryId = feature.id?.takeIf { value -> value.isNotBlank() }
                places.add(
                    LeafletPlace(
                        id = countryId ?: name.lowercase(Locale.ROOT),
                        name = name,
                        category = "country",
                        subtitle = "Country",
                        country = name,
                        flag = flagFile?.let { file -> "/flags/$file" },
                        searchTerms = listOfNotNull(countryId),
                    )
                )
            }
        }

        featureCollection.features.forEach { feature ->
            val category = feature.category() ?: return@forEach
            if (category !in SETTLEMENT_CATEGORIES) return@forEach
            val geometry = feature.geometry as? GeoJson.Geometry.Point ?: return@forEach
            val coords = geometry.coordinates.lonLatMaybeElevation
            if (coords.size < 2) return@forEach
            val name = feature.stringProperty("name")?.takeIf { value -> value.isNotBlank() } ?: return@forEach
            val country = feature.stringProperty("country")?.takeIf { value -> value.isNotBlank() }

            when (category) {
                "free_city" -> {
                    val matchingCountry = countriesByName[name] ?: country?.let { cName -> countriesByName[cName] }
                    val flagFile = matchingCountry?.stringProperty("flag")?.takeIf { value -> value.isNotBlank() }
                    val countryId = matchingCountry?.id?.takeIf { value -> value.isNotBlank() }
                    places.add(
                        LeafletPlace(
                            id = feature.id?.takeIf { value -> value.isNotBlank() } ?: countryId ?: name.lowercase(Locale.ROOT),
                            name = name,
                            category = "free_city",
                            subtitle = "Free City",
                            x = coords[0],
                            y = coords[1],
                            country = country ?: matchingCountry?.stringProperty("name"),
                            flag = flagFile?.let { file -> "/flags/$file" },
                            searchTerms = listOfNotNull(countryId),
                        )
                    )
                }
                "capital" -> places.add(
                    LeafletPlace(
                        id = feature.id?.takeIf { value -> value.isNotBlank() } ?: name.lowercase(Locale.ROOT),
                        name = name,
                        category = "capital",
                        subtitle = if (country != null) "Capital • $country" else "Capital",
                        x = coords[0],
                        y = coords[1],
                        country = country,
                    )
                )
                "city" -> places.add(
                    LeafletPlace(
                        id = feature.id?.takeIf { value -> value.isNotBlank() } ?: name.lowercase(Locale.ROOT),
                        name = name,
                        category = "city",
                        subtitle = if (country != null) "City • $country" else "City",
                        x = coords[0],
                        y = coords[1],
                        country = country,
                    )
                )
            }
        }

        places.addAll(buildNaturalPlaces(featureCollection))

        val sorted = places.sortedWith(
            compareBy<LeafletPlace> { place -> CATEGORY_ORDER[place.category] ?: Int.MAX_VALUE }
                .thenBy { place -> place.name.lowercase(Locale.ROOT) }
        )
        return compactJson.encodeToString(placesListSerializer, sorted)
    }

    private fun buildNaturalPlaces(featureCollection: GeoJson.FeatureCollection): List<LeafletPlace> {
        val grouped = featureCollection.features
            .mapNotNull { feature ->
                val category = feature.category() ?: return@mapNotNull null
                if (category !in NATURAL_SUBTITLES) return@mapNotNull null
                val geometry = feature.geometry as? GeoJson.Geometry.Point ?: return@mapNotNull null
                val coords = geometry.coordinates.lonLatMaybeElevation
                if (coords.size < 2) return@mapNotNull null
                val rawName = feature.stringProperty("name")?.takeIf { value -> value.isNotBlank() } ?: return@mapNotNull null
                val displayName = if (category == "ocean") formatOceanName(rawName) else rawName
                val featureId = feature.id?.takeIf { value -> value.isNotBlank() } ?: displayName.lowercase(Locale.ROOT)
                Triple(category to displayName.lowercase(Locale.ROOT), displayName, featureId to LeafletCity(coords[0], coords[1]))
            }
            .groupBy { triple -> triple.first }

        return grouped.map { (key, entries) ->
            val category = key.first
            val displayName = entries.first().second
            val firstId = entries.first().third.first
            val pts = entries.map { entry -> entry.third.second }
            val subtitle = NATURAL_SUBTITLES.getValue(category)
            val searchTerms = buildPlaceSearchTerms(category, displayName)
            if (pts.size == 1) {
                val pt = pts.first()
                LeafletPlace(
                    id = firstId,
                    name = displayName,
                    category = category,
                    subtitle = subtitle,
                    x = pt.x,
                    y = pt.y,
                    searchTerms = searchTerms,
                )
            } else {
                val minX = pts.minOf { pt -> pt.x }
                val minY = pts.minOf { pt -> pt.y }
                val maxX = pts.maxOf { pt -> pt.x }
                val maxY = pts.maxOf { pt -> pt.y }
                LeafletPlace(
                    id = firstId,
                    name = displayName,
                    category = category,
                    subtitle = subtitle,
                    x = pts.map { pt -> pt.x }.average(),
                    y = pts.map { pt -> pt.y }.average(),
                    bounds = listOf(minX, minY, maxX, maxY),
                    points = pts,
                    searchTerms = searchTerms,
                )
            }
        }
    }

    private fun formatOceanName(rawName: String): String {
        if (rawName != rawName.uppercase(Locale.ROOT)) return rawName
        return rawName.trim().split(WHITESPACE_REGEX).mapIndexed { index, word ->
            val lower = word.lowercase(Locale.ROOT)
            if (index > 0 && lower in LOWERCASE_TITLE_WORDS) {
                lower
            } else {
                lower.replaceFirstChar { ch -> ch.titlecase(Locale.ROOT) }
            }
        }.joinToString(" ")
    }

    private fun buildPlaceSearchTerms(category: String, name: String): List<String> = when (category) {
        "lake" -> when {
            name.startsWith("L. ") -> listOf("Lake ${name.removePrefix("L. ")}")
            name.endsWith(" L.") -> listOf("${name.removeSuffix(" L.")} Lake")
            else -> emptyList()
        }
        "river" -> when {
            name.startsWith("R. ") -> {
                val stem = name.removePrefix("R. ")
                listOf("River $stem", "$stem River")
            }
            name.endsWith(" R.") -> {
                val stem = name.removeSuffix(" R.")
                listOf("$stem River", "River $stem")
            }
            else -> emptyList()
        }
        "ocean" -> if (!name.lowercase(Locale.ROOT).contains("sea")) listOf("sea") else emptyList()
        else -> emptyList()
    }

    fun GeoJson.GeoJsonMap.toText(): String {
        return json.encodeToString(mapSerializer, value)
    }
}
