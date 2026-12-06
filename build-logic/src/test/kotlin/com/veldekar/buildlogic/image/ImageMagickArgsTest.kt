package com.veldekar.buildlogic.image

import com.veldekar.buildlogic.log.ChartDataGenerator
import com.veldekar.buildlogic.places.GenerateCountriesOgImageTask
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class ImageMagickArgsTest {

    @Test
    fun `small image magick args auto-orient and strip metadata before resize`() {
        val args = buildSmallImageMagickArgs(
            sourceFile = File("/tmp/in/example.webp"),
            outputFile = File("/tmp/out/example-small.webp"),
            targetWidth = 520,
            quality = 80,
        )

        val autoOrientIndex = args.indexOf("-auto-orient")
        val stripIndex = args.indexOf("-strip")
        val resizeIndex = args.indexOf("-resize")
        val qualityIndex = args.indexOf("-quality")

        assertTrue(autoOrientIndex >= 0, "Expected -auto-orient in args: $args")
        assertTrue(stripIndex > autoOrientIndex, "Expected -strip after -auto-orient in args: $args")
        assertTrue(resizeIndex > stripIndex, "Expected -resize after -strip in args: $args")
        assertTrue(qualityIndex > stripIndex, "Expected -quality after -strip in args: $args")
    }

    @Test
    fun `countries OG image extent args strip metadata before quality`() {
        val args = GenerateCountriesOgImageTask.buildExtentMagickArgs(
            tempMontageFile = File("/tmp/countries-montage-temp.png"),
            outputFile = File("/tmp/countries-preview.webp"),
            quality = 85,
        )

        val stripIndex = args.indexOf("-strip")
        val qualityIndex = args.indexOf("-quality")

        assertTrue(stripIndex >= 0, "Expected -strip in args: $args")
        assertTrue(qualityIndex > stripIndex, "Expected -quality after -strip in args: $args")
    }

    @Test
    fun `chart preview webp convert command strips metadata before quality`() {
        val cmd = ChartDataGenerator.buildWebpConvertCommand(
            magickPath = "/opt/homebrew/bin/magick",
            tempPngFile = File("/tmp/chart-temp.png"),
            outputFile = File("/tmp/session-chart-preview.webp"),
        )

        val stripIndex = cmd.indexOf("-strip")
        val qualityIndex = cmd.indexOf("-quality")

        assertTrue(stripIndex >= 0, "Expected -strip in cmd: $cmd")
        assertTrue(qualityIndex > stripIndex, "Expected -quality after -strip in cmd: $cmd")
    }
}
