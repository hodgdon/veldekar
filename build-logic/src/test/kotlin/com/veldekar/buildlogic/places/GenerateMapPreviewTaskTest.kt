package com.veldekar.buildlogic.places

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class GenerateMapPreviewTaskTest {

    @Test
    fun `buildPreviewSvgXml composites layers in expected order with thickened strokes`() {
        val root = Files.createTempDirectory("map-preview-test").toFile()
        try {
            val outlineFile = File(root, "veldekar-outline.svg")
            val landCoverFile = File(root, "veldekar-land-cover.svg")

            outlineFile.writeText(
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <svg xmlns="http://www.w3.org/2000/svg" width="7200" height="4861" viewBox="0 0 7200 4861">
                  <rect id="ocean-background" width="100%" height="100%" fill="#c2e0ff"/>
                  <g id="coastal-shelf" fill="#dff0ff" fill-opacity="1" stroke="#3b82f6" stroke-width="1.8">
                    <path id="shelf-1" d="M0 0h10v10H0z"/>
                  </g>
                  <g id="continents" fill="#f4ebd0" fill-opacity="1" stroke="#000" stroke-width="2">
                    <path id="cont-1" d="M10 10h20v20H10z"/>
                  </g>
                  <g id="rivers" fill="none" stroke="#00f" stroke-width="2.5">
                    <path id="riv-1" d="M12 12L20 20"/>
                  </g>
                  <g id="lakes" fill="#a6d8ff" fill-opacity="0.65" stroke="#00f" stroke-width="2">
                    <path id="lake-1" d="M14 14h4v4h-4z"/>
                  </g>
                  <g id="borders" fill="none" stroke="red" stroke-width="2.5">
                    <path id="border-1" d="M15 10v20"/>
                  </g>
                </svg>
                """.trimIndent()
            )

            landCoverFile.writeText(
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <svg xmlns="http://www.w3.org/2000/svg" width="7200" height="4861" viewBox="0 0 7200 4861">
                  <defs>
                    <pattern id="pattern-forest" width="96" height="96" patternUnits="userSpaceOnUse">
                      <path fill="#2e7d32" d="M0 0h96v96H0z"/>
                    </pattern>
                  </defs>
                  <rect id="land-cover-background" width="100%" height="100%" fill="none"/>
                  <g id="forest" fill="url(#pattern-forest)" stroke="#1b6e24" stroke-width="2">
                    <path id="forest-1" d="M11 11h8v8h-8z"/>
                  </g>
                </svg>
                """.trimIndent()
            )

            val previewXml = buildPreviewSvgXml(outlineFile, landCoverFile)

            assertTrue("width=\"2400\"" in previewXml)
            assertTrue("height=\"1260\"" in previewXml)
            assertTrue("id=\"pattern-forest\"" in previewXml)
            assertTrue("fill=\"#c2e0ff\"" in previewXml)
            assertTrue("fill=\"#dff0ff\"" in previewXml)
            assertTrue("fill=\"#f4ebd0\"" in previewXml)
            assertTrue("fill=\"url(#pattern-forest)\"" in previewXml)
            assertTrue("stroke=\"#1a1a1a\"" in previewXml)
            assertTrue("stroke-width=\"7\"" in previewXml)

            val landFillIdx = previewXml.indexOf("fill=\"#f4ebd0\"")
            val forestIdx = previewXml.indexOf("id=\"forest\"")
            val topCoastlineIdx = previewXml.indexOf("stroke=\"#1a1a1a\"")
            assertTrue(landFillIdx in 0 until forestIdx, "Continent fill must precede land cover")
            assertTrue(forestIdx < topCoastlineIdx, "Land cover must precede top coastline stroke")
        } finally {
            root.deleteRecursively()
        }
    }
}
