package com.veldekar.buildlogic.tile

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class TileGenerationExtension {
    abstract val tilesSourceDir: DirectoryProperty
    abstract val worldTilesSourceFile: RegularFileProperty
    abstract val zoneTilesSourceDir: DirectoryProperty
    abstract val worldTilesOutputDir: DirectoryProperty
    abstract val zoneTilesOutputDir: DirectoryProperty
}

class TileGenerationPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val extension = extensions.create("tileGeneration", TileGenerationExtension::class.java).apply {
                tilesSourceDir.convention(layout.projectDirectory.dir("src/tiles"))
                worldTilesSourceFile.convention(tilesSourceDir.file("world-tiles.webp"))
                zoneTilesSourceDir.convention(tilesSourceDir.dir("zone-tiles"))
                worldTilesOutputDir.convention(layout.buildDirectory.dir("generated/worldTiles/resources"))
                zoneTilesOutputDir.convention(layout.buildDirectory.dir("generated/zoneTiles/resources"))
            }

            val generateWorldTilesTask = tasks.register<GenerateWorldTilesTask>("generateWorldTiles") {
                group = "tile generation"
                description = "Generate WebP world tiles (z-3..z0) from site/src/tiles/world-tiles.webp"
                sourceImage.convention(extension.worldTilesSourceFile)
                outputDir.convention(extension.worldTilesOutputDir)
            }

            val zoneFileNames = ZoneId.values().map { it.fileName() }
            val generateZoneTilesTask = tasks.register<GenerateZoneTilesTask>("generateZoneTiles") {
                group = "tile generation"
                description = "Generate WebP zone tiles (z0..z1) from site/src/tiles/zone-tiles/a1.jpg..d6.jpg"
                sourceImages.from(
                    extension.zoneTilesSourceDir.map { dir ->
                        zoneFileNames.map { name -> dir.file(name) }
                    }
                )
                sourceDir.convention(extension.zoneTilesSourceDir)
                outputDir.convention(extension.zoneTilesOutputDir)
            }

            tasks.register("generateAllTiles") {
                group = "tile generation"
                description = "Generate all WebP world tiles (z-3..z0) and zone tiles (z0..z1)"
                dependsOn(generateWorldTilesTask, generateZoneTilesTask)
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.resources?.srcDir(generateWorldTilesTask.flatMap { it.outputDir })
                jsMainSourceSet?.resources?.srcDir(generateZoneTilesTask.flatMap { it.outputDir })
            }
        }
    }
}
