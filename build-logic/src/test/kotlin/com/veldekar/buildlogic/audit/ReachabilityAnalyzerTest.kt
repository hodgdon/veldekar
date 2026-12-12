package com.veldekar.buildlogic.audit

import com.veldekar.buildlogic.writeHtml
import com.veldekar.buildlogic.writeJs
import com.veldekar.buildlogic.writeJson
import com.veldekar.buildlogic.writeMarkdown
import com.veldekar.buildlogic.writeXml
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReachabilityAnalyzerTest {

    @Test
    fun `prioritizes HTML chains over JS bundle, respects keep rules, and flags opportunities`(
        @TempDir repoRoot: File,
    ) {
        val exportDir = File(repoRoot, "site/.kobweb/site").apply { mkdirs() }
            val publicDir = File(repoRoot, "site/src/jsMain/resources/public").apply { mkdirs() }
            val jsonDir = File(repoRoot, "site/src/json").apply { mkdirs() }

            File(exportDir, "index.html").writeHtml(
                """
                <html>
                <head><meta property="og:image" content="https://veldekar.com/ai/home.webp"></head>
                <body>
                  <a href="/session-1">Session 1</a>
                  <script src="/veldekar.js?v=1"></script>
                </body>
                </html>
                """.trimIndent(),
            )
            File(exportDir, "session-1.html").writeHtml(
                """
                <html><body>
                  <img src="/images/shared-small.webp">
                  <img src="/images/shared-small-small.webp">
                </body></html>
                """.trimIndent(),
            )
            File(exportDir, "js-only.html").writeHtml("<html><body>Chart</body></html>")
            File(exportDir, "orphan.html").writeHtml("<html><body>Orphan</body></html>")
            File(exportDir, "veldekar.js").writeJs(
                """
                var a = '/images/shared-small.webp';
                var b = '/js-only';
                var c = '/worldTiles/{z}/{x}/{y}.webp';
                //# sourceMappingURL=veldekar.js.map
                """.trimIndent(),
            )
            File(exportDir, "veldekar.js.map").writeText("sourcemap-data")
            File(exportDir, "worldTiles/0/0").mkdirs()
            File(exportDir, "worldTiles/0/0/0.webp").writeText("tile")
            File(exportDir, "ai").mkdirs()
            File(exportDir, "ai/home.webp").writeText("home-og")
            File(exportDir, "images").mkdirs()
            File(exportDir, "images/shared-small.webp").writeText("small")
            File(exportDir, "images/shared-small-small.webp").writeText("double-small")
            File(exportDir, "images/unused.webp").writeText("unused-big-image")
            File(publicDir, "images").mkdirs()
            File(publicDir, "images/unused.webp").writeText("unused-big-image")
            File(jsonDir, "images.json").writeJson("""[{"image": "images/unused.webp"}]""")
            File(jsonDir, "site-keep-rules.json").writeJson("""{"unused": "images/unused.webp"}""")

            File(exportDir, "CNAME").writeText("veldekar.com\n")
            File(exportDir, "llms.txt").writeText("- [Full Chronicle](https://veldekar.com/log.md)")
            File(exportDir, "log.md").writeMarkdown("# Chronicle")
            File(exportDir, "sitemap.xml").writeXml(
                """<urlset><url><loc>https://veldekar.com/orphan</loc></url></urlset>""",
            )

            val config = SiteKeepConfig(
                siteUrl = "https://veldekar.com",
                entryPoints = listOf("index.html"),
                keepRules = listOf(
                    KeepRule("CNAME", "Custom domain", "hosting", followLinks = false),
                    KeepRule("llms.txt", "LLM index", "llm", followLinks = true),
                    KeepRule("index.html", "Redundant entry rule", "test", followLinks = false),
                    KeepRule("missing/*.png", "Stale rule", "test", followLinks = false),
                ),
            )

            val provenance = ProvenanceResolver(repoRoot, publicDir, generatedRootDir = null, jsonSourceDir = jsonDir)
            val report = ReachabilityAnalyzer().analyze(exportDir, config, provenance)

            // HTML wins over veldekar.js for shared-small.webp
            val shared = report.files.getValue("images/shared-small.webp")
            assertEquals(ReachabilityStatus.REACHABLE_HTML, shared.status)
            assertEquals(listOf("index.html", "session-1.html"), shared.shortestChain.map { step -> step.from })

            // JS bundle reaches tile templates and js-only pages
            val tile = report.files.getValue("worldTiles/0/0/0.webp")
            assertEquals(ReachabilityStatus.REACHABLE_JS_BUNDLE, tile.status)
            assertTrue("tile-template-match" in tile.tags)

            val jsOnly = report.files.getValue("js-only.html")
            assertEquals(ReachabilityStatus.REACHABLE_JS_BUNDLE, jsOnly.status)
            assertTrue("js-only-html-page" in jsOnly.tags)

            // Keep rules keep CNAME and transitively keep log.md via llms.txt
            assertEquals(ReachabilityStatus.KEPT_BY_RULE, report.files.getValue("CNAME").status)
            val logMd = report.files.getValue("log.md")
            assertEquals(ReachabilityStatus.KEPT_BY_RULE, logMd.status)
            assertEquals("LLM index", logMd.keepRuleReason)

            // Stale and redundant rules detected
            assertEquals(listOf("missing/*.png"), report.keepRuleDiagnostics.staleRules.map { rule -> rule.pattern })
            assertEquals(listOf("index.html"), report.keepRuleDiagnostics.redundantRules.map { rule -> rule.pattern })

            // Source map classified separately
            assertEquals(ReachabilityStatus.REACHABLE_SOURCE_MAP, report.files.getValue("veldekar.js.map").status)
            assertEquals(listOf("veldekar.js.map"), report.optimizationOpportunities.sourceMaps.map { entry -> entry.path })

            // Double small and og-image-only tagged
            assertEquals(
                listOf("images/shared-small-small.webp"),
                report.optimizationOpportunities.doubleSmallThumbnails.map { entry -> entry.path },
            )
            assertTrue("og-image-only" in report.files.getValue("ai/home.webp").tags)

            // sitemap.xml DISCOVERY edge does NOT mark orphan.html reachable
            val orphan = report.files.getValue("orphan.html")
            assertEquals(ReachabilityStatus.UNREACHABLE, orphan.status)
            assertEquals(listOf("sitemap.xml"), orphan.discoveryReferences)

            // Unused file provenance + JSON refs (excluding site-keep-rules.json)
            val unused = report.files.getValue("images/unused.webp")
            assertEquals(ReachabilityStatus.UNREACHABLE, unused.status)
            assertEquals(ProvenanceKind.SOURCE_PUBLIC, unused.provenance.kind)
            assertEquals(listOf("site/src/json/images.json"), unused.sourceJsonReferences)

            // R8-style formatter output
            val formatter = WhyKeepFormatter()
            val sharedExplanation = formatter.formatWhyKeep(report, "images/shared-small.webp")
            assertTrue(sharedExplanation.contains("REACHABLE_HTML"))
            assertTrue(sharedExplanation.contains("session-1.html --[html:img-src]--> images/shared-small.webp"))

        val unusedExplanation = formatter.formatWhyKeep(report, "images/unused.webp")
        assertTrue(unusedExplanation.contains("NOT KEPT by any entry point or keep rule"))
        assertTrue(unusedExplanation.contains("site/src/json/images.json"))
    }
}
