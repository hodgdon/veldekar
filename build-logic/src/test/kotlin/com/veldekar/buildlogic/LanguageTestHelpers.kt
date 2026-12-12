package com.veldekar.buildlogic

import org.intellij.lang.annotations.Language
import java.io.File

internal fun File.writeJson(@Language("JSON") text: String): File = apply {
    writeText(text)
}

internal fun File.writeHtml(@Language("HTML") text: String): File = apply {
    writeText(text)
}

internal fun File.writeXml(@Language("XML") text: String): File = apply {
    writeText(text)
}

internal fun File.writeJs(@Language("JavaScript") text: String): File = apply {
    writeText(text)
}

internal fun File.writeMarkdown(@Language("Markdown") text: String): File = apply {
    writeText(text)
}
