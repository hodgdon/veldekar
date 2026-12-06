package com.veldekar.buildlogic.srd

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

abstract class GenerateSrdMarkdownTask : DefaultTask() {
    @get:InputFile
    abstract val spellsJson: RegularFileProperty

    @get:InputFile
    abstract val srdSpellsJson: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val spells = SrdJsonReader.loadSpells(spellsJson.get().asFile)
        val srdSpells = SrdJsonReader.loadSrdSpells(srdSpellsJson.get().asFile)

        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()

        // Create a 'components' subdirectory to ensure Kobweb doesn't route them as pages
        val componentsDir = File(outDir, "components/srd/spells")
        componentsDir.mkdirs()

        spells.forEach { spell ->
            val srdSpell = srdSpells[spell.index] ?: return@forEach
            val content = SrdMarkdownGenerator.generateSpellMarkdown(srdSpell)
            val fileName = "${srdSpell.index.toCamelCase()}Description.md"
            File(componentsDir, fileName).writeText(content)
        }
    }

    private fun String.capitalize() = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    private fun String.toCamelCase() = split("-").joinToString("") { it.capitalize() }
}
