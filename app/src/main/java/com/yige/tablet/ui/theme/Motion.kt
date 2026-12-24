package com.yige.tablet.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

// 动效 token
object Motion {
    /** 视图切换 250ms ease-out（淡入 + 上移 4dp） */
    const val VIEW_SWITCH_MS = 250
    const val VIEW_SWITCH_OFFSET_DP = 4
    val ViewSwitchEasing: Easing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1f)

    /** 画布换色 500ms */
    const val CANVAS_COLOR_MS = 500

    /** 日记旋转松手回弹 500ms */
    val RotateRebound: Easing = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)
    const val ROTATE_REBOUND_MS = 500

    /** GRID 变形 1250ms */
    const val MORPH_MS = 1250
    val MorphEasing: Easing = CubicBezierEasing(0.7f, 0f, 0.15f, 1f)
    const val MORPH_LAYER_DELAY_GRID_MS = 320
    const val MORPH_LAYER_DELAY_RING_MS = 240
    const val MORPH_BLUR_MS = 800

    /** 详情 FLIP 950ms */
    const val FLIP_MS = 950
    val FlipEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** 热点出现：900ms，延迟 600 + i*110 */
    const val HOTSPOT_MS = 900
    const val HOTSPOT_DELAY_MS = 600
    const val HOTSPOT_STAGGER_MS = 110
    val HotspotEasing: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** 小票打印：1300ms steps(18)，延迟 300 */
    const val RECEIPT_PRINT_MS = 1300
    const val RECEIPT_PRINT_DELAY_MS = 300
    const val RECEIPT_PRINT_STEPS = 18

    /** INDEX 抽屉 380ms */
    const val INDEX_PANEL_MS = 380
    val IndexPanelEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** 标题淡入 800ms */
    const val CAPTION_FADE_MS = 800

    /** toast 1900ms */
    const val TOAST_MS = 1900L

    /** 弹层进出 */
    const val SHEET_MS = 260

    /** 拖拽后 100ms 吞点击 */
    const val CLICK_SUPPRESS_MS = 100L
}

/** CSS steps(n, end) 等价缓动 */
class StepsEasing(private val steps: Int) : Easing {
    override fun transform(fraction: Float): Float = (kotlin.math.floor(fraction * steps) / steps).coerceIn(0f, 1f)
}
