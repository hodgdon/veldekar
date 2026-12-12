package com.veldekar.buildlogic

import org.intellij.lang.annotations.Language
import java.io.File

internal fun File.writeJson(@Language("JSON") text: String): File = apply {
    writeText(text)
}
