package com.veldekar.buildlogic.calendar

import com.veldekar.buildlogic.calendar.RealWorldSeason.FALL
import com.veldekar.buildlogic.calendar.RealWorldSeason.SPRING
import com.veldekar.buildlogic.calendar.RealWorldSeason.SUMMER
import com.veldekar.buildlogic.calendar.RealWorldSeason.WINTER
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

    @Test
    fun testPlus() {
        val winter2024: SeasonYear = WINTER of 2024
        assertEquals(SPRING of 2024, winter2024 + 1)
        assertEquals(SUMMER of 2024, winter2024 + 2)
        assertEquals(FALL of 2024, winter2024 + 3)
        assertEquals(WINTER of 2025, winter2024 + 4)
        assertEquals(SPRING of 2025, winter2024 + 5)
    }

    @Test
    fun testPlus0() {
        val winter2024: SeasonYear = WINTER of 2024
        assertEquals(winter2024, winter2024 + 0)
    }

    @Test
    fun testPlusNegative() {
        val winter2024: SeasonYear = WINTER of 2024
        assertFailsWith<IllegalArgumentException> {
            winter2024 + -1
        }
    }
}
