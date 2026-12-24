package com.yige.tablet.data.closet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GarmentCutoutTest {

    private val size = 64

    private fun blank(v: Float = 0f) = FloatArray(size * size) { v }

    private fun fillBlock(arr: FloatArray, x0: Int, y0: Int, x1: Int, y1: Int, v: Float) {
        for (y in y0..y1) for (x in x0..x1) arr[y * size + x] = v
    }

    @Test
    fun buildMask_emptyProbabilitiesReturnsNull() {
        assertNull(GarmentCutout.buildMask(blank(0f), size))
    }

    @Test
    fun buildMask_fullCoverageReturnsNull() {
        // 整张图全是前景（背景移除失败）→ 视为无有效主体
        assertNull(GarmentCutout.buildMask(blank(0.99f), size))
    }

    @Test
    fun buildMask_keepsMainSubjectAndZerosBackground() {
        val raw = blank()
        fillBlock(raw, 16, 8, 47, 55, 0.95f)
        val mask = GarmentCutout.buildMask(raw, size)
        assertNotNull(mask)
        assertEquals(255, mask!![30 * size + 30])
        assertEquals(0, mask[0])
        assertEquals(0, mask[63 * size + 63])
    }

    @Test
    fun buildMask_removesSmallSpecks() {
        val raw = blank()
        fillBlock(raw, 16, 8, 47, 55, 0.95f)
        // 两个 2×2 的小噪点（模拟文字/角标）
        fillBlock(raw, 1, 1, 2, 2, 1f)
        fillBlock(raw, 60, 60, 61, 61, 1f)
        val mask = GarmentCutout.buildMask(raw, size)!!
        assertEquals(0, mask[1 * size + 1])
        assertEquals(0, mask[60 * size + 60])
        assertEquals(255, mask[30 * size + 30])
    }

    @Test
    fun buildMask_lowConfidenceBecomesZeroAndMidIsSoft() {
        val raw = blank()
        fillBlock(raw, 16, 8, 47, 55, 0.95f)
        // 0.02 → 5/255 低于阈值归零
        fillBlock(raw, 20, 12, 21, 13, 0.02f)
        val mask = GarmentCutout.buildMask(raw, size)!!
        assertEquals(0, mask[12 * size + 20])

        val soft = blank()
        fillBlock(soft, 16, 8, 47, 55, 0.5f)
        val softMask = GarmentCutout.buildMask(soft, size)!!
        val v = softMask[30 * size + 30]
        assertTrue("expected soft alpha in 100..160 but was $v", v in 100..160)
    }
}
