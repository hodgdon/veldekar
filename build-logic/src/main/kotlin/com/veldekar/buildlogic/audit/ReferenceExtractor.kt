package com.veldekar.buildlogic.audit

import org.jsoup.Jsoup
import java.io.File
import java.util.Locale

internal data class EdgeKey(
    val from: String,
    val target: String,
    val edgeKind: String,
    val strength: EdgeStrength,
)

internal class ExtractionContext(
    val resolver: SitePathResolver,
    val exportedFiles: Set<String>,
    val edgeMap: MutableMap<EdgeKey, ExtractedReference> = linkedMapOf(),
    val danglingSet: MutableSet<DanglingReference> = linkedSetOf(),
) {
    fun recordResolved(
        from: String,
        rawUrl: String,
        edgeKind: String,
        strength: EdgeStrength,
    ) {
        when (val result = resolver.resolve(rawUrl, from)) {
            is SitePathResolver.ResolveResult.Matched -> {
                if (result.path != from) {
                    addEdge(from, result.path, edgeKind, strength, rawUrl.trim())
                }
            }
            is SitePathResolver.ResolveResult.Dangling -> {
                danglingSet.add(DanglingReference(from = from, rawReference = rawUrl.trim(), edgeKind = edgeKind))
            }
            SitePathResolver.ResolveResult.Ignored -> Unit
        }
    }

    fun addEdge(
        from: String,
        target: String,
        edgeKind: String,
        strength: EdgeStrength,
        evidence: String,
    ) {
        val key = EdgeKey(from = from, target = target, edgeKind = edgeKind, strength = strength)
        edgeMap.putIfAbsent(
            key,
            ExtractedReference(from = from, target = target, edgeKind = edgeKind, strength = strength, evidence = evidence),
        )
    }
}

class ReferenceExtractor {

    data class ExtractionResult(
        val edges: List<ExtractedReference>,
        val dangling: List<DanglingReference>,
    )

    private val nonHtmlExtractor = NonHtmlReferenceExtractor()

    fun extractAll(
        exportDir: File,
        exportedFiles: Set<String>,
        siteUrl: String,
    ): ExtractionResult {
        val ctx = ExtractionContext(
            resolver = SitePathResolver(siteUrl, exportedFiles),
            exportedFiles = exportedFiles,
        )

        for (relPath in exportedFiles.sorted()) {
            val file = File(exportDir, relPath)
            if (file.isFile) {
                extractFile(file, relPath, ctx)
            }
        }

        return ExtractionResult(
            edges = ctx.edgeMap.values.toList(),
            dangling = ctx.danglingSet.toList(),
        )
    }

    private fun extractFile(file: File, relPath: String, ctx: ExtractionContext) {
        val ext = file.extension.lowercase(Locale.ROOT)
        if (ext == "html" || ext == "htm") {
            extractHtml(file, relPath, ctx)
        } else {
            nonHtmlExtractor.extract(file, relPath, ctx)
        }
    }

    private fun extractHtml(file: File, relPath: String, ctx: ExtractionContext) {
        val doc = Jsoup.parse(file, "UTF-8")
        doc.select("a[href], area[href]").forEach { el ->
            ctx.recordResolved(relPath, el.attr("href"), "html:a-href", EdgeStrength.HTML_DIRECT)
        }
        doc.select("link[href]").forEach { el ->
            if (!el.attr("rel").equals("canonical", ignoreCase = true)) {
                ctx.recordResolved(relPath, el.attr("href"), "html:link-href", EdgeStrength.HTML_DIRECT)
            }
        }
        doc.select("img[src]").forEach { el ->
            ctx.recordResolved(relPath, el.attr("src"), "html:img-src", EdgeStrength.HTML_DIRECT)
        }
        doc.select("img[srcset], source[srcset]").forEach { el ->
            for (candidate in parseSrcset(el.attr("srcset"))) {
                ctx.recordResolved(relPath, candidate, "html:img-srcset", EdgeStrength.HTML_DIRECT)
            }
        }
        doc.select("source[src], video[src], video[poster], audio[src], iframe[src]").forEach { el ->
            val raw = el.attr("src").ifBlank { el.attr("poster") }
            ctx.recordResolved(relPath, raw, "html:media-src", EdgeStrength.HTML_DIRECT)
        }
        doc.select("script[src]").forEach { el ->
            ctx.recordResolved(relPath, el.attr("src"), "html:script-src", EdgeStrength.HTML_DIRECT)
        }
        doc.select("meta[property=og:image]").forEach { el ->
            ctx.recordResolved(relPath, el.attr("content"), "html:meta-og-image", EdgeStrength.HTML_DIRECT)
        }
        doc.select("meta[property=twitter:image], meta[name=twitter:image]").forEach { el ->
            ctx.recordResolved(relPath, el.attr("content"), "html:meta-twitter-image", EdgeStrength.HTML_DIRECT)
        }
        doc.select("style").forEach { styleEl ->
            nonHtmlExtractor.extractCssUrls(styleEl.data(), relPath, "html:css-url", ctx)
        }
        doc.select("[style]").forEach { el ->
            nonHtmlExtractor.extractCssUrls(el.attr("style"), relPath, "html:css-url", ctx)
        }
        doc.select("svg image[href], svg image[xlink:href]").forEach { el ->
            val raw = el.attr("href").ifBlank { el.attr("xlink:href") }
            ctx.recordResolved(relPath, raw, "html:svg-image", EdgeStrength.HTML_DIRECT)
        }
    }

    private fun parseSrcset(srcset: String): List<String> =
        srcset.split(',').mapNotNull { part ->
            part.trim().split(WHITESPACE_REGEX).firstOrNull()?.takeIf { token -> token.isNotEmpty() }
        }

    companion object {
        private val WHITESPACE_REGEX = Regex("""\s+""")
    }
}
