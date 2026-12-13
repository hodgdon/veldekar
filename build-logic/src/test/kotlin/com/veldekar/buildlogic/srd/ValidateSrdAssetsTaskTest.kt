package com.veldekar.buildlogic.srd

import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ValidateSrdAssetsTaskTest {

    private fun writePng(file: File, width: Int, height: Int) {
        file.parentFile.mkdirs()
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        ImageIO.write(image, "png", file)
    }

    @Test
    fun `validateSrdAssets accepts 1200x630 image and arbitrary-sized additionalImages`(@TempDir tempDir: File) {
        writePng(tempDir.resolve("images/mushroom-cloud-preview.png"), 1200, 630)
        writePng(tempDir.resolve("images/mushroom-cloud.png"), 1315, 1068)

        val spellsFile = tempDir.resolve("spells.json").apply {
            writeText(
                """
                [
                  {
                    "index": "fireball",
                    "veldekar": "Boom!",
                    "image": "images/mushroom-cloud-preview.png",
                    "additionalImages": [
                      {
                        "label": "Taller Image",
                        "image": "images/mushroom-cloud.png"
                      }
                    ]
                  }
                ]
                """.trimIndent()
            )
        }

        val count = validateSrdAssets(spellsFile, null, tempDir)
        assertEquals(2, count)
    }

    @Test
    fun `validateSrdAssets fails when image from spells-ai fallback is not 1200x630`(@TempDir tempDir: File) {
        writePng(tempDir.resolve("ai/fireball.png"), 1315, 1068)

        val spellsFile = tempDir.resolve("spells.json").apply {
            writeText(
                """
                [
                  {
                    "index": "fireball",
                    "veldekar": "Boom!",
                    "image": null
                  }
                ]
                """.trimIndent()
            )
        }
        val spellsAiFile = tempDir.resolve("spells-ai.json").apply {
            writeText(
                """
                [
                  {
                    "index": "fireball",
                    "image": "ai/fireball.png"
                  }
                ]
                """.trimIndent()
            )
        }

        val error = assertFailsWith<IllegalStateException> {
            validateSrdAssets(spellsFile, spellsAiFile, tempDir)
        }
        val message = error.message.orEmpty()
        assertTrue(message.contains("fireball"))
        assertTrue(message.contains("ai/fireball.png"))
        assertTrue(message.contains("1315x1068"))
        assertTrue(message.contains("1200x630"))
    }

    @Test
    fun `validateSrdAssets fails when spell has missing image or missing additionalImages file`(@TempDir tempDir: File) {
        val missingImageSpells = tempDir.resolve("spells-missing-image.json").apply {
            writeText(
                """
                [
                  {
                    "index": "bless",
                    "veldekar": "Blessings",
                    "image": null
                  }
                ]
                """.trimIndent()
            )
        }
        val missingImageError = assertFailsWith<IllegalStateException> {
            validateSrdAssets(missingImageSpells, null, tempDir)
        }
        assertTrue(missingImageError.message.orEmpty().contains("bless"))

        writePng(tempDir.resolve("images/mushroom-cloud-preview.png"), 1200, 630)
        val missingAdditionalSpells = tempDir.resolve("spells-missing-additional.json").apply {
            writeText(
                """
                [
                  {
                    "index": "fireball",
                    "veldekar": "Boom!",
                    "image": "images/mushroom-cloud-preview.png",
                    "additionalImages": [
                      {
                        "label": "Taller Image",
                        "image": "images/does-not-exist.png"
                      }
                    ]
                  }
                ]
                """.trimIndent()
            )
        }
        val missingAdditionalError = assertFailsWith<IllegalStateException> {
            validateSrdAssets(missingAdditionalSpells, null, tempDir)
        }
        assertTrue(missingAdditionalError.message.orEmpty().contains("images/does-not-exist.png"))
    }
}
