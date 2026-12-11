package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.ImageDimension
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GenerateSrdDataTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val spellsJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val spellsAiJson: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val srdSpellsJson: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val abilityScoresJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dimensionsJson: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val imageDimensions = dimensionsJson.orNull?.asFile?.inputStream()?.use { stream ->
            Json.decodeFromStream<Map<String, ImageDimension>>(stream)
        } ?: emptyMap()

        val spells = SrdJsonReader.loadSpells(spellsJson.get().asFile, spellsAiJson.orNull?.asFile)
        val srdSpellsMap = SrdJsonReader.loadSrdSpells(srdSpellsJson.get().asFile)
        val abilityScoresMap = SrdJsonReader.loadAbilityScores(abilityScoresJson.get().asFile)

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        SrdDataGenerator.generate(
            spells = spells,
            srdSpellsMap = srdSpellsMap,
            abilityScoresMap = abilityScoresMap,
            outputDir = outDir,
            imageDimensions = imageDimensions,
        )
    }
}
