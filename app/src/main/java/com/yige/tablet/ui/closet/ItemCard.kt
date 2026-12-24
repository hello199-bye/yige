package com.yige.tablet.ui.closet

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.MenuShape
import com.yige.tablet.ui.theme.NumberStyle
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats

val closetCategoryZh = mapOf(
    "tops" to "上衣",
    "outerwear" to "外套",
    "bottoms" to "下装",
    "dress" to "连衣裙",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

/** 衣橱卡片：圆角 14、内边距 12；图片区 1:1（左上角价格角标、右上角「⋯」菜单）；轻点/长按进入多选 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemCard(
    item: ItemEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onViewDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    currency: String = "¥",
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(Card)
                .then(if (selected) Modifier.border(1.5.dp, Ink, CardShape) else Modifier)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onClick,
                )
                .padding(Dimens.CardPadding),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(InnerShape)
                    .background(FillGray2),
                contentAlignment = Alignment.Center,
            ) {
                GarmentImage(item, Modifier.fillMaxSize(), vectorSize = 96.dp)
                if (item.price > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(ButtonShape)
                            .background(Card.copy(alpha = 0.92f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            Formats.price(currency, item.price),
                            style = NumberStyle.copy(fontSize = 12.sp, lineHeight = 15.sp, color = Ink),
                        )
                    }
                }
                // 更多操作：查看详情 / 编辑 / 删除（长按已用于多选，这里保留常驻入口）
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Card.copy(alpha = 0.92f))
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    YigeIcon(YigeIcons.More, tint = Ink, size = 12.dp, contentDescription = "更多操作")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                item.nameZh,
                style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.W600, color = Ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${closetCategoryZh[item.category] ?: item.category} · 穿过 ${item.timesWorn} 次",
                style = com.yige.tablet.ui.theme.MetaSmallStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 40.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Ink),
                contentAlignment = Alignment.Center,
            ) {
                YigeIcon(YigeIcons.Check, tint = OnInk, size = 10.dp)
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = MenuShape,
            containerColor = Card,
        ) {
            DropdownMenuItem(
                text = { Text("查看详情", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink)) },
                onClick = {
                    menuOpen = false
                    onViewDetail()
                },
            )
            DropdownMenuItem(
                text = { Text("编辑", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink)) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text("删除", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = DangerText)) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}
