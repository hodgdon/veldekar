package com.veldekar.buildlogic.lore

import com.veldekar.buildlogic.dictionary.GenerateIdeaDictionaryTask
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class LorePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val extension = extensions.create("lore", LoreExtension::class.java).apply {
                historyJsonFile.convention(layout.projectDirectory.file("src/json/history.json"))
                godsJsonFile.convention(layout.projectDirectory.file("src/json/gods.json"))
                guildsJsonFile.convention(layout.projectDirectory.file("src/json/guilds.json"))
                veldekarGeoJsonFile.convention(layout.projectDirectory.file("src/json/veldekar.geojson"))
                canonicalSpellingsCsvFile.convention(layout.projectDirectory.file("../docs/canonical_spellings.csv"))
                ideaDictionaryOutputFile.convention(layout.projectDirectory.file("../.idea/dictionaries/veldekar.dic"))
                loreOutputDir.convention(layout.buildDirectory.dir("generated/loreData/kotlin"))
                lorePublicMarkdownOutputDir.convention(
                    layout.buildDirectory.dir("generated/lorePublicMarkdown/resources")
                )
            }

            val generateLoreDataTask = tasks.register<GenerateLoreDataTask>("generateLoreData") {
                historyJsonFile.convention(extension.historyJsonFile)
                godsJsonFile.convention(extension.godsJsonFile)
                guildsJsonFile.convention(extension.guildsJsonFile)
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.loreOutputDir)
            }

            val generateLorePublicMarkdownTask = tasks.register<GenerateLorePublicMarkdownTask>(
                "generateLorePublicMarkdown"
            ) {
                historyJsonFile.convention(extension.historyJsonFile)
                godsJsonFile.convention(extension.godsJsonFile)
                guildsJsonFile.convention(extension.guildsJsonFile)
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.lorePublicMarkdownOutputDir)
            }

            tasks.register<GenerateIdeaDictionaryTask>("generateIdeaDictionary") {
                canonicalSpellingsCsvFile.convention(extension.canonicalSpellingsCsvFile)
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                godsJsonFile.convention(extension.godsJsonFile)
                guildsJsonFile.convention(extension.guildsJsonFile)
                outputFile.convention(extension.ideaDictionaryOutputFile)
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.kotlin?.srcDir(generateLoreDataTask)
                jsMainSourceSet?.resources?.srcDir(generateLorePublicMarkdownTask.flatMap { task -> task.outputDir })
            }
        }
    }
}

abstract class LoreExtension {
    abstract val historyJsonFile: RegularFileProperty
    abstract val godsJsonFile: RegularFileProperty
    abstract val guildsJsonFile: RegularFileProperty
    abstract val veldekarGeoJsonFile: RegularFileProperty
    abstract val canonicalSpellingsCsvFile: RegularFileProperty
    abstract val ideaDictionaryOutputFile: RegularFileProperty
    abstract val loreOutputDir: DirectoryProperty
    abstract val lorePublicMarkdownOutputDir: DirectoryProperty
}

@CacheableTask
abstract class GenerateLoreDataTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val historyJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val godsJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val guildsJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val outDir = outputDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        LoreDataGenerator.generate(
            historyFile = historyJsonFile.asFile.get(),
            godsFile = godsJsonFile.asFile.get(),
            guildsFile = guildsJsonFile.asFile.get(),
            veldekarGeoJsonFile = veldekarGeoJsonFile.asFile.get(),
            outputDir = outDir,
        )

        logger.info("Generated LoreData.kt")
    }
}

@CacheableTask
abstract class GenerateLorePublicMarkdownTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val historyJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val godsJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val guildsJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicDir = outputDir.get().dir("public").asFile
        generatePublicLoreMarkdown(
            historyFile = historyJsonFile.asFile.get(),
            godsFile = godsJsonFile.asFile.get(),
            guildsFile = guildsJsonFile.asFile.get(),
            veldekarGeoJsonFile = veldekarGeoJsonFile.asFile.get(),
            outputDir = publicDir,
        )
        logger.info("Generated public history.md, gods.md, and guilds.md")
    }
}
