package com.yige.tablet.ui.lookbook

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 环形投影 / GRID 舞台的纯函数实现（全部硬数值来自 ModelRingLookbookEngine.js）。
 * 所有入参与返回值统一为 px；dp 常量通过 density 换算，便于单元测试（density = 1）。
 */
object RingMath {

    const val TWO_PI = (2.0 * Math.PI).toFloat()

    /** 归一化到 (−π, π] */
    fun wrapPi(angle: Float): Float {
        var a = angle % TWO_PI
        if (a <= -Math.PI.toFloat()) a += TWO_PI
        if (a > Math.PI.toFloat()) a -= TWO_PI
        return a
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    data class Metrics(
        val barH: Float,
        val H: Float,
        val B: Float,
        val M: Float,
        val nodeW: Float,
    )

    /** §10.2 测量 */
    fun metrics(
        heightPx: Float,
        density: Float,
        isMobile: Boolean,
        chromeBar: Boolean,
    ): Metrics {
        fun dp(v: Float) = v * density
        val barH = if (chromeBar) (if (isMobile) dp(64f) else dp(48f)) else 0f
        val h = heightPx - barH
        val b = if (isMobile) dp(168f) else dp(120f)
        val m = max(dp(200f), (h - b - dp(18f) - dp(136f)) / 1.12f)
        val nodeW = m * 4f / 7f
        return Metrics(barH = barH, H = h, B = b, M = m, nodeW = nodeW)
    }

    data class RingPose(
        val theta: Float,
        val d: Float,
        val u: Float,
        val f: Float,
        val scale: Float,
        val x: Float,
        val y: Float,       // 底边 y
        val blurDp: Float,
        val zIndex: Float,
    )

    /** §10.3 环形投影 */
    fun ringPose(
        i: Int,
        p: Float,
        n: Int,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        isMobile: Boolean,
        bPx: Float,
    ): RingPose {
        fun dp(v: Float) = v * density
        val theta = wrapPi((i - p) * TWO_PI / n)
        val r = (if (isMobile) 0.84f else 0.44f) * widthPx
        val pv = (if (isMobile) 1.10f else 0.80f) * widthPx
        val d = pv / (pv + r * (1f - cos(theta)))
        val u = abs(theta) / (TWO_PI / n)
        val f = (1f - u).coerceIn(0f, 1f)
        val front = if (isMobile) 1.12f else 1.165f
        val s = d * (1f + (front - 1f) * f)
        val x = widthPx / 2f + sin(theta) * r * d
        val yf = heightPx - bPx - dp(40f)
        val yb = dp(136f) + (heightPx - dp(136f)) * 0.06f - dp(40f)
        val y = yb + (yf - yb) * d + heightPx * 0.03f * f
        val blur = if (u <= 1f) 1.8f * u else min(1.8f + 2f * (u - 1f), 6.5f)
        return RingPose(
            theta = theta, d = d, u = u, f = f, scale = s, x = x, y = y,
            blurDp = blur, zIndex = 1000f * s,
        )
    }

    data class StageRect(val x: Float, val y: Float, val w: Float, val h: Float)

    /** §10.2 舞台矩形（详情人物落点，坐标相对场景区） */
    fun stageRect(widthPx: Float, heightPx: Float, density: Float, isMobile: Boolean): StageRect {
        fun dp(v: Float) = v * density
        return if (!isMobile) {
            // 单人陈列：人物放大到中间区域高度的 80%，上下各留 10% 居中；
            // 水平方向在左侧区域（悬浮玻璃任务栏 92dp 与右侧面板 392dp 之间）居中
            val h = max(dp(200f), heightPx * 0.80f)
            val left = dp(92f)
            val right = dp(392f)
            val regionW = widthPx - left - right
            val w = min(h * 4f / 7f, regionW - dp(32f))
            StageRect(
                x = left + regionW / 2f - w / 2f, y = (heightPx - h) / 2f,
                w = w, h = h,
            )
        } else {
            // 紧凑窗口：底部抽屉最高占 56%，人物整体缩进抽屉上方（顶部 56dp 起，底边留 8dp 间隙）
            val h = max(dp(120f), heightPx * 0.44f - dp(64f))
            // 陈列页全幅铺在悬浮玻璃任务栏（92dp）之下：人物保持屏宽居中，
            // 但宽度收窄到不压左侧任务栏（两侧各让出 92dp + 16dp）
            val inset = min(dp(108f), widthPx * 0.3f)
            val w = min(h * 4f / 7f, widthPx - inset * 2f)
            StageRect(
                x = widthPx / 2f - w / 2f, y = dp(56f),
                w = w, h = h,
            )
        }
    }

    data class GridPose(
        val x: Float,
        val y: Float,       // 底边 y
        val scale: Float,
        val zIndex: Float,
        val delayLayers: Int,
    )

    /** GRID 卡片矩形（卡片网格：桌面 5 列 × 2 行、第二行居中；紧凑 3 列 × 3 行） */
    data class GridCell(val x: Float, val y: Float, val w: Float, val h: Float)

    private fun gridCols(isMobile: Boolean): Int = if (isMobile) 3 else 5

    /** 卡片底部文字区高度（dp）：名称 + 件数/整套价，桌面与紧凑统一 46dp 留足上下呼吸 */
    fun gridCaptionDp(isMobile: Boolean): Float = 46f

    /**
     * GRID 卡片网格：整页左侧避让悬浮玻璃任务栏（92dp）+ 16dp，右侧 16dp；
     * 顶部让出上排控件，底部让出胶囊切换条。每行卡片水平居中（9 套 → 桌面 5 + 4）。
     */
    fun gridCells(
        n: Int,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        isMobile: Boolean,
    ): List<GridCell> {
        if (n <= 0) return emptyList()
        fun dp(v: Float) = v * density
        val cols = gridCols(isMobile)
        val gap = dp(if (isMobile) 8f else 12f)
        val left = dp(108f)
        val right = dp(16f)
        val top = dp(if (isMobile) 52f else 64f)
        val bottom = dp(if (isMobile) 96f else 104f)
        val rows = ceil(n / cols.toDouble()).toInt().coerceAtLeast(1)
        val gridW = widthPx - left - right
        val gridH = heightPx - top - bottom
        val cardW = (gridW - gap * (cols - 1)) / cols
        val cardH = (gridH - gap * (rows - 1)) / rows
        return List(n) { i ->
            val row = i / cols
            val col = i % cols
            val k = min(cols, n - row * cols)
            val rowW = k * cardW + (k - 1) * gap
            val startX = left + (gridW - rowW) / 2f
            GridCell(
                x = startX + col * (cardW + gap),
                y = top + row * (cardH + gap),
                w = cardW,
                h = cardH,
            )
        }
    }

    /** GRID 人物落点：人物在卡片内水平居中、脚底落在文字区上沿，高度尽量填满卡片（θ 为切换瞬间该节点的环角度） */
    fun gridPose(
        i: Int,
        n: Int,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        isMobile: Boolean,
        mPx: Float,
        theta: Float,
    ): GridPose {
        fun dp(v: Float) = v * density
        val cols = gridCols(isMobile)
        val cell = gridCells(n, widthPx, heightPx, density, isMobile)[i.coerceIn(0, n - 1)]
        val captionH = dp(gridCaptionDp(isMobile))
        val topPad = dp(8f)
        val figH = min(cell.h - captionH - topPad, (cell.w - dp(16f)) * 7f / 4f).coerceAtLeast(dp(40f))
        val row = i / cols
        val col = i % cols
        return GridPose(
            x = cell.x + cell.w / 2f,
            y = cell.y + cell.h - captionH,
            scale = figH / mPx,
            zIndex = (1000 + row * 10 + col).toFloat(),
            delayLayers = (abs(theta) / Math.PI.toFloat() * 4f).roundToInt(),
        )
    }
}
