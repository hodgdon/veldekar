package com.veldekar.buildlogic.log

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
        val assetPaths = extractAssetPaths(jsonText, aiJsonText)

        val additionalDirs = additionalAssetDirectories.files
        val missingAssets = assetPaths.filter { assetPath ->
            val inMain = File(assetsDirFile, assetPath).exists()
            val inAdditional = additionalDirs.any { File(it, assetPath).exists() }
            !inMain && !inAdditional
        }.sorted()

        if (missingAssets.isNotEmpty()) {
            val searchedLocations = listOf(assetsDirFile.absolutePath) + additionalDirs.map { it.absolutePath }
            val errorMessage = missingAssets.joinToString(
                prefix = "The following asset files are referenced in log.json but not found in any of $searchedLocations:\n",
                separator = "\n",
            ) { assetPath -> "  - $assetPath" }
            throw IllegalStateException(errorMessage)
        }

        logger.info("All ${assetPaths.size} referenced assets are present")
    }
}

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

    return jsonLog.sessions.flatMap { session ->
        val ogImages = listOfNotNull(session.ogImage)
        val sessionImages = session.images.flatMap { image ->
            listOfNotNull(image.image, image.linkImage, image.video)
        }
        val additionalImages = session.additionalImages.map { it.image }
        val veldekarDayImages = session.days.mapNotNull { day -> day.cardImage?.src }
        ogImages + sessionImages + additionalImages + veldekarDayImages
    }.toSet()
}
