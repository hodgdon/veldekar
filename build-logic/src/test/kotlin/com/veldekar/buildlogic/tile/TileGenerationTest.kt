package com.veldekar.buildlogic.tile

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TileGenerationTest {

    @Test
    fun `calibrated world and zone rects match expected (x, y) coordinates`() {
        assertEquals("a1.jpg", ZoneId(x = 0, y = 0).fileName())
        assertEquals("b3.jpg", ZoneId(x = 2, y = 1).fileName())
        assertEquals("d6.jpg", ZoneId(x = 5, y = 3).fileName())

        assertEquals(Rect(x = 2, y = 28, width = 1201, height = 1184), WorldMap.rect(ZoneId(x = 0, y = 0)))
        assertEquals(Rect(x = 1203, y = 1212, width = 1201, height = 1183), WorldMap.rect(ZoneId(x = 1, y = 1)))
        assertEquals(Rect(x = 5976, y = 3584, width = 1201, height = 1191), WorldMap.rect(ZoneId(x = 5, y = 3)))
        assertEquals(Rect(x = 0, y = 25, width = 7180, height = 4752), WorldMap.entireLayerRect())

        assertEquals(Rect(x = 42, y = 150, width = 2374, height = 2407), ZoneMap.contentRect(ZoneId(x = 0, y = 0)))
        assertEquals(Rect(x = 30, y = 141, width = 2377, height = 2407), ZoneMap.contentRect(ZoneId(x = 1, y = 1)))
        assertEquals(Rect(x = 33, y = 138, width = 2380, height = 2395), ZoneMap.contentRect(ZoneId(x = 5, y = 3)))
    }

    @Test
    fun `world tile grid dimensions across z-3 to z0 sum to 44 tiles`() {
        val computer = WorldTileComputer()
        val expected = mapOf(
            -3 to (1 to 1),
            -2 to (2 to 2),
            -1 to (3 to 3),
            0 to (6 to 5),
        )

        var totalTiles = 0
        expected.forEach { (zoom, dims) ->
            val info = computer.getTileGridInfo(zoom)
            assertEquals(dims.first, info.xTiles, "Unexpected xTiles at zoom $zoom")
            assertEquals(dims.second, info.yTiles, "Unexpected yTiles at zoom $zoom")
            assertEquals(WorldTileComputer.TILE_SIZE, info.tileSize)
            totalTiles += info.xTiles * info.yTiles
        }
        assertEquals(44, totalTiles)
    }

    @Test
    fun `world tile quality stays high for zoom levels -3 through 1`() {
        val computer = WorldTileComputer()
        (-3..1).forEach { zoom ->
            assertEquals(WorldTileComputer.DEFAULT_WEBP_QUALITY, computer.getQuality(zoom))
        }
    }

    @Test
    fun `world pyramid magick args emit progressive resize stages and xyz webp outputs`() {
        val computer = WorldTileComputer()
        val args = computer.buildPyramidMagickArgs(
            sourceFile = File("/tmp/tiles/world-tiles.webp"),
            outputTilesDir = File("/tmp/out/worldTiles"),
        )

        assertTrue(args.contains("-strip"))
        assertTrue(args.indexOf("-strip") in 0 until args.indexOf("-set"))
        assertTrue(args.contains("+clone"))
        assertFalse(args.contains("+delete"))
        assertTrue(args.contains("-delete"))
        assertTrue(args.contains("0--1"))
        assertTrue(args.contains("+adjoin"))
        assertEquals(3, args.count { it == "50%" })
        assertTrue(args.contains("7200x6000"))
        assertTrue(args.contains("3600x3600"))
        assertTrue(args.contains("2400x2400"))
        assertTrue(args.contains("1200x1200"))
        assertTrue(args.contains("0/%[fx:page.x/1200]/%[fx:page.y/1200]"))
        assertTrue(args.contains("-3/%[fx:page.x/1200]/%[fx:page.y/1200]"))
        assertEquals("/tmp/out/worldTiles/%[filename:tile].webp", args.last())
        assertFalse(args.any { it.endsWith(".jpg") || it.endsWith(".tiff\"") })
    }

    @Test
    fun `zone tile grid dimensions produce 24 z0 tiles and 96 z1 tiles`() {
        val computer = TileComputer()
        val z0 = computer.gridDimensions(0)
        val z1 = computer.gridDimensions(1)

        assertEquals(Xy(6, 4), z0)
        assertEquals(Xy(12, 8), z1)
        assertEquals(120, z0.x * z0.y + z1.x * z1.y)
    }

    @Test
    fun `zone strip magick args crop before resize filter zones and flatten strictly`() {
        val computer = TileComputer()
        val sourceDir = File("/tmp/tiles/zone-tiles")
        val outputDir = File("/tmp/out/zoneTiles")

        val z1TopStrip = computer.buildStripMagickArgs(
            zoom = 1,
            startTileY = 0,
            tileCountY = 2,
            sourceDir = sourceDir,
            outputTilesDir = outputDir,
        )

        // Row B starts at y >= 2418 in zoom 1 space, so y=0..2399 contains only Row A (a1..a6)
        (1..6).forEach { col ->
            assertTrue(z1TopStrip.contains("/tmp/tiles/zone-tiles/a$col.jpg"), "Expected a$col.jpg in top z1 strip")
            assertFalse(z1TopStrip.contains("/tmp/tiles/zone-tiles/b$col.jpg"), "Did not expect b$col.jpg in top z1 strip")
        }

        // Verify crop precedes resize inside the first zone subexpression
        val firstParen = z1TopStrip.indexOf("(")
        val firstCloseParen = z1TopStrip.indexOf(")")
        val subExpr = z1TopStrip.subList(firstParen, firstCloseParen)
        assertTrue(subExpr.indexOf("-crop") in 0 until subExpr.indexOf("-resize"))

        // Strip must use -flatten (not -layers merge), -strip, +adjoin, and XYZ WebP output
        assertTrue(z1TopStrip.contains("-strip"))
        assertTrue(z1TopStrip.indexOf("-strip") in 0 until z1TopStrip.indexOf("-set"))
        assertTrue(z1TopStrip.contains("-flatten"))
        assertTrue(z1TopStrip.contains("+adjoin"))
        assertTrue(z1TopStrip.contains("1/%[fx:page.x/1200]/%[fx:page.y/1200+0]"))
        assertFalse(z1TopStrip.contains("merge"))
        assertEquals("/tmp/out/zoneTiles/%[filename:tile].webp", z1TopStrip.last())

        // Verify strip at startTileY=2 (y=2400..4799) includes Row A overhanging zones with negative Y repage
        val z1MidStrip = computer.buildStripMagickArgs(
            zoom = 1,
            startTileY = 2,
            tileCountY = 2,
            sourceDir = sourceDir,
            outputTilesDir = outputDir,
        )
        assertTrue(z1MidStrip.contains("/tmp/tiles/zone-tiles/a1.jpg"))
        assertTrue(z1MidStrip.contains("/tmp/tiles/zone-tiles/b1.jpg"))
        assertTrue(z1MidStrip.any { it.startsWith("+") && it.contains("-") })
    }

    @Test
    fun `isGitLfsPointer detects LFS pointer files and ignores WebP binaries`() {
        val tempDir = Files.createTempDirectory("lfs-pointer-test").toFile()
        try {
            val pointerFile = File(tempDir, "pointer.webp").apply {
                writeText(
                    "version https://git-lfs.github.com/spec/v1\n" +
                        "oid sha256:0000000000000000000000000000000000000000000000000000000000000000\n" +
                        "size 10377610\n"
                )
            }
            val webpFile = File(tempDir, "real.webp").apply {
                writeBytes("RIFF\u0000\u0000\u0000\u0000WEBPVP8L".toByteArray(Charsets.ISO_8859_1))
            }

            assertTrue(isGitLfsPointer(pointerFile))
            assertFalse(isGitLfsPointer(webpFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
