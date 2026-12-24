package com.yige.tablet.ui.lookbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.ui.closet.closetCategoryZh
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IosModalSheet
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats

/**
 * 陈列单品 → 衣橱单品 关联选择器：
 * 列出衣橱全部单品（缩略图 / 名称 / 品类 · 价格），选中后该陈列单品的名称与价格随衣橱同步；
 * 手动改过关联时可一键恢复默认关联。
 */
@Composable
internal fun LookbookLinkSheet(
    look: Look,
    piece: LookPiece,
    items: List<ItemEntity>,
    currency: String,
    hasOverride: Boolean,
    onPick: (ItemEntity) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    IosModalSheet(
        title = "关联衣橱单品",
        onDismiss = onDismiss,
        cancelLabel = "取消",
        confirmLabel = "完成",
        onConfirm = onDismiss,
    ) {
        Text(
            "「${look.name}」的「${piece.name}」：选一件衣橱单品关联，名称和价格会随衣橱同步。",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            GroupContainer(Modifier.fillMaxWidth()) {
                Text(
                    "衣橱里还没有单品，先去衣橱添加一件吧",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink3),
                    modifier = Modifier.padding(16.dp, 14.dp),
                )
            }
        } else {
            GroupContainer(Modifier.fillMaxWidth()) {
                Column {
                    items.forEachIndexed { index, item ->
                        val linked = piece.wardrobeItem?.id == item.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (linked) FillGray else Color.Transparent)
                                .clickable { onPick(item) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(FillGray),
                                contentAlignment = Alignment.Center,
                            ) {
                                GarmentImage(item, Modifier.fillMaxSize().padding(3.dp), vectorSize = 28.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.nameZh,
                                    style = TextStyle(
                                        fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp,
                                        fontWeight = if (linked) FontWeight.W600 else FontWeight.W400, color = Ink,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${closetCategoryZh[item.category] ?: item.category} · ${
                                        if (item.price > 0) Formats.price(currency, item.price) else "未定价"
                                    }",
                                    style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                                )
                            }
                            if (linked) {
                                Spacer(Modifier.width(8.dp))
                                YigeIcon(YigeIcons.Check, tint = Ink, size = 14.dp, contentDescription = "已关联")
                            }
                        }
                        if (index < items.lastIndex) Hairline(startIndent = 62.dp)
                    }
                }
            }
        }
        if (hasOverride) {
            Spacer(Modifier.height(10.dp))
            GroupContainer(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onReset).padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("恢复默认关联", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, fontWeight = FontWeight.W500, color = Ink2))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
