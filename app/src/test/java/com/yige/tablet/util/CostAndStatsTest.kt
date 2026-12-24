package com.yige.tablet.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CostAndStatsTest {

    @Test
    fun costPerWearNeedsPriceAndWearCount() {
        assertNull(costPerWear(0.0, 3))
        assertNull(costPerWear(-10.0, 2))
        assertNull(costPerWear(199.0, 0))
        assertNull(costPerWear(0.0, 0))
    }

    @Test
    fun costPerWearDividesPriceByTimesWorn() {
        assertEquals(66.0, costPerWear(132.0, 2)!!, 0.0001)
        assertEquals(58.0, costPerWear(58.0, 1)!!, 0.0001)
        assertEquals(33.3333, costPerWear(100.0, 3)!!, 0.001)
    }

    @Test
    fun seasonForMonthCoversAllMonths() {
        assertEquals("WINTER", seasonForMonth(12))
        assertEquals("WINTER", seasonForMonth(1))
        assertEquals("WINTER", seasonForMonth(2))
        assertEquals("SPRING", seasonForMonth(3))
        assertEquals("SPRING", seasonForMonth(4))
        assertEquals("SPRING", seasonForMonth(5))
        assertEquals("SUMMER", seasonForMonth(6))
        assertEquals("SUMMER", seasonForMonth(7))
        assertEquals("SUMMER", seasonForMonth(8))
        assertEquals("AUTUMN", seasonForMonth(9))
        assertEquals("AUTUMN", seasonForMonth(10))
        assertEquals("AUTUMN", seasonForMonth(11))
    }
}
