package com.veldekar.buildlogic.image

import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File

private val CANDIDATE_SVGO_PATHS = listOf(
    "/opt/homebrew/bin/svgo",
    "/usr/local/bin/svgo",
    "/usr/bin/svgo",
    "${System.getProperty("user.home")}/.local/bin/svgo",
)

internal fun findSvgoPath(): String? {
    for (candidate in CANDIDATE_SVGO_PATHS) {
        val file = File(candidate)
        if (file.canExecute()) {
            return file.absolutePath
        }
    }

    return try {
        val process = ProcessBuilder("which", "svgo").start()
        val result = process.inputStream.bufferedReader().use { it.readText().trim() }
        process.waitFor()
        if (result.isNotEmpty() && File(result).canExecute()) {
            result
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}

abstract class SvgoVersionValueSource : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String {
        val svgoPath = findSvgoPath() ?: return "missing"
        return try {
            val process = ProcessBuilder(svgoPath, "--version").start()
            val version = process.inputStream.bufferedReader().use { it.readText().trim() }
            process.waitFor()
            version.ifEmpty { "unknown" }
        } catch (_: Exception) {
            "missing"
        }
    }
}
