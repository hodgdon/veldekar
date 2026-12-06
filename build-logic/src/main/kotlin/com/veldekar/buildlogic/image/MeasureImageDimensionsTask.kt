package com.veldekar.buildlogic.image

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import kotlin.math.roundToInt

@Serializable
data class ImageDimension(val width: Int, val height: Int)

abstract class MeasureImageDimensionsTask : DefaultTask() {

    @get:InputFiles
    abstract val imageDirectories: ConfigurableFileCollection

    @get:Internal
    abstract val rootDirectory: DirectoryProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun measure() {
        val dimensionsMap = mutableMapOf<String, ImageDimension>()
        val rootDir = rootDirectory.get().asFile

        imageDirectories.asFileTree.matching {
            include("**/*.png", "**/*.jpg", "**/*.jpeg", "**/*.webp", "**/*.svg", "**/*.gif")
        }.files.forEach { file ->
            val dim = readDimensions(file)
            if (dim != null) {
                val imageDimension = ImageDimension(dim.first, dim.second)
                val relativePath = file.relativeTo(rootDir).path.replace("\\", "/")
                dimensionsMap[relativePath] = imageDimension
                if (relativePath.contains("/public/")) {
                    dimensionsMap[relativePath.substringAfter("/public/")] = imageDimension
                }
            }
        }

        val jsonText = PRETTY_JSON.encodeToString(dimensionsMap)
        val outFile = outputFile.get().asFile
        outFile.parentFile.mkdirs()
        outFile.writeText(jsonText)
    }

    private fun readDimensions(file: File): Pair<Int, Int>? {
        if (file.extension.equals("svg", ignoreCase = true)) {
            return readSvgDimensions(file)
        }
        return try {
            val stream = ImageIO.createImageInputStream(file) ?: return null
            stream.use {
                val readers = ImageIO.getImageReaders(it)
                if (readers.hasNext()) {
                    val reader = readers.next()
                    try {
                        reader.input = it
                        reader.getWidth(0) to reader.getHeight(0)
                    } finally {
                        reader.dispose()
                    }
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readSvgDimensions(file: File): Pair<Int, Int>? {
        return try {
            val factory = XMLInputFactory.newInstance()
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false)

            file.inputStream().use { input ->
                val reader = factory.createXMLStreamReader(input)
                try {
                    var dimensions: Pair<Int, Int>? = null
                    var foundSvg = false
                    while (reader.hasNext() && !foundSvg) {
                        if (reader.next() == XMLStreamConstants.START_ELEMENT && reader.localName == "svg") {
                            foundSvg = true
                            val widthAttr = parseSvgLength(reader.getAttributeValue(null, "width"))
                            val heightAttr = parseSvgLength(reader.getAttributeValue(null, "height"))
                            dimensions = if (widthAttr != null && heightAttr != null) {
                                if (widthAttr > 0 && heightAttr > 0) widthAttr to heightAttr else null
                            } else {
                                parseSvgViewBox(reader.getAttributeValue(null, "viewBox"))
                            }
                        }
                    }
                    dimensions
                } finally {
                    reader.close()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseSvgLength(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw.trim().lowercase(Locale.ROOT).removeSuffix("px").trim()
        return normalized.toDoubleOrNull()?.roundToInt()
    }

    private fun parseSvgViewBox(raw: String?): Pair<Int, Int>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.trim().split(VIEWBOX_SPLIT_REGEX)
        if (parts.size != VIEWBOX_PART_COUNT) return null
        val width = parts[VIEWBOX_WIDTH_INDEX].toDoubleOrNull()?.roundToInt() ?: return null
        val height = parts[VIEWBOX_HEIGHT_INDEX].toDoubleOrNull()?.roundToInt() ?: return null
        return if (width > 0 && height > 0) width to height else null
    }

    companion object {
        private val PRETTY_JSON = Json { prettyPrint = true }
        private val VIEWBOX_SPLIT_REGEX = Regex("""[\s,]+""")
        private const val VIEWBOX_PART_COUNT = 4
        private const val VIEWBOX_WIDTH_INDEX = 2
        private const val VIEWBOX_HEIGHT_INDEX = 3
    }
}
