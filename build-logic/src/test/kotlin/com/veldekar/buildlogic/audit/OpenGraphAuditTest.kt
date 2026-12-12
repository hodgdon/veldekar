package com.veldekar.buildlogic.audit

import com.sun.net.httpserver.HttpServer
import com.veldekar.buildlogic.writeXml
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpenGraphAuditTest {

    private val parser = OpenGraphParser()

    private data class HtmlPageSpec(
        val title: String = "Veldekar - Map",
        val description: String = "Explore the interactive hand-drawn world map of Veldekar.",
        val ogUrl: String = "https://veldekar.com/map",
        val ogImage: String = "https://veldekar.com/images/preview.png",
        val width: Int = 120,
        val height: Int = 63,
        val ogImageAlt: String? = "Hand-drawn map of Veldekar",
        val twitterAttr: String = "name",
        val twitterCard: String = "summary_large_image",
        val themeColor: String? = "#3C83EF",
    )

    private fun createPngBytes(width: Int = 120, height: Int = 63): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "png", out)
        return out.toByteArray()
    }

    private fun buildHtmlPage(spec: HtmlPageSpec = HtmlPageSpec()): String {
        val altTag = spec.ogImageAlt?.let { """<meta property="og:image:alt" content="$it">""" }.orEmpty()
        val themeTag = spec.themeColor?.let { """<meta name="theme-color" content="$it">""" }.orEmpty()
        @Language("HTML")
        val html = """
            <!doctype html>
            <html>
            <head>
              <title>${spec.title}</title>
              <meta property="og:title" content="${spec.title}">
              <meta property="og:description" content="${spec.description}">
              <meta property="og:url" content="${spec.ogUrl}">
              <meta property="og:site_name" content="Veldekar">
              <meta property="og:type" content="website">
              <meta property="og:image" content="${spec.ogImage}">
              <meta property="og:image:width" content="${spec.width}">
              <meta property="og:image:height" content="${spec.height}">
              $altTag
              <meta ${spec.twitterAttr}="twitter:card" content="${spec.twitterCard}">
              <meta ${spec.twitterAttr}="twitter:title" content="${spec.title}">
              <meta ${spec.twitterAttr}="twitter:description" content="${spec.description}">
              <meta ${spec.twitterAttr}="twitter:image" content="${spec.ogImage}">
              $themeTag
            </head>
            <body><p>Hello</p></body>
            </html>
        """.trimIndent()
        return html
    }

    @Test
    fun `parser passes clean page and detects twitter property warning missing alt and notice only long description`() {
        val cleanHtml = buildHtmlPage()
        val cleanMeta = parser.parseHtmlMetadata(cleanHtml.toByteArray(Charsets.UTF_8))
        val cleanIssues = parser.evaluateIssues(
            target = OpenGraphTarget(
                route = "/map",
                canonicalUrl = "https://veldekar.com/map",
                siteUrl = "https://veldekar.com",
            ),
            metadata = cleanMeta,
            httpTrace = null,
            imageAudit = ImageAuditInfo(
                declaredUrl = "https://veldekar.com/images/preview.png",
                previewSrc = "images/preview.png",
                status = 200,
                sizeBytes = 1024,
                actualWidth = 120,
                actualHeight = 63,
            ),
        )
        assertTrue(cleanIssues.isEmpty(), "Expected clean issues to be empty, got: $cleanIssues")

        val longDesc = "A".repeat(240)
        val imperfectHtml = buildHtmlPage(
            HtmlPageSpec(
                ogUrl = "https://veldekar.com/map.html",
                description = longDesc,
                ogImageAlt = null,
                twitterAttr = "property",
            )
        )
        val imperfectMeta = parser.parseHtmlMetadata(imperfectHtml.toByteArray(Charsets.UTF_8))
        val issues = parser.evaluateIssues(
            target = OpenGraphTarget(
                route = "/map",
                canonicalUrl = "https://veldekar.com/map",
                siteUrl = "https://veldekar.com",
            ),
            metadata = imperfectMeta,
            httpTrace = null,
            imageAudit = null,
        )

        val byCode = issues.associateBy { issue -> issue.code }
        assertEquals(OpenGraphSeverity.ERROR, byCode["OG_URL_MISMATCH"]?.severity)
        assertEquals(OpenGraphSeverity.WARNING, byCode["TWITTER_PROPERTY_INSTEAD_OF_NAME"]?.severity)
        assertEquals(OpenGraphSeverity.WARNING, byCode["MISSING_OG_IMAGE_ALT"]?.severity)
        assertEquals(OpenGraphSeverity.NOTICE, byCode["LONG_OG_DESCRIPTION"]?.severity)
    }

    @ParameterizedTest
    @CsvSource(
        "https://veldekar.com/, https://veldekar.com, true",
        "https://veldekar.com, https://veldekar.com/, true",
        "https://veldekar.com/map, https://veldekar.com/map, true",
        "https://veldekar.com/map.html, https://veldekar.com/map, false",
    )
    fun `urlsMatchCanonical treats root trailing slash as equivalent while checking subpaths strictly`(
        actual: String,
        expected: String,
        shouldMatch: Boolean,
    ) {
        assertEquals(shouldMatch, parser.urlsMatchCanonical(actual, expected, "https://veldekar.com"))
    }

    @Test
    fun `auditStaticExport computes relative preview paths and flags missing images and dimension mismatches`(
        @TempDir tempRoot: File,
    ) {
        val exportDir = File(tempRoot, "site/.kobweb/site").apply { mkdirs() }
        val reportDir = File(tempRoot, "site/build/reports/opengraph/static").apply { mkdirs() }
        val imagesDir = File(exportDir, "images").apply { mkdirs() }
        File(imagesDir, "preview.png").writeBytes(createPngBytes(120, 63))

        File(exportDir, "sitemap.xml").writeXml(
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
              <url><loc>https://veldekar.com</loc></url>
              <url><loc>https://veldekar.com/map</loc></url>
              <url><loc>https://veldekar.com/spell-fireball</loc></url>
            </urlset>
            """.trimIndent()
        )
        File(exportDir, "index.html").writeText(
            buildHtmlPage(
                HtmlPageSpec(
                    title = "Veldekar",
                    ogUrl = "https://veldekar.com/",
                    ogImage = "https://veldekar.com/images/preview.png",
                )
            )
        )
        File(exportDir, "map.html").writeText(
            buildHtmlPage(
                HtmlPageSpec(
                    title = "Veldekar - Map",
                    ogUrl = "https://veldekar.com/map",
                    ogImage = "https://veldekar.com/images/preview.png",
                    width = 999,
                    height = 888,
                )
            )
        )
        File(exportDir, "spell-fireball.html").writeText(
            buildHtmlPage(
                HtmlPageSpec(
                    title = "Fireball",
                    ogUrl = "https://veldekar.com/spell-fireball",
                    ogImage = "https://veldekar.com/images/does-not-exist.png",
                )
            )
        )

        val report = OpenGraphAuditor().auditStaticExport(
            exportDir = exportDir,
            reportDir = reportDir,
            siteUrl = "https://veldekar.com",
        )

        assertEquals(OpenGraphAuditMode.STATIC, report.mode)
        assertEquals(3, report.summary.totalPages)

        val indexPage = report.pages.first { page -> page.route == "/" }
        assertTrue(indexPage.issues.isEmpty(), "Expected root page clean, got: ${indexPage.issues}")
        assertEquals("../../../../.kobweb/site/images/preview.png", indexPage.imageAudit?.previewSrc)

        val mapPage = report.pages.first { page -> page.route == "/map" }
        assertTrue(mapPage.issues.any { issue -> issue.code == "IMAGE_DIMENSIONS_MISMATCH" })

        val spellPage = report.pages.first { page -> page.route == "/spell-fireball" }
        assertEquals(OpenGraphPageCategory.SPELL, spellPage.category)
        assertTrue(spellPage.issues.any { issue -> issue.code == "IMAGE_UNREACHABLE" })
    }

    @Test
    fun `auditLiveSite sends Discordbot user agent follows redirects and verifies images`() {
        val pngBytes = createPngBytes(120, 63)
        val userAgents = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val baseUrl = "http://127.0.0.1:$port"

        server.createContext("/sitemap.xml") { exchange ->
            userAgents += exchange.requestHeaders.getFirst("User-Agent").orEmpty()
            @Language("XML")
            val xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                  <url><loc>$baseUrl</loc></url>
                  <url><loc>$baseUrl/map</loc></url>
                  <url><loc>$baseUrl/redirected</loc></url>
                  <url><loc>$baseUrl/missing</loc></url>
                </urlset>
            """.trimIndent()
            val body = xml.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/xml")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { out -> out.write(body) }
        }
        server.createContext("/") { exchange ->
            userAgents += exchange.requestHeaders.getFirst("User-Agent").orEmpty()
            val path = exchange.requestURI.path
            when (path) {
                "/" -> {
                    val body = buildHtmlPage(
                        HtmlPageSpec(
                            title = "Veldekar",
                            ogUrl = "$baseUrl/",
                            ogImage = "$baseUrl/images/preview.png",
                        )
                    ).toByteArray(Charsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
                    exchange.sendResponseHeaders(200, body.size.toLong())
                    exchange.responseBody.use { out -> out.write(body) }
                }

                "/map" -> {
                    val body = buildHtmlPage(
                        HtmlPageSpec(
                            title = "Veldekar - Map",
                            ogUrl = "$baseUrl/map",
                            ogImage = "$baseUrl/images/preview.png",
                        )
                    ).toByteArray(Charsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
                    exchange.sendResponseHeaders(200, body.size.toLong())
                    exchange.responseBody.use { out -> out.write(body) }
                }

                "/redirected" -> {
                    exchange.responseHeaders.add("Location", "/map")
                    exchange.sendResponseHeaders(301, -1)
                    exchange.close()
                }

                "/images/preview.png" -> {
                    exchange.responseHeaders.add("Content-Type", "image/png")
                    exchange.responseHeaders.add("Content-Length", pngBytes.size.toString())
                    if (exchange.requestMethod == "HEAD") {
                        exchange.sendResponseHeaders(200, -1)
                        exchange.close()
                    } else {
                        exchange.sendResponseHeaders(200, pngBytes.size.toLong())
                        exchange.responseBody.use { out -> out.write(pngBytes) }
                    }
                }

                else -> {
                    val body = "Not Found".toByteArray(Charsets.UTF_8)
                    exchange.sendResponseHeaders(404, body.size.toLong())
                    exchange.responseBody.use { out -> out.write(body) }
                }
            }
        }

        server.start()
        try {
            val report = OpenGraphAuditor().auditLiveSite(siteUrl = baseUrl, concurrency = 2)
            assertEquals(OpenGraphAuditMode.LIVE, report.mode)
            assertEquals(4, report.summary.totalPages)
            assertTrue(userAgents.isNotEmpty() && userAgents.all { ua -> ua == OpenGraphParser.DISCORD_BOT_USER_AGENT })

            val rootPage = report.pages.first { page -> page.route == "/" }
            assertEquals(200, rootPage.httpTrace?.finalStatus)
            assertEquals(200, rootPage.imageAudit?.status)
            assertTrue(rootPage.issues.isEmpty(), "Expected clean root page in live test, got: ${rootPage.issues}")

            val redirectedPage = report.pages.first { page -> page.route == "/redirected" }
            assertEquals(1, redirectedPage.httpTrace?.redirectChain?.size)
            assertTrue(redirectedPage.issues.any { issue -> issue.code == "UNEXPECTED_REDIRECT" })

            val missingPage = report.pages.first { page -> page.route == "/missing" }
            assertEquals(404, missingPage.httpTrace?.finalStatus)
            assertTrue(missingPage.issues.any { issue -> issue.code == "HTTP_ERROR" })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `discordPreviewHtmlRenderer embeds escaped report json and accent controls`() {
        val report = OpenGraphAuditReport(
            mode = OpenGraphAuditMode.STATIC,
            siteUrl = "https://veldekar.com",
            generatedAtUtc = "2026-12-07T00:00:00Z",
            summary = OpenGraphAuditSummary(
                totalPages = 1,
                errorPages = 0,
                warningPages = 0,
                noticePages = 0,
                cleanPages = 1,
                totalErrors = 0,
                totalWarnings = 0,
                totalNotices = 0,
                byCategory = mapOf("CORE" to 1, "SESSION" to 0, "SPELL" to 0),
            ),
            pages = listOf(
                PageOpenGraphAudit(
                    route = "/map",
                    canonicalUrl = "https://veldekar.com/map",
                    sourceLabel = "map.html",
                    category = OpenGraphPageCategory.CORE,
                    metadata = OpenGraphMetadata(
                        ogTitle = "Map </script><script>alert(1)</script>",
                        ogDescription = "Interactive world map",
                        ogUrl = "https://veldekar.com/map",
                        ogSiteName = "Veldekar",
                        ogImage = "https://veldekar.com/images/veldekar-map-preview.webp",
                        twitterCard = "summary_large_image",
                        themeColor = "#3C83EF",
                        headEndByteOffset = 2048,
                    ),
                )
            ),
        )

        val html = DiscordPreviewHtmlRenderer().render(report)
        assertNotNull(html)
        assertTrue(html.contains("""id="og-audit-data""""))
        assertTrue(html.contains("""<\/script>"""))
        assertFalse(html.contains("</script><script>alert(1)"))
        assertTrue(html.contains("Veldekar Blue (#3C83EF)"))
        assertTrue(html.contains("D&amp;D Red (#C5282F)"))
        assertTrue(html.contains("data-discord-theme=\"dark\""))
    }
}
