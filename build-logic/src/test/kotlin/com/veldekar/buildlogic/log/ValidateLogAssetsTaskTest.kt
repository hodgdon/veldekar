package com.veldekar.buildlogic.log

import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ValidateLogAssetsTaskTest {

    private fun writePng(file: File, width: Int, height: Int) {
        file.parentFile.mkdirs()
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        ImageIO.write(image, "png", file)
    }

    @Test
    fun `validateLogAssets accepts 1200x630 ogImage and arbitrary inline or day card images`(@TempDir tempDir: File) {
        writePng(tempDir.resolve("images/session-preview.png"), 1200, 630)
        writePng(tempDir.resolve("images/inline-scene.png"), 800, 600)
        writePng(tempDir.resolve("images/day-banner.png"), 900, 300)

        val logJson = """
            [
              {
                "date": "2026-05-09",
                "days": [
                  {
                    "date": "Shimmer 31",
                    "text": "Day log",
                    "cardImage": { "src": "images/day-banner.png" }
                  }
                ],
                "images": [
                  { "image": "images/inline-scene.png" }
                ],
                "ogTitle": "Valid Session",
                "ogDescription": "Valid description",
                "ogImage": "images/session-preview.png"
              }
            ]
        """.trimIndent()

        val assetCount = validateLogAssets(logJson, null, tempDir)
        assertEquals(3, assetCount)
    }

    @Test
    fun `validateLogAssets fails when ogImage from log-ai fallback is not 1200x630`(@TempDir tempDir: File) {
        writePng(tempDir.resolve("ai/2026-05-09.png"), 1200, 725)

        val logJson = """
            [
              {
                "date": "2026-05-09",
                "days": [
                  { "date": "Shimmer 31", "text": "Day log" }
                ]
              }
            ]
        """.trimIndent()
        val aiJson = """
            [
              {
                "date": "2026-05-09",
                "title": "AI Title",
                "description": "AI Description",
                "image": "ai/2026-05-09.png"
              }
            ]
        """.trimIndent()

        val error = assertFailsWith<IllegalStateException> {
            validateLogAssets(logJson, aiJson, tempDir)
        }
        val message = error.message.orEmpty()
        assertTrue(message.contains("2026-05-09"))
        assertTrue(message.contains("ai/2026-05-09.png"))
        assertTrue(message.contains("1200x725"))
        assertTrue(message.contains("1200x630"))
    }
}
