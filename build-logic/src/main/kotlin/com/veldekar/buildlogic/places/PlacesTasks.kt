package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.image.ImageDimension
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

abstract class GenerateCountriesTask : DefaultTask() {
    @get:InputFile
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:InputDirectory
    abstract val flagsDir: DirectoryProperty

    @get:InputFile
    abstract val dimensionsJson: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val imageDimensions = dimensionsJson.get().asFile.inputStream().use { stream ->
            Json.decodeFromStream<Map<String, ImageDimension>>(stream)
        }.mapValues { (_, dim) -> dim.width to dim.height }

        val countriesFile = veldekarGeoJsonFile.get().asFile
        val flagsDirFile = flagsDir.get().asFile
        val outputDirFile = outputDir.get().asFile
        outputDirFile.mkdirs()

        CountryDataGenerator().generate(countriesFile, flagsDirFile, imageDimensions, outputDirFile)
        logger.info("Generated CountryData.kt")
    }
}

abstract class GenerateCountriesJsTask : DefaultTask() {
    @get:InputFile
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicLeafletDir = outputDir.get().dir("public/leaflet").asFile
        if (publicLeafletDir.exists()) {
            publicLeafletDir.deleteRecursively()
        }
        publicLeafletDir.mkdirs()

        CountryDataGenerator().generateLeafletCountriesJs(
            countriesGeoJsonFile = veldekarGeoJsonFile.get().asFile,
            outputFile = File(publicLeafletDir, "countries.js")
        )
        logger.info("Generated public/leaflet/countries.js")
    }
}

abstract class GenerateMapLabelsSvgTask : DefaultTask() {
    @get:InputFile
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicDir = outputDir.get().dir("public").asFile
        if (publicDir.exists()) {
            publicDir.deleteRecursively()
        }
        publicDir.mkdirs()
        MapLabelsSvgGenerator().generate(
            geoJsonFile = veldekarGeoJsonFile.get().asFile,
            outputSvgFile = File(publicDir, "veldekar-labels.svg"),
        )
        logger.info("Generated veldekar-labels.svg")
    }
}

@CacheableTask
abstract class GeneratePlacesMarkdownTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val veldekarGeoJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicDir = outputDir.get().dir("public").asFile
        CountryDataGenerator().generatePlacesMarkdown(
            countriesGeoJsonFile = veldekarGeoJsonFile.asFile.get(),
            outputFile = File(publicDir, "places.md"),
        )
        logger.info("Generated public places.md")
    }
}
