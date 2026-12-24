package com.yige.tablet.ui.diary

import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.OutfitEntity
import com.yige.tablet.data.repo.OutfitWithItems
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DiaryStatsTest {

    private fun item(id: String) = ItemEntity(
        id = id,
        nameZh = "单品$id",
        nameEn = "",
        category = "tops",
        colorName = "黑色",
        swatchHex = 0xFF3A3A3C,
        imageKey = "cardigan",
        timesWorn = 0,
        createdAt = 0L,
        imagePath = null,
        price = 0.0,
    )

    private fun outfit(id: String, date: LocalDate, season: String, itemCount: Int) = OutfitWithItems(
        outfit = OutfitEntity(
            id = id,
            date = date,
            season = season,
            label = "搭配$id",
            figureImage = "figures/$id.png",
            photoImage = "figures/photo-$id.jpg",
            palette = listOf("#111111"),
            createdAt = 0L,
        ),
        items = (1..itemCount).map { item("$id-$it") },
    )

    private val outfits = listOf(
        outfit("a", LocalDate.of(2026, 10, 1), "秋季", 2),
        outfit("b", LocalDate.of(2026, 12, 3), "WINTER", 1),
        outfit("c", LocalDate.of(2026, 7, 15), "夏季", 0),
        outfit("d", LocalDate.of(2026, 12, 20), "SPRING", 3),
        outfit("e", LocalDate.of(2026, 5, 5), "春季", 1),
    )

    @Test
    fun totalsAndCurrentMonth() {
        val stats = diaryStats(outfits, today = LocalDate.of(2026, 12, 25), months = 6)
        assertEquals(2, stats.monthOutfits)
        assertEquals(4, stats.monthItems)
        assertEquals(5, stats.totalOutfits)
        assertEquals(7, stats.totalItems)
    }

    @Test
    fun seasonsUseFixedOrderAndNormalizeChinese() {
        val stats = diaryStats(outfits, today = LocalDate.of(2026, 12, 25))
        assertEquals(listOf("SPRING", "SUMMER", "AUTUMN", "WINTER"), stats.seasons.map { it.key })
        assertEquals(listOf("春季", "夏季", "秋季", "冬季"), stats.seasons.map { it.label })
        assertEquals(listOf(2, 1, 1, 1), stats.seasons.map { it.outfits })
        assertEquals(listOf(4, 0, 2, 1), stats.seasons.map { it.items })
    }

    @Test
    fun monthsCoverLastSixMonthsChronologically() {
        val stats = diaryStats(outfits, today = LocalDate.of(2026, 12, 25), months = 6)
        assertEquals(listOf(7, 8, 9, 10, 11, 12), stats.months.map { it.month })
        assertEquals(listOf("7月", "8月", "9月", "10月", "11月", "12月"), stats.months.map { it.label })
        assertEquals(listOf(1, 0, 0, 1, 0, 2), stats.months.map { it.outfits })
        assertEquals(listOf(0, 0, 0, 2, 0, 4), stats.months.map { it.items })
        assertEquals(listOf(2026, 2026, 2026, 2026, 2026, 2026), stats.months.map { it.year })
    }

    @Test
    fun emptyOutfitsProduceZeroStats() {
        val stats = diaryStats(emptyList(), today = LocalDate.of(2026, 1, 10), months = 6)
        assertEquals(0, stats.totalOutfits)
        assertEquals(0, stats.monthOutfits)
        assertEquals(listOf(8, 9, 10, 11, 12, 1), stats.months.map { it.month })
        assertEquals(listOf(2025, 2025, 2025, 2025, 2025, 2026), stats.months.map { it.year })
        assertEquals(4, stats.seasons.size)
        assertEquals(0, stats.seasons.sumOf { it.outfits })
    }
}
