package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.ImageDimension
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

abstract class GenerateSrdComposablesTask : DefaultTask() {
    @get:InputFile
    abstract val spellsJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val spellsAiJson: RegularFileProperty

    @get:InputFile
    abstract val srdSpellsJson: RegularFileProperty

    @get:InputFile
    abstract val abilityScoresJson: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val dimensionsJson: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val imageDimensions = dimensionsJson.orNull?.asFile?.inputStream()?.use {
            Json.decodeFromStream<Map<String, ImageDimension>>(it)
        } ?: emptyMap()

        val spells = SrdJsonReader.loadSpells(spellsJson.get().asFile, spellsAiJson.orNull?.asFile)
        val srdSpellsMap = SrdJsonReader.loadSrdSpells(srdSpellsJson.get().asFile)
        val abilityScoresMap = SrdJsonReader.loadAbilityScores(abilityScoresJson.get().asFile)

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        SrdComposableGenerator.generateSharedComponentsSpec().writeTo(outDir)

        spells.forEach { spell ->
            val srdSpell = srdSpellsMap[spell.index] ?: return@forEach

            val metadataSpec = SrdComposableGenerator.createSpellMetadataSpec(srdSpell, abilityScoresMap)
            metadataSpec.writeTo(outDir)

            val spec = SrdComposableGenerator.createSpellPageSpec(spell, srdSpell, imageDimensions)
            spec.writeTo(outDir)
        }

        SrdComposableGenerator.createSpellsListPageSpec(spells, srdSpellsMap, imageDimensions).writeTo(outDir)
    }
}
