package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import kotlinx.datetime.LocalDate
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionListComposableGeneratorTest {

    @Test
    fun `smallImagePath appends -small before extension`() {
        assertEquals("", smallImagePath(""))
        assertEquals("images/raccoon-small.webp", smallImagePath("images/raccoon.webp"))
        assertEquals("ai/2025-05-10-small.webp", smallImagePath("ai/2025-05-10.webp"))
        assertEquals("images/remaining-shards-small-small.webp", smallImagePath("images/remaining-shards-small.webp"))
    }

    @Test
    fun `generate uses smallImagePath dimensions and altImages description`() {
        val session = JsonLog.DndSession(
            date = LocalDate(2024, 9, 20),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 37),
                    text = "Session log text"
                )
            ),
            ogTitle = "Seven Shard Locations",
            ogDescription = null,
            ogImage = "images/remaining-shards-small.webp"
        )
        val imagesMetadata = listOf(
            JsonImage(
                image = "images/remaining-shards.webp",
                description = "A hand-drawn map of Veldekar identifying the remaining shards.",
                altImages = listOf("images/remaining-shards-small.webp")
            )
        )
        val dimensions = mapOf(
            "images/remaining-shards-small.webp" to ImageDimension(1080, 805),
            "images/remaining-shards-small-small.webp" to ImageDimension(520, 388)
        )

        val tempDir = Files.createTempDirectory("session-list-test").toFile()
        try {
            SessionListComposableGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = imagesMetadata,
                outputDir = tempDir,
                imageDimensions = dimensions
            )

            val generatedFile = tempDir.resolve("com/veldekar/components/log/SessionListDataGenerated.kt")
            assertTrue(generatedFile.exists())
            val content = generatedFile.readText()

            assertTrue(content.contains("imageUrl = \"images/remaining-shards-small-small.webp\""))
            assertTrue(content.contains("fullImageUrl = \"images/remaining-shards-small.webp\""))
            assertFalse(content.contains("additionalImages ="))
            assertTrue(content.contains("description = \"A hand-drawn map of Veldekar identifying the remaining shards.\""))
            assertTrue(content.contains("imageWidth = 520"))
            assertTrue(content.contains("imageHeight = 388"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `generate includes fullImageUrl and additionalImages when present`() {
        val session = JsonLog.DndSession(
            date = LocalDate(2026, 8, 1),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 32),
                    text = "Session log text"
                )
            ),
            ogTitle = "The Inevitable Breakup",
            ogDescription = "The heroes stage an intervention.",
            ogImage = "images/razorwrath-ghosted.webp",
            additionalImages = listOf(
                JsonLog.DndSession.LabeledImage(
                    label = "Razorwrath Chat",
                    image = "images/razorwrath-chat.webp"
                )
            )
        )

        val tempDir = Files.createTempDirectory("session-list-additional-test").toFile()
        try {
            SessionListComposableGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = emptyList(),
                outputDir = tempDir,
            )

            val generatedFile = tempDir.resolve("com/veldekar/components/log/SessionListDataGenerated.kt")
            assertTrue(generatedFile.exists())
            val content = generatedFile.readText()

            assertTrue(content.contains("imageUrl = \"images/razorwrath-ghosted-small.webp\""))
            assertTrue(content.contains("fullImageUrl = \"images/razorwrath-ghosted.webp\""))
            assertTrue(content.contains("additionalImages = listOf("))
            assertTrue(
                content.contains(
                    "SessionImageLink(label = \"Razorwrath Chat\", url = \"images/razorwrath-chat.webp\")"
                )
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
