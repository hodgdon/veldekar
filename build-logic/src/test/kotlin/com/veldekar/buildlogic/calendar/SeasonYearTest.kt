package com.veldekar.buildlogic.calendar

import com.veldekar.buildlogic.calendar.RealWorldSeason.FALL
import com.veldekar.buildlogic.calendar.RealWorldSeason.SPRING
import com.veldekar.buildlogic.calendar.RealWorldSeason.SUMMER
import com.veldekar.buildlogic.calendar.RealWorldSeason.WINTER
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SeasonYearTest {
    @Test
    fun testCompareTo() {
        assertTrue(WINTER of 2024 < WINTER of 2025)
        assertTrue(WINTER of 2024 < SPRING of 2024)
        assertTrue(WINTER of 2024 < SUMMER of 2024)
        assertTrue(WINTER of 2024 < FALL of 2024)
    }

    @ParameterizedTest
    @CsvSource(
        "0, WINTER, 2024",
        "1, SPRING, 2024",
        "2, SUMMER, 2024",
        "3, FALL, 2024",
        "4, WINTER, 2025",
        "5, SPRING, 2025",
    )
    fun testPlus(offset: Int, expectedSeason: RealWorldSeason, expectedYear: Int) {
        val winter2024: SeasonYear = WINTER of 2024
        assertEquals(expectedSeason of expectedYear, winter2024 + offset)
    }

    @Test
    fun testPlusNegative() {
        val winter2024: SeasonYear = WINTER of 2024
        assertFailsWith<IllegalArgumentException> {
            winter2024 + -1
        }
    }
}
