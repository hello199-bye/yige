package com.yige.tablet.data.cutout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutpaintLayoutTest {

    private val outW = OutpaintLayout.OUT_W.toFloat()
    private val outH = OutpaintLayout.OUT_H.toFloat()

    @Test
    fun estimateHeads_scalesWithAspectAndClamps() {
        assertEquals(1.8f, OutpaintLayout.estimateHeads(100, 50), 0.001f)
        assertEquals(1.8f, OutpaintLayout.estimateHeads(100, 0), 0.001f)
        assertEquals(3.225f, OutpaintLayout.estimateHeads(400, 600), 0.001f)
        assertEquals(6.8f, OutpaintLayout.estimateHeads(400, 3000), 0.001f)
    }

    @Test
    fun plan_keepsPersonHeadAtTopMarginAndCentered() {
        // 照片四周有留白：人像在 (150,100) 起，宽 600 高 1000
        val subject = OutpaintLayout.Subject(left = 150, top = 100, width = 600, height = 1000, imageW = 900, imageH = 1200)
        val p = OutpaintLayout.plan(subject)
        val scale = p.height / subject.imageH
        assertEquals(outH * OutpaintLayout.TOP_RATIO, p.top + subject.top * scale, 0.5f)
        assertEquals(outW / 2f, p.left + (subject.left + subject.width / 2f) * scale, 0.5f)
        assertEquals(subject.height * scale, p.visibleHeight, 0.5f)
        assertEquals(subject.imageW * scale, p.width, 0.5f)
    }

    @Test
    fun plan_typicalHalfBodyCrops_fitNaturalFullBodyInsideCanvas() {
        // 写实成人全身照（头身比 7.5）按 mock 实测：全身宽高比 2.99，已露出 k 个头时
        // 剪影宽高比 aspect 与 k 近似满足 k ≈ 2.5 * aspect - 0.4
        val personW = 412
        for (aspect in floatArrayOf(0.9f, 1.2f, 1.5f, 1.8f, 2.1f, 2.4f)) {
            val personH = (personW * aspect).toInt()
            val kTrue = 2.5f * (personH.toFloat() / personW) - 0.4f
            val p = OutpaintLayout.plan(OutpaintLayout.Subject(0, 0, personW, personH, personW, personH))
            val impliedFull = p.visibleHeight * OutpaintLayout.HEADS_FULL / kTrue
            val bottomY = outH * OutpaintLayout.TOP_RATIO + impliedFull
            assertTrue("aspect=$aspect bottomY=$bottomY", bottomY <= outH * 0.97f)
            // 旧构图（照片占高 58%）在相同裁剪下会超出画布底部
            val oldVisible = outH * 0.58f
            val oldBottom = outH * OutpaintLayout.TOP_RATIO + oldVisible * OutpaintLayout.HEADS_FULL / kTrue
            if (aspect <= 1.8f) assertTrue("old layout should overflow for aspect=$aspect", oldBottom > outH)
        }
    }

    @Test
    fun plan_capsVisibleWidthForVeryWideSilhouette() {
        val p = OutpaintLayout.plan(OutpaintLayout.Subject(0, 0, 2000, 500, 2000, 500))
        val visibleW = p.visibleHeight * 2000f / 500f
        assertTrue(visibleW <= outW * 0.86f + 0.5f)
        assertEquals(220.16f, p.visibleHeight, 0.5f)
    }

    @Test
    fun plan_imageRectMatchesScaleAndPersonStaysCovered() {
        val subject = OutpaintLayout.Subject(left = 40, top = 20, width = 500, height = 750, imageW = 800, imageH = 1000)
        val p = OutpaintLayout.plan(subject)
        val scale = p.visibleHeight / subject.height
        assertEquals(subject.imageW * scale, p.width, 0.01f)
        assertEquals(subject.imageH * scale, p.height, 0.01f)
        // 人像包围盒映射后完全落在照片矩形内
        val personLeft = p.left + subject.left * scale
        val personRight = personLeft + subject.width * scale
        val personTop = p.top + subject.top * scale
        val personBottom = personTop + subject.height * scale
        assertTrue(personLeft >= p.left - 0.01f && personRight <= p.left + p.width + 0.01f)
        assertTrue(personTop >= p.top - 0.01f && personBottom <= p.top + p.height + 0.01f)
    }
}
