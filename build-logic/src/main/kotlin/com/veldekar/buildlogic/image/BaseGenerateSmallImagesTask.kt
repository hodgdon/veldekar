package com.veldekar.buildlogic.image

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import java.io.File
import javax.inject.Inject

fun smallImagePath(imagePath: String): String {
    if (imagePath.isEmpty()) return ""
    val dotIndex = imagePath.lastIndexOf('.')
    return if (dotIndex != -1) {
        imagePath.substring(0, dotIndex) + "-small" + imagePath.substring(dotIndex)
    } else {
        "${imagePath}-small"
    }
}

/**
 * Base Gradle task that generates resized `*-small.webp` thumbnail images using ImageMagick.
 *
 * Outputs files under `<outputDir>/public/...` so `<outputDir>` can be registered
 * directly as a Kobweb `jsMain` resources source directory.
 */
abstract class BaseGenerateSmallImagesTask @Inject constructor(
    private val workerExecutor: WorkerExecutor
) : DefaultTask() {

    @get:InputDirectory
    abstract val assetsDir: DirectoryProperty

    @get:Input
    abstract val targetWidth: Property<Int>

    @get:Input
    abstract val quality: Property<Int>

    @get:Input
    abstract val maxParallelism: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Internal
    protected open val sourceLabel: String = "image"

    init {
        targetWidth.convention(DEFAULT_TARGET_WIDTH)
        quality.convention(DEFAULT_WEBP_QUALITY)
        maxParallelism.convention(minOf(Runtime.getRuntime().availableProcessors(), MAX_WORKERS))
    }

    protected abstract fun resolveImagePaths(): List<String>

    @TaskAction
    fun generate() {
        val assetsRoot = assetsDir.get().asFile
        val publicOutputRoot = outputDir.get().dir("public").asFile
        if (publicOutputRoot.exists()) {
            publicOutputRoot.deleteRecursively()
        }
        publicOutputRoot.mkdirs()

        val uniqueImages = resolveImagePaths()
            .distinct()
            .sorted()

        val magickExecutable = findMagickPath()
        val width = targetWidth.get()
        val webpQuality = quality.get()
        val maxParallel = maxParallelism.get()

        uniqueImages.chunked(maxParallel).forEach { chunk ->
            chunk.forEach { imagePath ->
                val sourceImageFile = File(assetsRoot, imagePath)
                check(sourceImageFile.exists()) {
                    "Source $sourceLabel file not found: ${sourceImageFile.absolutePath}"
                }
                val smallRelativePath = smallImagePath(imagePath)
                val destFile = File(publicOutputRoot, smallRelativePath)
                destFile.parentFile.mkdirs()
                workerExecutor.noIsolation().submit(SmallImageWorkAction::class.java) {
                    sourceFile.set(sourceImageFile)
                    outputFile.set(destFile)
                    targetWidth.set(width)
                    quality.set(webpQuality)
                    magickPath.set(magickExecutable)
                }
            }
            workerExecutor.await()
        }

        logger.lifecycle("Generated ${uniqueImages.size} small ${sourceLabel}s in ${publicOutputRoot.absolutePath}")
    }

    companion object {
        private const val DEFAULT_TARGET_WIDTH = 520
        private const val DEFAULT_WEBP_QUALITY = 80
        private const val MAX_WORKERS = 6
    }
}

interface SmallImageWorkParameters : WorkParameters {
    val sourceFile: Property<File>
    val outputFile: Property<File>
    val targetWidth: Property<Int>
    val quality: Property<Int>
    val magickPath: Property<String>
}

abstract class SmallImageWorkAction @Inject constructor(
    private val execOperations: ExecOperations
) : WorkAction<SmallImageWorkParameters> {
    override fun execute() {
        val params = parameters
        val cmdArgs = buildSmallImageMagickArgs(
            sourceFile = params.sourceFile.get(),
            outputFile = params.outputFile.get(),
            targetWidth = params.targetWidth.get(),
            quality = params.quality.get(),
        )

        execOperations.exec {
            executable = params.magickPath.get()
            args = cmdArgs
        }
    }
}

internal fun buildSmallImageMagickArgs(
    sourceFile: File,
    outputFile: File,
    targetWidth: Int,
    quality: Int,
): List<String> {
    return listOf(
        "-limit",
        "thread",
        "1",
        sourceFile.absolutePath,
        "-auto-orient",
        "-strip",
        "-resize",
        "${targetWidth}x>",
        "-quality",
        "$quality",
        outputFile.absolutePath,
    )
}
