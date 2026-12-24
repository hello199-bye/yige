package com.yige.tablet.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsParsersTest {

    @Test
    fun themeModeFromStorageFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage(" Light "))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("dark"))
    }

    @Test
    fun fontScaleOptionFromStorage() {
        assertEquals(FontScaleOption.STANDARD, FontScaleOption.fromStorage(null))
        assertEquals(FontScaleOption.STANDARD, FontScaleOption.fromStorage("bogus"))
        assertEquals(FontScaleOption.LARGE, FontScaleOption.fromStorage("large"))
        assertEquals(FontScaleOption.XLARGE, FontScaleOption.fromStorage("XLARGE"))
        assertEquals(1f, FontScaleOption.STANDARD.scale, 0.0001f)
        assertTrue(FontScaleOption.LARGE.scale > FontScaleOption.STANDARD.scale)
        assertTrue(FontScaleOption.XLARGE.scale > FontScaleOption.LARGE.scale)
    }

    @Test
    fun resolveDarkFollowsMode() {
        assertTrue(resolveDark(ThemeMode.DARK, false))
        assertTrue(resolveDark(ThemeMode.DARK, true))
        assertFalse(resolveDark(ThemeMode.LIGHT, true))
        assertFalse(resolveDark(ThemeMode.LIGHT, false))
        assertTrue(resolveDark(ThemeMode.SYSTEM, true))
        assertFalse(resolveDark(ThemeMode.SYSTEM, false))
    }

    @Test
    fun autoplayIntervalNormalizes() {
        assertEquals(listOf(4, 6, 10), AUTOPLAY_INTERVAL_OPTIONS)
        assertEquals(6, DEFAULT_AUTOPLAY_INTERVAL_SEC)
        assertEquals(6, normalizeAutoplayIntervalSec(null))
        assertEquals(6, normalizeAutoplayIntervalSec(7))
        assertEquals(6, normalizeAutoplayIntervalSec(0))
        assertEquals(4, normalizeAutoplayIntervalSec(4))
        assertEquals(10, normalizeAutoplayIntervalSec(10))
    }

    @Test
    fun closetFilterRoundTrip() {
        val raw = encodeClosetFilter("tops", "MID", "米白", "PRICE_DESC")
        assertEquals(StoredClosetFilter("tops", "MID", "米白", "PRICE_DESC"), parseClosetFilter(raw))
        val empty = encodeClosetFilter(null, "ALL", null, "DEFAULT")
        assertEquals(StoredClosetFilter(), parseClosetFilter(empty))
    }

    @Test
    fun diaryFilterRoundTrip() {
        val raw = encodeDiaryFilter("SUMMER", "GENERATED", true)
        assertEquals(StoredDiaryFilter("SUMMER", "GENERATED", true), parseDiaryFilter(raw))
        val empty = encodeDiaryFilter(null, "ALL", false)
        assertEquals(StoredDiaryFilter(), parseDiaryFilter(empty))
    }

    @Test
    fun fitFilterRoundTrip() {
        assertEquals(StoredFitFilter("WINTER"), parseFitFilter(encodeFitFilter("WINTER")))
        assertEquals(StoredFitFilter(null), parseFitFilter(encodeFitFilter(null)))
    }

    @Test
    fun filterParsersRejectBlankAndMalformedInput() {
        assertNull(parseClosetFilter(null))
        assertNull(parseClosetFilter("   "))
        assertNull(parseClosetFilter("not json"))
        assertNull(parseClosetFilter("[1,2]"))
        assertNull(parseDiaryFilter("oops"))
        assertNull(parseFitFilter(""))
    }

    @Test
    fun fitHistoryRoundTrip() {
        val records = listOf(
            FitRecord(
                id = "fit-2",
                createdAt = 1_700_000_000_000L,
                resultUri = "file:///data/results/fit-2.png",
                photoUri = "file:///data/fit_inputs/fit-2.jpg",
                outfitLabel = "秋季通勤",
                itemIds = listOf("item-1", "item-2"),
                itemNames = listOf("米白针织开衫", "浅蓝牛仔裤"),
                savedToDiary = true,
            ),
            FitRecord(
                id = "fit-1",
                createdAt = 1_699_000_000_000L,
                resultUri = "file:///data/results/fit-1.png",
                photoUri = "file:///android_asset/figures/photo-a.jpg",
                outfitLabel = "夏季见朋友",
            ),
        )
        assertEquals(records, parseFitHistory(encodeFitHistory(records)))
        assertEquals(emptyList<FitRecord>(), parseFitHistory(encodeFitHistory(emptyList())))
    }

    @Test
    fun fitHistoryDropsMalformedEntries() {
        assertTrue(parseFitHistory(null).isEmpty())
        assertTrue(parseFitHistory("not json").isEmpty())
        assertTrue(parseFitHistory("{\"id\":\"x\"}").isEmpty())
        val parsed = parseFitHistory(
            """[{"id":"a"},{"id":"b","resultUri":"file:///x","createdAt":5,"savedToDiary":true,"itemIds":["i1"],"itemNames":["单品"]}]"""
        )
        assertEquals(1, parsed.size)
        val r = parsed.first()
        assertEquals("b", r.id)
        assertEquals("file:///x", r.resultUri)
        assertEquals(5L, r.createdAt)
        assertTrue(r.savedToDiary)
        assertEquals(listOf("i1"), r.itemIds)
        assertEquals(listOf("单品"), r.itemNames)
    }

    @Test
    fun newSettingsHaveExpectedDefaults() {
        val s = YigeSettings()
        assertEquals(ThemeMode.SYSTEM, s.themeMode)
        assertEquals(FontScaleOption.STANDARD, s.fontScale)
        assertEquals(DEFAULT_AUTOPLAY_INTERVAL_SEC, s.autoplayIntervalSec)
        assertNull(s.closetFilter)
        assertNull(s.diaryFilter)
        assertNull(s.fitFilter)
        assertTrue(s.fitHistory.isEmpty())
        assertTrue(s.lookOrder.isEmpty())
    }
}
