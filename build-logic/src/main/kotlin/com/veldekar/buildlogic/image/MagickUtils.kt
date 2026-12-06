package com.veldekar.buildlogic.image

import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File

private const val DEFAULT_NICENESS = 10

private val FALLBACK_MAGICK_PATHS = listOf(
    "/opt/homebrew/bin/magick",
    "/usr/local/bin/magick",
    "/usr/bin/magick",
    "${System.getProperty("user.home")}/.local/bin/magick",
)

private val NICE_BINARY = File("/usr/bin/nice")

internal fun findMagickPath(): String {
    val process = ProcessBuilder("which", "magick").start()
    val result = process.inputStream.bufferedReader().use { it.readText().trim() }
    process.waitFor()
    if (result.isNotEmpty()) {
        return result
    }
    val fallback = FALLBACK_MAGICK_PATHS
        .map { File(it) }
        .firstOrNull { it.exists() && it.canExecute() }
    checkNotNull(fallback) { "magick executable not found in PATH or standard install locations" }
    return fallback.absolutePath
}

internal fun wrapWithNice(
    executable: String,
    args: List<String>,
    niceness: Int = DEFAULT_NICENESS
): Pair<String, List<String>> {
    return if (NICE_BINARY.canExecute()) {
        NICE_BINARY.absolutePath to (listOf("-n", niceness.toString(), executable) + args)
    } else {
        executable to args
    }
}

abstract class MagickVersionValueSource : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String {
        return try {
            val magickPath = findMagickPath()
            val process = ProcessBuilder(magickPath, "-version").start()
            val firstLine = process.inputStream.bufferedReader().use { it.readLine()?.trim() }.orEmpty()
            process.waitFor()
            firstLine.ifEmpty { "unknown" }
        } catch (_: Exception) {
            "missing"
        }
    }
}
