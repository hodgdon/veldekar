package com.veldekar.buildlogic.log

import com.varabyte.kobweb.gradle.core.extensions.KobwebBlock
import com.varabyte.kobwebx.gradle.markdown.MarkdownBlock
import com.veldekar.buildlogic.image.MeasureImageDimensionsTask
import com.veldekar.buildlogic.image.OptimizeSvgsTask
import com.veldekar.buildlogic.image.SvgPlugin
import com.veldekar.buildlogic.image.ValidateAssetNamesTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class LogPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val extension = extensions.create("log", LogExtension::class.java).apply {
                inputFile.convention(layout.projectDirectory.file("src/json/log.json"))
                logAiJsonFile.convention(layout.projectDirectory.file("src/json/log-ai.json"))
                imagesJsonFile.convention(layout.projectDirectory.file("src/json/images.json"))
                bookmarksJsonFile.convention(layout.projectDirectory.file("src/json/bookmarks.json"))
                outputDir.convention(layout.buildDirectory.dir("generated/generateLogMarkdown/markdown"))
                assetsDir.convention(layout.projectDirectory.dir("src/jsMain/resources/public"))
                imageDirectories.from(
                    layout.projectDirectory.dir("src/jsMain/resources/public/images"),
                    layout.projectDirectory.dir("src/jsMain/resources/public/ai")
                )
                composableOutputDir.convention(layout.buildDirectory.dir("generated/generateSessionListComposable/kotlin"))
                bookmarksOutputDir.convention(layout.buildDirectory.dir("generated/generateBookmarks/kotlin"))
                fullChronicleMarkdownOutputDir.convention(
                    layout.buildDirectory.dir("generated/fullChronicleMarkdown/resources")
                )
                chartCodeOutputDir.convention(layout.buildDirectory.dir("generated/chartCode/kotlin"))
                chartImageOutputDir.convention(layout.buildDirectory.dir("generated/chartCode/resources"))
                sessionPagesOutputDir.convention(layout.buildDirectory.dir("generated/sessionPages/kotlin"))
                smallImagesOutputDir.convention(layout.buildDirectory.dir("generated/smallLogImages/resources"))
            }

            val validateAssetNamesTask = tasks.register<ValidateAssetNamesTask>("validateAssetNames") {
                publicDir.convention(extension.assetsDir)
                sourceImagesDir.convention(layout.projectDirectory.dir("../images"))
                svgSourceDir.convention(layout.projectDirectory.dir("src/svg"))
                tilesSourceDir.convention(layout.projectDirectory.dir("src/tiles"))
            }

            val validateTask = tasks.register<ValidateLogAssetsTask>("validateLogAssets") {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                assetsDir.convention(extension.assetsDir)
                dependsOn(validateAssetNamesTask)
            }

            val generateSmallLogImagesTask = tasks.register<GenerateSmallLogImagesTask>("generateSmallLogImages") {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                assetsDir.convention(extension.assetsDir)
                outputDir.convention(extension.smallImagesOutputDir)
                dependsOn(validateTask)
            }

            val measureTask = tasks.register<MeasureImageDimensionsTask>("measureLogImageDimensions") {
                imageDirectories.from(
                    extension.imageDirectories,
                    generateSmallLogImagesTask.flatMap { it.outputDir.dir("public") }
                )
                rootDirectory.set(layout.projectDirectory.dir(".."))
                outputFile.set(layout.buildDirectory.file("image-dimensions-log.json"))
            }

            plugins.withType(SvgPlugin::class.java) {
                val optimizeSvgsTask = tasks.named("optimizeSvgs", OptimizeSvgsTask::class.java)
                optimizeSvgsTask.configure {
                    dependsOn(validateAssetNamesTask)
                }
                validateTask.configure {
                    additionalAssetDirectories.from(optimizeSvgsTask.flatMap { it.outputDir.dir("public") })
                    dependsOn(optimizeSvgsTask)
                }
                measureTask.configure {
                    imageDirectories.from(optimizeSvgsTask.flatMap { it.outputDir.dir("public") })
                }
            }

            tasks.register<GenerateLogMarkdownTask>("generateLogMarkdown") {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                outputDir.convention(extension.outputDir)
                dependsOn(validateTask)
            }

            val generateSessionListTask = tasks.register<GenerateSessionListComposableTask>(
                "generateSessionListComposable"
            ) {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                imagesJsonFile.convention(extension.imagesJsonFile)
                dimensionsJson.set(measureTask.flatMap { it.outputFile })
                outputDir.convention(extension.composableOutputDir)
            }

            val generateBookmarksTask = tasks.register<GenerateBookmarksTask>("generateBookmarks") {
                bookmarksJsonFile.convention(extension.bookmarksJsonFile)
                outputDir.convention(extension.bookmarksOutputDir)
            }

            val generateSessionPagesTask = tasks.register<GenerateSessionPagesTask>("generateSessionPages") {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                imagesJsonFile.convention(extension.imagesJsonFile)
                dimensionsJson.set(measureTask.flatMap { it.outputFile })
                outputDir.convention(extension.sessionPagesOutputDir)
            }

            val generateFullChronicleMarkdownTask = tasks.register<GenerateFullChronicleMarkdownTask>(
                "generateFullChronicleMarkdown"
            ) {
                inputFile.convention(extension.inputFile)
                imagesJsonFile.convention(extension.imagesJsonFile)
                outputDir.convention(extension.fullChronicleMarkdownOutputDir)
            }

            val generateChartCodeTask = tasks.register<GenerateChartCodeTask>("generateChartCode") {
                inputFile.convention(extension.inputFile)
                logAiJsonFile.convention(extension.logAiJsonFile)
                outputDir.convention(extension.chartCodeOutputDir)
                imageOutputDir.convention(extension.chartImageOutputDir)
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.kotlin?.srcDir(generateSessionListTask)
                jsMainSourceSet?.kotlin?.srcDir(generateBookmarksTask)
                jsMainSourceSet?.resources?.srcDir(generateFullChronicleMarkdownTask.flatMap { it.outputDir })
                jsMainSourceSet?.kotlin?.srcDir(generateChartCodeTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generateChartCodeTask.flatMap { it.imageOutputDir })
                jsMainSourceSet?.resources?.srcDir(generateSmallLogImagesTask.flatMap { it.outputDir })
                jsMainSourceSet?.kotlin?.srcDir(generateSessionPagesTask)

                tasks.matching { it.name == "check" || it.name == "jsProcessResources" }.configureEach {
                    dependsOn(validateAssetNamesTask)
                }
            }

            pluginManager.withPlugin("com.varabyte.kobwebx.markdown") {
                val kobwebBlock = extensions.getByName<KobwebBlock>("kobweb")
                val markdownBlock = kobwebBlock.extensions.getByName<MarkdownBlock>("markdown")
                markdownBlock.addSource(tasks.named("generateLogMarkdown"), "com.veldekar")
                logger.info("Registered generateLogMarkdown task as a Kobweb markdown source")
            }
        }
    }
}

abstract class LogExtension {
    abstract val inputFile: RegularFileProperty
    abstract val logAiJsonFile: RegularFileProperty
    abstract val imagesJsonFile: RegularFileProperty
    abstract val bookmarksJsonFile: RegularFileProperty
    abstract val outputDir: DirectoryProperty
    abstract val assetsDir: DirectoryProperty
    abstract val imageDirectories: ConfigurableFileCollection
    abstract val composableOutputDir: DirectoryProperty
    abstract val bookmarksOutputDir: DirectoryProperty
    abstract val fullChronicleMarkdownOutputDir: DirectoryProperty
    abstract val chartCodeOutputDir: DirectoryProperty
    abstract val chartImageOutputDir: DirectoryProperty
    abstract val sessionPagesOutputDir: DirectoryProperty
    abstract val smallImagesOutputDir: DirectoryProperty
}
