package com.yige.tablet.ui.lookbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookbookCartTest {

    private val lookA = Look(
        id = "a",
        name = "通勤",
        image = "look-a.png",
        pieces = listOf(
            LookPiece(id = "a1", name = "针织开衫", price = 100.0),
            LookPiece(id = "a2", name = "直筒牛仔裤", price = 160.0),
        ),
    )
    private val lookB = Look(
        id = "b",
        name = "出游",
        image = "look-b.png",
        pieces = listOf(
            LookPiece(id = "b1", name = "吊带", price = 60.0),
            LookPiece(id = "b2", name = "半裙", price = 120.0),
        ),
    )
    private val looks = listOf(lookA, lookB)

    private fun entry(look: Look, piece: LookPiece, size: String = "M") = CartEntry(
        lookId = look.id,
        lookName = look.name,
        pieceId = piece.id,
        pieceName = piece.name,
        price = piece.price,
        size = size,
    )

    @Test
    fun completeLookGetsBundleDiscount() {
        val cart = listOf(entry(lookA, lookA.pieces[0]), entry(lookA, lookA.pieces[1]))
        val summary = summarizeCart(cart, looks, 0.1f)
        assertEquals(260.0, summary.subtotal, 0.0001)
        assertEquals(26.0, summary.discount, 0.0001)
        assertEquals(234.0, summary.total, 0.0001)
        assertEquals(listOf("通勤"), summary.discountedLookNames)
    }

    @Test
    fun partialLookHasNoDiscount() {
        val cart = listOf(entry(lookA, lookA.pieces[0]))
        val summary = summarizeCart(cart, looks, 0.1f)
        assertEquals(100.0, summary.subtotal, 0.0001)
        assertEquals(0.0, summary.discount, 0.0001)
        assertEquals(100.0, summary.total, 0.0001)
        assertTrue(summary.discountedLookNames.isEmpty())
    }

    @Test
    fun multipleLooksDiscountOnlyCompleteOnes() {
        val cart = listOf(
            entry(lookA, lookA.pieces[0]),
            entry(lookA, lookA.pieces[1]),
            entry(lookB, lookB.pieces[0]),
        )
        val summary = summarizeCart(cart, looks, 0.1f)
        assertEquals(320.0, summary.subtotal, 0.0001)
        assertEquals(26.0, summary.discount, 0.0001)
        assertEquals(294.0, summary.total, 0.0001)
        assertEquals(listOf("通勤"), summary.discountedLookNames)

        val both = cart + entry(lookB, lookB.pieces[1])
        val full = summarizeCart(both, looks, 0.1f)
        assertEquals(440.0, full.subtotal, 0.0001)
        assertEquals(44.0, full.discount, 0.0001)
        assertEquals(396.0, full.total, 0.0001)
        assertEquals(listOf("通勤", "出游"), full.discountedLookNames)
    }

    @Test
    fun emptyCartSummarizesToZero() {
        val summary = summarizeCart(emptyList(), looks, 0.1f)
        assertEquals(0.0, summary.subtotal, 0.0001)
        assertEquals(0.0, summary.discount, 0.0001)
        assertEquals(0.0, summary.total, 0.0001)
        assertTrue(summary.discountedLookNames.isEmpty())
    }

    @Test
    fun exportTextListsItemsAndDiscountDetail() {
        val cart = listOf(entry(lookA, lookA.pieces[0]), entry(lookA, lookA.pieces[1]))
        val text = cartExportText(cart, looks, "¥", 0.1f)
        val expected = listOf(
            "衣格 YIGE · 购物袋清单",
            "· 针织开衫（通勤 · M） ¥100",
            "· 直筒牛仔裤（通勤 · M） ¥160",
            "小计 ¥260",
            "整套优惠 -10%（通勤） -¥26",
            "合计 ¥234",
        ).joinToString("\n")
        assertEquals(expected, text)
    }

    @Test
    fun exportTextShowsHintWhenNoCompleteLook() {
        val cart = listOf(entry(lookA, lookA.pieces[0], size = "均码"))
        val text = cartExportText(cart, looks, "¥", 0.1f)
        val expected = listOf(
            "衣格 YIGE · 购物袋清单",
            "· 针织开衫（通勤 · 均码） ¥100",
            "小计 ¥100",
            "整套优惠：同一套造型单品齐全立减 10%",
            "合计 ¥100",
        ).joinToString("\n")
        assertEquals(expected, text)
    }

    @Test
    fun zeroDiscountOmitsDiscountLine() {
        val cart = listOf(entry(lookA, lookA.pieces[0]), entry(lookA, lookA.pieces[1]))
        val text = cartExportText(cart, looks, "¥", 0f)
        assertTrue(!text.contains("整套优惠"))
        assertTrue(text.endsWith("合计 ¥260"))
    }

    @Test
    fun cartEncodingRoundTrips() {
        val cart = listOf(
            entry(lookA, lookA.pieces[0], "M"),
            entry(lookB, lookB.pieces[1], "均码"),
        )
        assertEquals(cart, parseCart(encodeCart(cart)))
        assertEquals(emptyList<CartEntry>(), parseCart(encodeCart(emptyList())))
        assertEquals(emptyList<CartEntry>(), parseCart(null))
        assertEquals(emptyList<CartEntry>(), parseCart(""))
        assertEquals(emptyList<CartEntry>(), parseCart("not json"))
        assertEquals(emptyList<CartEntry>(), parseCart("{}"))
    }

    @Test
    fun cartParsingSkipsBrokenEntries() {
        val raw = """[{"lookId":"look-1","lookName":"请勿打扰","pieceId":"p1","pieceName":"针织开衫","price":12.5,"size":"S"},{"lookId":"","pieceId":"p1"},{"pieceId":"p2"},42,{"lookId":"look-1","pieceId":"p9"}]"""
        val parsed = parseCart(raw)
        assertEquals(2, parsed.size)
        assertEquals(CartEntry("look-1", "请勿打扰", "p1", "针织开衫", 12.5, "S"), parsed[0])
        // 缺省字段给出安全默认值
        assertEquals(CartEntry("look-1", "", "p9", "", 0.0, ""), parsed[1])
    }
}
