package com.veldekar.buildlogic.log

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
import java.io.File

abstract class GenerateLogMarkdownTask : DefaultTask() {
    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val outputDirFile = outputDir.get().asFile
        outputDirFile.mkdirs()

        val generated = LogToMarkdownConverter().convert(jsonText, aiJsonText)
        for ((filename, content) in generated) {
            val outputFile = File(outputDirFile, filename)
            outputFile.parentFile.mkdirs()
            if (outputFile.exists()) {
                outputFile.writeText(content)
            } else {
                outputFile.createNewFile()
                outputFile.writeText(content)
            }
            logger.info("Generated $filename")
        }
    }
}

abstract class GenerateSessionListComposableTask : DefaultTask() {
    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:InputFile
    abstract val imagesJsonFile: RegularFileProperty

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

        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val imagesJsonText = imagesJsonFile.get().asFile.readText()
        val jsonReader = LogJsonReader()
        val jsonLog = jsonReader.parseLogText(jsonText, aiJsonText)
        val imagesMetadata = jsonReader.parseImages(imagesJsonText)

        val outputDirFile = outputDir.get().asFile

        SessionListComposableGenerator().generate(jsonLog, imagesMetadata, outputDirFile, imageDimensions)
        logger.info("Generated SessionListLinks.kt")
    }
}

abstract class GenerateSessionPagesTask : DefaultTask() {
    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:InputFile
    abstract val imagesJsonFile: RegularFileProperty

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

        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val imagesJsonText = imagesJsonFile.get().asFile.readText()
        val jsonReader = LogJsonReader()
        val jsonLog = jsonReader.parseLogText(jsonText, aiJsonText)
        val imagesMetadata = jsonReader.parseImages(imagesJsonText)

        val outputDirFile = outputDir.get().asFile

        SessionPageComposableGenerator().generate(jsonLog, imagesMetadata, outputDirFile, imageDimensions)
        logger.info("Generated Session Pages and All Log Page")
    }
}

@CacheableTask
abstract class GenerateFullChronicleMarkdownTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val imagesJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val publicDir = outputDir.get().dir("public").asFile
        publicDir.mkdirs()
        val markdown = LogToMarkdownConverter().convertFullChronicle(
            jsonText = inputFile.get().asFile.readText(),
            imagesJsonText = imagesJsonFile.get().asFile.readText(),
        )
        File(publicDir, "log.md").writeText(markdown)
        logger.info("Generated public log.md")
    }
}

abstract class GenerateChartCodeTask : DefaultTask() {
    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val imageOutputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val jsonReader = LogJsonReader()
        val jsonLog = jsonReader.parseLogText(jsonText, aiJsonText)

        val outputDirFile = outputDir.get().asFile
        outputDirFile.mkdirs()

        val publicDirFile = imageOutputDir.get().dir("public").asFile
        if (publicDirFile.exists()) {
            publicDirFile.deleteRecursively()
        }
        val imageDirFile = File(publicDirFile, "images")
        imageDirFile.mkdirs()

        val generator = ChartDataGenerator()
        generator.generateKotlinCode(jsonLog, outputDirFile)
        generator.generateImages(jsonLog, imageDirFile)
        logger.lifecycle("Generated chart Kotlin code and images in $outputDirFile and $imageDirFile")
    }
}

abstract class GenerateBookmarksTask : DefaultTask() {
    @get:InputFile
    abstract val bookmarksJsonFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val jsonText = bookmarksJsonFile.get().asFile.readText()
        val jsonReader = LogJsonReader()
        val categories = jsonReader.parseBookmarks(jsonText)

        val outputDirFile = outputDir.get().asFile

        BookmarkGenerator().generate(categories, outputDirFile)
        logger.info("Generated TimelineData.kt")
    }
}
