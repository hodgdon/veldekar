package com.veldekar.buildlogic.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VeldekarDateTest {
    @Test
    fun testComparison() {
        val d1 = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 10)
        val d2 = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 20)
        val d3 = VeldekarDate(VeldekarDate.Season.SHIMMER, 5)

        assertTrue(d1 < d2)
        assertTrue(d2 < d3)
        assertTrue(d1 < d3)
    }

    @Test
    fun testEquality() {
        val d1 = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 10)
        val d2 = VeldekarDate(VeldekarDate.Season.NEWGROWTH, 10)

        assertEquals(d1.compareTo(d2), 0)
        assertEquals(d1, d2)
    }
}
