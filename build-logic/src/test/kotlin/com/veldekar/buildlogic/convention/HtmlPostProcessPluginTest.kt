package com.veldekar.buildlogic.convention

import com.veldekar.buildlogic.writeJs
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class HtmlPostProcessPluginTest {
    @Test
    fun testApplyCacheBustingToBareScriptTag() {
        val result = PostProcessExportedHtmlTask.applyCacheBustingToHtml(
            """<html><body><script src="/veldekar.js"></script></body></html>""",
            "a1b2c3d4",
        )
        assertEquals(
            """<html><body><script src="/veldekar.js?v=a1b2c3d4"></script></body></html>""",
            result
        )
    }

    @Test
    fun testApplyCacheBustingIsIdempotentWhenReplacingExistingVersion() {
        val result = PostProcessExportedHtmlTask.applyCacheBustingToHtml(
            """<html><body><script src="/veldekar.js?v=1.0.0"></script></body></html>""",
            "deadbeef",
        )
        assertEquals(
            """<html><body><script src="/veldekar.js?v=deadbeef"></script></body></html>""",
            result
        )
    }

    @Test
    fun testComputeSha256PrefixIsDeterministicAndSensitiveToChanges(@TempDir tempDir: File) {
        val fileA = tempDir.resolve("a.js").writeJs("console.log('one');")
        val fileB = tempDir.resolve("b.js").writeJs("console.log('two');")

        val expectedA = HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest("console.log('one');".toByteArray()),
            0,
            4
        )

        val hashA1 = PostProcessExportedHtmlTask.computeSha256Prefix(fileA)
        val hashA2 = PostProcessExportedHtmlTask.computeSha256Prefix(fileA)
        val hashB = PostProcessExportedHtmlTask.computeSha256Prefix(fileB)

        assertEquals(expectedA, hashA1)
        assertEquals(hashA1, hashA2)
        assertEquals(8, hashA1.length)
        assertNotEquals(hashA1, hashB)
    }

    @Test
    fun testApplyLcpHintsDefersScriptAndPreloadsHighPriorityImage() {
        val result = PostProcessExportedHtmlTask.applyLcpHintsToHtml(
            "<html><head></head><body>" +
                """<img loading="eager" fetchpriority="high" src="images/subway-small.webp">""" +
                """<script src="/veldekar.js?v=a1b2c3d4"></script></body></html>""",
            "index.html",
        )
        val expectedPreload =
            """<link rel="preload" as="image" href="/images/subway-small.webp" fetchpriority="high">"""
        assertTrue(result.contains(expectedPreload))
        assertTrue(result.contains("""<script defer src="/veldekar.js?v=a1b2c3d4"></script>"""))
        // Idempotent on second pass
        assertEquals(result, PostProcessExportedHtmlTask.applyLcpHintsToHtml(result, "index.html"))
    }

    @Test
    fun testApplyLcpHintsAddsMapPreloads() {
        val result = PostProcessExportedHtmlTask.applyLcpHintsToHtml(
            """<html><head></head><body><script src="/veldekar.js?v=a1b2c3d4"></script></body></html>""",
            "map.html",
            "2.0.0-beta.5",
        )
        assertTrue(result.contains("""<link rel="preload" as="style" href="/leaflet/leaflet.css?v=2.0.0-beta.5">"""))
        assertTrue(result.contains("""<link rel="preload" as="script" href="/leaflet/leaflet-global.js?v=2.0.0-beta.5">"""))
        assertTrue(result.contains("""<link rel="preload" as="script" href="/leaflet/countries.js">"""))
        assertFalse(result.contains("unpkg.com"))
    }
}
