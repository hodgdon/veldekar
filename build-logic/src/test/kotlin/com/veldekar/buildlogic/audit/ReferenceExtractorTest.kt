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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReferenceExtractorTest {

    @Test
    fun `extracts html, js, markdown, robots, and sitemap references`(@TempDir dir: File) {
        File(dir, "index.html").writeHtml(
                """
                <!doctype html>
                <html>
                <head>
                  <link rel="canonical" href="https://veldekar.com/">
                  <link rel="icon" href="/favicon.svg">
                  <meta property="og:image" content="https://veldekar.com/ai/home.webp">
                  <style>.hero { background: url('/images/bg.webp'); }</style>
                </head>
                <body>
                  <a href="/session-1">Session 1</a>
                  <img src="/images/hero.webp" srcset="/images/hero.webp 1x, /images/hero2x.webp 2x">
                  <video src="/videos/intro.mp4" poster="/images/poster.webp"></video>
                  <svg><image href="/images/crest.svg" /></svg>
                  <script src="/veldekar.js?v=123"></script>
                </body>
                </html>
                """.trimIndent(),
            )
            File(dir, "session-1.html").writeHtml("<html><body><a href=\"/broken-page\">Broken</a></body></html>")
            File(dir, "favicon.svg").writeXml("<svg></svg>")
            File(dir, "veldekar.js").writeJs(
                """
                var embeddedCss = "font-family: Georgia, 'Times New Roman', serif; /* don't break */";
                var bigScript = "var tile = basePath + '/worldTiles/{z}/{x}/{y}.webp';\n" +
                    "loadSvg('/Veldekar_outline.svg');\n" +
                    "var zone = basePath + '/zoneTiles/{z}/{x}/{y}.webp';\n";
                var script = '/leaflet/countries.js';
                //# sourceMappingURL=veldekar.js.map
                """.trimIndent(),
            )
            File(dir, "Veldekar_outline.svg").writeXml("<svg></svg>")
            File(dir, "zoneTiles/0/0").mkdirs()
            File(dir, "zoneTiles/0/0/0.webp").writeText("webp")
            File(dir, "veldekar.js.map").writeJson("{}")
            File(dir, "leaflet").mkdirs()
            File(dir, "leaflet/countries.js").writeJs("var f = '/flags/Freeburg.svg';")
            File(dir, "flags").mkdirs()
            File(dir, "flags/Freeburg.svg").writeXml("<svg></svg>")
            File(dir, "worldTiles/-3/0").mkdirs()
            File(dir, "worldTiles/-3/0/0.webp").writeText("webp")
            File(dir, "ai").mkdirs()
            File(dir, "ai/home.webp").writeText("webp")
            File(dir, "images").mkdirs()
            listOf("bg.webp", "hero.webp", "hero2x.webp", "poster.webp", "crest.svg").forEach { name ->
                File(dir, "images/$name").writeText("img")
            }
            File(dir, "videos").mkdirs()
            File(dir, "videos/intro.mp4").writeText("mp4")
            File(dir, "robots.txt").writeText("Sitemap: https://veldekar.com/sitemap.xml\n")
            File(dir, "sitemap.xml").writeXml(
                """<urlset><url><loc>https://veldekar.com/session-1</loc></url></urlset>""",
            )
            File(dir, "llms.txt").writeText("ok")
            File(dir, "guide.md").writeMarkdown("[Home](https://veldekar.com/) ![Pic](/images/hero.webp)")

            val exportedFiles = dir.walkTopDown()
                .filter { file -> file.isFile }
                .map { file -> file.relativeTo(dir).invariantSeparatorsPath }
                .toSet()

            val result = ReferenceExtractor().extractAll(dir, exportedFiles, "https://veldekar.com")
            val edges = result.edges

            assertTrue(edges.any { it.from == "index.html" && it.target == "session-1.html" && it.edgeKind == "html:a-href" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "favicon.svg" && it.edgeKind == "html:link-href" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "ai/home.webp" && it.edgeKind == "html:meta-og-image" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "images/bg.webp" && it.edgeKind == "html:css-url" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "images/hero2x.webp" && it.edgeKind == "html:img-srcset" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "videos/intro.mp4" && it.edgeKind == "html:media-src" })
            assertTrue(edges.any { it.from == "index.html" && it.target == "images/crest.svg" && it.edgeKind == "html:svg-image" })

            assertTrue(
                edges.any {
                    it.from == "veldekar.js" &&
                        it.target == "worldTiles/-3/0/0.webp" &&
                        it.edgeKind == "js:url-template" &&
                        it.strength == EdgeStrength.JS_BUNDLE
                },
            )
            assertTrue(
                edges.any {
                    it.from == "veldekar.js" &&
                        it.target == "zoneTiles/0/0/0.webp" &&
                        it.edgeKind == "js:url-template" &&
                        it.strength == EdgeStrength.JS_BUNDLE
                },
            )
            assertTrue(
                edges.any {
                    it.from == "veldekar.js" &&
                        it.target == "Veldekar_outline.svg" &&
                        it.edgeKind == "js:string-literal" &&
                        it.strength == EdgeStrength.JS_BUNDLE
                },
            )
            assertTrue(
                edges.any {
                    it.from == "veldekar.js" &&
                        it.target == "veldekar.js.map" &&
                        it.edgeKind == "js:source-map" &&
                        it.strength == EdgeStrength.SOURCE_MAP
                },
            )
            assertTrue(
                edges.any {
                    it.from == "leaflet/countries.js" &&
                        it.target == "flags/Freeburg.svg" &&
                        it.edgeKind == "js:string-literal" &&
                        it.strength == EdgeStrength.HTML_DIRECT
                },
            )
            assertTrue(
                edges.any {
                    it.from == "robots.txt" &&
                        it.target == "sitemap.xml" &&
                        it.strength == EdgeStrength.HTML_DIRECT
                },
            )
            assertTrue(
                edges.any {
                    it.from == "sitemap.xml" &&
                        it.target == "session-1.html" &&
                        it.strength == EdgeStrength.DISCOVERY
                },
            )
            assertTrue(edges.any { it.from == "guide.md" && it.target == "index.html" && it.edgeKind == "md:link" })
            assertTrue(edges.any { it.from == "guide.md" && it.target == "images/hero.webp" && it.edgeKind == "md:image" })

        assertFalse(edges.any { it.from == "index.html" && it.target == "index.html" })
        assertEquals(listOf(DanglingReference("session-1.html", "/broken-page", "html:a-href")), result.dangling)
    }
}
