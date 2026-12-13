package com.veldekar.buildlogic.srd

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
import java.io.File

internal const val REQUIRED_SPELL_IMAGE_WIDTH = 1200
internal const val REQUIRED_SPELL_IMAGE_HEIGHT = 630

abstract class ValidateSrdAssetsTask : DefaultTask() {
    @get:InputFile
    abstract val spellsJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val spellsAiJson: RegularFileProperty

    @get:InputDirectory
    abstract val assetsDir: DirectoryProperty

    @get:InputFiles
    @get:Optional
    abstract val additionalAssetDirectories: ConfigurableFileCollection

    @TaskAction
    fun validate() {
        val assetsDirFile = assetsDir.get().asFile
        check(assetsDirFile.exists()) {
            "Assets directory does not exist: ${assetsDirFile.absolutePath}\n" +
                "Configure the 'assetsDir' property in the 'srd' extension."
        }

        val count = validateSrdAssets(
            spellsFile = spellsJson.get().asFile,
            spellsAiFile = spellsAiJson.orNull?.asFile?.takeIf(File::exists),
            assetsDirFile = assetsDirFile,
            additionalDirs = additionalAssetDirectories.files,
        )
        logger.info("All $count referenced spell assets are present and valid")
    }
}

internal fun validateSrdAssets(
    spellsFile: File,
    spellsAiFile: File? = null,
    assetsDirFile: File,
    additionalDirs: Collection<File> = emptyList(),
): Int {
    val spells = SrdJsonReader.loadSpells(spellsFile, spellsAiFile)

    val spellsMissingImage = spells.filter { spell -> spell.image.isNullOrBlank() }.map { it.index }
    check(spellsMissingImage.isEmpty()) {
        spellsMissingImage.joinToString(
            prefix = "The following spells in spells.json / spells-ai.json are missing a non-blank 'image':\n",
            separator = "\n",
        ) { index -> "  - $index" }
    }

    val assetPaths = spells.flatMap { spell ->
        val primary = listOfNotNull(spell.image?.takeIf(String::isNotBlank))
        val additional = spell.additionalImages.map { it.image }
        primary + additional
    }.toSet()

    val missingAssets = assetPaths.filter { assetPath ->
        resolveSrdAssetFile(assetPath, assetsDirFile, additionalDirs) == null
    }.sorted()

    check(missingAssets.isEmpty()) {
        val searchedLocations = listOf(assetsDirFile.absolutePath) + additionalDirs.map { it.absolutePath }
        missingAssets.joinToString(
            prefix = "The following spell asset files are referenced in spells.json / spells-ai.json " +
                "but not found in any of $searchedLocations:\n",
            separator = "\n",
        ) { assetPath -> "  - $assetPath" }
    }

    val dimensionViolations = spells.mapNotNull { spell ->
        val image = requireNotNull(spell.image)
        val file = requireNotNull(resolveSrdAssetFile(image, assetsDirFile, additionalDirs))
        val dim = readImageDimensions(file)
        when {
            dim == null ->
                "  - ${spell.index}: $image (unable to read image dimensions; " +
                    "expected ${REQUIRED_SPELL_IMAGE_WIDTH}x$REQUIRED_SPELL_IMAGE_HEIGHT)"

            dim.width != REQUIRED_SPELL_IMAGE_WIDTH || dim.height != REQUIRED_SPELL_IMAGE_HEIGHT ->
                "  - ${spell.index}: $image is ${dim.width}x${dim.height} " +
                    "(expected ${REQUIRED_SPELL_IMAGE_WIDTH}x$REQUIRED_SPELL_IMAGE_HEIGHT)"

            else -> null
        }
    }

    check(dimensionViolations.isEmpty()) {
        "The following spell image assets do not match the required " +
            "${REQUIRED_SPELL_IMAGE_WIDTH}x$REQUIRED_SPELL_IMAGE_HEIGHT dimensions:\n" +
            dimensionViolations.joinToString("\n")
    }

    return assetPaths.size
}

private fun resolveSrdAssetFile(assetPath: String, assetsDirFile: File, additionalDirs: Collection<File>): File? {
    val inMain = File(assetsDirFile, assetPath)
    if (inMain.exists()) return inMain
    return additionalDirs.firstNotNullOfOrNull { dir -> File(dir, assetPath).takeIf(File::exists) }
}
