package com.yige.tablet.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookNicknamesTest {

    @Test
    fun encodeAndParseRoundTrip() {
        val names = mapOf(
            "look-1" to "通勤搭子",
            "custom-1700000000000" to "周末出游 = 轻松风",
            "look-4" to "「冬日」暖阳, 第2版",
        )
        val encoded = encodeLookNicknames(names)
        assertEquals(names, parseLookNicknames(encoded))
    }

    @Test
    fun parseHandlesEmptyAndMalformedInput() {
        assertTrue(parseLookNicknames(null).isEmpty())
        assertTrue(parseLookNicknames("").isEmpty())
        assertTrue(parseLookNicknames("   ").isEmpty())
        assertTrue(parseLookNicknames("not json").isEmpty())
        assertTrue(parseLookNicknames("[1,2,3]").isEmpty())
        assertTrue(parseLookNicknames("{\"look-1\":\"昵称\"}\n").isNotEmpty())
    }

    @Test
    fun parseDropsBlankNicknames() {
        val parsed = parseLookNicknames("""{"look-1":"   ","look-2":"阿冬"}""")
        assertEquals(mapOf("look-2" to "阿冬"), parsed)
    }

    @Test
    fun encodeEmptyMapIsEmptyObject() {
        assertEquals("{}", encodeLookNicknames(emptyMap()))
        assertTrue(parseLookNicknames(encodeLookNicknames(emptyMap())).isEmpty())
    }
}
