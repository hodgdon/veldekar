package com.veldekar.buildlogic.calendar

import kotlinx.datetime.LocalDate
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals

class SeasonYearTest {
    @ParameterizedTest
    @CsvSource(
        "2024-01-15, WINTER, 2024",
        "2024-03-20, WINTER, 2024",
        "2024-03-21, SPRING, 2024",
        "2024-06-21, SPRING, 2024",
        "2024-06-22, SUMMER, 2024",
        "2024-09-23, SUMMER, 2024",
        "2024-09-24, FALL, 2024",
        "2024-12-21, FALL, 2024",
        "2024-12-22, WINTER, 2025",
    )
    fun `maps play dates to expected astronomical season and year`(
        isoDate: String,
        expectedSeason: RealWorldSeason,
        expectedYear: Int,
    ) {
        val actual = LocalDate.parse(isoDate).seasonYear()
        assertEquals(SeasonYear(expectedSeason, expectedYear), actual)
    }
}
