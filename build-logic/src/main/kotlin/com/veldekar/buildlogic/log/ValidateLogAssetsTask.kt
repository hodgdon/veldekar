package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.image.readImageDimensions
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.intellij.lang.annotations.Language
import java.io.File

internal const val REQUIRED_OG_IMAGE_WIDTH = 1200
internal const val REQUIRED_OG_IMAGE_HEIGHT = 630

abstract class ValidateLogAssetsTask : DefaultTask() {
    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:InputDirectory
    abstract val assetsDir: DirectoryProperty

    @get:InputFiles
    @get:Optional
    abstract val additionalAssetDirectories: ConfigurableFileCollection

    @TaskAction
    fun validate() {
        val assetsDirFile = assetsDir.get().asFile

        if (!assetsDirFile.exists()) {
            throw IllegalStateException(
                "Assets directory does not exist: ${assetsDirFile.absolutePath}\n" +
                    "Configure the 'assetsDir' property in the 'log' extension."
            )
        }

        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val assetCount = validateLogAssets(jsonText, aiJsonText, assetsDirFile, additionalAssetDirectories.files)

        logger.info("All $assetCount referenced assets are present and valid")
    }
}

internal fun validateLogAssets(
    @Language("JSON") jsonText: String,
    @Language("JSON") aiJsonText: String? = null,
    assetsDirFile: File,
    additionalDirs: Collection<File> = emptyList(),
): Int {
    val jsonReader = LogJsonReader()
    val jsonLog = try {
        jsonReader.parseLogText(jsonText, aiJsonText)
    } catch (e: Exception) {
        throw IllegalStateException("Failed to parse log.json: ${e.message}", e)
    }

    val assetPaths = collectAssetPaths(jsonLog)
    val missingAssets = assetPaths.filter { assetPath ->
        resolveAssetFile(assetPath, assetsDirFile, additionalDirs) == null
    }.sorted()

    check(missingAssets.isEmpty()) {
        val searchedLocations = listOf(assetsDirFile.absolutePath) + additionalDirs.map { it.absolutePath }
        missingAssets.joinToString(
            prefix = "The following asset files are referenced in log.json but not found in any of $searchedLocations:\n",
            separator = "\n",
        ) { assetPath -> "  - $assetPath" }
    }

    val ogDimensionViolations = jsonLog.sessions.mapNotNull { session ->
        val ogImage = session.ogImage?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        val file = requireNotNull(resolveAssetFile(ogImage, assetsDirFile, additionalDirs))
        val dim = readImageDimensions(file)
        when {
            dim == null ->
                "  - ${session.date}: $ogImage (unable to read image dimensions; " +
                    "expected ${REQUIRED_OG_IMAGE_WIDTH}x$REQUIRED_OG_IMAGE_HEIGHT)"

            dim.width != REQUIRED_OG_IMAGE_WIDTH || dim.height != REQUIRED_OG_IMAGE_HEIGHT ->
                "  - ${session.date}: $ogImage is ${dim.width}x${dim.height} " +
                    "(expected ${REQUIRED_OG_IMAGE_WIDTH}x$REQUIRED_OG_IMAGE_HEIGHT)"

            else -> null
        }
    }

    check(ogDimensionViolations.isEmpty()) {
        "The following session ogImage assets do not match the required " +
            "${REQUIRED_OG_IMAGE_WIDTH}x$REQUIRED_OG_IMAGE_HEIGHT dimensions:\n" +
            ogDimensionViolations.joinToString("\n")
    }

    return assetPaths.size
}

private fun resolveAssetFile(assetPath: String, assetsDirFile: File, additionalDirs: Collection<File>): File? {
    val inMain = File(assetsDirFile, assetPath)
    if (inMain.exists()) return inMain
    return additionalDirs.firstNotNullOfOrNull { dir -> File(dir, assetPath).takeIf(File::exists) }
}

private fun collectAssetPaths(jsonLog: JsonLog): Set<String> =
    jsonLog.sessions.flatMap { session ->
        val ogImages = listOfNotNull(session.ogImage)
        val sessionImages = session.images.flatMap { image ->
            listOfNotNull(image.image, image.linkImage, image.video)
        }
        val additionalImages = session.additionalImages.map { it.image }
        val veldekarDayImages = session.days.mapNotNull { day -> day.cardImage?.src }
        @Suppress("CollectionConcatenationToBuildCollection")
        ogImages + sessionImages + additionalImages + veldekarDayImages
    }.toSet()

/**
 * Extracts all asset paths from the log.json file.
 * Looks for 'image', 'linkImage', 'video', 'ogImage', 'additionalImages[].image', and 'cardImage.src' properties.
 */
internal fun extractAssetPaths(@Language("JSON") jsonText: String, @Language("JSON") aiJsonText: String? = null): Set<String> {
    val jsonReader = LogJsonReader()
    val jsonLog = try {
        jsonReader.parseLogText(jsonText, aiJsonText)
    } catch (e: Exception) {
        throw IllegalStateException("Failed to parse log.json: ${e.message}", e)
    }

    return collectAssetPaths(jsonLog)
}
