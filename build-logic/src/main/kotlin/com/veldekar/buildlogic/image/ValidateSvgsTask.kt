package com.veldekar.buildlogic.image

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.intellij.lang.annotations.Language
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.ErrorHandler
import org.xml.sax.InputSource
import org.xml.sax.SAXParseException
import java.io.File
import java.io.StringReader
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class SvgViolation(
    val path: String,
    val reason: String,
)

private val DATA_IMAGE_URI_REGEX = Regex("data:image/", RegexOption.IGNORE_CASE)
private val DATA_BASE64_URI_REGEX = Regex("data:[^;\\s\"']+;base64,", RegexOption.IGNORE_CASE)
private val ABSOLUTE_PATH_URI_REGEX = Regex("^(file://|/|[A-Za-z]:\\\\)", RegexOption.IGNORE_CASE)

private val SILENT_THROWING_ERROR_HANDLER = object : ErrorHandler {
    override fun warning(exception: SAXParseException) = Unit

    override fun error(exception: SAXParseException) {
        throw exception
    }

    override fun fatalError(exception: SAXParseException) {
        throw exception
    }
}

private fun parseSvgXml(content: String): Document {
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }
    val builder = factory.newDocumentBuilder()
    builder.setErrorHandler(SILENT_THROWING_ERROR_HANDLER)
    return builder.parse(InputSource(StringReader(content)))
}

internal fun validateSvgContent(displayPath: String, @Language("XML") content: String): List<SvgViolation> {
    val violations = mutableListOf<SvgViolation>()

    val dataImageMatch = DATA_IMAGE_URI_REGEX.find(content)
    if (dataImageMatch != null) {
        val lineNo = content.substring(0, dataImageMatch.range.first).count { it == '\n' } + 1
        violations.add(
            SvgViolation(
                path = "$displayPath:$lineNo",
                reason = "embedded bitmap 'data:image/' URI is forbidden; link an external image instead",
            )
        )
    } else {
        val base64Match = DATA_BASE64_URI_REGEX.find(content)
        if (base64Match != null) {
            val lineNo = content.substring(0, base64Match.range.first).count { it == '\n' } + 1
            violations.add(
                SvgViolation(
                    path = "$displayPath:$lineNo",
                    reason = "embedded base64 'data:' URI (${base64Match.value}) is forbidden",
                )
            )
        }
    }

    val document = try {
        parseSvgXml(content)
    } catch (e: Exception) {
        violations.add(
            SvgViolation(
                path = displayPath,
                reason = "malformed XML: ${e.message ?: e::class.simpleName}",
            )
        )
        return violations
    }

    val elements = document.getElementsByTagName("*")
    for (i in 0 until elements.length) {
        val element = elements.item(i) as? Element ?: continue
        val localName = (element.localName ?: element.tagName.substringAfter(':')).lowercase(Locale.ROOT)
        if (localName == "script") {
            violations.add(
                SvgViolation(
                    path = displayPath,
                    reason = "<script> elements are forbidden in SVG files",
                )
            )
        }
        val attrs = element.attributes
        for (j in 0 until attrs.length) {
            val attr = attrs.item(j)
            val attrLocal = (attr.localName ?: attr.nodeName.substringAfter(':')).lowercase(Locale.ROOT)
            val attrValue = attr.nodeValue?.trim().orEmpty()
            if ((attrLocal == "href" || attrLocal == "absref") && ABSOLUTE_PATH_URI_REGEX.containsMatchIn(attrValue)) {
                violations.add(
                    SvgViolation(
                        path = displayPath,
                        reason = "attribute ${attr.nodeName}='$attrValue' uses an absolute or file:// path; " +
                            "use a relative path instead",
                    )
                )
            }
        }
    }

    return violations
}

internal fun validateSvgTrees(
    svgSourceDir: File?,
    publicResourcesDir: File?,
    sourceImagesDir: File?,
): Pair<Int, List<SvgViolation>> {
    val violations = mutableListOf<SvgViolation>()
    var checkedCount = 0

    if (publicResourcesDir != null && publicResourcesDir.isDirectory) {
        publicResourcesDir.walkTopDown()
            .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
            .sortedBy { it.invariantSeparatorsPath }
            .forEach { file ->
                val rel = file.relativeTo(publicResourcesDir).invariantSeparatorsPath
                violations.add(
                    SvgViolation(
                        path = "site/src/jsMain/resources/public/$rel",
                        reason = "deployable SVGs must live under 'site/src/svg/' rather than 'public/' " +
                            "so :site:optimizeSvgs optimizes them",
                    )
                )
            }
    }

    val dirsToScan = listOfNotNull(
        svgSourceDir?.takeIf { it.isDirectory }?.let { it to "site/src/svg" },
        sourceImagesDir?.takeIf { it.isDirectory }?.let { it to "images" },
    )

    for ((dir, displayPrefix) in dirsToScan) {
        dir.walkTopDown()
            .filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
            .sortedBy { it.invariantSeparatorsPath }
            .forEach { file ->
                checkedCount++
                val rel = file.relativeTo(dir).invariantSeparatorsPath
                violations.addAll(validateSvgContent("$displayPrefix/$rel", file.readText()))
            }
    }

    return checkedCount to violations
}

/**
 * Gradle verification task that checks all repository SVGs for embedded bitmaps,
 * absolute/file:// links, `<script>` tags, malformed XML, and stray unoptimized SVGs in `public/`.
 */
@CacheableTask
abstract class ValidateSvgsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val svgSourceDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val publicResourcesDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceImagesDir: DirectoryProperty

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    init {
        group = "verification"
        description = "Validates SVG files against embedded bitmaps, invalid XML, and stray public SVGs."
    }

    @TaskAction
    fun validate() {
        val (checkedCount, violations) = validateSvgTrees(
            svgSourceDir = svgSourceDir.orNull?.asFile,
            publicResourcesDir = publicResourcesDir.orNull?.asFile,
            sourceImagesDir = sourceImagesDir.orNull?.asFile,
        )

        if (violations.isNotEmpty()) {
            val details = violations.joinToString("\n") { v -> "  - ${v.path}: ${v.reason}" }
            throw IllegalStateException(
                "SVG validation failed (${violations.size} violation(s)):\n$details"
            )
        }

        val outFile = reportFile.get().asFile
        outFile.parentFile?.mkdirs()
        outFile.writeText("OK ($checkedCount SVG(s) validated)\n")
        logger.info("Validated {} SVG(s) with 0 violations", checkedCount)
    }
}
