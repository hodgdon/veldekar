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
