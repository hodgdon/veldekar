package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import kotlinx.datetime.LocalDate
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogToMarkdownConverterTest {
    lateinit var converter: LogToMarkdownConverter

    @BeforeTest
    fun setUp() {
        converter = LogToMarkdownConverter()
    }

    @Test
    fun `generate individual day markdown files`() {
        val sessionDate = LocalDate.parse("2023-03-17")
        val veldekarDate = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 18)
        val day = JsonLog.DndSession.Day(date = veldekarDate, text = "<something>")
        val session = JsonLog.DndSession(date = sessionDate, days = listOf(day))
        val jsonLog = JsonLog(listOf(session))

        val result = converter.convert(jsonLog)
        assertEquals(1, result.size)
        val filename = "components/logs/Log_2023_03_17_Day_1.md"
        assertTrue(result.containsKey(filename))
        val content = result[filename]!!

        assertEquals("&lt;something&gt;\n", content)
    }

    @Test
    fun `renders multiple days across multiple sessions`() {
        val session1Date = LocalDate.parse("2023-05-01")
        val day1_1 = JsonLog.DndSession.Day(
            date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 1),
            text = "Day 1-1"
        )
        val session1 = JsonLog.DndSession(date = session1Date, days = listOf(day1_1))

        val session2Date = LocalDate.parse("2023-05-08")
        val day2_1 = JsonLog.DndSession.Day(
            date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 7),
            text = "Day 2-1"
        )
        val day2_2 = JsonLog.DndSession.Day(
            date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 8),
            text = "Day 2-2"
        )
        val session2 = JsonLog.DndSession(date = session2Date, days = listOf(day2_1, day2_2))

        val jsonLog = JsonLog(listOf(session1, session2))

        val result = converter.convert(jsonLog)
        assertEquals(3, result.size)
        assertTrue(result.containsKey("components/logs/Log_2023_05_01_Day_1.md"))
        assertTrue(result.containsKey("components/logs/Log_2023_05_08_Day_1.md"))
        assertTrue(result.containsKey("components/logs/Log_2023_05_08_Day_2.md"))

        assertEquals("Day 1-1\n", result["components/logs/Log_2023_05_01_Day_1.md"])
        assertEquals("Day 2-1\n", result["components/logs/Log_2023_05_08_Day_1.md"])
        assertEquals("Day 2-2\n", result["components/logs/Log_2023_05_08_Day_2.md"])
    }

    @Test
    fun `preserve blockquote markers while escaping other angle brackets`() {
        val sessionDate = LocalDate.parse("2023-07-20")
        val veldekarDate = VeldekarDate(VeldekarDate.Season.SHIMMER, 10)
        val dayText = """> [!NOTE]
> The bastion floor plan reveals that on the 4th floor, there are living chambers for two ladies and a single lord. The heroes conclude that the lord has two wives.
Also, <something> should be escaped."""
        val day = JsonLog.DndSession.Day(date = veldekarDate, text = dayText)
        val session = JsonLog.DndSession(date = sessionDate, days = listOf(day))
        val jsonLog = JsonLog(listOf(session))

        val result = converter.convert(jsonLog)
        val content = result["components/logs/Log_2023_07_20_Day_1.md"]!!

        // Blockquote markers at line start should be preserved
        assertTrue(content.contains("> [!NOTE]"), "Expected blockquote marker > to be preserved, got: $content")
        assertTrue(content.contains("> The bastion floor plan"), "Expected blockquote marker > to be preserved, got: $content")
        // Other angle brackets should be escaped
        assertTrue(content.contains("&lt;something&gt;"), "Expected <something> to be escaped, got: $content")
    }

    @Test
    fun `converts full chronicle chronologically with media descriptions and ocr text`() {
        val laterSession = JsonLog.DndSession(
            date = LocalDate.parse("2024-04-12"),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 47),
                    text = "Later session text with <raw angle brackets>.",
                    cardImage = JsonLog.DndSession.Day.CardImage("images/card.webp"),
                )
            ),
            images = listOf(
                JsonLog.DndSession.Image(
                    image = "images/footseller-note.webp",
                    linkImage = "images/footseller-note.webp",
                ),
                JsonLog.DndSession.Image(
                    image = null,
                    linkImage = null,
                    video = "videos/decade.mp4",
                ),
            ),
        )
        val earlierSession = JsonLog.DndSession(
            date = LocalDate.parse("2023-01-14"),
            days = listOf(
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 8),
                    text = "Earlier day one.\n",
                ),
                JsonLog.DndSession.Day(
                    date = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 9),
                    text = "Earlier day two.",
                ),
            ),
        )
        val imagesMetadata = listOf(
            JsonImage(
                image = "images/card.webp",
                description = "Map card",
            ),
            JsonImage(
                image = "images/footseller-note.webp",
                description = "Evidence of a contract",
                ocrText = "Pay 10,000 gp.",
            ),
        )

        val result = converter.convertFullChronicle(
            jsonLog = JsonLog(listOf(laterSession, earlierSession)),
            imagesMetadata = imagesMetadata,
        )

        val expected = """
            # Full Chronicle

            *Session Date: 2023-01-14*

            ## Newgrowth 8

            Earlier day one.

            ## Newgrowth 9

            Earlier day two.

            ---

            *Session Date: 2024-04-12*

            ## Newgrowth 47

            ![Map card](/images/card.webp)

            Later session text with <raw angle brackets>.

            ![Evidence of a contract](/images/footseller-note.webp)

            > **Transcribed Text:** Pay 10,000 gp.

            [Video](/videos/decade.mp4)
        """.trimIndent() + "\n"

        assertEquals(expected, result)
    }
}
