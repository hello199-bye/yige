package com.yige.tablet.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PieceLinksTest {

    @Test
    fun parseAndEncodeRoundTrip() {
        val links = mapOf("look-1/p1" to "bag", "look-4/p4" to "custom-1700000000000")
        val encoded = encodePieceLinks(links)
        assertEquals(links, parsePieceLinks(encoded))
    }

    @Test
    fun parseIgnoresBlankAndMalformedEntries() {
        assertTrue(parsePieceLinks(null).isEmpty())
        assertTrue(parsePieceLinks("").isEmpty())
        assertTrue(parsePieceLinks("broken,=x,no-value,a=b").let { it.size == 1 && it["a"] == "b" })
        assertEquals(mapOf("look-1/p2" to "camisole"), parsePieceLinks("garbage,look-1/p2=camisole,"))
    }
}
