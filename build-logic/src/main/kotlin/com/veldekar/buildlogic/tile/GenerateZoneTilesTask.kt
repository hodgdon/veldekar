package com.veldekar.buildlogic.tile

import com.veldekar.buildlogic.image.findMagickPath
import com.veldekar.buildlogic.image.wrapWithNice
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import java.io.File
import javax.inject.Inject

/**
 * Generates WebP zone tiles across [minZoom]..[maxZoom] (defaults to `0..1`) using [TileComputer].
 * Processes each zoom level in bounded horizontal strips (`tileCountY` rows per invocation)
 * and crops source scans before scaling to avoid memory spikes.
 * Produces `<outputDir>/public/zoneTiles/{zoom}/{x}/{y}.webp`.
 */
@CacheableTask
abstract class GenerateZoneTilesTask @Inject constructor(
    private val workerExecutor: WorkerExecutor
) : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceImages: ConfigurableFileCollection

    @get:Internal
    abstract val sourceDir: DirectoryProperty

    @get:Input
    abstract val minZoom: Property<Int>

    @get:Input
    abstract val maxZoom: Property<Int>

    @get:Input
    abstract val maxParallelism: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        minZoom.convention(DEFAULT_MIN_ZOOM)
        maxZoom.convention(DEFAULT_MAX_ZOOM)
        maxParallelism.convention(
            (Runtime.getRuntime().availableProcessors() / 2).coerceIn(MIN_WORKERS, MAX_WORKERS)
        )
    }

    @TaskAction
    fun generate() {
        val publicZoneTilesDir = outputDir.get().dir("public/zoneTiles").asFile
        if (publicZoneTilesDir.exists()) {
            publicZoneTilesDir.deleteRecursively()
        }
        publicZoneTilesDir.mkdirs()

        val magickPath = findMagickPath()
        val inputDirectory = sourceDir.get().asFile
        val minZ = minZoom.get()
        val maxZ = maxZoom.get()
        require(minZ <= maxZ) { "minZoom ($minZ) must be <= maxZoom ($maxZ)" }

        val computer = TileComputer()
        for (zoom in minZ..maxZ) {
            val grid = computer.gridDimensions(zoom)
            for (x in 0 until grid.x) {
                publicZoneTilesDir.resolve("$zoom/$x").mkdirs()
            }
        }

        val stripJobs = buildList {
            for (zoom in minZ..maxZ) {
                val grid = computer.gridDimensions(zoom)
                val rowsPerStrip = if (zoom == 0) grid.y else ROWS_PER_STRIP_ZOOMED
                for (startTileY in 0 until grid.y step rowsPerStrip) {
                    val tileCountY = minOf(rowsPerStrip, grid.y - startTileY)
                    add(Triple(zoom, startTileY, tileCountY))
                }
            }
        }

        logger.lifecycle(
            "Generating WebP zone tiles (z$minZ..z$maxZ) across ${stripJobs.size} strip jobs " +
                "with parallelism ${maxParallelism.get()}"
        )

        stripJobs.chunked(maxParallelism.get()).forEach { chunk ->
            chunk.forEach { (zoomLevel, startTileY, tileCountY) ->
                workerExecutor.noIsolation().submit(ZoneStripWorkAction::class.java) {
                    this.zoom.set(zoomLevel)
                    this.startTileY.set(startTileY)
                    this.tileCountY.set(tileCountY)
                    this.sourceDir.set(inputDirectory)
                    this.outputTilesDir.set(publicZoneTilesDir)
                    this.magickPath.set(magickPath)
                }
            }
            workerExecutor.await()
        }

        val generatedCount = publicZoneTilesDir.walkTopDown()
            .count { file -> file.isFile && file.extension == "webp" }
        logger.lifecycle("Generated $generatedCount zone tiles in ${publicZoneTilesDir.absolutePath}")
    }

    companion object {
        private const val DEFAULT_MIN_ZOOM = 0
        private const val DEFAULT_MAX_ZOOM = 1
        private const val ROWS_PER_STRIP_ZOOMED = 2
        private const val MIN_WORKERS = 1
        private const val MAX_WORKERS = 4
    }
}

interface ZoneStripWorkParameters : WorkParameters {
    val zoom: Property<Int>
    val startTileY: Property<Int>
    val tileCountY: Property<Int>
    val sourceDir: Property<File>
    val outputTilesDir: Property<File>
    val magickPath: Property<String>
}

abstract class ZoneStripWorkAction @Inject constructor(
    private val execOperations: ExecOperations
) : WorkAction<ZoneStripWorkParameters> {
    override fun execute() {
        val params = parameters
        val magickArgs = TileComputer().buildStripMagickArgs(
            zoom = params.zoom.get(),
            startTileY = params.startTileY.get(),
            tileCountY = params.tileCountY.get(),
            sourceDir = params.sourceDir.get(),
            outputTilesDir = params.outputTilesDir.get(),
        )
        val (executablePath, commandArgs) = wrapWithNice(params.magickPath.get(), magickArgs)

        execOperations.exec {
            executable = executablePath
            args = commandArgs
        }
    }
}
