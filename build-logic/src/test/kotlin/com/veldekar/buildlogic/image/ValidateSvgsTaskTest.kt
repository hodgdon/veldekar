package com.veldekar.buildlogic.image

import com.veldekar.buildlogic.writeXml
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValidateSvgsTaskTest {

    @Test
    fun `validateSvgContent accepts clean SVGs with linked relative images`() {
        val violations = validateSvgContent(
            "images/test.svg",
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="100" height="100">
              <image width="100" height="100" xlink:href="flags-scan/asil.jpg"/>
              <path d="M0 0h10v10H0z"/>
            </svg>
            """.trimIndent(),
        )
        assertTrue(violations.isEmpty(), "Expected no violations, got: $violations")
    }

    @Test
    fun `validateSvgContent rejects embedded bitmap data URIs in attributes and CSS`() {
        val pngViolations = validateSvgContent(
            "site/src/svg/bad.svg",
            """
            <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink">
              <image xlink:href="data:image/png;base64,iVBORw0KGgo="/>
            </svg>
            """.trimIndent(),
        )
        assertEquals(1, pngViolations.size)
        assertTrue(pngViolations.first().path.startsWith("site/src/svg/bad.svg:2"))
        assertTrue("data:image/" in pngViolations.first().reason)

        val cssViolations = validateSvgContent(
            "site/src/svg/css.svg",
            """
            <svg xmlns="http://www.w3.org/2000/svg">
              <style>.bg { background: url(data:image/webp;base64,UklGRg==); }</style>
            </svg>
            """.trimIndent(),
        )
        assertEquals(1, cssViolations.size)
        assertTrue("data:image/" in cssViolations.first().reason)
    }

    @Test
    fun `validateSvgContent rejects non-image base64 data URIs absolute paths script tags and malformed XML`() {
        val base64Violations = validateSvgContent(
            "a.svg",
            """
            <svg xmlns="http://www.w3.org/2000/svg">
              <image href="data:application/octet-stream;base64,AAAA"/>
            </svg>
            """.trimIndent(),
        )
        assertEquals(1, base64Violations.size)

        val absViolations = validateSvgContent(
            "b.svg",
            """
            <svg xmlns="http://www.w3.org/2000/svg" xmlns:sodipodi="http://sodipodi.sourceforge.net/DTD/sodipodi-0.dtd">
              <image href="file:///Users/test/foo.png" sodipodi:absref="/Users/test/foo.png"/>
            </svg>
            """.trimIndent(),
        )
        assertEquals(2, absViolations.size)

        val scriptViolations = validateSvgContent(
            "c.svg",
            """
            <svg xmlns="http://www.w3.org/2000/svg">
              <script>alert(1)</script>
            </svg>
            """.trimIndent(),
        )
        assertEquals(1, scriptViolations.size)
        assertTrue("<script>" in scriptViolations.first().reason)

        val badXml = "<svg><rect></svg>"
        val xmlViolations = validateSvgContent("d.svg", badXml)
        assertEquals(1, xmlViolations.size)
        assertTrue("malformed XML" in xmlViolations.first().reason)
    }

    @Test
    fun `validateSvgTrees rejects raw SVGs placed directly under publicResourcesDir`(@TempDir root: File) {
        val svgSourceDir = File(root, "svg").apply { mkdirs() }
        val publicDir = File(root, "public").apply { mkdirs() }
        val imagesDir = File(root, "images").apply { mkdirs() }

        File(svgSourceDir, "favicon.svg").writeXml("<svg xmlns=\"http://www.w3.org/2000/svg\"/>")
        File(publicDir, "stray.svg").writeXml("<svg xmlns=\"http://www.w3.org/2000/svg\"/>")
        File(imagesDir, "master.svg").writeXml("<svg xmlns=\"http://www.w3.org/2000/svg\"/>")

        val (checkedCount, violations) = validateSvgTrees(
            svgSourceDir = svgSourceDir,
            publicResourcesDir = publicDir,
            sourceImagesDir = imagesDir,
        )

        assertEquals(2, checkedCount)
        assertEquals(1, violations.size)
        assertEquals("site/src/jsMain/resources/public/stray.svg", violations.first().path)
    }
}
