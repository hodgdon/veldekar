@file:Suppress("OPT_IN_USAGE")

package com.veldekar.buildlogic.places

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
@JsonClassDiscriminator("type")
sealed interface GeoJson {
    @Serializable
    @SerialName("FeatureCollection")
    data class FeatureCollection(
        val features: List<@Serializable(with = FeatureAsGeoJsonSerializer::class) Feature>,
    ) : GeoJson

    @Serializable
    @SerialName("Feature")
    data class Feature(
        val properties: Map<String, JsonElement> = emptyMap(),
        val geometry: Geometry,
        val id: String? = null,
    ) : GeoJson

    @JsonClassDiscriminator("type")
    @Serializable
    sealed interface Geometry : GeoJson {
        @Serializable
        @SerialName("Point")
        data class Point(val coordinates: Coordinate) : Geometry

        @Serializable
        @SerialName("LineString")
        data class LineString(val coordinates: List<Coordinate>) : Geometry

        @Serializable
        @SerialName("Polygon")
        data class Polygon(val coordinates: List<LinearRing>) : Geometry

        @Serializable
        @SerialName("MultiPolygon")
        data class MultiPolygon(val coordinates: List<GeoJson.Polygon>) : Geometry
    }

    /**
     * Pixel coordinate `[x, y]` in `7200x4861` map space with origin `(0, 0)` at the top-left.
     * Matches GeoJSON's `[horizontal, vertical]` order; Leaflet's `L.geoJson(...)` automatically
     * converts these to `[y, x]` `LatLng` values, whereas raw Leaflet calls in `Map.kt` expect `[y, x]`.
     */
    @Serializable
    @JvmInline
    value class Coordinate(val lonLatMaybeElevation: List<Double>)

    @Serializable
    @JvmInline
    value class LinearRing(val value: List<Coordinate>)

    @Serializable
    @JvmInline
    value class Polygon(val value: List<LinearRing>)

    @Serializable
    @JvmInline
    value class GeoJsonMap(val value: Map<String, GeoJson>)
}

fun GeoJson.Feature.stringProperty(key: String): String? {
    val primitive = properties[key] as? JsonPrimitive ?: return null
    return if (primitive.isString) primitive.content else null
}

fun GeoJson.Feature.intProperty(key: String): Int? {
    val primitive = properties[key] as? JsonPrimitive ?: return null
    return primitive.content.toIntOrNull()
}

fun GeoJson.Feature.booleanProperty(key: String): Boolean? {
    val primitive = properties[key] as? JsonPrimitive ?: return null
    return primitive.content.toBooleanStrictOrNull()
}

fun GeoJson.Feature.category(): String? = stringProperty("category")

fun GeoJson.FeatureCollection.countryFeatures(): List<GeoJson.Feature> =
    features.filter { it.category() == "country" }

private object FeatureAsGeoJsonSerializer : KSerializer<GeoJson.Feature> {
    override val descriptor: SerialDescriptor = JsonObject.serializer().descriptor

    override fun serialize(encoder: Encoder, value: GeoJson.Feature) {
        encoder.encodeSerializableValue(GeoJson.serializer(), value)
    }

    override fun deserialize(decoder: Decoder): GeoJson.Feature {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return GeoJson.Feature.serializer().deserialize(decoder)
        val element = jsonDecoder.decodeJsonElement()
        val geoJson = jsonDecoder.json.decodeFromJsonElement(GeoJson.serializer(), element)
        require(geoJson is GeoJson.Feature) {
            "Expected GeoJSON Feature, got ${geoJson::class.simpleName}"
        }
        return geoJson
    }
}
