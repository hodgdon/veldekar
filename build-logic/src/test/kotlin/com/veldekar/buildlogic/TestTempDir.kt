package com.veldekar.buildlogic

import java.io.File
import java.nio.file.Files

internal inline fun <R> withTempDir(
    prefix: String,
    block: (File) -> R,
): R {
    val dir = Files.createTempDirectory(prefix).toFile()
    return try {
        block(dir)
    } finally {
        dir.deleteRecursively()
    }
}
