package com.veldekar.buildlogic.places

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private data class LabelStyle(
    val fontSize: Int,
    val fontWeight: String,
    val fontStyle: String,
    val fill: String,
    val stroke: String,
    val strokeWidth: String,
    val letterSpacing: String,
    val underline: Boolean,
    val lineHeight: Double,
)

private data class MapLabelItem(
    val id: String,
    val text: String,
    val category: String,
    val x: Int,
    val y: Int,
    val markerX: Int? = null,
    val markerY: Int? = null,
    val rotation: Int = 0,
    val walled: Boolean = true,
)

class MapLabelsSvgGenerator {
    fun generate(geoJsonFile: File, outputSvgFile: File) {
        val collection = GeoJsonReader().parseGeoJsonFeatureCollectionText(geoJsonFile.readText())
        val items = extractLabelItems(collection)

        val water = items.filter { it.category in WATER_CATEGORIES }
        val terrain = items.filter { it.category in TERRAIN_CATEGORIES }
        val countries = items.filter { it.category == "country" }
        val cities = items.filter { it.category in CITY_CATEGORIES }

        val svg = buildString {
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$WIDTH\" height=\"$HEIGHT\" ")
            append("viewBox=\"0 0 $WIDTH $HEIGHT\">\n")
            append("  <g id=\"labels-water\">\n")
            water.forEach { append(renderText(it)) }
            append("  </g>\n")
            append("  <g id=\"labels-terrain\">\n")
            terrain.forEach { append(renderText(it)) }
            append("  </g>\n")
            append("  <g id=\"labels-countries\">\n")
            countries.forEach { append(renderText(it)) }
            append("  </g>\n")
            append("  <g id=\"labels-city-markers\">\n")
            cities.forEach { append(renderMarker(it)) }
            append("  </g>\n")
            append("  <g id=\"labels-cities\">\n")
            cities.forEach { append(renderText(it)) }
            append("  </g>\n")
            append("</svg>\n")
        }

        outputSvgFile.parentFile?.mkdirs()
        outputSvgFile.writeText(svg)
    }

    private fun extractLabelItems(collection: GeoJson.FeatureCollection): List<MapLabelItem> =
        collection.features.flatMap(::extractFeatureLabels)

    private fun extractFeatureLabels(feature: GeoJson.Feature): List<MapLabelItem> {
        val category = feature.category() ?: return emptyList()
        if (category == "country") {
            val labelsArray = feature.properties["labels"] as? JsonArray ?: return emptyList()
            return labelsArray.map { entry ->
                val obj = entry.jsonObject
                MapLabelItem(
                    id = obj.getValue("id").jsonPrimitive.content,
                    text = obj.getValue("text").jsonPrimitive.content,
                    category = "country",
                    x = obj.getValue("x").jsonPrimitive.intOrNull ?: 0,
                    y = obj.getValue("y").jsonPrimitive.intOrNull ?: 0,
                    rotation = obj["rotation"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            }
        }
        if (category !in LABEL_CATEGORIES) return emptyList()

        val point = feature.geometry as? GeoJson.Geometry.Point ?: return emptyList()
        val coords = point.coordinates.lonLatMaybeElevation
        if (coords.size < 2) return emptyList()
        val id = checkNotNull(feature.id) { "Map label feature is missing id" }
        val text = feature.stringProperty("text") ?: feature.stringProperty("name") ?: return emptyList()
        val rotation = feature.intProperty("rotation") ?: 0
        val markerX = coords[0].roundToInt()
        val markerY = coords[1].roundToInt()

        val item = if (category in CITY_CATEGORIES) {
            MapLabelItem(
                id = id,
                text = text,
                category = category,
                x = feature.intProperty("labelX") ?: markerX,
                y = feature.intProperty("labelY") ?: markerY,
                markerX = markerX,
                markerY = markerY,
                rotation = rotation,
                walled = feature.booleanProperty("walled") ?: true,
            )
        } else {
            MapLabelItem(
                id = id,
                text = text,
                category = category,
                x = markerX,
                y = markerY,
                rotation = rotation,
            )
        }
        return listOf(item)
    }

    private fun renderMarker(item: MapLabelItem): String {
        val mx = item.markerX ?: return ""
        val my = item.markerY ?: return ""
        val markerId = "${item.id}-marker"
        return when (item.category) {
            "free_city" -> buildString {
                append("    <g id=\"$markerId\" class=\"marker marker-free-city\">\n")
                append(
                    "      <circle cx=\"$mx\" cy=\"$my\" r=\"14\" fill=\"#f4ebd0\" " +
                        "stroke=\"#111111\" stroke-width=\"2.6\"/>\n"
                )
                append(
                    "      <circle cx=\"$mx\" cy=\"$my\" r=\"8.5\" fill=\"none\" " +
                        "stroke=\"#111111\" stroke-width=\"2.0\"/>\n"
                )
                append("      <circle cx=\"$mx\" cy=\"$my\" r=\"2.8\" fill=\"#111111\"/>\n")
                append("    </g>\n")
            }

            "capital" -> buildString {
                append("    <g id=\"$markerId\" class=\"marker marker-capital\">\n")
                append(
                    "      <circle cx=\"$mx\" cy=\"$my\" r=\"11\" fill=\"#f4ebd0\" " +
                        "stroke=\"#181818\" stroke-width=\"2.4\"/>\n"
                )
                append(
                    "      <line x1=\"${mx - 11}\" y1=\"$my\" x2=\"${mx + 11}\" y2=\"$my\" " +
                        "stroke=\"#181818\" stroke-width=\"2.0\"/>\n"
                )
                append(
                    "      <line x1=\"$mx\" y1=\"${my - 11}\" x2=\"$mx\" y2=\"${my + 11}\" " +
                        "stroke=\"#181818\" stroke-width=\"2.0\"/>\n"
                )
                append("    </g>\n")
            }

            "city" -> if (item.walled) {
                buildString {
                    append("    <g id=\"$markerId\" class=\"marker marker-city\">\n")
                    append(
                        "      <circle cx=\"$mx\" cy=\"$my\" r=\"9\" fill=\"#f4ebd0\" " +
                            "stroke=\"#1f1f1f\" stroke-width=\"2.2\"/>\n"
                    )
                    append("      <circle cx=\"$mx\" cy=\"$my\" r=\"2.8\" fill=\"#1f1f1f\"/>\n")
                    append("    </g>\n")
                }
            } else {
                buildString {
                    append("    <g id=\"$markerId\" class=\"marker marker-city marker-unwalled\">\n")
                    append(
                        "      <circle cx=\"$mx\" cy=\"$my\" r=\"4\" fill=\"#1f1f1f\" " +
                            "stroke=\"#f4ebd0\" stroke-width=\"1.5\"/>\n"
                    )
                    append("    </g>\n")
                }
            }

            else -> ""
        }
    }

    private fun renderText(item: MapLabelItem): String {
        val style = checkNotNull(CATEGORY_STYLES[item.category]) {
            "Unknown category '${item.category}' for label '${item.id}'"
        }
        val lines = item.text.split("\n")
        val lineStep = style.fontSize * style.lineHeight
        val totalHeight = (lines.size - 1) * lineStep
        val firstLineY = item.y - (totalHeight / 2.0) + (style.fontSize * BASELINE_OFFSET)
        val transformAttr = if (item.rotation != 0) " transform=\"rotate(${item.rotation}, ${item.x}, ${item.y})\"" else ""
        val decorationAttr = if (style.underline) " text-decoration=\"underline\"" else ""
        val spacingAttr = if (style.letterSpacing.isNotEmpty()) " letter-spacing=\"${style.letterSpacing}\"" else ""

        val commonAttrs = "font-family=\"$FONT_FAMILY\" " +
            "font-size=\"${style.fontSize}\" " +
            "font-weight=\"${style.fontWeight}\" " +
            "font-style=\"${style.fontStyle}\" " +
            "text-anchor=\"middle\"$spacingAttr$decorationAttr$transformAttr"

        val inner = if (lines.size == 1) {
            escapeXml(lines[0])
        } else {
            lines.mapIndexed { idx, line ->
                val lineY = formatOneDecimal(firstLineY + idx * lineStep)
                "<tspan x=\"${item.x}\" y=\"$lineY\">${escapeXml(line)}</tspan>"
            }.joinToString("")
        }
        val textPos = "x=\"${item.x}\" y=\"${formatOneDecimal(firstLineY)}\""

        return "    <text id=\"${item.id}\" class=\"label label-${item.category}\" $textPos " +
            "$commonAttrs " +
            "fill=\"${style.fill}\" " +
            "stroke=\"${style.stroke}\" " +
            "stroke-width=\"${style.strokeWidth}\" " +
            "stroke-opacity=\"0.85\" " +
            "stroke-linejoin=\"round\" " +
            "stroke-linecap=\"round\" " +
            "style=\"paint-order: stroke fill;\">$inner</text>\n"
    }

    private fun formatOneDecimal(value: Double): String = String.format(Locale.ROOT, "%.1f", value)

    private fun escapeXml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#x27;")

    companion object {
        private const val WIDTH = 7200
        private const val HEIGHT = 4861
        private const val BASELINE_OFFSET = 0.35
        private const val FONT_FAMILY = "Georgia, 'Times New Roman', serif"

        private val WATER_CATEGORIES = setOf("ocean", "lake", "river")
        private val TERRAIN_CATEGORIES = setOf("terrain", "island")
        private val CITY_CATEGORIES = setOf("free_city", "capital", "city")
        @Suppress("CollectionConcatenationToBuildCollection")
        private val LABEL_CATEGORIES = WATER_CATEGORIES + TERRAIN_CATEGORIES + CITY_CATEGORIES

        private val CATEGORY_STYLES = mapOf(
            "country" to LabelStyle(40, "bold", "normal", "#221e1a", "#f4ebd0", "7", "4px", false, 1.15),
            "free_city" to LabelStyle(30, "bold", "normal", "#111111", "#f4ebd0", "6", "0.5px", true, 1.15),
            "capital" to LabelStyle(28, "bold", "normal", "#181818", "#f4ebd0", "5.5", "0.3px", true, 1.15),
            "city" to LabelStyle(26, "normal", "normal", "#1f1f1f", "#f4ebd0", "5", "0.2px", false, 1.15),
            "ocean" to LabelStyle(38, "bold", "italic", "#234b6e", "#d8ecff", "6", "3px", false, 1.2),
            "lake" to LabelStyle(23, "normal", "italic", "#1b4980", "#f4ebd0", "4.5", "0.3px", false, 1.1),
            "river" to LabelStyle(22, "normal", "italic", "#1b4980", "#f4ebd0", "4.5", "0.4px", false, 1.1),
            "island" to LabelStyle(26, "normal", "normal", "#221e1a", "#d8ecff", "5", "0.4px", false, 1.15),
            "terrain" to LabelStyle(26, "normal", "italic", "#3b2f20", "#f4ebd0", "5", "0.5px", false, 1.15),
        )
    }
}
