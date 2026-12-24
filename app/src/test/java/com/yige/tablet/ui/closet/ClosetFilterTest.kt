package com.yige.tablet.ui.closet

import com.yige.tablet.data.db.ItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ClosetFilterTest {

    private fun item(
        id: String,
        price: Double = 0.0,
        color: String = "黑色",
        timesWorn: Int = 0,
        createdAt: Long = 0L,
        category: String = "tops",
    ) = ItemEntity(
        id = id,
        nameZh = "单品$id",
        nameEn = "",
        category = category,
        colorName = color,
        swatchHex = 0xFF3A3A3C,
        imageKey = "cardigan",
        timesWorn = timesWorn,
        createdAt = createdAt,
        imagePath = null,
        price = price,
    )

    private val sample = listOf(
        item("unpriced", price = 0.0, color = "黑色", timesWorn = 3, createdAt = 5L),
        item("cheap", price = 59.9, color = "奶油白", timesWorn = 1, createdAt = 3L),
        item("hundred", price = 100.0, color = "黑色", timesWorn = 9, createdAt = 1L),
        item("twoHundred", price = 200.0, color = "水洗蓝", timesWorn = 2, createdAt = 4L),
        item("expensive", price = 200.01, color = "黑色", timesWorn = 5, createdAt = 2L),
    )

    private fun ids(list: List<ItemEntity>) = list.map { it.id }

    @Test
    fun priceBandBoundaries() {
        assertEquals(
            listOf("unpriced"),
            ids(applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.UNPRICED))),
        )
        assertEquals(
            listOf("cheap"),
            ids(applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.UNDER_100))),
        )
        assertEquals(
            listOf("hundred", "twoHundred"),
            ids(applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.FROM_100_TO_200))),
        )
        assertEquals(
            listOf("expensive"),
            ids(applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.OVER_200))),
        )
        assertEquals(sample.size, applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.ALL)).size)
    }

    @Test
    fun colorFilterCombinesWithPriceBand() {
        val filtered = applyClosetFilter(
            sample,
            ClosetFilter(priceBand = PriceBand.OVER_200, colorName = "黑色"),
        )
        assertEquals(listOf("expensive"), ids(filtered))
        assertEquals(
            emptyList<String>(),
            ids(applyClosetFilter(sample, ClosetFilter(priceBand = PriceBand.OVER_200, colorName = "水洗蓝"))),
        )
    }

    @Test
    fun sortOptionsOrderResults() {
        assertEquals(
            listOf("cheap", "hundred", "twoHundred", "expensive", "unpriced"),
            ids(applyClosetFilter(sample, ClosetFilter(sort = ClosetSort.PRICE_ASC))),
        )
        assertEquals(
            listOf("expensive", "twoHundred", "hundred", "cheap", "unpriced"),
            ids(applyClosetFilter(sample, ClosetFilter(sort = ClosetSort.PRICE_DESC))),
        )
        assertEquals(
            listOf("hundred", "expensive", "unpriced", "twoHundred", "cheap"),
            ids(applyClosetFilter(sample, ClosetFilter(sort = ClosetSort.WORN_DESC))),
        )
        assertEquals(
            listOf("unpriced", "twoHundred", "cheap", "expensive", "hundred"),
            ids(applyClosetFilter(sample, ClosetFilter(sort = ClosetSort.NEWEST))),
        )
        assertEquals(ids(sample), ids(applyClosetFilter(sample, ClosetFilter(sort = ClosetSort.DEFAULT))))
    }

    @Test
    fun exportTextListsNameCategoryColorAndPrice() {
        val text = closetExportText(
            listOf(
                item("a", price = 132.0, color = "黑色"),
                ItemEntity(
                    id = "b",
                    nameZh = "吊带背心",
                    nameEn = "",
                    category = "dress",
                    colorName = "奶油白",
                    swatchHex = 0xFFF2EADB,
                    imageKey = "camisole",
                    timesWorn = 0,
                    createdAt = 0L,
                    imagePath = null,
                    price = 0.0,
                ),
            ),
            "¥",
        )
        assertEquals(
            "单品a · 上衣 · 黑色 · ¥132\n吊带背心 · 连衣裙 · 奶油白 · 未定价",
            text,
        )
    }
}
