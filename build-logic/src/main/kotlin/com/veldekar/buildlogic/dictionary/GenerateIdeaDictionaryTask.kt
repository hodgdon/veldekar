package com.veldekar.buildlogic.dictionary

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GenerateIdeaDictionaryTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val canonicalSpellingsCsvFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val godsJsonFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val guildsJsonFile: RegularFileProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val targetFile = outputFile.get().asFile
        IdeaDictionaryGenerator.generate(
            canonicalSpellingsCsvFile = canonicalSpellingsCsvFile.get().asFile,
            veldekarGeoJsonFile = veldekarGeoJsonFile.get().asFile,
            godsJsonFile = godsJsonFile.get().asFile,
            guildsJsonFile = guildsJsonFile.get().asFile,
            outputFile = targetFile,
        )
        logger.info("Generated IntelliJ custom dictionary at ${targetFile.absolutePath}")
    }
}
