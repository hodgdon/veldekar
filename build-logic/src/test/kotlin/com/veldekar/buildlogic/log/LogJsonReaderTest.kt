package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.intellij.lang.annotations.Language
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LogJsonReaderTest {
    private lateinit var json: Json
    private lateinit var jsonReader: LogJsonReader

    @BeforeTest
    fun setup() {
        json = Json {
            ignoreUnknownKeys = false
        }
        jsonReader = LogJsonReader(json)
    }

    @Test
    fun whenIsoDateAndEmptyDaysParsed_expectedModel() {
        @Language("JSON") val text = """
            [
              {
                "date" : "2023-01-02",
                "days" : []
              }
            ]            
        """
        val log = jsonReader.parseLogText(text)
        assertEquals(LocalDate(2023, 1, 2), log.sessions.first().date)
    }

    @Test
    fun whenSingleDndSessionParsed_expectedModel() {
        @Language("JSON") val text = """
            [
              {
                "date" : "2023-12-20",
                "days" : [
                  {
                    "date" : "Newgrowth 1",
                    "text" : "Things happened"
                  }
                ]
              }
            ]            
        """
        val log = jsonReader.parseLogText(text)
        val session = assertNotNull(log.sessions.firstOrNull())
        val expected = JsonLog.DndSession(
            LocalDate(2023, 12, 20),
            listOf(
                JsonLog.DndSession.Day(
                    VeldekarDate(
                        VeldekarDate.Season.NEWGROWTH,
                        1
                    ),
                    "Things happened"
                )
            )
        )
        assertEquals(expected, session)
    }

    @Test
    fun whenSessionHasAdditionalImages_parsedAndExtractedAsAssets() {
        @Language("JSON") val text = """
            [
              {
                "date" : "2026-08-01",
                "ogImage" : "images/razorwrath-ghosted.webp",
                "additionalImages" : [
                  {
                    "label" : "Razorwrath Chat",
                    "image" : "images/razorwrath-chat.webp"
                  }
                ],
                "days" : [
                  {
                    "date" : "Shimmer 32",
                    "text" : "Things happened"
                  }
                ]
              }
            ]
        """
        val log = jsonReader.parseLogText(text)
        val session = assertNotNull(log.sessions.firstOrNull())
        assertEquals(
            listOf(
                JsonLog.DndSession.LabeledImage(
                    label = "Razorwrath Chat",
                    image = "images/razorwrath-chat.webp",
                )
            ),
            session.additionalImages
        )
        assertEquals(
            setOf("images/razorwrath-ghosted.webp", "images/razorwrath-chat.webp"),
            extractAssetPaths(text)
        )
    }
}
