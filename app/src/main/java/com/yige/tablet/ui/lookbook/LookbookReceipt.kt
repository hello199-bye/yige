package com.yige.tablet.ui.lookbook

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yige.tablet.ui.components.GarmentVectors
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeChip
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.AmountStyle
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.NumberStyle
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import kotlin.math.roundToInt

/** 单行状态：是否展开尺码 / 已选尺码（inBag 由购物车派生） */
data class ReceiptRowState(
    val expanded: Boolean = false,
    val selectedSize: String? = null,
)

/**
 * 搭配详情（iOS inset grouped list）：
 * 顶部「款名 + 完成文字按钮」，单品行 hairline 分隔，两步加购（添加 → 加入购物袋 → 已加入），
 * 合计分组 + 深色主按钮「添加整套到购物袋」。
 */
@Composable
internal fun LookbookDetailPanel(
    options: LookbookOptions,
    look: Look,
    controller: LookbookController,
    isMobile: Boolean,
    lookIndex: Int,
    rows: Map<String, ReceiptRowState>,
    onRowChange: (pieceId: String, state: ReceiptRowState) -> Unit,
    onAddPiece: (piece: LookPiece, size: String) -> Unit,
    onAddFullLook: (missing: List<LookPiece>) -> Unit,
    onClose: () -> Unit,
    isCustomFigure: Boolean,
    onReplaceFigure: () -> Unit,
    onResetFigure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = options.currency
    val subtotal = look.pieces.sumOf { it.price }
    val discount = subtotal * options.bundleDiscount
    val total = subtotal - discount
    var hint by remember(look.id) { mutableStateOf<String?>(null) }

    fun inBag(piece: LookPiece) = controller.cart.any { it.lookId == look.id && it.pieceId == piece.id }

    Column(
        modifier = modifier
            .then(if (isMobile) Modifier else Modifier.width(360.dp))
            .background(com.yige.tablet.ui.theme.PageBg)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (isMobile) 8.dp else 0.dp),
    ) {
        // 顶部：款名 / 完成
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(look.name, style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink))
                Text("${look.pieces.size} 件 · 整套 −${(options.bundleDiscount * 100).roundToInt()}%", style = com.yige.tablet.ui.theme.NumberStyle.copy(fontSize = 12.sp, lineHeight = 16.sp, color = Ink3))
            }
            TextActionButton("完成", onClick = onClose, prominent = true)
        }
        Spacer(Modifier.height(8.dp))

        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            GroupContainer(Modifier.fillMaxWidth()) {
                look.pieces.forEachIndexed { index, piece ->
                    val row = rows[piece.id] ?: ReceiptRowState()
                    val already = inBag(piece)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // 48dp 圆角单品缩略图（与底栏胶囊同一套矢量单品插画）
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(FillGray),
                                contentAlignment = Alignment.Center,
                            ) {
                                YigeIcon(
                                    GarmentVectors.byKey(defaultGarmentKeys[(lookIndex * 3 + index) % defaultGarmentKeys.size]),
                                    size = 34.dp,
                                    tint = null,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(piece.name, style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink))
                                Text(kindLabel(piece.kind), style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3))
                            }
                            Text(Formats.price(currency, piece.price), style = NumberStyle.copy(fontSize = 14.sp, color = Ink))
                            Spacer(Modifier.width(10.dp))
                            val label = when {
                                already -> "已加入"
                                row.expanded -> "加入购物袋"
                                else -> "添加"
                            }
                            TextActionButton(
                                label,
                                onClick = {
                                    if (!row.expanded) {
                                        val sizes = piece.sizesOrDefault()
                                        onRowChange(piece.id, row.copy(expanded = true, selectedSize = row.selectedSize ?: sizes.firstOrNull()))
                                    } else {
                                        val size = row.selectedSize ?: piece.sizesOrDefault().first()
                                        onRowChange(piece.id, row.copy(expanded = true, selectedSize = size))
                                        onAddPiece(piece, size)
                                    }
                                },
                                prominent = !already,
                                enabled = !already,
                            )
                        }
                        AnimatedVisibility(visible = row.expanded || (controller.focusPieceId == piece.id)) {
                            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                piece.sizesOrDefault().forEach { size ->
                                    val selected = row.selectedSize == size
                                    Box(
                                        modifier = Modifier
                                            .height(26.dp)
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                            .background(if (selected) Ink else FillGray)
                                            .clickable(enabled = !already) { onRowChange(piece.id, row.copy(expanded = true, selectedSize = size)) }
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(size, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = if (selected) FontWeight.W600 else FontWeight.W500, color = if (selected) androidx.compose.ui.graphics.Color.White else Ink))
                                    }
                                }
                            }
                        }
                    }
                    if (index < look.pieces.lastIndex) Hairline()
                }
            }

            Spacer(Modifier.height(10.dp))
            GroupContainer(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(FillGray), contentAlignment = Alignment.Center) {
                        YigeIcon(YigeIcons.Photo, size = 16.dp, tint = Ink2)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("人体图", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink))
                        Text(
                            if (isCustomFigure) "已使用自定义人像" else "默认模特 · 可从照片抠出人像",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                        )
                    }
                    if (isCustomFigure) {
                        TextActionButton("恢复默认", onClick = onResetFigure)
                    }
                    TextActionButton("更换", onClick = onReplaceFigure, prominent = true)
                }
            }

            Spacer(Modifier.height(10.dp))
            GroupContainer(Modifier.fillMaxWidth()) {
                TotalRow("小计", Formats.price(currency, subtotal), emphasized = false)
                Hairline()
                TotalRow("整套优惠 −${(options.bundleDiscount * 100).roundToInt()}%", "−${Formats.price(currency, discount)}", emphasized = false)
                Hairline()
                TotalRow("合计", Formats.price(currency, total), emphasized = true)
            }

            hint?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = DangerText))
            }
            Spacer(Modifier.height(10.dp))
        }

        // 主按钮固定在面板底部：无论内容多长、窗口多矮都完整露出
        PrimaryButton(
            text = "添加整套到购物袋",
            onClick = {
                val missing = look.pieces.filter { piece ->
                    val row = rows[piece.id] ?: ReceiptRowState()
                    !inBag(piece) && row.selectedSize == null
                }
                if (missing.isEmpty()) {
                    val pending = look.pieces.filter { !inBag(it) }
                    if (pending.isNotEmpty()) onAddFullLook(pending)
                    hint = "整套已加入购物袋"
                } else {
                    missing.forEach { piece ->
                        val row = rows[piece.id] ?: ReceiptRowState()
                        onRowChange(piece.id, row.copy(expanded = true, selectedSize = row.selectedSize ?: piece.sizesOrDefault().firstOrNull()))
                    }
                    hint = "请先为 ${missing.size} 件单品选择尺码"
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TotalRow(label: String, value: String, emphasized: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (emphasized) 12.dp else 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = if (emphasized) Ink else Ink3), modifier = Modifier.weight(1f))
        Text(value, style = if (emphasized) AmountStyle else NumberStyle.copy(fontSize = 14.sp, color = Ink))
    }
}
