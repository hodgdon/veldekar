package com.veldekar.buildlogic.image

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

@CacheableTask
abstract class OptimizeSvgsTask @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val defaultConfigFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val preserveConfigFile: RegularFileProperty

    @get:Input
    abstract val preserveRelativePaths: SetProperty<String>

    @get:Input
    abstract val svgoVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        group = "veldekar"
        description = "Optimizes deployable SVGs from site/src/svg/ into generated public resources using SVGO."
    }

    @TaskAction
    fun optimize() {
        val srcDirFile = sourceDir.get().asFile
        check(srcDirFile.exists() && srcDirFile.isDirectory) {
            "Source SVG directory does not exist: ${srcDirFile.absolutePath}"
        }

        val targetPublicDir = outputDir.get().dir("public").asFile
        if (targetPublicDir.exists()) {
            targetPublicDir.deleteRecursively()
        }
        targetPublicDir.mkdirs()

        val sourceSvgs = srcDirFile.walkTopDown()
            .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
            .sortedBy { it.invariantSeparatorsPath }
            .toList()

        val svgoPath = findSvgoPath()
        if (svgoPath != null && svgoVersion.get() != "missing") {
            val defaultCfg = defaultConfigFile.get().asFile
            val preserveCfg = preserveConfigFile.get().asFile
            logger.lifecycle(
                "Optimizing ${sourceSvgs.size} SVGs from ${srcDirFile.absolutePath} to ${targetPublicDir.absolutePath} using svgo"
            )
            execOperations.exec {
                executable = svgoPath
                args = listOf(
                    "-q",
                    "-r",
                    "--config",
                    defaultCfg.absolutePath,
                    "-f",
                    srcDirFile.absolutePath,
                    "-o",
                    targetPublicDir.absolutePath,
                )
            }

            for (relPath in preserveRelativePaths.get()) {
                val srcFile = File(srcDirFile, relPath)
                if (srcFile.isFile) {
                    val outFile = File(targetPublicDir, relPath)
                    outFile.parentFile?.mkdirs()
                    execOperations.exec {
                        executable = svgoPath
                        args = listOf(
                            "-q",
                            "--config",
                            preserveCfg.absolutePath,
                            "-i",
                            srcFile.absolutePath,
                            "-o",
                            outFile.absolutePath,
                        )
                    }
                }
            }
        } else {
            logger.warn("svgo executable not found; copying SVG files without optimization to ${targetPublicDir.absolutePath}")
            for (svgFile in sourceSvgs) {
                val relPath = svgFile.relativeTo(srcDirFile).invariantSeparatorsPath
                val destFile = File(targetPublicDir, relPath)
                destFile.parentFile?.mkdirs()
                svgFile.copyTo(destFile, overwrite = true)
            }
        }

        val generatedCount = targetPublicDir.walkTopDown()
            .count { it.isFile && it.extension.equals("svg", ignoreCase = true) }
        logger.lifecycle("Finished optimizing SVGs: $generatedCount SVGs generated in ${targetPublicDir.absolutePath}")
    }
}
