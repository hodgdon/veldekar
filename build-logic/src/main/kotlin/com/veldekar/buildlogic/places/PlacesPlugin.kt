package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.image.MagickVersionValueSource
import com.veldekar.buildlogic.image.MeasureImageDimensionsTask
import com.veldekar.buildlogic.image.OptimizeSvgsTask
import com.veldekar.buildlogic.image.SvgPlugin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class PlacesPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val catalogLeafletVersion = extensions
                .findByType(VersionCatalogsExtension::class.java)
                ?.find("libs")
                ?.orElse(null)
                ?.findVersion("leaflet")
                ?.orElse(null)
                ?.requiredVersion

            val extension = extensions.create("places", PlacesExtension::class.java).apply {
                veldekarGeoJsonFile.convention(layout.projectDirectory.file("src/json/veldekar.geojson"))
                outlineSvgFile.convention(layout.projectDirectory.file("src/svg/veldekar-outline.svg"))
                landCoverSvgFile.convention(layout.projectDirectory.file("src/svg/veldekar-land-cover.svg"))
                mapPreviewOutputDir.convention(layout.buildDirectory.dir("generated/mapPreview/resources"))
                countriesOutputDir.convention(layout.buildDirectory.dir("generated/generateCountries/kotlin"))
                countriesJsOutputDir.convention(layout.buildDirectory.dir("generated/countriesJs/resources"))
                countriesOgImageOutputDir.convention(layout.buildDirectory.dir("generated/countriesOgImage/resources"))
                mapLabelsSvgOutputDir.convention(layout.buildDirectory.dir("generated/mapLabelsSvg/resources"))
                placesMarkdownOutputDir.convention(layout.buildDirectory.dir("generated/placesMarkdown/resources"))
                leafletVersion.convention(catalogLeafletVersion ?: "")
                leafletAssetsOutputDir.convention(layout.buildDirectory.dir("generated/leafletAssets/resources"))
                leafletConfigOutputDir.convention(layout.buildDirectory.dir("generated/leafletConfig/kotlin"))
            }

            val measurePlacesTask = tasks.register<MeasureImageDimensionsTask>("measurePlacesImageDimensions") {
                rootDirectory.set(layout.projectDirectory.dir(".."))
                outputFile.set(layout.buildDirectory.file("image-dimensions-places.json"))
            }

            val generateCountriesTask = tasks.register<GenerateCountriesTask>("generateCountries") {
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                dimensionsJson.set(measurePlacesTask.flatMap { it.outputFile })
                outputDir.convention(extension.countriesOutputDir)
            }

            val generateCountriesJsTask = tasks.register<GenerateCountriesJsTask>("generateCountriesJs") {
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.countriesJsOutputDir)
            }

            val generateCountriesOgImageTask = tasks.register<GenerateCountriesOgImageTask>(
                "generateCountriesOgImage"
            ) {
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.countriesOgImageOutputDir)
            }

            val magickVersionProvider = providers.of(MagickVersionValueSource::class.java) {}

            val generateMapPreviewTask = tasks.register<GenerateMapPreviewTask>("generateMapPreview") {
                outlineSvgFile.convention(extension.outlineSvgFile)
                landCoverSvgFile.convention(extension.landCoverSvgFile)
                magickVersion.convention(magickVersionProvider)
                outputDir.convention(extension.mapPreviewOutputDir)
            }

            plugins.withType(SvgPlugin::class.java) {
                val optimizeSvgsTask = tasks.named("optimizeSvgs", OptimizeSvgsTask::class.java)
                val flagsDirProvider = optimizeSvgsTask.flatMap { it.outputDir.dir("public/flags") }
                measurePlacesTask.configure {
                    imageDirectories.from(optimizeSvgsTask.flatMap { it.outputDir.dir("public") })
                }
                generateCountriesTask.configure {
                    flagsDir.convention(flagsDirProvider)
                }
                generateCountriesOgImageTask.configure {
                    flagsDir.convention(flagsDirProvider)
                }
            }

            val generateMapLabelsSvgTask = tasks.register<GenerateMapLabelsSvgTask>("generateMapLabelsSvg") {
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.mapLabelsSvgOutputDir)
            }

            val generatePlacesMarkdownTask = tasks.register<GeneratePlacesMarkdownTask>("generatePlacesMarkdown") {
                veldekarGeoJsonFile.convention(extension.veldekarGeoJsonFile)
                outputDir.convention(extension.placesMarkdownOutputDir)
            }

            val generateLeafletConfigTask = tasks.register<GenerateLeafletConfigTask>("generateLeafletConfig") {
                leafletVersion.convention(extension.leafletVersion)
                outputDir.convention(extension.leafletConfigOutputDir)
            }

            val copyLeafletAssetsTask = tasks.register<CopyLeafletAssetsTask>("copyLeafletAssets") {
                dependsOn(rootProject.tasks.matching { it.name == "kotlinNpmInstall" })
                leafletCssFile.convention(
                    rootProject.layout.buildDirectory.file("js/node_modules/leaflet/dist/leaflet.css")
                )
                leafletJsFile.convention(
                    rootProject.layout.buildDirectory.file("js/node_modules/leaflet/dist/leaflet-global.js")
                )
                outputDir.convention(extension.leafletAssetsOutputDir)
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.kotlin?.srcDir(generateCountriesTask)
                jsMainSourceSet?.kotlin?.srcDir(generateLeafletConfigTask)
                jsMainSourceSet?.resources?.srcDir(generateCountriesJsTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generateCountriesOgImageTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generateMapPreviewTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generateMapLabelsSvgTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generatePlacesMarkdownTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(copyLeafletAssetsTask.flatMap { it.outputDir })
            }
        }
    }
}

abstract class PlacesExtension {
    abstract val veldekarGeoJsonFile: RegularFileProperty
    abstract val outlineSvgFile: RegularFileProperty
    abstract val landCoverSvgFile: RegularFileProperty
    abstract val mapPreviewOutputDir: DirectoryProperty
    abstract val countriesOutputDir: DirectoryProperty
    abstract val countriesJsOutputDir: DirectoryProperty
    abstract val countriesOgImageOutputDir: DirectoryProperty
    abstract val mapLabelsSvgOutputDir: DirectoryProperty
    abstract val placesMarkdownOutputDir: DirectoryProperty
    abstract val leafletVersion: Property<String>
    abstract val leafletAssetsOutputDir: DirectoryProperty
    abstract val leafletConfigOutputDir: DirectoryProperty
}
