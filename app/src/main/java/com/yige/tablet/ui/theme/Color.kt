package com.yige.tablet.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 全局设计规范 —— 参考 iOS / iPadOS 原生配色
 * 页面底 #F5F5F7 · 卡片/分组纯白 · 唯一强调色为近黑 Ink，只用于主按钮、选中态、关键数字
 * 其余文字与图标只用 Label / SecondaryLabel / TertiaryLabel 三档黑灰
 */
val PageBg = Color(0xFFF5F5F7)          // 页面 / 弹窗 / 抽屉底色
val Card = Color(0xFFFFFFFF)           // 卡片、分组容器
val Ink = Color(0xFF1C1C1E)            // 强调色（近黑）：主按钮、选中态、关键数字、主文字
val Ink2 = Color(0xFF6E6E73)           // 次级文字 / 未选中图标（系统灰）
val Ink3 = Color(0xFF8E8E93)           // 辅助文字 / 占位（系统浅灰）
val Ink4 = Color(0xFFAEAEB2)           // 禁用 / 极弱提示
val LineColor = Color(0xFFE5E5EA)      // hairline 分隔线（不透明）
val SeparatorOpaque = Color(0xFFC6C6C8)
val FillGray = Color(0xFFE9E9EB)       // 搜索框 / 次按钮 / 未选中胶囊
val FillGray2 = Color(0xFFF2F2F7)      // 卡片内的图片区 / 内嵌区域
val Panel = PageBg                     // 弹窗、抽屉底色与页面一致
val DangerText = Color(0xFFFF3B30)     // 危险操作
val AccentDot = Ink
val SuccessCheck = Ink
val Scrim = Color(0xE61C1C1E)          // toast 底（近黑 90%）
val DisabledBtn = Color(0xFFE9E9EB)
val DisabledBtnText = Color(0xFF8E8E93)
val UploadZoneBg = FillGray2
val ChipNeutralBg = FillGray

// 半透明白（环形陈列页浮层胶囊）
val CardWhite80 = Color(0xCCFFFFFF)
val CardWhite70 = Color(0xB3FFFFFF)
val CardWhite60 = Color(0x99FFFFFF)

// 旧 token 兼容别名（已被新页面替换，保留给尚未迁移的调用）
val Paper = PageBg
val Canvas = PageBg
val GradientStart = Color(0xFFD1D1D6)
val GradientEnd = Color(0xFFAEAEB2)
val Card92 = CardWhite80
val Card72 = CardWhite70
val Card62 = CardWhite60
val Card55 = CardWhite60
val Card42 = CardWhite60
val Card88 = CardWhite70
val Ink5 = Color(0x0D1C1C1E)
val Ink7 = Color(0x121C1C1E)
val Ink12 = Color(0x1F1C1C1E)
val Ink14 = Color(0x241C1C1E)
val Ink16 = Color(0x291C1C1E)
val Ink18 = Color(0x2E1C1C1E)
val Ink22 = Color(0x381C1C1E)
val InkWatermark = Color(0x111C1C1E)
val ScrimLight = Color(0x331C1C1E)
