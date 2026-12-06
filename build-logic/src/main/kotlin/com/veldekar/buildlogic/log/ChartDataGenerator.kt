package com.veldekar.buildlogic.log

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.veldekar.buildlogic.calendar.RealWorldSeason
import com.veldekar.buildlogic.calendar.SeasonYear
import com.veldekar.buildlogic.calendar.seasonYear
import com.veldekar.buildlogic.image.findMagickPath
import org.jetbrains.letsPlot.Stat
import org.jetbrains.letsPlot.export.ggsave
import org.jetbrains.letsPlot.geom.geomBar
import org.jetbrains.letsPlot.geom.geomTile
import org.jetbrains.letsPlot.ggsize
import org.jetbrains.letsPlot.intern.Plot
import org.jetbrains.letsPlot.letsPlot
import org.jetbrains.letsPlot.scale.scaleFillGradientN
import org.jetbrains.letsPlot.scale.scaleXDiscrete
import org.jetbrains.letsPlot.scale.scaleYDiscrete
import org.jetbrains.letsPlot.themes.elementText
import org.jetbrains.letsPlot.themes.flavorDarcula
import org.jetbrains.letsPlot.themes.theme
import java.io.File

/**
 * Generates Kotlin code and OpenGraph preview images for session charts.
 */
class ChartDataGenerator {

    /**
     * Generates Kotlin code for ChartResources.
     */
    fun generateKotlinCode(jsonLog: JsonLog, outputDir: File) {
        val fileSpec = generateChartResourcesFileSpec(jsonLog)
        fileSpec.writeTo(outputDir)
    }

    /**
     * Generates WebP images for the charts to be used as Open Graph preview images.
     */
    fun generateImages(jsonLog: JsonLog, outputDir: File) {
        val sessionsPerSeason = jsonLog.sessions
            .groupBy { it.date.seasonYear() }
            .mapValues { (_, v) -> v.size }

        val minYear = sessionsPerSeason.keys.minOfOrNull { it.year } ?: 2020
        val maxYear = sessionsPerSeason.keys.maxOfOrNull { it.year } ?: 2020

        val allSeasonYears = (minYear..maxYear).flatMap { year ->
            listOf(
                RealWorldSeason.WINTER,
                RealWorldSeason.SPRING,
                RealWorldSeason.SUMMER,
                RealWorldSeason.FALL,
            ).map { season -> SeasonYear(season, year) }
        }

        val lastNonZeroIndex = allSeasonYears.indexOfLast { sessionsPerSeason.getOrDefault(it, 0) > 0 }.coerceAtLeast(0)
        val validSeasonYears = allSeasonYears.take(lastNonZeroIndex + 1)

        val data = mapOf(
            "Season" to validSeasonYears.map { sy ->
                val seasonStr = when (sy.season) {
                    RealWorldSeason.WINTER -> "Winter"
                    RealWorldSeason.SPRING -> "Spring"
                    RealWorldSeason.SUMMER -> "Summer"
                    RealWorldSeason.FALL -> "Fall"
                }
                "$seasonStr ${sy.year % 100}"
            },
            "Sessions" to validSeasonYears.map { sessionsPerSeason.getOrDefault(it, 0) }
        )

        val barPlot = letsPlot(data) { x = "Season"; y = "Sessions" } +
            geomBar(stat = Stat.identity, fill = "#3b82f6") +
            theme(
                text = elementText(size = 24),
                axisTextX = elementText(angle = 45.0, hjust = 1.0, size = 20),
                axisTextY = elementText(size = 20)
            ) +
            flavorDarcula() +
            ggsize(1200, 630)

        val magickPath = findMagickPath()
        exportPlotAsWebp(
            plot = barPlot,
            outputDir = outputDir,
            outputFileName = "session-chart-preview.webp",
            magickPath = magickPath,
        )
        val heatmapData = mapOf(
            "Year" to validSeasonYears.map { it.year.toString() },
            "Season" to validSeasonYears.map {
                when (it.season) {
                    RealWorldSeason.WINTER -> "Winter"
                    RealWorldSeason.SPRING -> "Spring"
                    RealWorldSeason.SUMMER -> "Summer"
                    RealWorldSeason.FALL -> "Fall"
                }
            },
            "Sessions" to validSeasonYears.map { sessionsPerSeason.getOrDefault(it, 0) }
        )

        val orderedYears = (minYear..maxYear).map { it.toString() }.reversed()
        val orderedSeasons = listOf("Winter", "Spring", "Summer", "Fall")

        val heatmapPlot = letsPlot(heatmapData) { x = "Season"; y = "Year"; fill = "Sessions" } +
            geomTile() +
            scaleFillGradientN(colors = listOf("#303030", "#dc2626", "#fef08a")) +
            scaleXDiscrete(limits = orderedSeasons) +
            scaleYDiscrete(limits = orderedYears) +
            theme(
                text = elementText(size = 24),
                axisText = elementText(size = 20),
                legendText = elementText(size = 20),
                legendTitle = elementText(size = 22)
            ) +
            flavorDarcula() +
            ggsize(1200, 630)

        exportPlotAsWebp(
            plot = heatmapPlot,
            outputDir = outputDir,
            outputFileName = "session-heatmap-preview.webp",
            magickPath = magickPath,
        )
    }

    private fun exportPlotAsWebp(
        plot: Plot,
        outputDir: File,
        outputFileName: String,
        magickPath: String,
    ) {
        val tempPngFile = File(outputDir, "${outputFileName.removeSuffix(".webp")}-temp.png")
        if (tempPngFile.exists()) tempPngFile.delete()
        ggsave(
            plot,
            tempPngFile.name,
            scale = 1.0,
            path = outputDir.absolutePath,
        )

        val outputFile = File(outputDir, outputFileName)
        if (outputFile.exists()) outputFile.delete()
        val process = ProcessBuilder(
            buildWebpConvertCommand(
                magickPath = magickPath,
                tempPngFile = tempPngFile,
                outputFile = outputFile,
            )
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText().trim() }
        val exitCode = process.waitFor()
        tempPngFile.delete()
        check(exitCode == 0) {
            "Failed to convert ${tempPngFile.name} to $outputFileName (exit $exitCode): $output"
        }
    }

    companion object {
        private const val DEFAULT_WEBP_QUALITY = 85

        internal fun buildWebpConvertCommand(
            magickPath: String,
            tempPngFile: File,
            outputFile: File,
        ): List<String> {
            return listOf(
                magickPath,
                tempPngFile.absolutePath,
                "-strip",
                "-quality",
                "$DEFAULT_WEBP_QUALITY",
                outputFile.absolutePath,
            )
        }
    }

    private fun generateChartResourcesFileSpec(jsonLog: JsonLog): FileSpec {
        val packageName = "com.veldekar.charts"

        val sessionYearDataClass = TypeSpec.classBuilder("SessionYearData")
            .addModifiers(KModifier.DATA)
            .primaryConstructor(
                FunSpec.constructorBuilder()
                    .addParameter("year", Int::class)
                    .addParameter("winter", Int::class)
                    .addParameter("spring", Int::class)
                    .addParameter("summer", Int::class)
                    .addParameter("fall", Int::class)
                    .build()
            )
            .addProperty(PropertySpec.builder("year", Int::class).initializer("year").build())
            .addProperty(PropertySpec.builder("winter", Int::class).initializer("winter").build())
            .addProperty(PropertySpec.builder("spring", Int::class).initializer("spring").build())
            .addProperty(PropertySpec.builder("summer", Int::class).initializer("summer").build())
            .addProperty(PropertySpec.builder("fall", Int::class).initializer("fall").build())
            .addProperty(
                PropertySpec.builder("total", Int::class)
                    .getter(FunSpec.getterBuilder().addStatement("return winter + spring + summer + fall").build())
                    .build()
            )
            .build()

        val sessionYearDataClassName = ClassName(packageName, "SessionYearData")

        val sessionsPerSeason = jsonLog.sessions
            .groupBy { it.date.seasonYear() }
            .mapValues { (_, v) -> v.size }

        val minYear = sessionsPerSeason.keys.minOfOrNull { it.year } ?: 2020
        val maxYear = sessionsPerSeason.keys.maxOfOrNull { it.year } ?: 2020

        val listCodeBlock = CodeBlock.builder()
            .addStatement("return listOf(")
            .indent()

        for (year in minYear..maxYear) {
            val winter = sessionsPerSeason[SeasonYear(RealWorldSeason.WINTER, year)] ?: 0
            val spring = sessionsPerSeason[SeasonYear(RealWorldSeason.SPRING, year)] ?: 0
            val summer = sessionsPerSeason[SeasonYear(RealWorldSeason.SUMMER, year)] ?: 0
            val fall = sessionsPerSeason[SeasonYear(RealWorldSeason.FALL, year)] ?: 0

            listCodeBlock.addStatement(
                "%T(%L, %L, %L, %L, %L),",
                sessionYearDataClassName,
                year,
                winter,
                spring,
                summer,
                fall
            )
        }

        listCodeBlock.unindent().addStatement(")")

        val listClassName = ClassName("kotlin.collections", "List")
        val parameterizedList = listClassName.parameterizedBy(sessionYearDataClassName)

        val sessionsByYearFun = FunSpec.builder("sessionsByYear")
            .returns(parameterizedList)
            .addCode(listCodeBlock.build())
            .build()

        val chartResourcesObject = TypeSpec.objectBuilder("ChartResources")
            .addFunction(sessionsByYearFun)
            .build()

        return FileSpec.builder(packageName, "ChartResources").indent("    ")
            .addFileComment("Generated by ChartDataGenerator. Do not edit manually.")
            .addType(sessionYearDataClass)
            .addType(chartResourcesObject)
            .build()
    }
}
