package com.veldekar.buildlogic.convention

import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.intellij.lang.annotations.Language
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat

/**
 * Post-processes exported HTML files (`veldekar.js` cache-busting, deferred script loading, and preload hints).
 *
 * Appends the first 8 hex characters of the SHA-256 hash of the exported `veldekar.js` bundle
 * (falling back to [version] if `veldekar.js` is not present) to `/veldekar.js`, marks the script
 * as `defer`, and injects `<link rel="preload">` hints for high-priority LCP images and `/map` Leaflet assets.
 */
abstract class PostProcessExportedHtmlTask : DefaultTask() {
    @get:InputDirectory
    abstract val inputDir: DirectoryProperty

    @get:Input
    abstract val version: Property<String>

    @get:Input
    abstract val leafletVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        group = "veldekar"
        description = "Post-process exported HTML files (cache-busting, deferred script, and preload hints)"
    }

    @TaskAction
    fun execute() {
        val exportDir = inputDir.asFile.get()
        if (!exportDir.exists()) {
            logger.info("Export directory not found at ${exportDir.absolutePath}")
            return
        }

        val scriptFile = File(exportDir, SCRIPT_FILENAME)
        val cacheBuster = if (scriptFile.isFile) {
            computeSha256Prefix(scriptFile)
        } else {
            version.get()
        }
        logger.info("adding cache buster $cacheBuster to $outputDir")
        val htmlFiles = exportDir.walkTopDown().filter { it.extension == "html" }.toList()
        val resolvedLeafletVersion = leafletVersion.get()

        var updatedCount = 0
        htmlFiles.forEach { htmlFile ->
            val content = htmlFile.readText()
            val relativePath = htmlFile.relativeTo(exportDir).invariantSeparatorsPath
            val updatedContent = applyLcpHintsToHtml(
                applyCacheBustingToHtml(content, cacheBuster),
                relativePath,
                resolvedLeafletVersion,
            )
            if (updatedContent != content) {
                htmlFile.writeText(updatedContent)
                updatedCount++
            }
        }

        logger.lifecycle("Post-processed $updatedCount exported HTML files with cache buster $cacheBuster")
    }

    companion object {
        private const val SCRIPT_FILENAME = "veldekar.js"
        private const val HASH_BUFFER_SIZE = 8192
        private const val HASH_BYTE_COUNT = 4
        private val SCRIPT_TAG_REGEX = Regex("""<script src="/veldekar\.js(?:\?v=[^"]*)?"></script>""")
        private val DEFER_SCRIPT_REGEX = Regex("""<script src="(/veldekar\.js(?:\?v=[^"]*)?)"></script>""")
        private val HIGH_PRIORITY_IMG_REGEX = Regex("""<img\b[^>]*\bfetchpriority="high"[^>]*>""")
        private val IMG_SRC_REGEX = Regex("""\bsrc="([^"]+)"""")
        private val HEAD_CLOSE_REGEX = Regex("""</head>""", RegexOption.IGNORE_CASE)

        internal fun computeSha256Prefix(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(HASH_BUFFER_SIZE)
                var bytesRead = input.read(buffer)
                while (bytesRead != -1) {
                    digest.update(buffer, 0, bytesRead)
                    bytesRead = input.read(buffer)
                }
            }
            return HexFormat.of().formatHex(digest.digest(), 0, HASH_BYTE_COUNT)
        }

        internal fun applyCacheBustingToHtml(@Language("HTML") content: String, cacheBuster: String): String {
            val replacement = Regex.escapeReplacement("""<script src="/veldekar.js?v=$cacheBuster"></script>""")
            return content.replace(SCRIPT_TAG_REGEX, replacement)
        }

        internal fun applyLcpHintsToHtml(
            @Language("HTML") content: String,
            relativePath: String,
            leafletVersion: String = "",
        ): String {
            var updated = content.replace(DEFER_SCRIPT_REGEX) { match ->
                """<script defer src="${match.groupValues[1]}"></script>"""
            }

            val hints = mutableListOf<String>()

            val highPriorityImg = HIGH_PRIORITY_IMG_REGEX.find(updated)?.value
            val imgSrc = highPriorityImg?.let { IMG_SRC_REGEX.find(it)?.groupValues?.get(1) }
            if (!imgSrc.isNullOrBlank() && !imgSrc.startsWith("data:")) {
                val normalizedHref = if (imgSrc.startsWith("/") || imgSrc.startsWith("http")) imgSrc else "/$imgSrc"
                val preloadTag = """<link rel="preload" as="image" href="$normalizedHref" fetchpriority="high">"""
                if (!updated.contains(preloadTag)) {
                    hints += preloadTag
                }
            }

            if (relativePath == "map.html") {
                val leafletQuery = if (leafletVersion.isNotBlank()) "?v=$leafletVersion" else ""
                val mapHints = listOf(
                    """<link rel="preload" as="style" href="/leaflet/leaflet.css$leafletQuery">""",
                    """<link rel="preload" as="script" href="/leaflet/leaflet-global.js$leafletQuery">""",
                    """<link rel="preload" as="script" href="/leaflet/countries.js">""",
                )
                mapHints.forEach { tag ->
                    if (!updated.contains(tag)) {
                        hints += tag
                    }
                }
            }

            if (hints.isNotEmpty()) {
                val injection = hints.joinToString("\n  ", postfix = "\n ")
                updated = HEAD_CLOSE_REGEX.replaceFirst(updated, Regex.escapeReplacement("$injection</head>"))
            }

            return updated
        }
    }
}

class HtmlPostProcessPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val catalogLeafletVersion = project.extensions
            .findByType(VersionCatalogsExtension::class.java)
            ?.find("libs")
            ?.orElse(null)
            ?.findVersion("leaflet")
            ?.orElse(null)
            ?.requiredVersion

        project.tasks.register<PostProcessExportedHtmlTask>("postProcessExportedHtml") {
            inputDir.convention(project.layout.buildDirectory.dir("../.kobweb/site"))
            version.convention(project.version.toString())
            leafletVersion.convention(catalogLeafletVersion ?: "")
            outputDir.convention(inputDir)
        }

        // Make HTML post-processing run automatically after Kobweb's export task if it exists
        project.tasks.named("kobwebExport") {
            finalizedBy("postProcessExportedHtml")
        }
    }
}
