package com.veldekar.buildlogic.audit

import java.io.File
import java.util.Locale

internal class NonHtmlReferenceExtractor {

    fun extract(file: File, relPath: String, ctx: ExtractionContext) {
        val ext = file.extension.lowercase(Locale.ROOT)
        val fileName = file.name.lowercase(Locale.ROOT)
        when {
            ext == "js" || ext == "mjs" -> extractJs(file.readText(), relPath, ctx)
            ext == "css" -> {
                val text = file.readText()
                extractCssUrls(text, relPath, "css:url", ctx)
                CSS_IMPORT_REGEX.findAll(text).forEach { match ->
                    ctx.recordResolved(relPath, match.groupValues[1], "css:import", EdgeStrength.HTML_DIRECT)
                }
            }
            ext == "svg" -> {
                val text = file.readText()
                SVG_HREF_REGEX.findAll(text).forEach { match ->
                    ctx.recordResolved(relPath, match.groupValues[1], "svg:href", EdgeStrength.HTML_DIRECT)
                }
                extractCssUrls(text, relPath, "svg:css-url", ctx)
            }
            ext == "md" || fileName == "llms.txt" -> {
                MD_LINK_REGEX.findAll(file.readText()).forEach { match ->
                    val edgeKind = if (match.value.startsWith("!")) "md:image" else "md:link"
                    ctx.recordResolved(relPath, match.groupValues[1], edgeKind, EdgeStrength.HTML_DIRECT)
                }
            }
            fileName == "robots.txt" -> {
                ROBOTS_SITEMAP_REGEX.findAll(file.readText()).forEach { match ->
                    ctx.recordResolved(relPath, match.groupValues[1], "txt:robots-sitemap", EdgeStrength.HTML_DIRECT)
                }
            }
            ext == "xml" -> {
                val text = file.readText()
                if (text.contains("<urlset")) {
                    XML_LOC_REGEX.findAll(text).forEach { match ->
                        ctx.recordResolved(relPath, match.groupValues[1], "xml:sitemap-loc", EdgeStrength.DISCOVERY)
                    }
                }
            }
        }
    }

    fun extractCssUrls(text: String, relPath: String, edgeKind: String, ctx: ExtractionContext) {
        CSS_URL_REGEX.findAll(text).forEach { match ->
            ctx.recordResolved(relPath, match.groupValues[1], edgeKind, EdgeStrength.HTML_DIRECT)
        }
    }

    private fun extractJs(text: String, relPath: String, ctx: ExtractionContext) {
        SOURCE_MAP_REGEX.findAll(text).forEach { match ->
            val mapTarget = match.groupValues[1].trim()
            val resolved = ctx.resolver.resolve(mapTarget, relPath)
            if (resolved is SitePathResolver.ResolveResult.Matched && resolved.path != relPath) {
                ctx.addEdge(relPath, resolved.path, "js:source-map", EdgeStrength.SOURCE_MAP, match.value.trim())
            }
        }

        val strength = if (relPath == "veldekar.js") EdgeStrength.JS_BUNDLE else EdgeStrength.HTML_DIRECT
        JS_STRING_LITERAL_REGEX.findAll(text).forEach { match ->
            val literal = match.groupValues[2].trim()
            if (isTemplatePath(literal)) {
                val pattern = buildTemplateRegex(literal)
                ctx.exportedFiles.filter { exported -> pattern.matches(exported) }.forEach { matched ->
                    ctx.addEdge(relPath, matched, "js:url-template", strength, literal)
                }
            } else if (looksLikeAssetOrRoute(literal)) {
                val resolved = ctx.resolver.resolve(literal, relPath)
                if (resolved is SitePathResolver.ResolveResult.Matched && resolved.path != relPath) {
                    ctx.addEdge(relPath, resolved.path, "js:string-literal", strength, literal)
                }
            }
        }
    }

    private fun isTemplatePath(literal: String): Boolean =
        literal.contains('/') &&
            (literal.contains("{z}") || literal.contains("{x}") || literal.contains("{y}")) &&
            STATIC_EXTENSIONS.any { ext -> literal.lowercase(Locale.ROOT).endsWith(ext) }

    private fun buildTemplateRegex(template: String): Regex {
        val trimmed = template.removePrefix("/")
        val sb = StringBuilder("^")
        var lastEnd = 0
        TEMPLATE_PLACEHOLDER_REGEX.findAll(trimmed).forEach { match ->
            if (match.range.first > lastEnd) {
                sb.append(Regex.escape(trimmed.substring(lastEnd, match.range.first)))
            }
            sb.append("[^/]+")
            lastEnd = match.range.last + 1
        }
        if (lastEnd < trimmed.length) {
            sb.append(Regex.escape(trimmed.substring(lastEnd)))
        }
        sb.append("$")
        return Regex(sb.toString())
    }

    private fun looksLikeAssetOrRoute(literal: String): Boolean {
        if (literal.any { ch -> ch.isWhitespace() || ch == '<' || ch == '>' || ch == '{' || ch == '}' || ch == '*' }) {
            return false
        }
        val lower = literal.lowercase(Locale.ROOT)
        val hasStaticExt = STATIC_EXTENSIONS.any { ext -> lower.endsWith(ext) }
        val isSlashPath = literal.startsWith("/") && literal.length in 2..MAX_ROUTE_LITERAL_LENGTH
        val isRelativeAssetPath = literal.contains('/') && !literal.startsWith("//") && hasStaticExt
        return hasStaticExt || isSlashPath || isRelativeAssetPath
    }

    companion object {
        private const val MAX_ROUTE_LITERAL_LENGTH = 120
        private val SOURCE_MAP_REGEX = Regex("""//[#@]\s*sourceMappingURL=([^\s*]+)""")
        private val JS_STRING_LITERAL_REGEX = Regex(
            """(['"])((?:https?://|/|\.{1,2}/)[^'"\\\r\n\s;()<>]{1,200}|""" +
                """/?[A-Za-z0-9_.% -]+(?:/[A-Za-z0-9_.% -]+)*\.(?:webp|png|jpg|jpeg|gif|svg|mp4|js|css|html|md|xml|txt|json|ico|woff2|map))\1""",
        )
        private val CSS_URL_REGEX = Regex("""url\(\s*['"]?([^'")\s]+)['"]?\s*\)""")
        private val CSS_IMPORT_REGEX = Regex("""@import\s+['"]([^'"]+)['"]""")
        private val SVG_HREF_REGEX = Regex("""(?:xlink:)?href\s*=\s*['"]([^'"]+)['"]""")
        private val MD_LINK_REGEX = Regex("""!?\[[^\]]*\]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
        private val ROBOTS_SITEMAP_REGEX = Regex("""(?im)^\s*Sitemap:\s*(\S+)""")
        private val XML_LOC_REGEX = Regex("""<loc>([^<]+)</loc>""")
        private val TEMPLATE_PLACEHOLDER_REGEX = Regex("""\{[a-zA-Z0-9_]+\}""")

        private val STATIC_EXTENSIONS = setOf(
            ".webp", ".png", ".jpg", ".jpeg", ".gif", ".svg", ".mp4",
            ".js", ".css", ".html", ".md", ".xml", ".txt", ".json", ".ico", ".woff2",
        )
    }
}
