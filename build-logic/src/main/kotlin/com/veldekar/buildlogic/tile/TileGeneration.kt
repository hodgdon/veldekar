package com.veldekar.buildlogic.tile

import java.io.File
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.pow

enum class Rows { A, B, C, D }

data class Xy(val x: Int, val y: Int)

data class Rect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
) {
    constructor(topLeft: Xy, bottomRight: Xy) : this(
        topLeft.x,
        topLeft.y,
        bottomRight.x - topLeft.x + 1,
        bottomRight.y - topLeft.y + 1,
    )

    val topLeft: Xy get() = Xy(x, y)
    val bottomRight: Xy get() = Xy(x = x + width - 1, y = y + height - 1)

    fun scale(widthScale: Double, heightScale: Double): RectD {
        return RectD(x * widthScale, y * heightScale, width * widthScale, height * heightScale)
    }

    fun scale(multiplier: Double) = scale(multiplier, multiplier)

    fun intersection(other: Rect): Rect? {
        val newTopLeft = Xy(
            x = maxOf(topLeft.x, other.topLeft.x),
            y = maxOf(topLeft.y, other.topLeft.y),
        )
        val newBottomRight = Xy(
            x = minOf(bottomRight.x, other.bottomRight.x),
            y = minOf(bottomRight.y, other.bottomRight.y),
        )
        return if (newTopLeft.x > newBottomRight.x || newBottomRight.y < newTopLeft.y) {
            null
        } else {
            Rect(topLeft = newTopLeft, bottomRight = newBottomRight)
        }
    }
}

data class RectD(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
) {
    fun toInt(): Rect {
        return Rect(x.toInt(), y.toInt(), width.toInt(), height.toInt())
    }
}

object WorldMap {
    val worldMapTopLeftCorners = listOf(
        Xy(1203, 1212), Xy(2404, 1212), Xy(3592, 1209), Xy(4785, 1209), Xy(5979, 1209), // B
        Xy(1205, 2396), Xy(2404, 2395), Xy(3594, 2393), Xy(4783, 2393), Xy(5978, 2393), // C
        Xy(1201, 3581), Xy(2402, 3583), Xy(3591, 3584), Xy(4782, 3585), Xy(5976, 3584), // D
    )

    val observedWorldMapTopLeftCornersMap: Map<Rows, List<Xy>> = listOf(Rows.B, Rows.C, Rows.D).associateWith { rowLetter ->
        (0..4).map { index ->
            worldMapTopLeftCorners[(rowLetter.ordinal - 1) * 5 + index]
        }
    }

    val rowBcDyes: List<Int> = observedWorldMapTopLeftCornersMap.getValue(Rows.B)
        .zip(observedWorldMapTopLeftCornersMap.getValue(Rows.C)) { b, c -> c.y - b.y }

    val rowCdDyes: List<Int> = observedWorldMapTopLeftCornersMap.getValue(Rows.C)
        .zip(observedWorldMapTopLeftCornersMap.getValue(Rows.D)) { c, d -> d.y - c.y }

    val column2Dxes: List<Int> = listOf(Rows.B, Rows.C, Rows.D).map { row ->
        val corners = observedWorldMapTopLeftCornersMap.getValue(row)
        corners[1].x - corners[0].x
    }

    fun rowAY(gridX: Int): Int {
        val refIndex = (gridX - 1).coerceIn(0, 4)
        val dy = rowBcDyes[refIndex]
        return observedWorldMapTopLeftCornersMap.getValue(Rows.B)[refIndex].y - dy
    }

    fun rowEY(gridX: Int): Int {
        val refIndex = (gridX - 1).coerceIn(0, 4)
        val dy = rowCdDyes[refIndex]
        return observedWorldMapTopLeftCornersMap.getValue(Rows.D)[refIndex].y + dy
    }

    fun col1X(gridY: Int): Int {
        val refIndex = (gridY - 1).coerceIn(0, 2)
        val refRow = Rows.entries[refIndex + 1]
        val dx = column2Dxes[refIndex]
        return observedWorldMapTopLeftCornersMap.getValue(refRow)[0].x - dx
    }

    fun col7X(gridY: Int): Int {
        val refIndex = (gridY - 1).coerceIn(0, 2)
        val refRow = Rows.entries[refIndex + 1]
        val dx = column2Dxes[refIndex]
        return observedWorldMapTopLeftCornersMap.getValue(refRow)[4].x + dx
    }

    fun corner(gridX: Int, gridY: Int): Xy {
        require(gridX in 0..6)
        require(gridY in 0..4)

        val clampedRefX = (gridX - 1).coerceIn(0, 4)
        val clampedRow = Rows.entries[gridY.coerceIn(1, 3)]
        val x = when (gridX) {
            0 -> col1X(gridY)
            6 -> col7X(gridY)
            else -> observedWorldMapTopLeftCornersMap.getValue(clampedRow)[gridX - 1].x
        }
        val y = when (gridY) {
            0 -> rowAY(gridX)
            4 -> rowEY(gridX)
            else -> observedWorldMapTopLeftCornersMap.getValue(clampedRow)[clampedRefX].y
        }
        return Xy(x, y)
    }

    fun rect(gridX: Int, gridY: Int): Rect {
        require(gridX in 0..5)
        require(gridY in 0..3)
        val next = corner(gridX + 1, gridY + 1)
        return Rect(corner(gridX, gridY), Xy(next.x - 1, next.y - 1))
    }

    fun rect(zoneId: ZoneId): Rect {
        return rect(zoneId.x, zoneId.y)
    }

    fun entireLayerRect(): Rect {
        return Rect(
            topLeft = Xy(
                x = (0..3).minOf { gridY -> rect(0, gridY).topLeft.x },
                y = (0..5).minOf { gridX -> rect(gridX, 0).topLeft.y },
            ),
            bottomRight = Xy(
                x = (0..3).maxOf { gridY -> rect(5, gridY).bottomRight.x },
                y = (0..5).maxOf { gridX -> rect(gridX, 3).bottomRight.y },
            ),
        )
    }
}

data class ZoneId(val x: Int, val y: Int) {
    init {
        require(x in 0..5)
        require(y in 0..3)
    }

    private val rowLetter: String
        get() = Rows.entries[y].name

    override fun toString(): String = "$rowLetter${x + 1}"

    fun fileName(): String = "${rowLetter.lowercase(Locale.ROOT)}${x + 1}.jpg"

    companion object {
        fun values(): List<ZoneId> {
            return (0..3).flatMap { y ->
                (0..5).map { x ->
                    ZoneId(x, y)
                }
            }
        }
    }
}

object ZoneMap {
    val zoneMapCorners = listOf(
        // A
        Xy(42, 150), Xy(36, 171), Xy(30, 126), Xy(33, 120), Xy(42, 120), Xy(54, 120),
        Xy(2415, 2556), Xy(2412, 2577), Xy(2418, 2529), Xy(2406, 2538), Xy(2424, 2520), Xy(2436, 2526),
        // B
        Xy(27, 150), Xy(30, 141), Xy(30, 129), Xy(24, 132), Xy(39, 105), Xy(39, 108),
        Xy(2409, 2553), Xy(2406, 2547), Xy(2418, 2532), Xy(2406, 2538), Xy(2418, 2508), Xy(2418, 2511),
        // C
        Xy(30, 150), Xy(27, 165), Xy(21, 144), Xy(21, 144), Xy(51, 126), Xy(48, 126),
        Xy(2409, 2559), Xy(2409, 2562), Xy(2400, 2547), Xy(2439, 2520), Xy(2421, 2529), Xy(2418, 2526),
        // D
        Xy(42, 168), Xy(24, 147), Xy(27, 177), Xy(39, 102), Xy(36, 135), Xy(33, 138),
        Xy(2415, 2568), Xy(2394, 2553), Xy(2403, 2577), Xy(2409, 2511), Xy(2412, 2535), Xy(2412, 2532),
    )

    fun contentRect(gridX: Int, gridY: Int): Rect {
        require(gridX in 0..5)
        require(gridY in 0..3)
        return Rect(zoneMapCorners[gridY * 12 + gridX], zoneMapCorners[gridY * 12 + 6 + gridX])
    }

    fun contentRect(zoneId: ZoneId): Rect {
        return contentRect(zoneId.x, zoneId.y)
    }
}

fun zoomMultiplier(zoom: Int): Double {
    return 2.0.pow(zoom.toDouble())
}

/**
 * Computes zone-map tile grids and single-pass horizontal-strip ImageMagick commands.
 * Crops each zone scan to its calibrated [ZoneMap.contentRect] before scaling.
 */
class TileComputer {
    companion object {
        const val TILE_SIZE = 1200
        private const val QUALITY_Z0 = 85
        private const val QUALITY_Z1 = 82
        private const val QUALITY_Z2 = 75
        private const val QUALITY_Z3_PLUS = 50
    }

    fun zoneRectInWorldMapAtZoom(zoneId: ZoneId, zoom: Int): RectD {
        val multiplier = zoomMultiplier(zoom)
        return WorldMap.rect(zoneId).scale(multiplier, multiplier)
    }

    fun gridDimensions(zoom: Int): Xy {
        val bottomRight = WorldMap.entireLayerRect().scale(zoomMultiplier(zoom)).toInt().bottomRight
        return Xy(
            x = bottomRight.x / TILE_SIZE + 1,
            y = bottomRight.y / TILE_SIZE + 1,
        )
    }

    fun quality(zoom: Int): Int {
        return when (zoom) {
            0 -> QUALITY_Z0
            1 -> QUALITY_Z1
            2 -> QUALITY_Z2
            else -> QUALITY_Z3_PLUS
        }
    }

    fun buildStripMagickArgs(
        zoom: Int,
        startTileY: Int,
        tileCountY: Int,
        sourceDir: File,
        outputTilesDir: File,
    ): List<String> {
        val grid = gridDimensions(zoom)
        require(startTileY in 0 until grid.y) { "startTileY $startTileY out of bounds 0 until ${grid.y}" }
        require(tileCountY > 0) { "tileCountY must be positive: $tileCountY" }

        val actualRows = minOf(tileCountY, grid.y - startTileY)
        val stripRect = Rect(
            x = 0,
            y = startTileY * TILE_SIZE,
            width = grid.x * TILE_SIZE,
            height = actualRows * TILE_SIZE,
        )

        val intersectingZones = ZoneId.values().mapNotNull { zoneId ->
            val dst = zoneRectInWorldMapAtZoom(zoneId, zoom).toInt()
            if (dst.intersection(stripRect) != null) zoneId to dst else null
        }

        val webpQuality = quality(zoom)
        return buildList {
            addAll(listOf("-limit", "memory", "1GiB", "-limit", "map", "2GiB", "-limit", "thread", "1"))
            addAll(listOf("-size", "${stripRect.width}x${stripRect.height}", "xc:none"))

            intersectingZones.forEach { (zoneId, dst) ->
                val src = ZoneMap.contentRect(zoneId)
                val pageOffset = formatSignedOffset(dst.x) + formatSignedOffset(dst.y - stripRect.y)
                add("(")
                add(sourceDir.resolve(zoneId.fileName()).absolutePath)
                addAll(listOf("-auto-orient", "+repage"))
                addAll(listOf("-crop", "${src.width}x${src.height}+${src.x}+${src.y}", "+repage"))
                addAll(listOf("-resize", "${dst.width}x${dst.height}!"))
                addAll(listOf("-repage", pageOffset))
                add(")")
            }

            // Use -flatten (not -layers merge) so overhanging upper/lower rows clip strictly to the strip canvas.
            addAll(listOf("-background", "none", "-flatten", "+repage", "-strip"))
            addAll(listOf("-crop", "${TILE_SIZE}x$TILE_SIZE"))
            addAll(
                listOf(
                    "-set",
                    "filename:tile",
                    "$zoom/%[fx:page.x/$TILE_SIZE]/%[fx:page.y/$TILE_SIZE+$startTileY]",
                )
            )
            add("+repage")
            addAll(listOf("-quality", webpQuality.toString()))
            add("+adjoin")
            add("${outputTilesDir.absolutePath}/%[filename:tile].webp")
        }
    }

    private fun formatSignedOffset(value: Int): String = if (value >= 0) "+$value" else value.toString()
}

/**
 * Helper for world tile generation.
 * Calculates tile grid dimensions and single-pass progressive-pyramid ImageMagick arguments.
 */
class WorldTileComputer {
    companion object {
        const val WORLD_MAP_WIDTH = 7200
        const val WORLD_MAP_HEIGHT = 4861
        const val TILE_SIZE = 1200
        const val DEFAULT_MIN_ZOOM = -3
        const val DEFAULT_MAX_ZOOM = 0
        const val DEFAULT_WEBP_QUALITY = 85
        private const val QUALITY_Z2 = 75
        private const val QUALITY_Z3_PLUS = 50
        private const val PERCENT_SCALE = 100.0
        private const val HALF_PERCENT = "50%"
        private const val BACKGROUND_HEX = "#cbc9ae"
    }

    data class TileGridInfo(
        val zoom: Int,
        val tileSize: Int,
        val xTiles: Int,
        val yTiles: Int,
    )

    fun getTileGridInfo(zoom: Int): TileGridInfo {
        val scale = zoomMultiplier(zoom)
        val scaledWidth = ceil(WORLD_MAP_WIDTH * scale).toInt()
        val scaledHeight = ceil(WORLD_MAP_HEIGHT * scale).toInt()
        val xTiles = (scaledWidth + TILE_SIZE - 1) / TILE_SIZE
        val yTiles = (scaledHeight + TILE_SIZE - 1) / TILE_SIZE
        return TileGridInfo(zoom, TILE_SIZE, xTiles, yTiles)
    }

    fun getQuality(zoom: Int): Int {
        return when {
            zoom <= 1 -> DEFAULT_WEBP_QUALITY
            zoom == 2 -> QUALITY_Z2
            else -> QUALITY_Z3_PLUS
        }
    }

    fun buildPyramidMagickArgs(
        sourceFile: File,
        outputTilesDir: File,
        minZoom: Int = DEFAULT_MIN_ZOOM,
        maxZoom: Int = DEFAULT_MAX_ZOOM,
    ): List<String> {
        require(minZoom <= maxZoom) { "minZoom ($minZoom) must be <= maxZoom ($maxZoom)" }

        return buildList {
            addAll(listOf("-limit", "memory", "2GiB", "-limit", "map", "4GiB", "-limit", "thread", "2"))
            add(sourceFile.absolutePath)
            add("-strip")

            if (maxZoom > 0) {
                val topPositiveMin = maxOf(minZoom, 1)
                for (zoom in maxZoom downTo topPositiveMin) {
                    val isFinal = zoom == minZoom
                    val magnifyOps = (0 until zoom).map { "-magnify" }
                    val slicingOps = magnifyOps + buildTileSliceOps(zoom)
                    appendStage(slicingOps, outputTilesDir, keepBaseOnStack = !isFinal, halveBaseAfter = false)
                }
            }

            if (minZoom <= 0) {
                val startNegZoom = minOf(maxZoom, 0)
                if (startNegZoom < 0) {
                    val resizePercent = PERCENT_SCALE / 2.0.pow(-startNegZoom.toDouble())
                    addAll(listOf("-resize", "$resizePercent%", "+repage"))
                }
                for (zoom in startNegZoom downTo minZoom) {
                    val isFinal = zoom == minZoom
                    val slicingOps = buildTileSliceOps(zoom)
                    appendStage(slicingOps, outputTilesDir, keepBaseOnStack = !isFinal, halveBaseAfter = !isFinal)
                }
            }
        }
    }

    private fun buildTileSliceOps(zoom: Int): List<String> {
        val grid = getTileGridInfo(zoom)
        val extentSpec = "${grid.xTiles * TILE_SIZE}x${grid.yTiles * TILE_SIZE}"
        val tileQuality = getQuality(zoom)
        return listOf(
            "-background",
            BACKGROUND_HEX,
            "-extent",
            extentSpec,
            "-crop",
            "${TILE_SIZE}x$TILE_SIZE",
            "-set",
            "filename:tile",
            "$zoom/%[fx:page.x/$TILE_SIZE]/%[fx:page.y/$TILE_SIZE]",
            "+repage",
            "-quality",
            tileQuality.toString(),
            "+adjoin",
        )
    }

    private fun MutableList<String>.appendStage(
        slicingOps: List<String>,
        outputTilesDir: File,
        keepBaseOnStack: Boolean,
        halveBaseAfter: Boolean,
    ) {
        val outputPattern = "${outputTilesDir.absolutePath}/%[filename:tile].webp"
        if (keepBaseOnStack) {
            add("(")
            add("+clone")
            addAll(slicingOps)
            addAll(listOf("-write", outputPattern, "-delete", "0--1", ")"))
            if (halveBaseAfter) {
                addAll(listOf("-resize", HALF_PERCENT, "+repage"))
            }
        } else {
            addAll(slicingOps)
            add(outputPattern)
        }
    }
}
