package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LogDataGeneratorTest {

    @ParameterizedTest
    @CsvSource(
        "'', ''",
        "images/raccoon.webp, images/raccoon-small.webp",
        "ai/2025-05-10.webp, ai/2025-05-10-small.webp",
        "images/remaining-shards-small.webp, images/remaining-shards-small-small.webp",
    )
    fun `smallImagePath appends -small before extension`(input: String, expected: String) {
        assertEquals(expected, smallImagePath(input))
    }

    @Test
    fun `generate emits customOgImageAlt, description, and smallImagePath dimensions`(@TempDir tempDir: File) {
        val session = JsonLog.DndSession(
            date = LocalDate(2024, 9, 20),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 37),
                    text = "Session log text with <something>.",
                )
            ),
            ogTitle = "Seven Shard Locations",
            ogDescription = "The heroes pinpoint the seven remaining shard locations.",
            ogImage = "images/remaining-shards-small.webp",
        )
        val imagesMetadata = listOf(
            JsonImage(
                image = "images/remaining-shards.webp",
                description = "A hand-drawn map of Veldekar identifying the remaining shards.",
                altImages = listOf("images/remaining-shards-small.webp"),
            )
        )
        val dimensions = mapOf(
            "images/remaining-shards-small.webp" to ImageDimension(1200, 630),
            "images/remaining-shards-small-small.webp" to ImageDimension(520, 273),
        )

        LogDataGenerator().generate(
            jsonLog = JsonLog(listOf(session)),
            imagesMetadata = imagesMetadata,
            outputDir = tempDir,
            imageDimensions = dimensions,
        )

        val logDataFile = tempDir.resolve("com/veldekar/data/LogData.kt")
        val routesFile = tempDir.resolve("com/veldekar/pages/log/SessionRoutes.kt")
        assertTrue(logDataFile.exists())
        assertTrue(routesFile.exists())

        val dataContent = logDataFile.readText()
        assertTrue(dataContent.contains("""@file:Suppress("RedundantVisibilityModifier")"""))
        assertFalse(dataContent.contains("cardImageUrl ="))
        assertFalse(dataContent.contains("anchorId ="))
        assertFalse(dataContent.contains("ogDescription ="))
        assertFalse(dataContent.contains("cardDescription ="))
        assertFalse(dataContent.contains("ogImageSize ="))
        assertFalse(dataContent.contains("cardImageSize ="))
        assertTrue(dataContent.contains("description = \"The heroes pinpoint the seven remaining shard locations.\""))
        assertTrue(dataContent.contains("ogImage = \"images/remaining-shards-small.webp\""))
        assertTrue(
            dataContent.contains(
                "customOgImageAlt = \"A hand-drawn map of Veldekar identifying the remaining shards.\""
            )
        )
        assertFalse(dataContent.contains("additionalImages ="))
        assertTrue(dataContent.contains("Session log text with <something>."))

        val routesContent = routesFile.readText()
        assertTrue(routesContent.contains("""@file:Suppress("RedundantVisibilityModifier")"""))
        assertTrue(routesContent.contains("""@Page(routeOverride = "/2024-09-20")"""))
        assertTrue(routesContent.contains("SessionDetailPage(ctx, 0)"))
    }

    @Test
    fun `generate omits customOgImageAlt when unmapped and includes additionalImages when present`(
        @TempDir tempDir: File,
    ) {
        val session = JsonLog.DndSession(
            date = LocalDate(2026, 8, 1),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 32),
                    text = "Session log text",
                )
            ),
            ogTitle = "The Inevitable Breakup",
            ogDescription = "The heroes stage an intervention.",
            ogImage = "images/razorwrath-ghosted.webp",
            isAiText = true,
            isAiImage = false,
            additionalImages = listOf(
                JsonLog.DndSession.LabeledImage(
                    label = "Razorwrath Chat",
                    image = "images/razorwrath-chat.webp",
                )
            ),
        )

        LogDataGenerator().generate(
            jsonLog = JsonLog(listOf(session)),
            imagesMetadata = emptyList(),
            outputDir = tempDir,
        )

        val dataContent = tempDir.resolve("com/veldekar/data/LogData.kt").readText()
        assertFalse(dataContent.contains("cardImageUrl ="))
        assertFalse(dataContent.contains("anchorId ="))
        assertFalse(dataContent.contains("ogDescription ="))
        assertFalse(dataContent.contains("cardDescription ="))
        assertTrue(dataContent.contains("description = \"The heroes stage an intervention.\""))
        assertTrue(dataContent.contains("ogImage = \"images/razorwrath-ghosted.webp\""))
        assertFalse(dataContent.contains("customOgImageAlt ="))
        assertTrue(dataContent.contains("isAiText = true"))
        assertTrue(
            dataContent.contains(
                "SessionImageLink(label = \"Razorwrath Chat\", url = \"images/razorwrath-chat.webp\")"
            )
        )
    }

    @Test
    fun `generate omits standard og and card sizes and packs day and media sizes`(@TempDir tempDir: File) {
        val session = JsonLog.DndSession(
            date = LocalDate(2025, 1, 4),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 12),
                    text = "Day log text",
                    cardImage = JsonLog.DndSession.Day.CardImage(
                        src = "images/crest-of-thradoris-fox.svg",
                    ),
                )
            ),
            ogTitle = "Standard Session",
            ogDescription = "Standard summary",
            ogImage = "ai/2025-01-04.webp",
            images = listOf(
                JsonLog.DndSession.Image(
                    image = "images/scene-small.webp",
                    linkImage = "images/scene.webp",
                )
            ),
        )
        val dimensions = mapOf(
            "ai/2025-01-04.webp" to ImageDimension(1200, 630),
            "ai/2025-01-04-small.webp" to ImageDimension(520, 273),
            "images/crest-of-thradoris-fox.svg" to ImageDimension(759, 542),
            "images/scene-small.webp" to ImageDimension(800, 600),
        )

        LogDataGenerator().generate(
            jsonLog = JsonLog(listOf(session)),
            imagesMetadata = emptyList(),
            outputDir = tempDir,
            imageDimensions = dimensions,
        )

        val dataContent = tempDir.resolve("com/veldekar/data/LogData.kt").readText()
        assertFalse(dataContent.contains("ogImageSize ="))
        assertFalse(dataContent.contains("cardImageSize = ImageSize(520, 273)"))
        assertFalse(dataContent.contains("anchorId ="))
        assertTrue(dataContent.contains("cardImageSize = ImageSize(759, 542)"))
        assertTrue(dataContent.contains("size = ImageSize(800, 600)"))
    }

    @Test
    fun `generate fails when merged session is missing title, description, or ogImage`(@TempDir tempDir: File) {
        val incomplete = JsonLog.DndSession(
            date = LocalDate(2025, 2, 1),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 15),
                    text = "Incomplete session",
                )
            ),
            ogTitle = " ",
            ogDescription = null,
            ogImage = "",
        )

        val error = assertFailsWith<IllegalStateException> {
            LogDataGenerator().generate(
                jsonLog = JsonLog(listOf(incomplete)),
                imagesMetadata = emptyList(),
                outputDir = tempDir,
            )
        }
        val message = error.message.orEmpty()
        assertTrue(message.contains("2025-02-01"))
        assertTrue(message.contains("ogTitle/title"))
        assertTrue(message.contains("ogDescription/description"))
        assertTrue(message.contains("ogImage/image"))
    }

    @Test
    fun `generate fails when ogImage dimensions are not 1200x630`(@TempDir tempDir: File) {
        val session = JsonLog.DndSession(
            date = LocalDate(2026, 5, 9),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 31),
                    text = "Session log text",
                )
            ),
            ogTitle = "Non-Standard OG",
            ogDescription = "Non-standard OG dimensions",
            ogImage = "images/eye-camera.webp",
        )
        val dimensions = mapOf(
            "images/eye-camera.webp" to ImageDimension(1200, 725),
            "images/eye-camera-small.webp" to ImageDimension(520, 273),
        )

        val error = assertFailsWith<IllegalStateException> {
            LogDataGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = emptyList(),
                outputDir = tempDir,
                imageDimensions = dimensions,
            )
        }
        val message = error.message.orEmpty()
        assertTrue(message.contains("2026-05-09"))
        assertTrue(message.contains("images/eye-camera.webp"))
        assertTrue(message.contains("1200x725"))
        assertTrue(message.contains("1200x630"))
    }

    @Test
    fun `generate fails when card thumbnail dimensions are not 520x273`(@TempDir tempDir: File) {
        val session = JsonLog.DndSession(
            date = LocalDate(2026, 5, 9),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 31),
                    text = "Session log text",
                )
            ),
            ogTitle = "Non-Standard Thumbnail",
            ogDescription = "Non-standard thumbnail dimensions",
            ogImage = "images/eye-camera.webp",
        )
        val dimensions = mapOf(
            "images/eye-camera.webp" to ImageDimension(1200, 630),
            "images/eye-camera-small.webp" to ImageDimension(520, 314),
        )

        val error = assertFailsWith<IllegalStateException> {
            LogDataGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = emptyList(),
                outputDir = tempDir,
                imageDimensions = dimensions,
            )
        }
        val message = error.message.orEmpty()
        assertTrue(message.contains("2026-05-09"))
        assertTrue(message.contains("images/eye-camera-small.webp"))
        assertTrue(message.contains("520x314"))
        assertTrue(message.contains("520x273"))
    }
}
