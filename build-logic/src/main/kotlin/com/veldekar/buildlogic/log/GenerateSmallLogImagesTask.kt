package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.image.BaseGenerateSmallImagesTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.workers.WorkerExecutor
import javax.inject.Inject

/**
 * Generates resized `*-small.webp` images for the main-page session list from the
 * OpenGraph images referenced in `log.json` and `log-ai.json`.
 */
abstract class GenerateSmallLogImagesTask @Inject constructor(
    workerExecutor: WorkerExecutor
) : BaseGenerateSmallImagesTask(workerExecutor) {

    @get:InputFile
    abstract val inputFile: RegularFileProperty

    @get:InputFile
    @get:Optional
    abstract val logAiJsonFile: RegularFileProperty

    @get:Internal
    override val sourceLabel: String = "session image"

    override fun resolveImagePaths(): List<String> {
        val jsonText = inputFile.get().asFile.readText()
        val aiJsonText = logAiJsonFile.orNull?.asFile?.takeIf { it.exists() }?.readText()
        val jsonLog = LogJsonReader().parseLogText(jsonText, aiJsonText)
        return jsonLog.sessions.mapNotNull { it.ogImage?.takeIf(String::isNotEmpty) }
    }
}
