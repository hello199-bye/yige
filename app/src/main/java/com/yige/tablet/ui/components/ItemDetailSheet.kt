package com.yige.tablet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import com.yige.tablet.util.costPerWear

private val categoryZhGlobal = mapOf(
    "tops" to "上衣",
    "outerwear" to "外套",
    "bottoms" to "下装",
    "dress" to "连衣裙",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

/**
 * 单品详情（日记与衣橱共用）：iOS inset grouped list 样式，
 * 顶部「完成」文字按钮，白色分组 + hairline 行分隔。
 */
@Composable
fun ItemDetailSheet(
    item: ItemEntity,
    lastWornDate: String,
    onDismiss: () -> Unit,
    currency: String = "¥",
) {
    IosModalSheet(title = "单品详情", onDismiss = onDismiss, confirmLabel = "完成", onConfirm = onDismiss) {
        // 图片区
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(InnerShape)
                .background(FillGray2),
            contentAlignment = Alignment.Center,
        ) {
            GarmentImage(item, Modifier.fillMaxSize(), vectorSize = 104.dp, photoScale = ContentScale.Fit)
        }
        Spacer(Modifier.height(14.dp))
        androidx.compose.material3.Text(
            item.nameZh,
            style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink),
        )
        Spacer(Modifier.height(14.dp))
        GroupContainer(Modifier.fillMaxWidth()) {
            ListRow("品类", value = categoryZhGlobal[item.category] ?: item.category)
            Hairline()
            ListRow("价格", value = if (item.price > 0) Formats.price(currency, item.price) else "未设置")
            Hairline()
            ListRow("主色", value = item.colorName)
            Hairline()
            ListRow("穿着次数", value = "穿过 ${item.timesWorn} 次")
            Hairline()
            val perWear = costPerWear(item.price, item.timesWorn)
            ListRow(
                "单次成本",
                value = when {
                    perWear != null -> "${Formats.price(currency, perWear)} / 次"
                    item.price <= 0 -> "未设置价格"
                    else -> "还没穿过"
                },
            )
            Hairline()
            ListRow("最近一次", value = lastWornDate)
        }
    }
}
