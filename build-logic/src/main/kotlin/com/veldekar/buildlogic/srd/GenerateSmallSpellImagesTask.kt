package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.BaseGenerateSmallImagesTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.workers.WorkerExecutor
import javax.inject.Inject

/**
 * Generates resized `*-small.webp` images for the spells list and spell detail headers
 * from the spell images referenced in `spells.json` and `spells-ai.json`.
 */
abstract class GenerateSmallSpellImagesTask @Inject constructor(
    workerExecutor: WorkerExecutor
) : BaseGenerateSmallImagesTask(workerExecutor) {

    @get:InputFile
    abstract val spellsJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val spellsAiJson: RegularFileProperty

    @get:Internal
    override val sourceLabel: String = "spell image"

    override fun resolveImagePaths(): List<String> {
        val spells = SrdJsonReader.loadSpells(spellsJson.get().asFile, spellsAiJson.orNull?.asFile)
        return spells.mapNotNull { it.image?.takeIf(String::isNotEmpty) }
    }
}
