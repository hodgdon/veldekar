package com.veldekar.buildlogic.tile

import com.veldekar.buildlogic.image.findMagickPath
import com.veldekar.buildlogic.image.wrapWithNice
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

private const val GIT_LFS_POINTER_PREFIX = "version https://git-lfs.github.com/spec/v1"
private const val POINTER_PROBE_BYTES = 64

internal fun isGitLfsPointer(file: File): Boolean {
    if (!file.isFile) return false
    val buffer = ByteArray(POINTER_PROBE_BYTES)
    val bytesRead = file.inputStream().use { input -> input.read(buffer) }
    if (bytesRead <= 0) return false
    return String(buffer, 0, bytesRead, Charsets.UTF_8).startsWith(GIT_LFS_POINTER_PREFIX)
}

/**
 * Generates WebP world tiles from `site/src/tiles/world-tiles.webp` in a single progressive-pyramid
 * ImageMagick pass across [minZoom]..[maxZoom] (defaults to `-3..0`).
 * Produces `<outputDir>/public/worldTiles/{zoom}/{x}/{y}.webp`.
 */
@CacheableTask
abstract class GenerateWorldTilesTask @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceImage: RegularFileProperty

    @get:Input
    abstract val minZoom: Property<Int>

    @get:Input
    abstract val maxZoom: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        minZoom.convention(WorldTileComputer.DEFAULT_MIN_ZOOM)
        maxZoom.convention(WorldTileComputer.DEFAULT_MAX_ZOOM)
    }

    @TaskAction
    fun generate() {
        val sourceFile = sourceImage.get().asFile
        if (isGitLfsPointer(sourceFile)) {
            throw GradleException(
                "${sourceFile.path} is an unhydrated Git LFS pointer. " +
                    "Run `git lfs pull --include=\"site/src/**\"` to download required site build assets."
            )
        }
        val publicWorldTilesDir = outputDir.get().dir("public/worldTiles").asFile
        if (publicWorldTilesDir.exists()) {
            publicWorldTilesDir.deleteRecursively()
        }
        publicWorldTilesDir.mkdirs()

        val minZ = minZoom.get()
        val maxZ = maxZoom.get()
        val computer = WorldTileComputer()
        for (zoom in minZ..maxZ) {
            val grid = computer.getTileGridInfo(zoom)
            for (x in 0 until grid.xTiles) {
                publicWorldTilesDir.resolve("$zoom/$x").mkdirs()
            }
        }

        logger.lifecycle("Generating WebP world tiles (z$minZ..z$maxZ) from ${sourceFile.name}")

        val magickPath = findMagickPath()
        val magickArgs = computer.buildPyramidMagickArgs(
            sourceFile = sourceFile,
            outputTilesDir = publicWorldTilesDir,
            minZoom = minZ,
            maxZoom = maxZ,
        )
        val (executablePath, commandArgs) = wrapWithNice(magickPath, magickArgs)

        execOperations.exec {
            executable = executablePath
            args = commandArgs
        }

        val generatedCount = publicWorldTilesDir.walkTopDown()
            .count { file -> file.isFile && file.extension == "webp" }
        logger.lifecycle("Generated $generatedCount world tiles in ${publicWorldTilesDir.absolutePath}")
    }
}
