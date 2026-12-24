package com.yige.tablet.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * 全局设计规范 —— 浅色参考 iOS / iPadOS 原生配色，深色为低眩光的烟熏墨绿玻璃质感。
 * 所有色值都是随主题切换的动态 getter：读取时订阅 [YigePaletteState.dark]，
 * 因此全工程直接 `import com.yige.tablet.ui.theme.Ink` 的写法无需改动即可随主题刷新。
 */
internal object YigePaletteState {
    var dark by mutableStateOf(false)
}

val isYigeDark: Boolean get() = YigePaletteState.dark

// ---- 基础色 ----
val PageBg: Color get() = if (YigePaletteState.dark) Color(0xFF101413) else Color(0xFFF5F5F7)
val Card: Color get() = if (YigePaletteState.dark) Color(0xFF1A201E) else Color(0xFFFFFFFF)
val Ink: Color get() = if (YigePaletteState.dark) Color(0xFFEFF2EF) else Color(0xFF1C1C1E)
val Ink2: Color get() = if (YigePaletteState.dark) Color(0xFFA0A9A4) else Color(0xFF6E6E73)
val Ink3: Color get() = if (YigePaletteState.dark) Color(0xFF7B8580) else Color(0xFF8E8E93)
val Ink4: Color get() = if (YigePaletteState.dark) Color(0xFF58625E) else Color(0xFFAEAEB2)
val LineColor: Color get() = if (YigePaletteState.dark) Color(0xFF27302C) else Color(0xFFE5E5EA)
val SeparatorOpaque: Color get() = if (YigePaletteState.dark) Color(0xFF3A4540) else Color(0xFFC6C6C8)
val FillGray: Color get() = if (YigePaletteState.dark) Color(0xFF252E2A) else Color(0xFFE9E9EB)
val FillGray2: Color get() = if (YigePaletteState.dark) Color(0xFF161C1A) else Color(0xFFF2F2F7)
val Panel: Color get() = PageBg
val DangerText: Color get() = if (YigePaletteState.dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
val AccentDot: Color get() = Ink
val SuccessCheck: Color get() = Ink
val Scrim: Color get() = if (YigePaletteState.dark) Color(0xE60B0F0E) else Color(0xE61C1C1E)
val DisabledBtn: Color get() = if (YigePaletteState.dark) Color(0xFF232B28) else Color(0xFFE9E9EB)
val DisabledBtnText: Color get() = if (YigePaletteState.dark) Color(0xFF6B7570) else Color(0xFF8E8E93)
val UploadZoneBg: Color get() = FillGray2
val ChipNeutralBg: Color get() = FillGray

/** 落在 Ink 强调底色上的文字 / 图标（浅色模式为白，深色模式为近黑） */
val OnInk: Color get() = if (YigePaletteState.dark) Color(0xFF111614) else Color(0xFFFFFFFF)

// 半透明浮层胶囊（环形陈列页）
val CardWhite80: Color get() = if (YigePaletteState.dark) Color(0xCC1E2623) else Color(0xCCFFFFFF)
val CardWhite70: Color get() = if (YigePaletteState.dark) Color(0xB31E2623) else Color(0xB3FFFFFF)
val CardWhite60: Color get() = if (YigePaletteState.dark) Color(0x991E2623) else Color(0x99FFFFFF)

// 旧 token 兼容别名（已被新页面替换，保留给尚未迁移的调用）
val Paper: Color get() = PageBg
val Canvas: Color get() = PageBg
val GradientStart: Color get() = if (YigePaletteState.dark) Color(0xFF2A3430) else Color(0xFFD1D1D6)
val GradientEnd: Color get() = if (YigePaletteState.dark) Color(0xFF1C2421) else Color(0xFFAEAEB2)
val Card92: Color get() = CardWhite80
val Card72: Color get() = CardWhite70
val Card62: Color get() = CardWhite60
val Card55: Color get() = CardWhite60
val Card42: Color get() = CardWhite60
val Card88: Color get() = CardWhite70
val Ink5: Color get() = if (YigePaletteState.dark) Color(0x0DFFFFFF) else Color(0x0D1C1C1E)
val Ink7: Color get() = if (YigePaletteState.dark) Color(0x12FFFFFF) else Color(0x121C1C1E)
val Ink12: Color get() = if (YigePaletteState.dark) Color(0x1FFFFFFF) else Color(0x1F1C1C1E)
val Ink14: Color get() = if (YigePaletteState.dark) Color(0x24FFFFFF) else Color(0x241C1C1E)
val Ink16: Color get() = if (YigePaletteState.dark) Color(0x29FFFFFF) else Color(0x291C1C1E)
val Ink18: Color get() = if (YigePaletteState.dark) Color(0x2EFFFFFF) else Color(0x2E1C1C1E)
val Ink22: Color get() = if (YigePaletteState.dark) Color(0x38FFFFFF) else Color(0x381C1C1E)
val InkWatermark: Color get() = if (YigePaletteState.dark) Color(0x11FFFFFF) else Color(0x111C1C1E)
val ScrimLight: Color get() = if (YigePaletteState.dark) Color(0x66000000) else Color(0x331C1C1E)
