package com.yige.tablet.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * 字体层级 —— 参照 SF Pro / 苹方：标题 semibold、正文 regular、辅助文字系统灰、数字等宽。
 * Android 侧用系统无衬线（Roboto / 思源黑体），不引入额外字体文件。
 * 所有含数字的文案统一走 TABULAR（tnum）等宽数字，避免价格 / 计数跳动。
 * 含颜色的样式用 getter 声明，随深浅色主题动态取值。
 */
val YigeSans = FontFamily.SansSerif
val YigeSerif = FontFamily.SansSerif

const val TABULAR = "tnum"

/** 数字样式：等宽数字 */
val NumberStyle = TextStyle(
    fontFamily = YigeSans,
    fontFeatureSettings = TABULAR,
)

/** 页面主标题（顶栏）：18 semibold，微收字距 */
val TopBarTitleStyle: TextStyle
    get() = TextStyle(
        fontFamily = YigeSans, fontSize = 18.sp, lineHeight = 23.sp,
        fontWeight = FontWeight.W600, letterSpacing = 0.2.sp, color = Ink,
    )

/** 页面副标题：12 灰，含计数时等宽 */
val TopBarSubtitleStyle: TextStyle
    get() = TextStyle(
        fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 0.2.sp, fontFeatureSettings = TABULAR, color = Ink3,
    )

/** 卡片 / 列表行标题 */
val CardTitleStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600, color = Ink)

/** 正文 */
val BodyStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 20.sp, color = Ink)

/** 次级说明 */
val SecondaryStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp, color = Ink2)

/** 辅助小字 */
val CaptionStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3)

/** 分组标题（iOS grouped header）：含「单品 · 4 件」等计数，数字等宽 */
val SectionHeaderStyle: TextStyle
    get() = TextStyle(
        fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.W500, letterSpacing = 0.2.sp, fontFeatureSettings = TABULAR, color = Ink2,
    )

/** 小字元信息（卡片副标题 / 件数）：11 灰、等宽数字 */
val MetaSmallStyle: TextStyle
    get() = TextStyle(
        fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 14.sp,
        fontFeatureSettings = TABULAR, color = Ink3,
    )

/** 常规元信息：12 灰、等宽数字 */
val MetaStyle: TextStyle
    get() = TextStyle(
        fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 15.sp,
        fontFeatureSettings = TABULAR, color = Ink3,
    )

/** 大号数字（统计） */
val NumberLargeStyle: TextStyle
    get() = NumberStyle.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink)

/** 金额 / 合计 */
val AmountStyle: TextStyle
    get() = NumberStyle.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.W600, color = Ink)

val BrandStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W600, letterSpacing = 0.12.em, color = Ink)

val YigeTypography = Typography()
