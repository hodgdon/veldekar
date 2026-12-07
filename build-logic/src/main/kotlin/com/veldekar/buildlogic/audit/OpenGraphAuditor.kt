package com.veldekar.buildlogic.audit

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import javax.imageio.ImageIO
import kotlin.math.roundToLong

class OpenGraphAuditor {

    fun auditStaticExport(
        exportDir: File,
        reportDir: File,
        siteUrl: String,
    ): OpenGraphAuditReport {
        val normalizedSiteUrl = siteUrl.trimEnd('/')
        val htmlFiles = exportDir.walkTopDown()
            .filter { file -> file.isFile && file.extension.equals("html", ignoreCase = true) }
            .sortedBy { file -> file.relativeTo(exportDir).invariantSeparatorsPath }
            .toList()

        val pagesByRoute = linkedMapOf<String, PageOpenGraphAudit>()
        for (htmlFile in htmlFiles) {
            val relPath = htmlFile.relativeTo(exportDir).invariantSeparatorsPath
            if (relPath == "404.html") continue

            val route = routeFromHtmlPath(relPath)
            val canonicalUrl = if (route == "/") "$normalizedSiteUrl/" else "$normalizedSiteUrl$route"
            val htmlBytes = htmlFile.readBytes()
            val metadata = OpenGraphParser.parseHtmlMetadata(htmlBytes)
            val imageAudit = auditLocalImage(metadata.ogImage, exportDir, reportDir, normalizedSiteUrl)
            val issues = OpenGraphParser.evaluateIssues(
                target = OpenGraphTarget(route = route, canonicalUrl = canonicalUrl, siteUrl = normalizedSiteUrl),
                metadata = metadata,
                httpTrace = null,
                imageAudit = imageAudit,
            )
            pagesByRoute[route] = PageOpenGraphAudit(
                route = route,
                canonicalUrl = canonicalUrl,
                sourceLabel = relPath,
                category = OpenGraphParser.classifyRoute(route),
                metadata = metadata,
                httpTrace = null,
                imageAudit = imageAudit,
                issues = issues,
            )
        }

        val sitemapFile = File(exportDir, "sitemap.xml")
        if (sitemapFile.isFile) {
            val sitemapUrls = OpenGraphParser.parseSitemapUrls(sitemapFile.readText())
            for (url in sitemapUrls) {
                val route = routeFromUrl(url, normalizedSiteUrl)
                if (route !in pagesByRoute) {
                    val canonicalUrl = if (route == "/") "$normalizedSiteUrl/" else "$normalizedSiteUrl$route"
                    pagesByRoute[route] = PageOpenGraphAudit(
                        route = route,
                        canonicalUrl = canonicalUrl,
                        sourceLabel = "sitemap.xml (missing HTML)",
                        category = OpenGraphParser.classifyRoute(route),
                        metadata = OpenGraphMetadata(),
                        issues = listOf(
                            OpenGraphIssue(
                                OpenGraphSeverity.ERROR,
                                "MISSING_EXPORTED_HTML",
                                "URL '$url' in sitemap.xml has no exported HTML file under ${exportDir.name}",
                            )
                        ),
                    )
                }
            }
        }

        val pages = pagesByRoute.values.sortedBy { page -> page.route }
        return OpenGraphAuditReport(
            mode = OpenGraphAuditMode.STATIC,
            siteUrl = normalizedSiteUrl,
            generatedAtUtc = Instant.now().toString(),
            userAgent = null,
            summary = buildSummary(pages),
            pages = pages,
        )
    }

    fun auditLiveSite(
        siteUrl: String,
        maxPages: Int? = null,
        concurrency: Int = DEFAULT_CONCURRENCY,
        requestTimeoutSeconds: Long = DEFAULT_TIMEOUT_SECONDS,
    ): OpenGraphAuditReport {
        val normalizedSiteUrl = siteUrl.trimEnd('/')
        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(requestTimeoutSeconds))
            .build()

        val sitemapUrl = "$normalizedSiteUrl/sitemap.xml"
        val (sitemapTrace, sitemapBytes) = fetchUrlWithTrace(client, sitemapUrl, requestTimeoutSeconds)
        if (sitemapTrace.error != null || sitemapTrace.finalStatus != HTTP_OK) {
            val detail = sitemapTrace.error ?: "HTTP ${sitemapTrace.finalStatus}"
            throw IllegalStateException("Failed to fetch sitemap at $sitemapUrl: $detail")
        }

        val allSitemapUrls = OpenGraphParser.parseSitemapUrls(String(sitemapBytes, Charsets.UTF_8))
        val targetUrls = if (maxPages != null && maxPages > 0) allSitemapUrls.take(maxPages) else allSitemapUrls

        val pool = Executors.newFixedThreadPool(concurrency.coerceIn(1, MAX_CONCURRENCY))
        try {
            val pageFutures = targetUrls.map { url ->
                pool.submit(
                    Callable {
                        val (trace, bytes) = fetchUrlWithTrace(client, url, requestTimeoutSeconds)
                        val metadata = if (bytes.isNotEmpty()) {
                            OpenGraphParser.parseHtmlMetadata(bytes)
                        } else {
                            OpenGraphMetadata()
                        }
                        Triple(url, trace, metadata)
                    }
                )
            }
            val fetchedPages = pageFutures.map { future -> future.get() }

            val uniqueImages = fetchedPages.mapNotNull { (_, _, meta) ->
                meta.ogImage?.takeIf { img -> img.startsWith("https://") || img.startsWith("http://") }
            }.distinct()

            val imageFutures = uniqueImages.associateWith { imageUrl ->
                pool.submit(Callable { verifyLiveImage(client, imageUrl, requestTimeoutSeconds) })
            }
            val imageResults = imageFutures.mapValues { (_, future) -> future.get() }

            val pages = fetchedPages.map { (url, trace, metadata) ->
                val route = routeFromUrl(url, normalizedSiteUrl)
                val canonicalUrl = if (route == "/") "$normalizedSiteUrl/" else "$normalizedSiteUrl$route"
                val imageAudit = metadata.ogImage?.let { img ->
                    imageResults[img] ?: ImageAuditInfo(declaredUrl = img, previewSrc = img)
                }
                val issues = OpenGraphParser.evaluateIssues(
                    target = OpenGraphTarget(route = route, canonicalUrl = canonicalUrl, siteUrl = normalizedSiteUrl),
                    metadata = metadata,
                    httpTrace = trace,
                    imageAudit = imageAudit,
                )
                PageOpenGraphAudit(
                    route = route,
                    canonicalUrl = canonicalUrl,
                    sourceLabel = trace.requestedUrl,
                    category = OpenGraphParser.classifyRoute(route),
                    metadata = metadata,
                    httpTrace = trace,
                    imageAudit = imageAudit,
                    issues = issues,
                )
            }.sortedBy { page -> page.route }

            return OpenGraphAuditReport(
                mode = OpenGraphAuditMode.LIVE,
                siteUrl = normalizedSiteUrl,
                generatedAtUtc = Instant.now().toString(),
                userAgent = OpenGraphParser.DISCORD_BOT_USER_AGENT,
                summary = buildSummary(pages),
                pages = pages,
            )
        } finally {
            pool.shutdown()
        }
    }

    private fun routeFromHtmlPath(relPath: String): String =
        when {
            relPath == "index.html" -> "/"
            relPath.endsWith("/index.html") -> "/" + relPath.removeSuffix("/index.html")
            else -> "/" + relPath.removeSuffix(".html")
        }

    private fun routeFromUrl(url: String, siteUrl: String): String {
        val rawPath = runCatching { URI(url).rawPath }.getOrNull()
            ?: url.removePrefix(siteUrl)
        if (rawPath.isBlank() || rawPath == "/") return "/"
        return if (rawPath.startsWith("/")) rawPath else "/$rawPath"
    }

    private fun auditLocalImage(
        ogImage: String?,
        exportDir: File,
        reportDir: File,
        siteUrl: String,
    ): ImageAuditInfo? {
        if (ogImage.isNullOrBlank()) return null

        val localRelPath = when {
            ogImage.startsWith("$siteUrl/") -> ogImage.removePrefix("$siteUrl/").substringBefore('?').substringBefore('#')
            ogImage.startsWith("/") -> ogImage.removePrefix("/").substringBefore('?').substringBefore('#')
            else -> null
        } ?: return ImageAuditInfo(declaredUrl = ogImage, previewSrc = ogImage)

        val localFile = File(exportDir, localRelPath)
        if (!localFile.isFile) {
            return ImageAuditInfo(
                declaredUrl = ogImage,
                previewSrc = null,
                status = HTTP_NOT_FOUND,
                error = "Local file not found: $localRelPath",
            )
        }

        val dimensions = runCatching {
            ImageIO.read(localFile)?.let { img -> img.width to img.height }
        }.getOrNull()

        val reportBase = reportDir.toPath().toAbsolutePath().normalize()
        val targetPath = localFile.toPath().toAbsolutePath().normalize()
        val relativePreview = reportBase.relativize(targetPath).toString().replace(File.separatorChar, '/')

        return ImageAuditInfo(
            declaredUrl = ogImage,
            previewSrc = relativePreview,
            status = HTTP_OK,
            sizeBytes = localFile.length(),
            actualWidth = dimensions?.first,
            actualHeight = dimensions?.second,
        )
    }

    private fun fetchUrlWithTrace(
        client: HttpClient,
        url: String,
        timeoutSeconds: Long,
    ): Pair<HttpTrace, ByteArray> {
        val startNanos = System.nanoTime()
        val redirects = mutableListOf<String>()
        var currentUrl = url

        for (hop in 0..MAX_REDIRECTS) {
            val request = HttpRequest.newBuilder()
                .uri(URI.create(currentUrl))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("User-Agent", OpenGraphParser.DISCORD_BOT_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .GET()
                .build()

            val response = runCatching {
                client.send(request, HttpResponse.BodyHandlers.ofByteArray())
            }.getOrElse { ex ->
                val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
                return HttpTrace(
                    requestedUrl = url,
                    finalUrl = currentUrl,
                    finalStatus = 0,
                    redirectChain = redirects,
                    durationMs = elapsedMs,
                    error = ex.message ?: ex::class.simpleName ?: "Network error",
                ) to ByteArray(0)
            }

            val status = response.statusCode()
            if (status in REDIRECT_STATUSES) {
                val location = response.headers().firstValue("Location").orElse(null)
                if (location.isNullOrBlank()) {
                    val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
                    return HttpTrace(
                        requestedUrl = url,
                        finalUrl = currentUrl,
                        finalStatus = status,
                        redirectChain = redirects,
                        durationMs = elapsedMs,
                        error = "Redirect $status missing Location header",
                    ) to ByteArray(0)
                }
                val resolved = URI.create(currentUrl).resolve(location).toString()
                redirects += "$status $currentUrl -> $resolved"
                currentUrl = resolved
                if (hop == MAX_REDIRECTS) {
                    val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
                    return HttpTrace(
                        requestedUrl = url,
                        finalUrl = currentUrl,
                        finalStatus = status,
                        redirectChain = redirects,
                        durationMs = elapsedMs,
                        error = "Exceeded max redirects ($MAX_REDIRECTS)",
                    ) to ByteArray(0)
                }
                continue
            }

            val contentType = response.headers().firstValue("Content-Type").orElse(null)
            val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
            val trace = HttpTrace(
                requestedUrl = url,
                finalUrl = currentUrl,
                finalStatus = status,
                redirectChain = redirects,
                contentType = contentType,
                durationMs = elapsedMs,
            )
            return trace to (response.body() ?: ByteArray(0))
        }

        val elapsedMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI
        return HttpTrace(url, currentUrl, 0, redirects, durationMs = elapsedMs, error = "Redirect failure") to ByteArray(0)
    }

    private fun verifyLiveImage(
        client: HttpClient,
        imageUrl: String,
        timeoutSeconds: Long,
    ): ImageAuditInfo {
        val headResult = fetchImageRaw(client, imageUrl, timeoutSeconds, useHead = true)
        val shouldFallbackToGet = headResult.status in listOf(HTTP_METHOD_NOT_ALLOWED, HTTP_NOT_IMPLEMENTED) ||
            (headResult.status == HTTP_OK && headResult.sizeBytes == null)
        return if (shouldFallbackToGet) {
            fetchImageRaw(client, imageUrl, timeoutSeconds, useHead = false)
        } else {
            headResult
        }
    }

    private fun fetchImageRaw(
        client: HttpClient,
        imageUrl: String,
        timeoutSeconds: Long,
        useHead: Boolean,
    ): ImageAuditInfo {
        var currentUrl = imageUrl
        for (hop in 0..MAX_REDIRECTS) {
            val builder = HttpRequest.newBuilder()
                .uri(URI.create(currentUrl))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("User-Agent", OpenGraphParser.DISCORD_BOT_USER_AGENT)
            val request = if (useHead) {
                builder.method("HEAD", HttpRequest.BodyPublishers.noBody()).build()
            } else {
                builder.GET().build()
            }
            val response = runCatching {
                client.send(request, HttpResponse.BodyHandlers.ofByteArray())
            }.getOrElse { ex ->
                return ImageAuditInfo(
                    declaredUrl = imageUrl,
                    previewSrc = imageUrl,
                    error = ex.message ?: ex::class.simpleName ?: "Network error",
                )
            }
            val status = response.statusCode()
            if (status in REDIRECT_STATUSES) {
                val location = response.headers().firstValue("Location").orElse(null)
                    ?: return ImageAuditInfo(
                        declaredUrl = imageUrl,
                        previewSrc = imageUrl,
                        status = status,
                        error = "Redirect $status missing Location header",
                    )
                currentUrl = URI.create(currentUrl).resolve(location).toString()
                if (hop == MAX_REDIRECTS) {
                    return ImageAuditInfo(
                        declaredUrl = imageUrl,
                        previewSrc = imageUrl,
                        status = status,
                        error = "Exceeded max redirects ($MAX_REDIRECTS)",
                    )
                }
                continue
            }
            val contentType = response.headers().firstValue("Content-Type").orElse(null)
            val contentLength = response.headers().firstValueAsLong("Content-Length").let { opt ->
                if (opt.isPresent) opt.asLong else null
            }
            val sizeBytes = contentLength ?: if (!useHead) response.body()?.size?.toLong() else null
            return ImageAuditInfo(
                declaredUrl = imageUrl,
                previewSrc = imageUrl,
                status = status,
                contentType = contentType,
                sizeBytes = sizeBytes,
            )
        }
        return ImageAuditInfo(declaredUrl = imageUrl, previewSrc = imageUrl, error = "Redirect failure")
    }

    private fun buildSummary(pages: List<PageOpenGraphAudit>): OpenGraphAuditSummary {
        var errorPages = 0
        var warningPages = 0
        var noticePages = 0
        var cleanPages = 0
        var totalErrors = 0
        var totalWarnings = 0
        var totalNotices = 0
        val byCategory = linkedMapOf(
            OpenGraphPageCategory.CORE.name to 0,
            OpenGraphPageCategory.SESSION.name to 0,
            OpenGraphPageCategory.SPELL.name to 0,
        )

        for (page in pages) {
            byCategory[page.category.name] = (byCategory[page.category.name] ?: 0) + 1
            val errors = page.issues.count { issue -> issue.severity == OpenGraphSeverity.ERROR }
            val warnings = page.issues.count { issue -> issue.severity == OpenGraphSeverity.WARNING }
            val notices = page.issues.count { issue -> issue.severity == OpenGraphSeverity.NOTICE }
            totalErrors += errors
            totalWarnings += warnings
            totalNotices += notices
            when {
                errors > 0 -> errorPages++
                warnings > 0 -> warningPages++
                notices > 0 -> noticePages++
                else -> cleanPages++
            }
        }

        val latencies = pages.mapNotNull { page -> page.httpTrace?.durationMs }
        val avgLatency = if (latencies.isNotEmpty()) latencies.average().roundToLong() else null

        return OpenGraphAuditSummary(
            totalPages = pages.size,
            errorPages = errorPages,
            warningPages = warningPages,
            noticePages = noticePages,
            cleanPages = cleanPages,
            totalErrors = totalErrors,
            totalWarnings = totalWarnings,
            totalNotices = totalNotices,
            byCategory = byCategory,
            avgLatencyMs = avgLatency,
        )
    }

    companion object {
        const val DEFAULT_CONCURRENCY = 8
        const val DEFAULT_TIMEOUT_SECONDS = 15L
        private const val MAX_CONCURRENCY = 16
        private const val MAX_REDIRECTS = 5
        private const val HTTP_OK = 200
        private const val HTTP_NOT_FOUND = 404
        private const val HTTP_METHOD_NOT_ALLOWED = 405
        private const val HTTP_NOT_IMPLEMENTED = 501
        private const val NANOS_PER_MILLI = 1_000_000L
        private val REDIRECT_STATUSES = setOf(301, 302, 303, 307, 308)
    }
}
