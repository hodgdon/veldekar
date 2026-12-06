package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.image.findMagickPath
import org.gradle.api.DefaultTask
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
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringWriter
import java.util.Locale
import javax.inject.Inject
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

private const val SVG_NS = "http://www.w3.org/2000/svg"
private const val OG_WIDTH = 1200
private const val OG_HEIGHT = 630
private const val SUPERSAMPLE_SCALE = 2
private const val DEFAULT_MAP_WIDTH = 7200.0
private const val DEFAULT_MAP_HEIGHT = 4861.0
private const val DEEP_OCEAN_COLOR = "#c2e0ff"
private const val COASTAL_OCEAN_COLOR = "#dff0ff"
private const val LAND_COLOR = "#f4ebd0"
private const val BORDER_PAD = 10.0

private data class OutlineLayerBuckets(
    val coastalShelfGroups: MutableList<Element> = mutableListOf(),
    val continentGroups: MutableList<Element> = mutableListOf(),
    val lakeGroups: MutableList<Element> = mutableListOf(),
    val riverElements: MutableList<Element> = mutableListOf(),
    val borderElements: MutableList<Element> = mutableListOf(),
)

private fun localNameOf(node: Node): String =
    node.localName ?: node.nodeName.substringAfter(':')

private fun cloneIntoSvgDocument(targetDoc: Document, source: Element): Element {
    val cloned = targetDoc.createElementNS(SVG_NS, localNameOf(source))
    val attrs = source.attributes
    for (i in 0 until attrs.length) {
        val attr = attrs.item(i)
        if (attr.nodeName == "xmlns" || attr.nodeName.startsWith("xmlns:")) {
            continue
        }
        cloned.setAttribute(attr.nodeName, attr.nodeValue)
    }
    var child: Node? = source.firstChild
    while (child != null) {
        if (child is Element) {
            cloned.appendChild(cloneIntoSvgDocument(targetDoc, child))
        }
        child = child.nextSibling
    }
    return cloned
}

private fun setGroupStrokeWidth(groupEl: Element, widthStr: String) {
    groupEl.setAttribute("stroke-width", widthStr)
    var child: Node? = groupEl.firstChild
    while (child != null) {
        if (child is Element && localNameOf(child) == "path" && child.hasAttribute("stroke-width")) {
            child.setAttribute("stroke-width", widthStr)
        }
        child = child.nextSibling
    }
}

private fun classifyOutlineLayers(outlineRoot: Element): OutlineLayerBuckets {
    val buckets = OutlineLayerBuckets()
    var child: Node? = outlineRoot.firstChild
    while (child != null) {
        if (child is Element) {
            val tag = localNameOf(child)
            if (tag != "rect" && tag != "defs") {
                val gid = child.getAttribute("id").lowercase(Locale.ROOT)
                if (tag == "g") {
                    val fillVal = child.getAttribute("fill").lowercase(Locale.ROOT)
                    when {
                        "shelf" in gid || child.getAttribute("data-coastal-shelf") == "true" ->
                            buckets.coastalShelfGroups.add(child)
                        "river" in gid || "water" in gid -> buckets.riverElements.add(child)
                        "border" in gid -> buckets.borderElements.add(child)
                        "#a6d8ff" in fillVal || "lake" in gid -> buckets.lakeGroups.add(child)
                        else -> buckets.continentGroups.add(child)
                    }
                } else {
                    val strokeVal = child.getAttribute("stroke").lowercase(Locale.ROOT)
                    if ("red" in strokeVal || "#f00" in strokeVal || "#ff0000" in strokeVal) {
                        buckets.borderElements.add(child)
                    } else {
                        buckets.riverElements.add(child)
                    }
                }
            }
        }
        child = child.nextSibling
    }
    return buckets
}

private fun appendPreviewLayers(
    previewDoc: Document,
    previewSvg: Element,
    buckets: OutlineLayerBuckets,
    landCoverRoot: Element,
) {
    for (g in buckets.coastalShelfGroups) {
        val shelfG = cloneIntoSvgDocument(previewDoc, g)
        shelfG.setAttribute("fill", COASTAL_OCEAN_COLOR)
        shelfG.setAttribute("fill-opacity", "1")
        shelfG.setAttribute("stroke", "#3b82f6")
        shelfG.setAttribute("stroke-opacity", "0.7")
        setGroupStrokeWidth(shelfG, "3.5")
        previewSvg.appendChild(shelfG)
    }

    for (g in buckets.continentGroups) {
        val fillG = cloneIntoSvgDocument(previewDoc, g)
        fillG.setAttribute("fill", LAND_COLOR)
        fillG.setAttribute("fill-opacity", "1")
        fillG.setAttribute("stroke", "none")
        fillG.removeAttribute("stroke-width")
        var ch: Node? = fillG.firstChild
        while (ch != null) {
            if (ch is Element) {
                ch.removeAttribute("stroke-width")
            }
            ch = ch.nextSibling
        }
        previewSvg.appendChild(fillG)
    }

    var lcChild: Node? = landCoverRoot.firstChild
    while (lcChild != null) {
        if (lcChild is Element) {
            val tag = localNameOf(lcChild)
            if (tag != "rect" && tag != "defs") {
                previewSvg.appendChild(cloneIntoSvgDocument(previewDoc, lcChild))
            }
        }
        lcChild = lcChild.nextSibling
    }

    for (el in buckets.riverElements) {
        val feat = cloneIntoSvgDocument(previewDoc, el)
        setGroupStrokeWidth(feat, "5")
        feat.setAttribute("stroke-linecap", "round")
        feat.setAttribute("stroke-linejoin", "round")
        previewSvg.appendChild(feat)
    }

    for (g in buckets.lakeGroups) {
        val lakeG = cloneIntoSvgDocument(previewDoc, g)
        lakeG.setAttribute("fill", "#a6d8ff")
        lakeG.setAttribute("fill-opacity", "0.85")
        lakeG.setAttribute("stroke", "#00f")
        setGroupStrokeWidth(lakeG, "5")
        lakeG.setAttribute("stroke-linejoin", "round")
        previewSvg.appendChild(lakeG)
    }

    for (el in buckets.borderElements) {
        val feat = cloneIntoSvgDocument(previewDoc, el)
        setGroupStrokeWidth(feat, "5")
        feat.setAttribute("stroke-linecap", "round")
        feat.setAttribute("stroke-linejoin", "round")
        previewSvg.appendChild(feat)
    }

    for (g in buckets.continentGroups) {
        val strokeG = cloneIntoSvgDocument(previewDoc, g)
        strokeG.setAttribute("fill", "none")
        strokeG.removeAttribute("fill-opacity")
        strokeG.setAttribute("stroke", "#1a1a1a")
        setGroupStrokeWidth(strokeG, "7")
        strokeG.setAttribute("stroke-linejoin", "round")
        previewSvg.appendChild(strokeG)
    }
}

internal fun buildPreviewSvgXml(outlineSvg: File, landCoverSvg: File): String {
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    }
    val builder = factory.newDocumentBuilder()
    val outlineRoot = builder.parse(outlineSvg).documentElement
    val landCoverRoot = builder.parse(landCoverSvg).documentElement

    val mapW = outlineRoot.getAttribute("width").toDoubleOrNull() ?: DEFAULT_MAP_WIDTH
    val mapH = outlineRoot.getAttribute("height").toDoubleOrNull() ?: DEFAULT_MAP_HEIGHT
    val canvasW = mapH * (OG_WIDTH.toDouble() / OG_HEIGHT.toDouble())
    val marginX = (canvasW - mapW) / 2.0

    val previewDoc = builder.newDocument()
    val previewSvg = previewDoc.createElementNS(SVG_NS, "svg").apply {
        setAttribute("xmlns", SVG_NS)
        setAttribute(
            "viewBox",
            String.format(Locale.ROOT, "%.2f 0 %.2f %.2f", -marginX, canvasW, mapH),
        )
        setAttribute("width", (OG_WIDTH * SUPERSAMPLE_SCALE).toString())
        setAttribute("height", (OG_HEIGHT * SUPERSAMPLE_SCALE).toString())
    }
    previewDoc.appendChild(previewSvg)

    var lcChild: Node? = landCoverRoot.firstChild
    while (lcChild != null) {
        if (lcChild is Element && localNameOf(lcChild) == "defs") {
            previewSvg.appendChild(cloneIntoSvgDocument(previewDoc, lcChild))
        }
        lcChild = lcChild.nextSibling
    }

    val oceanBg = previewDoc.createElementNS(SVG_NS, "rect").apply {
        setAttribute("x", String.format(Locale.ROOT, "%.2f", -marginX - BORDER_PAD))
        setAttribute("y", (-BORDER_PAD).toInt().toString())
        setAttribute("width", String.format(Locale.ROOT, "%.2f", canvasW + BORDER_PAD * 2))
        setAttribute("height", String.format(Locale.ROOT, "%.2f", mapH + BORDER_PAD * 2))
        setAttribute("fill", DEEP_OCEAN_COLOR)
    }
    previewSvg.appendChild(oceanBg)

    val buckets = classifyOutlineLayers(outlineRoot)
    appendPreviewLayers(previewDoc, previewSvg, buckets, landCoverRoot)

    val transformer = TransformerFactory.newInstance().newTransformer().apply {
        setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
    }
    val writer = StringWriter()
    transformer.transform(DOMSource(previewDoc), StreamResult(writer))
    return writer.toString()
}

/**
 * Generates a 1200x630 supersampled WebP OpenGraph preview image (`images/veldekar-map-preview.webp`)
 * by compositing `veldekar-outline.svg` and `veldekar-land-cover.svg` and rasterizing via ImageMagick.
 */
@CacheableTask
abstract class GenerateMapPreviewTask @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val outlineSvgFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val landCoverSvgFile: RegularFileProperty

    @get:Input
    abstract val magickVersion: Property<String>

    @get:Input
    abstract val quality: Property<Int>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        group = "veldekar"
        description = "Generates the 1200x630 OpenGraph WebP preview image for /map from vector map SVGs."
        quality.convention(DEFAULT_WEBP_QUALITY)
    }

    @TaskAction
    fun generate() {
        val outlineFile = outlineSvgFile.get().asFile
        val landCoverFile = landCoverSvgFile.get().asFile
        check(outlineFile.isFile) { "Outline SVG not found: ${outlineFile.absolutePath}" }
        check(landCoverFile.isFile) { "Land cover SVG not found: ${landCoverFile.absolutePath}" }

        val publicOutputRoot = outputDir.get().dir("public").asFile
        if (publicOutputRoot.exists()) {
            publicOutputRoot.deleteRecursively()
        }
        val imagesOutputDir = File(publicOutputRoot, "images")
        imagesOutputDir.mkdirs()

        val previewSvgXml = buildPreviewSvgXml(outlineFile, landCoverFile)
        val tempSvgFile = File(temporaryDir, "map-preview.svg")
        tempSvgFile.parentFile?.mkdirs()
        tempSvgFile.writeText(previewSvgXml, Charsets.UTF_8)

        val outputFile = File(imagesOutputDir, OUTPUT_FILE_NAME)
        val magickPath = findMagickPath()
        execMagick(
            magickPath,
            listOf(
                tempSvgFile.absolutePath,
                "-resize",
                "${OG_WIDTH}x$OG_HEIGHT!",
                "-quality",
                quality.get().toString(),
                "-define",
                "webp:method=6",
                outputFile.absolutePath,
            ),
        )

        logger.lifecycle(
            "Generated map OpenGraph preview at ${outputFile.absolutePath} (${outputFile.length()} bytes)"
        )
    }

    private fun execMagick(magickPath: String, magickArgs: List<String>) {
        val stderrBuffer = ByteArrayOutputStream()
        val result = execOperations.exec {
            executable = magickPath
            args = magickArgs
            errorOutput = stderrBuffer
            isIgnoreExitValue = true
        }
        val filteredStderr = stderrBuffer
            .toString(Charsets.UTF_8)
            .lineSequence()
            .filterNot { it.startsWith(SANDBOX_EXTENSION_WARNING_PREFIX) }
            .joinToString(System.lineSeparator())
            .trim()
        if (filteredStderr.isNotEmpty()) {
            logger.warn(filteredStderr)
        }
        result.assertNormalExitValue()
    }

    companion object {
        private const val OUTPUT_FILE_NAME = "veldekar-map-preview.webp"
        private const val DEFAULT_WEBP_QUALITY = 92
        private const val SANDBOX_EXTENSION_WARNING_PREFIX =
            "sandbox_extension_issue_file_to_process failed for "
    }
}
