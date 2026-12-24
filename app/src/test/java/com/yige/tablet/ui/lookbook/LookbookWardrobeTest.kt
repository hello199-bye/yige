package com.yige.tablet.ui.lookbook

import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.Seed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookbookWardrobeTest {

    private fun item(id: String, name: String, price: Double, category: String) = ItemEntity(
        id = id,
        nameZh = name,
        nameEn = "",
        category = category,
        colorName = "本白",
        swatchHex = 0xFFF6F4EE,
        imageKey = "camisole",
        timesWorn = 1,
        createdAt = 0L,
        imagePath = null,
        price = price,
    )

    private fun seedItems(): List<ItemEntity> = Seed.items.map { s ->
        ItemEntity(
            id = s.id, nameZh = s.nameZh, nameEn = s.nameEn, category = s.category,
            colorName = s.colorName, swatchHex = s.hex, imageKey = s.imageKey,
            timesWorn = 1, createdAt = 0L, imagePath = null, price = s.price,
        )
    }

    @Test
    fun defaultLooksAllLinkToSeedItems() {
        val seedIds = Seed.items.map { it.id }.toSet()
        val pieces = defaultLooks.flatMap { it.pieces }
        assertTrue(pieces.isNotEmpty())
        assertTrue(pieces.all { it.itemId != null })
        val missing = pieces.mapNotNull { p -> p.itemId?.takeIf { it !in seedIds } }
        assertTrue("默认关联的衣橱单品不存在: $missing", missing.isEmpty())
    }

    @Test
    fun defaultPricesMatchSeedPrices() {
        val prices = Seed.items.associate { it.id to it.price }
        defaultLooks.forEach { look ->
            look.pieces.forEach { piece ->
                assertEquals(
                    "${look.id}/${piece.id} 静态价格应与预置衣橱价格一致",
                    prices.getValue(piece.itemId!!),
                    piece.price,
                    0.0,
                )
            }
        }
    }

    @Test
    fun resolveUsesWardrobeNamePriceAndThumb() {
        val items = seedItems().map { if (it.id == "cardigan") it.copy(price = 150.0) else it }
        val look1 = resolveLooks(defaultLooks, items, emptyMap()).first { it.id == "look-1" }
        val p1 = look1.pieces[0]
        assertEquals("米白短款针织开衫", p1.name)
        assertEquals(150.0, p1.price, 0.0)
        assertEquals("cardigan", p1.wardrobeItem?.id)
        assertEquals(listOf("cardigan", "camisole", "jeans", "sneaker"), look1.pieces.map { it.wardrobeItem?.id })
        assertEquals(150.0 + 58 + 168 + 98, look1.pieces.sumOf { it.price }, 0.0)
    }

    @Test
    fun resolveFallsBackWhenItemDeletedFromWardrobe() {
        val items = listOf(item("cardigan", "米白短款针织开衫", 132.0, "outerwear"))
        val look1 = resolveLooks(defaultLooks, items, emptyMap()).first { it.id == "look-1" }
        val p1 = look1.pieces[0]
        assertEquals(132.0, p1.price, 0.0)
        assertNotNull(p1.wardrobeItem)
        val p2 = look1.pieces[1]
        assertNull(p2.wardrobeItem)
        assertEquals("吊带背心", p2.name)
        assertEquals(58.0, p2.price, 0.0)
    }

    @Test
    fun overrideLinkWinsAndClearReturnsToDefault() {
        val items = listOf(
            item("cardigan", "米白短款针织开衫", 132.0, "outerwear"),
            item("bag", "米色腋下包", 198.0, "accessory"),
        )
        val key = pieceKey("look-1", "p1")
        val linked = resolveLooks(defaultLooks, items, mapOf(key to "bag")).first().pieces[0]
        assertEquals("米色腋下包", linked.name)
        assertEquals(198.0, linked.price, 0.0)
        assertEquals("accessory", linked.kind)
        assertEquals(listOf("均码"), linked.sizesOrDefault())
        assertEquals("bag", linked.wardrobeItem?.id)

        val reset = resolveLooks(defaultLooks, items, emptyMap()).first().pieces[0]
        assertEquals("米白短款针织开衫", reset.name)
        assertEquals(132.0, reset.price, 0.0)
        assertEquals("apparel", reset.kind)
    }

    @Test
    fun overrideToDeletedItemFallsBackToDefaultLink() {
        val items = listOf(item("cardigan", "米白短款针织开衫", 100.0, "outerwear"))
        val linked = resolveLooks(
            defaultLooks, items, mapOf(pieceKey("look-1", "p1") to "gone"),
        ).first().pieces[0]
        assertEquals("米白短款针织开衫", linked.name)
        assertEquals(100.0, linked.price, 0.0)
        assertEquals("cardigan", linked.itemId)
        assertEquals("cardigan", linked.wardrobeItem?.id)
    }

    @Test
    fun resolveWithEmptyWardrobeKeepsStaticPiecesUnlinked() {
        val look = resolveLooks(defaultLooks, emptyList(), emptyMap()).first { it.id == "look-1" }
        val p1 = look.pieces[0]
        assertNull(p1.wardrobeItem)
        assertEquals("针织开衫", p1.name)
        assertEquals(132.0, p1.price, 0.0)
    }

    @Test
    fun kindFollowsWardrobeCategory() {
        assertEquals("shoes", kindForCategory("shoes"))
        assertEquals("accessory", kindForCategory("accessory"))
        assertEquals("apparel", kindForCategory("tops"))
        assertEquals("apparel", kindForCategory("dress"))
        assertEquals("apparel", kindForCategory("outerwear"))
    }
}
