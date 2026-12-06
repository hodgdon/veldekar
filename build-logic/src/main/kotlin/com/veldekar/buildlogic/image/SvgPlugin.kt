package com.veldekar.buildlogic.image

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

abstract class SvgPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            val extension = extensions.create("svg", SvgExtension::class.java).apply {
                sourceDir.convention(layout.projectDirectory.dir("src/svg"))
                outputDir.convention(layout.buildDirectory.dir("generated/optimizedSvgs/resources"))
                defaultConfigFile.convention(layout.projectDirectory.file("../config/svgo-default.mjs"))
                preserveConfigFile.convention(layout.projectDirectory.file("../config/svgo-preserve.mjs"))
                preserveRelativePaths.convention(setOf("local-maps/freeburg.svg"))
                publicResourcesDir.convention(layout.projectDirectory.dir("src/jsMain/resources/public"))
                sourceImagesDir.convention(layout.projectDirectory.dir("../images"))
            }

            val validateSvgsTask = tasks.register<ValidateSvgsTask>("validateSvgs") {
                svgSourceDir.convention(extension.sourceDir)
                publicResourcesDir.convention(extension.publicResourcesDir)
                sourceImagesDir.convention(extension.sourceImagesDir)
                reportFile.convention(layout.buildDirectory.file("reports/validate-svgs.txt"))
            }

            val svgoVersionProvider = providers.of(SvgoVersionValueSource::class.java) {}

            val optimizeSvgsTask = tasks.register<OptimizeSvgsTask>("optimizeSvgs") {
                sourceDir.convention(extension.sourceDir)
                defaultConfigFile.convention(extension.defaultConfigFile)
                preserveConfigFile.convention(extension.preserveConfigFile)
                preserveRelativePaths.convention(extension.preserveRelativePaths)
                svgoVersion.convention(svgoVersionProvider)
                outputDir.convention(extension.outputDir)
                dependsOn(validateSvgsTask)
            }

            tasks.register<InstallGitHooksTask>("installGitHooks") {
                repoRootDir.convention(layout.projectDirectory.dir(".."))
            }

            afterEvaluate {
                val kotlinExtension = extensions.getByName<KotlinMultiplatformExtension>("kotlin")
                val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
                jsMainSourceSet?.resources?.srcDir(optimizeSvgsTask.flatMap { it.outputDir })

                tasks.matching { it.name == "check" || it.name == "jsProcessResources" }.configureEach {
                    dependsOn(validateSvgsTask)
                }
            }
        }
    }
}

abstract class SvgExtension {
    abstract val sourceDir: DirectoryProperty
    abstract val outputDir: DirectoryProperty
    abstract val defaultConfigFile: RegularFileProperty
    abstract val preserveConfigFile: RegularFileProperty
    abstract val preserveRelativePaths: SetProperty<String>
    abstract val publicResourcesDir: DirectoryProperty
    abstract val sourceImagesDir: DirectoryProperty
}
