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
    fun `generate emits customOgImageAlt, cardDescription fallback, and smallImagePath dimensions`(@TempDir tempDir: File) {
        val session = JsonLog.DndSession(
            date = LocalDate(2024, 9, 20),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 37),
                    text = "Session log text with <something>.",
                )
            ),
            ogTitle = "Seven Shard Locations",
            ogDescription = null,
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
            "images/remaining-shards-small.webp" to ImageDimension(1080, 805),
            "images/remaining-shards-small-small.webp" to ImageDimension(520, 388),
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
        assertTrue(dataContent.contains("cardImageUrl = \"images/remaining-shards-small-small.webp\""))
        assertTrue(dataContent.contains("ogImage = \"images/remaining-shards-small.webp\""))
        assertTrue(dataContent.contains("ogImageWidth = 1_080") || dataContent.contains("ogImageWidth = 1080"))
        assertTrue(dataContent.contains("ogImageHeight = 805"))
        assertTrue(dataContent.contains("cardImageWidth = 520"))
        assertTrue(dataContent.contains("cardImageHeight = 388"))
        assertTrue(
            dataContent.contains(
                "cardDescription = \"A hand-drawn map of Veldekar identifying the remaining shards.\""
            )
        )
        assertTrue(
            dataContent.contains(
                "customOgImageAlt = \"A hand-drawn map of Veldekar identifying the remaining shards.\""
            )
        )
        assertFalse(dataContent.contains("additionalImages ="))
        assertTrue(dataContent.contains("Session log text with <something>."))

        val routesContent = routesFile.readText()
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
        assertTrue(dataContent.contains("cardImageUrl = \"images/razorwrath-ghosted-small.webp\""))
        assertTrue(dataContent.contains("ogImage = \"images/razorwrath-ghosted.webp\""))
        assertFalse(dataContent.contains("customOgImageAlt ="))
        assertFalse(dataContent.contains("cardDescription ="))
        assertTrue(dataContent.contains("isAiText = true"))
        assertTrue(
            dataContent.contains(
                "SessionImageLink(label = \"Razorwrath Chat\", url = \"images/razorwrath-chat.webp\")"
            )
        )
    }
}
