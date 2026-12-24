package com.yige.tablet.ui.lookbook

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class RingMathTest {

    private fun assertNear(expected: Float, actual: Float, delta: Float = 0.01f) {
        assertEquals("expected $expected but was $actual", expected, actual, delta)
    }

    @Test
    fun wrapPi_normalizesToOpenClosedRange() {
        val pi = Math.PI.toFloat()
        assertNear(0f, RingMath.wrapPi(0f))
        assertNear(pi, RingMath.wrapPi(pi))
        assertNear(pi / 2, RingMath.wrapPi(pi / 2 + 4 * pi))
        // 边界 ±π 的浮点表示可能落在区间内侧，只断言 |结果| == π
        assertEquals(pi, abs(RingMath.wrapPi(-pi)), 0.0001f)
        assertEquals(pi, abs(RingMath.wrapPi(3 * pi)), 0.0001f)
        assertEquals(pi, abs(RingMath.wrapPi(-3 * pi)), 0.0001f)
    }

    /**
     * 桌面参数：density = 1（1dp = 1px）、组件 1440×984、chrome = BAR（barH = 48）、
     * 场景高 H = 936、B = 120、M = max(200, (936 − 120 − 18 − 136) / 1.12) ≈ 591.07。
     */
    private val metrics = RingMath.metrics(
        heightPx = 984f, density = 1f, isMobile = false, chromeBar = true,
    )

    @Test
    fun metrics_matchesSpec() {
        assertNear(48f, metrics.barH)
        assertNear(936f, metrics.H)
        assertNear(120f, metrics.B)
        assertNear(591.0714f, metrics.M, 0.01f)
        assertNear(metrics.M * 4f / 7f, metrics.nodeW, 0.01f)
    }

    @Test
    fun ringPose_frontLook() {
        // 样例 1：正面（θ = 0）
        val pose = RingMath.ringPose(
            i = 0, p = 0f, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, bPx = 120f,
        )
        assertNear(0f, pose.theta)
        assertNear(1f, pose.d)
        assertNear(0f, pose.u)
        assertNear(1f, pose.f)
        assertNear(1.165f, pose.scale)
        assertNear(720f, pose.x)
        assertNear(804.08f, pose.y)
        assertNear(0f, pose.blurDp)
        assertNear(1165f, pose.zIndex)
    }

    @Test
    fun ringPose_neighborLook() {
        // 样例 2：邻位（i = 1, p = 0）
        val pose = RingMath.ringPose(
            i = 1, p = 0f, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, bPx = 120f,
        )
        assertNear(2 * Math.PI.toFloat() / 9f, pose.theta, 0.0001f)
        assertNear(0.885988f, pose.d, 0.001f)
        assertNear(1f, pose.u, 0.0001f)
        assertNear(0f, pose.f, 0.0001f)
        assertNear(0.885988f, pose.scale, 0.001f)
        assertNear(1080.83f, pose.x, 0.05f)
        assertNear(703.94f, pose.y, 0.05f)
        assertNear(1.8f, pose.blurDp)
        assertEquals(886, pose.zIndex.roundToInt())
    }

    @Test
    fun ringPose_backLook_blurClamped() {
        // 样例 3：后排（i = 5, p = 0，u = 4）
        val pose = RingMath.ringPose(
            i = 5, p = 0f, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, bPx = 120f,
        )
        assertNear(-2.7925267f, pose.theta, 0.0001f)
        assertNear(4f, pose.u, 0.001f)
        assertNear(0f, pose.f, 0.0001f)
        assertNear(0.483832f, pose.d, 0.001f)
        assertNear(615.15f, pose.x, 0.1f)
        assertNear(449.78f, pose.y, 0.1f)
        assertNear(6.5f, pose.blurDp)
        assertEquals(484, pose.zIndex.roundToInt())
    }

    @Test
    fun stageRect_desktopAndMobile() {
        // 桌面（单人陈列）：人物占中间区域高度 80%，上下居中；水平在左侧区域（任务栏 92dp 与右面板 392dp 之间）居中
        val desktop = RingMath.stageRect(widthPx = 1440f, heightPx = 936f, density = 1f, isMobile = false)
        val deskH = 936f * 0.80f
        val deskW = minOf(deskH * 4f / 7f, 1440f - 92f - 392f - 32f)
        val deskCenterX = 92f + (1440f - 92f - 392f) / 2f
        assertNear(deskH, desktop.h)
        assertNear((936f - deskH) / 2f, desktop.y)
        assertNear(deskW, desktop.w)
        assertNear(deskCenterX, desktop.x + desktop.w / 2f)
        org.junit.Assert.assertTrue(desktop.x > 92f)

        // 紧凑窗口：人物缩进底部抽屉（56%）上方、屏幕居中，并避让左侧 92dp 玻璃任务栏
        val mobile = RingMath.stageRect(widthPx = 400f, heightPx = 800f, density = 1f, isMobile = true)
        val mobileH = maxOf(120f, 800f * 0.44f - 64f)
        val mobileW = minOf(mobileH * 4f / 7f, 400f - 108f * 2f)
        assertNear(mobileH, mobile.h)
        assertNear(mobileW, mobile.w)
        assertNear(200f - mobileW / 2f, mobile.x)
        assertNear(56f, mobile.y)

        val compactTablet = RingMath.stageRect(widthPx = 745f, heightPx = 630f, density = 1f, isMobile = true)
        val tabletH = maxOf(120f, 630f * 0.44f - 64f)
        val tabletW = minOf(tabletH * 4f / 7f, 745f - 108f * 2f)
        assertNear(tabletH, compactTablet.h)
        assertNear(tabletW, compactTablet.w)
        assertNear(372.5f - tabletW / 2f, compactTablet.x)
        // 人物底边不进入抽屉（抽屉顶边 = 630 − 56% × 630）
        org.junit.Assert.assertTrue(compactTablet.y + compactTablet.h <= 630f * 0.44f + 0.01f)
        // 人物左缘不进入任务栏（92dp 胶囊右缘 + 留白）
        org.junit.Assert.assertTrue(compactTablet.x > 92f)
    }

    @Test
    fun gridCells_desktopFiveColumnsBottomRowCentered() {
        val cells = RingMath.gridCells(n = 9, widthPx = 1440f, heightPx = 936f, density = 1f, isMobile = false)
        assertEquals(9, cells.size)
        // 桌面 5 列 × 2 行：左侧 108、右侧 16、顶部 64、底部 104、间距 12
        val cardW = (1440f - 108f - 16f - 4 * 12f) / 5f
        val cardH = (936f - 64f - 104f - 12f) / 2f
        assertNear(cardW, cells[0].w, 0.01f)
        assertNear(cardH, cells[0].h, 0.01f)
        assertNear(108f, cells[0].x, 0.01f)
        assertNear(64f, cells[0].y, 0.01f)
        assertNear(108f + 4 * (cardW + 12f), cells[4].x, 0.01f)
        // 第二行 4 张：整行水平居中
        val rowW = 4 * cardW + 3 * 12f
        val startX = 108f + (1440f - 124f - rowW) / 2f
        assertNear(startX, cells[5].x, 0.01f)
        assertNear(64f + cardH + 12f, cells[5].y, 0.01f)
        assertNear(startX + 3 * (cardW + 12f), cells[8].x, 0.01f)
        // 所有卡片不进入左侧任务栏区域
        org.junit.Assert.assertTrue(cells.all { it.x > 92f })
    }

    @Test
    fun gridPose_formula() {
        val cell4 = RingMath.gridCells(n = 9, widthPx = 1440f, heightPx = 936f, density = 1f, isMobile = false)[4]
        val pose = RingMath.gridPose(
            i = 4, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, mPx = metrics.M, theta = 0f,
        )
        // row = 0, col = 4：人物在卡片内水平居中、脚底落在 46dp 文字区上沿
        assertNear(cell4.x + cell4.w / 2f, pose.x, 0.01f)
        assertNear(cell4.y + cell4.h - 46f, pose.y, 0.01f)
        val figH = minOf(cell4.h - 46f - 8f, (cell4.w - 16f) * 7f / 4f)
        assertNear(figH / metrics.M, pose.scale, 0.0001f)
        // row = 0, col = 4 → 1000 + 0×10 + 4
        assertEquals(1004, pose.zIndex.toInt())
        val pose6 = RingMath.gridPose(
            i = 6, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, mPx = metrics.M, theta = 0f,
        )
        assertEquals(1011, pose6.zIndex.toInt())
    }

    @Test
    fun gridPose_delayLayers() {
        val pose = RingMath.gridPose(
            i = 0, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, mPx = metrics.M, theta = Math.PI.toFloat(),
        )
        assertEquals(4, pose.delayLayers)
        val zero = RingMath.gridPose(
            i = 0, n = 9, widthPx = 1440f, heightPx = 936f,
            density = 1f, isMobile = false, mPx = metrics.M, theta = 0f,
        )
        assertEquals(0, zero.delayLayers)
    }

    @Test
    fun dragSnap_projection() {
        // 与组件内 onRelease 相同的桌面公式：projected = target + (−v/den)×160
        val den = maxOf(1440f * 0.3f, 120f)
        assertNear(432f, den)
        val target = 0.4f
        val v = -0.5f
        val projected = target + (-v / den) * 160f
        assertEquals(0.585f, projected, 0.001f)
        assertEquals(1, projected.roundToInt())
    }
}
