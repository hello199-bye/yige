package com.yige.tablet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// 圆角 token —— 全 App 统一
val CardShape = RoundedCornerShape(14.dp)     // 卡片 / 分组容器
val SheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
val DialogShape = RoundedCornerShape(16.dp)
val ButtonShape = RoundedCornerShape(50)      // 主按钮胶囊
val FieldShape = RoundedCornerShape(10.dp)    // 搜索框
val InnerShape = RoundedCornerShape(10.dp)    // 卡片内图片区 / 小块
val ChipShape = RoundedCornerShape(50)
val MenuShape = RoundedCornerShape(12.dp)

// 兼容旧名
val Pill = ChipShape
val R20 = RoundedCornerShape(14.dp)
val R18 = RoundedCornerShape(14.dp)
val R16 = RoundedCornerShape(12.dp)
val R14 = RoundedCornerShape(12.dp)
val R12 = InnerShape
val R10 = InnerShape
