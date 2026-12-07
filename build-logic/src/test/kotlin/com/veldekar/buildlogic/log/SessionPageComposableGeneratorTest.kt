package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import kotlinx.datetime.LocalDate
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class SessionPageComposableGeneratorTest {

    @Test
    fun `generate uses imagesMetadata description as ogImageAlt when matched`() {
        val session = JsonLog.DndSession(
            date = LocalDate(2026, 5, 23),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.SHIMMER, 12),
                    text = "Session log text"
                )
            ),
            ogTitle = "The Five Tabaxi Brothers",
            ogDescription = "A tale of five brothers.",
            ogImage = "images/the-five-tabaxi-brothers-preview.webp"
        )
        val imagesMetadata = listOf(
            JsonImage(
                image = "images/the-five-tabaxi-brothers.webp",
                description = "Five identical grey tabby Tabaxi brothers.",
                altImages = listOf("images/the-five-tabaxi-brothers-preview.webp")
            )
        )

        val tempDir = Files.createTempDirectory("session-page-alt-matched").toFile()
        try {
            SessionPageComposableGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = imagesMetadata,
                outputDir = tempDir,
            )

            val generatedFile = tempDir.resolve("com/veldekar/pages/log/Log_2026_05_23.kt")
            assertTrue(generatedFile.exists())
            val content = generatedFile.readText()
            assertTrue(content.contains("ogImageAlt = \"Five identical grey tabby Tabaxi brothers.\""))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `generate emits fallback ogImageAlt when ogImage has no imagesMetadata entry`() {
        val session = JsonLog.DndSession(
            date = LocalDate(2023, 1, 14),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 8),
                    text = "Session log text"
                )
            ),
            ogTitle = "Introduction at the Leering Stag",
            ogDescription = "Heroes gather at the inn.",
            ogImage = "ai/2023-01-14.webp"
        )

        val tempDir = Files.createTempDirectory("session-page-alt-fallback").toFile()
        try {
            SessionPageComposableGenerator().generate(
                jsonLog = JsonLog(listOf(session)),
                imagesMetadata = emptyList(),
                outputDir = tempDir,
            )

            val generatedFile = tempDir.resolve("com/veldekar/pages/log/Log_2023_01_14.kt")
            assertTrue(generatedFile.exists())
            val content = generatedFile.readText()
            assertTrue(content.contains("ogImageAlt = \"Illustration for Veldekar session: Introduction at the Leering Stag\""))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
