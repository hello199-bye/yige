package com.yige.tablet.ui.diary

import com.yige.tablet.data.db.FigureEntity
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.OutfitEntity
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.util.normalizeSeason
import com.yige.tablet.util.seasonLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DiaryFilterTest {

    private fun item(id: String, name: String) = ItemEntity(
        id = id,
        nameZh = name,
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

    private fun outfit(
        id: String,
        date: LocalDate,
        season: String,
        label: String,
        items: List<ItemEntity> = emptyList(),
        createdAt: Long = 0L,
    ) = OutfitWithItems(
        outfit = OutfitEntity(
            id = id,
            date = date,
            season = season,
            label = label,
            figureImage = "figures/$id.png",
            photoImage = "figures/photo-$id.jpg",
            palette = listOf("#111111", "#222222", "#333333", "#444444"),
            createdAt = createdAt,
        ),
        items = items,
    )

    private val fall = outfit("o1", LocalDate.of(2026, 10, 1), "秋季", "秋日通勤", listOf(item("i1", "针织开衫"), item("i2", "直筒牛仔裤")))
    private val winter = outfit("o2", LocalDate.of(2026, 12, 3), "WINTER", "冬日暖阳", listOf(item("i3", "羊毛大衣")), createdAt = 2L)
    private val summer = outfit("o3", LocalDate.of(2026, 7, 15), "夏季", "盛夏出游", emptyList(), createdAt = 1L)

    private val outfits = listOf(fall, winter, summer)
    private val figures = mapOf(
        "o2" to FigureEntity(
            id = "fig-o2",
            outfitId = "o2",
            cutoutPath = "figures/o2.png",
            photoPath = null,
            framesJson = "[\"a\",\"b\"]",
            createdAt = 1L,
        ),
    )

    @Test
    fun seasonNormalization() {
        assertEquals("AUTUMN", normalizeSeason("fall"))
        assertEquals("AUTUMN", normalizeSeason("  AUTUMN "))
        assertEquals("WINTER", normalizeSeason("Winter"))
        assertEquals("SPRING", normalizeSeason("春季"))
        assertEquals("SUMMER", normalizeSeason("夏季"))
        assertEquals("AUTUMN", normalizeSeason("秋季"))
        assertEquals("WINTER", normalizeSeason("冬季"))
        assertEquals("春季", seasonLabel("SPRING"))
        assertEquals("夏季", seasonLabel("夏季"))
        assertEquals("秋季", seasonLabel("FALL"))
        assertEquals("冬季", seasonLabel("WINTER"))
    }

    @Test
    fun defaultFilterSortsNewestFirst() {
        val result = applyDiaryFilter(outfits, figures, DiaryFilter())
        assertEquals(listOf("o2", "o1", "o3"), result.map { it.id })
    }

    @Test
    fun seasonFilterMatchesNormalizedSeason() {
        val autumn = applyDiaryFilter(outfits, figures, DiaryFilter(season = "AUTUMN"))
        assertEquals(listOf("o1"), autumn.map { it.id })
        val winterList = applyDiaryFilter(outfits, figures, DiaryFilter(season = "WINTER"))
        assertEquals(listOf("o2"), winterList.map { it.id })
        assertTrue(applyDiaryFilter(outfits, figures, DiaryFilter(season = "SPRING")).isEmpty())
    }

    @Test
    fun figureFilterUsesGeneratedState() {
        val generated = applyDiaryFilter(outfits, figures, DiaryFilter(figure = DiaryFigureFilter.GENERATED))
        assertEquals(listOf("o2"), generated.map { it.id })
        val notGenerated = applyDiaryFilter(outfits, figures, DiaryFilter(figure = DiaryFigureFilter.NOT_GENERATED))
        assertEquals(listOf("o1", "o3"), notGenerated.map { it.id })
    }

    @Test
    fun oldestFirstReversesOrder() {
        val result = applyDiaryFilter(outfits, figures, DiaryFilter(oldestFirst = true))
        assertEquals(listOf("o3", "o1", "o2"), result.map { it.id })
    }

    @Test
    fun combinedFilterAppliesAllConditions() {
        val result = applyDiaryFilter(
            outfits,
            figures,
            DiaryFilter(season = "WINTER", figure = DiaryFigureFilter.GENERATED, oldestFirst = true),
        )
        assertEquals(listOf("o2"), result.map { it.id })
        assertTrue(
            applyDiaryFilter(
                outfits,
                figures,
                DiaryFilter(season = "SUMMER", figure = DiaryFigureFilter.GENERATED),
            ).isEmpty(),
        )
    }

    @Test
    fun exportTextFormatsOneLinePerOutfitNewestFirst() {
        val text = diaryExportText(outfits)
        assertEquals(
            listOf(
                "2026年12月3日 · 冬日暖阳（冬季，1 件）：羊毛大衣",
                "2026年10月1日 · 秋日通勤（秋季，2 件）：针织开衫、直筒牛仔裤",
                "2026年7月15日 · 盛夏出游（夏季，0 件）",
            ),
            text.split("\n"),
        )
    }
}
