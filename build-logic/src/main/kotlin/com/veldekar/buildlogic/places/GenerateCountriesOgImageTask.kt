package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.image.findMagickPath
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import javax.inject.Inject

/**
 * Generates a 1200x630 WebP montage (`countries-preview.webp`) of all country flags
 * for the `/places` OpenGraph preview image.
 *
 * Outputs under `<outputDir>/public/images/countries-preview.webp` so `<outputDir>` can be registered
 * directly as a Kobweb `jsMain` resources source directory.
 *
 * Note: ImageMagick delegates SVG rasterization to Inkscape when `inkscape` is on `PATH`.
 * On macOS, running this task inside a sandboxed environment (such as an AI coding agent shell)
 * may log benign warnings from LaunchServices when spawning the Homebrew Cask `Inkscape.app` binary:
 * `sandbox_extension_issue_file_to_process failed for .../Inkscape.app: 1 (Operation not permitted)`
 * These warnings are harmless and safe to ignore; Inkscape still rasterizes the SVGs normally.
 *
 * Do not prefix flag inputs with `MSVG:` to force ImageMagick's built-in SVG renderer, as `MSVG`
 * misrenders affine `matrix(...)`/`rotate(...)` transforms and miter limits on 4 country flags:
 * - Freeburg (`freeburg.svg`): crimson diamond disappears completely, leaving a blank white flag.
 * - Jori-Vaduk (`jori-vaduk.svg`): 2 of the 4 stars disappear and the other 2 are clipped at the top edge.
 * - Nirten (`nirten.svg`): most of the transformed `<ellipse>` wheat grains disappear.
 * - Thadar-Mok (`thadar-mok.svg`): acute miter join produces a black spike on the top-right shield corner.
 */
abstract class GenerateCountriesOgImageTask @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {

    @get:InputFile
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:InputDirectory
    abstract val flagsDir: DirectoryProperty

    @get:Input
    abstract val quality: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        quality.convention(DEFAULT_WEBP_QUALITY)
    }

    @TaskAction
    fun generate() {
        val flagsDirFile = flagsDir.get().asFile
        check(flagsDirFile.exists() && flagsDirFile.isDirectory) {
            "Flags directory does not exist: ${flagsDirFile.absolutePath}"
        }

        val publicOutputRoot = outputDir.get().dir("public").asFile
        if (publicOutputRoot.exists()) {
            publicOutputRoot.deleteRecursively()
        }
        val imagesOutputDir = File(publicOutputRoot, "images")
        imagesOutputDir.mkdirs()

        val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(
            veldekarGeoJsonFile.get().asFile.readText()
        )

        val sortedFeatures = featureCollection.features
            .filter { it.stringProperty("category") == "country" }
            .sortedBy { feature ->
                val flag = checkNotNull(feature.stringProperty("flag")) {
                    "Country feature '${feature.id}' is missing 'flag' property"
                }
                flag.lowercase(Locale.ROOT)
            }

        val flagFiles = sortedFeatures.map { feature ->
            val name = feature.stringProperty("name") ?: feature.id.orEmpty()
            val fileName = checkNotNull(feature.stringProperty("flag")) {
                "Country '$name' is missing 'flag' property"
            }
            val file = File(flagsDirFile, fileName)
            check(file.exists()) {
                "Flag SVG not found for $name: ${file.absolutePath}"
            }
            file
        }

        val magickPath = findMagickPath()
        val tempMontageFile = File(imagesOutputDir, "countries-montage-temp.png")
        val outputFile = File(imagesOutputDir, OUTPUT_FILE_NAME)

        val montageArgs = buildList {
            add("montage")
            add("-background")
            add(BACKGROUND_COLOR)
            addAll(flagFiles.map { it.absolutePath })
            add("-tile")
            add(GRID_TILE)
            add("-geometry")
            add(CELL_GEOMETRY)
            add("-border")
            add("1")
            add("-bordercolor")
            add(BORDER_COLOR)
            add(tempMontageFile.absolutePath)
        }

        execMagick(magickPath, montageArgs)

        val extentArgs = buildExtentMagickArgs(
            tempMontageFile = tempMontageFile,
            outputFile = outputFile,
            quality = quality.get(),
        )

        execMagick(magickPath, extentArgs)

        tempMontageFile.delete()
        logger.lifecycle("Generated countries OpenGraph montage at ${outputFile.absolutePath}")
    }

    private fun execMagick(magickPath: String, magickArgs: List<String>) {
        val stderrBuffer = ByteArrayOutputStream()
        val result = execOperations.exec {
            executable = magickPath
            args = magickArgs
            errorOutput = stderrBuffer
            isIgnoreExitValue = true
        }
        val filteredStderr = stderrBuffer
            .toString(Charsets.UTF_8)
            .lineSequence()
            .filterNot { it.startsWith(SANDBOX_EXTENSION_WARNING_PREFIX) }
            .joinToString(System.lineSeparator())
            .trim()
        if (filteredStderr.isNotEmpty()) {
            logger.warn(filteredStderr)
        }
        result.assertNormalExitValue()
    }

    companion object {
        private const val OUTPUT_FILE_NAME = "countries-preview.webp"
        private const val OG_WIDTH = 1200
        private const val OG_HEIGHT = 630
        private const val GRID_TILE = "5x6"
        private const val CELL_GEOMETRY = "208x95+14+4"
        private const val BACKGROUND_COLOR = "#13171F"
        private const val BORDER_COLOR = "#4b5563"
        private const val DEFAULT_WEBP_QUALITY = 85
        private const val SANDBOX_EXTENSION_WARNING_PREFIX =
            "sandbox_extension_issue_file_to_process failed for "

        internal fun buildExtentMagickArgs(
            tempMontageFile: File,
            outputFile: File,
            quality: Int,
        ): List<String> {
            return listOf(
                tempMontageFile.absolutePath,
                "-strip",
                "-gravity",
                "center",
                "-background",
                BACKGROUND_COLOR,
                "-extent",
                "${OG_WIDTH}x${OG_HEIGHT}",
                "-quality",
                "$quality",
                outputFile.absolutePath,
            )
        }
    }
}
