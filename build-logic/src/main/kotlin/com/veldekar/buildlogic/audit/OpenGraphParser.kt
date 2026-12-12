package com.veldekar.buildlogic.audit

import org.intellij.lang.annotations.Language
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

class OpenGraphParser {

    fun parseSitemapUrls(@Language("XML") xml: String): List<String> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        return doc.select("loc")
            .map { el -> el.text().trim() }
            .filter { url -> url.isNotEmpty() }
            .distinct()
    }

    fun parseHtmlMetadata(htmlBytes: ByteArray): OpenGraphMetadata {
        val html = String(htmlBytes, Charsets.UTF_8)
        val headCloseMatch = HEAD_CLOSE_REGEX.find(html)
        val headEndByteOffset = headCloseMatch?.let { match ->
            html.substring(0, match.range.first).toByteArray(Charsets.UTF_8).size
        } ?: -1

        val doc = Jsoup.parse(html)
        val head = doc.head()
        val byProperty = linkedMapOf<String, String>()
        val byName = linkedMapOf<String, String>()
        val twitterPropertyTags = linkedSetOf<String>()

        head.select("meta").forEach { el ->
            val content = el.attr("content")
            val prop = el.attr("property").trim().lowercase()
            val name = el.attr("name").trim().lowercase()
            if (prop.isNotEmpty()) {
                byProperty[prop] = content
                if (prop.startsWith("twitter:")) {
                    twitterPropertyTags += prop
                }
            }
            if (name.isNotEmpty()) {
                byName[name] = content
            }
        }

        fun twitterTag(key: String): String? = byName[key] ?: byProperty[key]

        return OpenGraphMetadata(
            pageTitle = head.selectFirst("title")?.text()?.trim()?.ifBlank { null },
            ogTitle = byProperty["og:title"],
            ogDescription = byProperty["og:description"],
            ogUrl = byProperty["og:url"],
            ogSiteName = byProperty["og:site_name"],
            ogType = byProperty["og:type"],
            ogImage = byProperty["og:image"],
            ogImageWidth = byProperty["og:image:width"]?.trim()?.toIntOrNull(),
            ogImageHeight = byProperty["og:image:height"]?.trim()?.toIntOrNull(),
            ogImageAlt = byProperty["og:image:alt"],
            twitterCard = twitterTag("twitter:card"),
            twitterTitle = twitterTag("twitter:title"),
            twitterDescription = twitterTag("twitter:description"),
            twitterImage = twitterTag("twitter:image"),
            twitterImageAlt = twitterTag("twitter:image:alt"),
            themeColor = byName["theme-color"]?.trim()?.ifBlank { null },
            twitterPropertyTags = twitterPropertyTags.sorted(),
            headEndByteOffset = headEndByteOffset,
            htmlSizeBytes = htmlBytes.size,
        )
    }

    fun classifyRoute(route: String): OpenGraphPageCategory =
        when {
            SESSION_ROUTE_REGEX.matches(route) -> OpenGraphPageCategory.SESSION
            route.startsWith("/spell-") -> OpenGraphPageCategory.SPELL
            else -> OpenGraphPageCategory.CORE
        }

    fun urlsMatchCanonical(actual: String, expected: String, siteUrl: String): Boolean {
        val base = siteUrl.trimEnd('/')
        if (expected == base || expected == "$base/") {
            return actual == base || actual == "$base/"
        }
        return actual == expected
    }

    @Suppress("CyclomaticComplexMethod")
    fun evaluateIssues(
        target: OpenGraphTarget,
        metadata: OpenGraphMetadata,
        httpTrace: HttpTrace? = null,
        imageAudit: ImageAuditInfo? = null,
    ): List<OpenGraphIssue> {
        val route = target.route
        val canonicalUrl = target.canonicalUrl
        val siteUrl = target.siteUrl
        val issues = mutableListOf<OpenGraphIssue>()

        if (httpTrace != null && (httpTrace.error != null || httpTrace.finalStatus != 200)) {
            val detail = httpTrace.error ?: "HTTP ${httpTrace.finalStatus}"
            issues += OpenGraphIssue(OpenGraphSeverity.ERROR, "HTTP_ERROR", "Page fetch failed ($detail)")
        }
        if (metadata.ogTitle.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.ERROR, "MISSING_OG_TITLE", "Missing og:title meta tag")
        }
        if (metadata.ogDescription.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.ERROR, "MISSING_OG_DESCRIPTION", "Missing og:description meta tag")
        }
        if (metadata.ogImage.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.ERROR, "MISSING_OG_IMAGE", "Missing og:image meta tag")
        } else {
            val allowHttpLocal = siteUrl.startsWith("http://") && metadata.ogImage.startsWith("http://")
            if (!metadata.ogImage.startsWith("https://") && !allowHttpLocal) {
                issues += OpenGraphIssue(
                    OpenGraphSeverity.ERROR,
                    "NON_ABSOLUTE_OG_IMAGE",
                    "og:image must be an absolute https:// URL (found '${metadata.ogImage}')",
                )
            }
            val cleanImgPath = metadata.ogImage.substringBefore('?').substringBefore('#').lowercase()
            if (cleanImgPath.endsWith(".svg")) {
                issues += OpenGraphIssue(
                    OpenGraphSeverity.ERROR,
                    "IMAGE_SVG_UNSUPPORTED",
                    "Discord does not render SVG images in og:image ('${metadata.ogImage}')",
                )
            }
        }
        if (metadata.ogUrl.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.ERROR, "MISSING_OG_URL", "Missing og:url meta tag")
        } else if (!urlsMatchCanonical(metadata.ogUrl, canonicalUrl, siteUrl)) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.ERROR,
                "OG_URL_MISMATCH",
                "og:url '${metadata.ogUrl}' does not match canonical URL '$canonicalUrl'",
            )
        }

        if (imageAudit != null) {
            evaluateImageAuditIssues(metadata, imageAudit, issues)
        }

        if (metadata.headEndByteOffset < 0 || metadata.headEndByteOffset > HEAD_OFFSET_ERROR) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.ERROR,
                "HEAD_TOO_LATE",
                "</head> closes at byte ${metadata.headEndByteOffset} (> $HEAD_OFFSET_ERROR bytes)",
            )
        } else if (metadata.headEndByteOffset > HEAD_OFFSET_WARN) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "HEAD_OFFSET_LARGE",
                "</head> closes at byte ${metadata.headEndByteOffset} (> $HEAD_OFFSET_WARN bytes)",
            )
        }

        evaluateMetadataWarningsAndNotices(route, metadata, httpTrace, issues)
        return issues
    }

    private fun evaluateImageAuditIssues(
        metadata: OpenGraphMetadata,
        imageAudit: ImageAuditInfo,
        issues: MutableList<OpenGraphIssue>,
    ) {
        if (imageAudit.error != null || (imageAudit.status != null && imageAudit.status != 200)) {
            val detail = imageAudit.error ?: "HTTP ${imageAudit.status}"
            issues += OpenGraphIssue(
                OpenGraphSeverity.ERROR,
                "IMAGE_UNREACHABLE",
                "og:image could not be loaded ($detail)",
            )
        }
        val mime = imageAudit.contentType?.substringBefore(';')?.trim()?.lowercase()
        if (mime != null && (!mime.startsWith("image/") || mime == "image/svg+xml")) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.ERROR,
                "IMAGE_BAD_CONTENT_TYPE",
                "og:image returned unsupported Content-Type '$mime'",
            )
        }
        val sizeBytes = imageAudit.sizeBytes
        if (sizeBytes != null) {
            if (sizeBytes > MAX_IMAGE_BYTES_ERROR) {
                issues += OpenGraphIssue(
                    OpenGraphSeverity.ERROR,
                    "IMAGE_TOO_LARGE",
                    "og:image is $sizeBytes bytes (> 8 MB Discord limit)",
                )
            } else if (sizeBytes > MAX_IMAGE_BYTES_WARN) {
                issues += OpenGraphIssue(
                    OpenGraphSeverity.WARNING,
                    "IMAGE_LARGE_WARNING",
                    "og:image is $sizeBytes bytes (> 2 MB)",
                )
            }
        }
        if (
            metadata.ogImageWidth != null &&
            metadata.ogImageHeight != null &&
            imageAudit.actualWidth != null &&
            imageAudit.actualHeight != null &&
            (metadata.ogImageWidth != imageAudit.actualWidth || metadata.ogImageHeight != imageAudit.actualHeight)
        ) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "IMAGE_DIMENSIONS_MISMATCH",
                "Declared ${metadata.ogImageWidth}x${metadata.ogImageHeight} differs from actual " +
                    "${imageAudit.actualWidth}x${imageAudit.actualHeight}",
            )
        }
    }

    private fun evaluateMetadataWarningsAndNotices(
        route: String,
        metadata: OpenGraphMetadata,
        httpTrace: HttpTrace?,
        issues: MutableList<OpenGraphIssue>,
    ) {
        if (metadata.twitterPropertyTags.isNotEmpty()) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "TWITTER_PROPERTY_INSTEAD_OF_NAME",
                "Twitter tags use property= instead of name=: ${metadata.twitterPropertyTags.joinToString(", ")}",
            )
        }
        if (metadata.twitterCard != "summary_large_image") {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "TWITTER_CARD_NOT_LARGE",
                "twitter:card is '${metadata.twitterCard ?: "(missing)"}' instead of 'summary_large_image'",
            )
        }
        if (metadata.ogImageAlt.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.WARNING, "MISSING_OG_IMAGE_ALT", "Missing og:image:alt")
        }
        if (metadata.ogImageWidth == null || metadata.ogImageHeight == null) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "MISSING_OG_IMAGE_DIMENSIONS",
                "Missing og:image:width or og:image:height",
            )
        }
        if (metadata.ogSiteName.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.WARNING, "MISSING_OG_SITE_NAME", "Missing og:site_name")
        }
        if (httpTrace != null && httpTrace.redirectChain.isNotEmpty()) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.WARNING,
                "UNEXPECTED_REDIRECT",
                "Followed ${httpTrace.redirectChain.size} redirect(s): ${httpTrace.redirectChain.joinToString(" -> ")}",
            )
        }
        val descLen = metadata.ogDescription?.length ?: 0
        if (descLen > LONG_DESC_NOTICE_CHARS) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.NOTICE,
                "LONG_OG_DESCRIPTION",
                "og:description is $descLen characters (> $LONG_DESC_NOTICE_CHARS)",
            )
        }
        if (metadata.themeColor.isNullOrBlank()) {
            issues += OpenGraphIssue(OpenGraphSeverity.NOTICE, "MISSING_THEME_COLOR", "Missing <meta name=\"theme-color\">")
        }
        if (route != "/map" && metadata.ogImage?.substringBefore('?')?.endsWith(DEFAULT_FALLBACK_IMAGE) == true) {
            issues += OpenGraphIssue(
                OpenGraphSeverity.NOTICE,
                "DEFAULT_FALLBACK_IMAGE",
                "Page uses default fallback map preview image ($DEFAULT_FALLBACK_IMAGE)",
            )
        }
    }

    companion object {
        const val DISCORD_BOT_USER_AGENT = "Mozilla/5.0 (compatible; Discordbot/2.0; +https://discordapp.com)"
        const val DEFAULT_FALLBACK_IMAGE = "images/veldekar-map-preview.webp"
        const val MAX_IMAGE_BYTES_ERROR = 8L * 1024 * 1024
        const val MAX_IMAGE_BYTES_WARN = 2L * 1024 * 1024
        const val HEAD_OFFSET_ERROR = 512 * 1024
        const val HEAD_OFFSET_WARN = 64 * 1024
        const val LONG_DESC_NOTICE_CHARS = 200

        private val HEAD_CLOSE_REGEX = Regex("</head>", RegexOption.IGNORE_CASE)
        private val SESSION_ROUTE_REGEX = Regex("""^/\d{4}-\d{2}-\d{2}$""")
    }
}
