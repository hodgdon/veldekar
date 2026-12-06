package com.veldekar.buildlogic.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.language.jvm.tasks.ProcessResources
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpConventionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                extensions.configure(KotlinMultiplatformExtension::class.java) {
                    configureKotlinCompilerOptions()
                }
                tasks.withType(ProcessResources::class.java).configureEach {
                    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
                }
            }
        }
    }

    private fun KotlinMultiplatformExtension.configureKotlinCompilerOptions() {
        compilerOptions {
            freeCompilerArgs.add("-Xcontext-sensitive-resolution")
        }
    }
}
