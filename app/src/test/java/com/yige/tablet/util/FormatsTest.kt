package com.yige.tablet.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatsTest {

    @Test
    fun priceFormatsIntegerAndDecimal() {
        assertEquals("¥132", Formats.price("¥", 132.0))
        assertEquals("¥246.60", Formats.price("¥", 246.6))
        assertEquals("¥0", Formats.price("¥", 0.0))
    }

    @Test
    fun priceInputPrintsEmptyForUnsetAndTrimsTrailingZeros() {
        assertEquals("", Formats.priceInput(0.0))
        assertEquals("", Formats.priceInput(-1.0))
        assertEquals("132", Formats.priceInput(132.0))
        assertEquals("132.5", Formats.priceInput(132.5))
        assertEquals("132.55", Formats.priceInput(132.55))
        assertEquals("0.5", Formats.priceInput(0.5))
    }

    @Test
    fun parsePriceAcceptsDecimalsAndRejectsInvalid() {
        assertEquals(132.0, Formats.parsePrice("132"), 0.0)
        assertEquals(132.5, Formats.parsePrice(" 132.5 "), 0.0)
        assertEquals(12.35, Formats.parsePrice("12.345"), 0.0)
        assertEquals(0.0, Formats.parsePrice(""), 0.0)
        assertEquals(0.0, Formats.parsePrice("abc"), 0.0)
        assertEquals(0.0, Formats.parsePrice("-5"), 0.0)
    }
}
