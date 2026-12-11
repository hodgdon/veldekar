package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.MeasureImageDimensionsTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class SrdPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val catalogSrdDatabaseVersion = extensions
                .findByType(VersionCatalogsExtension::class.java)
                ?.find("libs")
                ?.orElse(null)
                ?.findVersion("srd-database")
                ?.orElse(null)
                ?.requiredVersion

            val extension = extensions.create("srd", SrdExtension::class.java).apply {
                srdVersion.convention(catalogSrdDatabaseVersion ?: "")
                srdDataOutputDir.convention(layout.buildDirectory.dir("generated/srdData"))
                spellsJson.convention(layout.projectDirectory.file("src/json/spells.json"))
                spellsAiJson.convention(layout.projectDirectory.file("src/json/spells-ai.json"))
                assetsDir.convention(layout.projectDirectory.dir("src/jsMain/resources/public"))
                imageDirectories.from(
                    layout.projectDirectory.dir("src/jsMain/resources/public/images"),
                    layout.projectDirectory.dir("src/jsMain/resources/public/ai")
                )
                srdKotlinOutputDir.convention(layout.buildDirectory.dir("generated/srd/kotlin"))
                smallImagesOutputDir.convention(layout.buildDirectory.dir("generated/smallSpellImages/resources"))
            }

            val downloadSrdDataTask = tasks.register<DownloadSrdDataTask>("downloadSrdData") {
                srdVersion.convention(extension.srdVersion)
                spellsJson.convention(
                    extension.srdDataOutputDir.file(DownloadSrdDataTask.SPELLS_FILENAME)
                )
                abilityScoresJson.convention(
                    extension.srdDataOutputDir.file(DownloadSrdDataTask.ABILITY_SCORES_FILENAME)
                )
            }

            extension.srdSpellsJson.convention(downloadSrdDataTask.flatMap { task -> task.spellsJson })
            extension.srdAbilityScoresJson.convention(downloadSrdDataTask.flatMap { task -> task.abilityScoresJson })

            val generateSmallSpellImagesTask = tasks.register<GenerateSmallSpellImagesTask>("generateSmallSpellImages") {
                spellsJson.convention(extension.spellsJson)
                spellsAiJson.convention(extension.spellsAiJson)
                assetsDir.convention(extension.assetsDir)
                outputDir.convention(extension.smallImagesOutputDir)
            }

            val measureTask = tasks.register<MeasureImageDimensionsTask>("measureSrdImageDimensions") {
                imageDirectories.from(
                    extension.imageDirectories,
                    generateSmallSpellImagesTask.flatMap { task -> task.outputDir.dir("public") }
                )
                rootDirectory.set(layout.projectDirectory.dir(".."))
                outputFile.set(layout.buildDirectory.file("image-dimensions-srd.json"))
            }

            val generateSrdDataTask = tasks.register<GenerateSrdDataTask>("generateSrdData") {
                spellsJson.convention(extension.spellsJson)
                spellsAiJson.convention(extension.spellsAiJson)
                srdSpellsJson.convention(extension.srdSpellsJson)
                abilityScoresJson.convention(extension.srdAbilityScoresJson)
                dimensionsJson.set(measureTask.flatMap { task -> task.outputFile })
                outputDir.convention(extension.srdKotlinOutputDir)
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.kotlin?.srcDir(generateSrdDataTask)
                jsMainSourceSet?.resources?.srcDir(generateSmallSpellImagesTask.flatMap { task -> task.outputDir })
            }
        }
    }
}

abstract class SrdExtension {
    abstract val srdVersion: Property<String>
    abstract val srdDataOutputDir: DirectoryProperty
    abstract val spellsJson: RegularFileProperty
    abstract val spellsAiJson: RegularFileProperty
    abstract val srdSpellsJson: RegularFileProperty
    abstract val srdAbilityScoresJson: RegularFileProperty
    abstract val assetsDir: DirectoryProperty
    abstract val imageDirectories: ConfigurableFileCollection
    abstract val srdKotlinOutputDir: DirectoryProperty
    abstract val smallImagesOutputDir: DirectoryProperty
}
