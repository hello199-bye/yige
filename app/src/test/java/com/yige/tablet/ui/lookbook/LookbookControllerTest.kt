package com.yige.tablet.ui.lookbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookbookControllerTest {

    @Test
    fun goTo_wrapsAroundSyncedCount() {
        val c = LookbookController()
        c.syncLookCount(4)
        c.goTo(5)
        assertEquals(1, c.active)
        c.goTo(-1)
        assertEquals(3, c.active)
        c.next()
        assertEquals(0, c.active)
        c.prev()
        assertEquals(3, c.active)
    }

    @Test
    fun syncLookCount_clampsActiveAndDetail() {
        val c = LookbookController()
        c.goTo(8)
        c.openDetail(8)
        c.syncLookCount(5)
        assertEquals(5, c.count)
        assertEquals(4, c.active)
        assertNull(c.detail)
    }

    @Test
    fun onLookRemoved_removesActiveDetailCartAndSnaps() {
        val c = LookbookController()
        c.syncLookCount(9)
        c.goTo(4)
        c.openDetail(4)
        c.restoreCart(
            listOf(
                CartEntry("look-5", "离线模式", "p1", "宽松圆领卫衣", 218.0, "M"),
                CartEntry("look-2", "随机播放", "p1", "宽松卫衣", 148.0, "L"),
            ),
        )
        val snap = c.snapSeq
        c.onLookRemoved(4, "look-5")
        assertEquals(8, c.count)
        assertNull(c.detail)
        assertEquals(4, c.active)
        assertEquals(listOf("look-2"), c.cart.map { it.lookId })
        assertEquals(snap + 1, c.snapSeq)
    }

    @Test
    fun onLookRemoved_beforeActiveShiftsIndicesDown() {
        val c = LookbookController()
        c.syncLookCount(5)
        c.goTo(3)
        c.openDetail(3)
        c.onLookRemoved(1, "look-2")
        assertEquals(4, c.count)
        assertEquals(2, c.active)
        assertEquals(2, c.detail)
    }

    @Test
    fun onLookRemoved_lastFigureClampsActiveToNewTail() {
        val c = LookbookController()
        c.syncLookCount(3)
        c.goTo(2)
        c.openDetail(2)
        c.onLookRemoved(2, "look-3")
        assertEquals(2, c.count)
        assertEquals(1, c.active)
        assertNull(c.detail)
    }

    @Test
    fun onLookRemoved_keepsAtLeastOneFigure() {
        val c = LookbookController()
        c.syncLookCount(1)
        c.onLookRemoved(0, "look-1")
        assertEquals(1, c.count)
        assertEquals(0, c.active)
    }

    @Test
    fun focusLook_activatesAddedFigureAndClosesDetail() {
        val c = LookbookController()
        c.syncLookCount(10)
        c.openDetail(2)
        val snap = c.snapSeq
        c.focusLook(9)
        assertEquals(9, c.active)
        assertNull(c.detail)
        assertTrue(c.snapSeq == snap + 1)
    }

    @Test
    fun syncCart_refreshesNameAndPriceFromResolvedLooks() {
        val c = LookbookController()
        c.restoreCart(
            listOf(
                CartEntry("look-1", "请勿打扰", "p1", "针织开衫", 132.0, "M"),
                CartEntry("look-1", "请勿打扰", "p2", "吊带背心", 58.0, "S"),
                CartEntry("look-9", "慢时光", "p1", "长款针织开衫", 108.0, "M"),
            ),
        )
        val look1 = defaultLooks.first().let { look ->
            look.copy(pieces = look.pieces.map { if (it.id == "p1") it.copy(name = "米白短款针织开衫", price = 150.0) else it })
        }
        c.syncCart(listOf(look1))
        assertEquals("米白短款针织开衫", c.cart[0].pieceName)
        assertEquals(150.0, c.cart[0].price, 0.0)
        assertEquals("吊带背心", c.cart[1].pieceName)
        assertEquals(58.0, c.cart[1].price, 0.0)
        // 列表里已没有的造型（look-9）保留原条目
        assertEquals("长款针织开衫", c.cart[2].pieceName)
        assertEquals(108.0, c.cart[2].price, 0.0)
    }

    @Test
    fun syncCart_refreshesLookNameAfterRename() {
        val c = LookbookController()
        c.restoreCart(
            listOf(
                CartEntry("look-1", "请勿打扰", "p1", "针织开衫", 132.0, "M"),
                CartEntry("look-9", "慢时光", "p1", "长款针织开衫", 108.0, "M"),
            ),
        )
        val renamed = defaultLooks.first().copy(name = "周一通勤")
        c.syncCart(listOf(renamed))
        assertEquals("周一通勤", c.cart[0].lookName)
        // 不在列表里的造型保留原名
        assertEquals("慢时光", c.cart[1].lookName)
    }
}
