package com.yige.tablet.ui.lookbook

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.GarmentVectors
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IconButton
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeChip
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.AmountStyle
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.NumberStyle
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import kotlin.math.roundToInt

/** 单行状态：是否展开尺码 / 已选尺码（inBag 由购物车派生） */
data class ReceiptRowState(
    val expanded: Boolean = false,
    val selectedSize: String? = null,
)

/** 人物昵称最大长度 */
internal const val LOOK_NICKNAME_MAX_LENGTH = 12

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
    isAddedFigure: Boolean,
    canResetFigure: Boolean,
    onReplaceFigure: () -> Unit,
    onResetFigure: () -> Unit,
    onDeleteFigure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currency = options.currency
    val hasPieces = look.pieces.isNotEmpty()
    val subtotal = look.pieces.sumOf { it.price }
    val discount = roundMoney(subtotal * options.bundleDiscount)
    val total = roundMoney(subtotal - discount)
    var hint by remember(look.id) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(look.id) { mutableStateOf(false) }
    var renameOpen by remember(look.id) { mutableStateOf(false) }

    fun inBag(piece: LookPiece) = controller.cart.any { it.lookId == look.id && it.pieceId == piece.id }

    Column(
        modifier = modifier
            .then(if (isMobile) Modifier else Modifier.width(360.dp))
            .background(PageBg)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (isMobile) 8.dp else 0.dp),
    ) {
        // 顶部：款名 / 完成
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(look.name, style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink))
                Text(
                    if (hasPieces) "${look.pieces.size} 件 · 整套 −${(options.bundleDiscount * 100).roundToInt()}%"
                    else "自建人物 · 人像",
                    style = NumberStyle.copy(fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
                )
            }
            TextActionButton("完成", onClick = onClose, prominent = true)
        }
        Spacer(Modifier.height(8.dp))

        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (hasPieces) {
                GroupContainer(Modifier.fillMaxWidth()) {
                    look.pieces.forEachIndexed { index, piece ->
                        val row = rows[piece.id] ?: ReceiptRowState()
                        val already = inBag(piece)
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // 缩略图 + 名称：点击可重新选择关联的衣橱单品（名称 / 价格随衣橱同步）
                                val linked = piece.wardrobeItem
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { options.onLinkPiece(look, piece) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(FillGray),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (linked != null) {
                                            GarmentImage(linked, Modifier.fillMaxSize().padding(4.dp), vectorSize = 34.dp)
                                        } else {
                                            YigeIcon(
                                                GarmentVectors.byKey(look.id.hashCode().let { h -> defaultGarmentKeys[((h * 3 + index) % defaultGarmentKeys.size + defaultGarmentKeys.size) % defaultGarmentKeys.size] }),
                                                size = 34.dp,
                                                tint = null,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            piece.name,
                                            style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${kindLabel(piece.kind)} · ${if (linked != null) "衣橱单品" else "未关联衣橱"} ›",
                                            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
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
                                                .clip(RoundedCornerShape(50))
                                                .background(if (selected) Ink else FillGray)
                                                .clickable(enabled = !already) { onRowChange(piece.id, row.copy(expanded = true, selectedSize = size)) }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(size, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = if (selected) FontWeight.W600 else FontWeight.W500, color = if (selected) OnInk else Ink))
                                        }
                                    }
                                }
                            }
                        }
                        if (index < look.pieces.lastIndex) Hairline()
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            GroupContainer(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(FillGray), contentAlignment = Alignment.Center) {
                        Text(
                            look.name.take(1),
                            style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.W600, color = Ink2),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("昵称", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink))
                        Text(
                            look.name,
                            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextActionButton("修改", onClick = { renameOpen = true }, prominent = true)
                }
                Hairline()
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
                            when {
                                isAddedFigure -> "自建人物 · 可更换人像"
                                isCustomFigure -> "已使用自定义人像"
                                else -> "默认模特 · 可从照片抠出人像"
                            },
                            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                        )
                    }
                    if (canResetFigure) {
                        TextActionButton("恢复默认", onClick = onResetFigure)
                    }
                    TextActionButton("更换", onClick = onReplaceFigure, prominent = true)
                }
            }

            if (hasPieces) {
                Spacer(Modifier.height(10.dp))
                GroupContainer(Modifier.fillMaxWidth()) {
                    TotalRow("小计", Formats.price(currency, subtotal), emphasized = false)
                    Hairline()
                    TotalRow("整套优惠 −${(options.bundleDiscount * 100).roundToInt()}%", "−${Formats.price(currency, discount)}", emphasized = false)
                    Hairline()
                    TotalRow("合计", Formats.price(currency, total), emphasized = true)
                }
            }

            Spacer(Modifier.height(10.dp))
            GroupContainer(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { confirmDelete = true }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YigeIcon(YigeIcons.Delete, tint = DangerText, size = 15.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("删除人物", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = DangerText))
                }
            }

            hint?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = DangerText))
            }
            Spacer(Modifier.height(10.dp))
        }

        // 主按钮固定在面板底部：无论内容多长、窗口多矮都完整露出
        if (hasPieces) {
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

    if (confirmDelete) {
        DeleteFigureDialog(
            lookName = look.name,
            onConfirm = {
                confirmDelete = false
                onDeleteFigure()
            },
            onCancel = { confirmDelete = false },
        )
    }

    if (renameOpen) {
        RenameFigureDialog(
            currentName = look.name,
            onConfirm = { input ->
                renameOpen = false
                options.onRenameLook(look, input.trim())
            },
            onCancel = { renameOpen = false },
        )
    }
}

/** 修改人物昵称：留空保存恢复默认名称 */
@Composable
private fun RenameFigureDialog(currentName: String, onConfirm: (String) -> Unit, onCancel: () -> Unit) {
    var input by remember { mutableStateOf(currentName.take(LOOK_NICKNAME_MAX_LENGTH)) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .width(340.dp)
                    .clip(DialogShape)
                    .background(PageBg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
            ) {
                Text("修改昵称", style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink))
                Spacer(Modifier.height(4.dp))
                Text(
                    "留空保存则恢复默认名称",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Card)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (input.isEmpty()) {
                            Text("输入昵称", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink4))
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it.take(LOOK_NICKNAME_MAX_LENGTH) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink),
                            cursorBrush = SolidColor(Ink),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                    if (input.isNotEmpty()) {
                        IconButton(
                            icon = YigeIcons.Close,
                            onClick = { input = "" },
                            contentDescription = "清空昵称",
                            tint = Ink3,
                            size = 28.dp,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${input.length}/$LOOK_NICKNAME_MAX_LENGTH",
                    style = NumberStyle.copy(fontSize = 11.sp, lineHeight = 14.sp, color = Ink3),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("取消", onCancel, Modifier.weight(1f))
                    PrimaryButton("保存", { onConfirm(input) }, Modifier.weight(1f), height = Dimens.SecondaryButtonHeight)
                }
            }
        }
    }
}

/** 删除人物二次确认 */
@Composable
private fun DeleteFigureDialog(lookName: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .width(340.dp)
                    .clip(DialogShape)
                    .background(PageBg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
            ) {
                Text("删除人物", style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink))
                Spacer(Modifier.height(8.dp))
                Text(
                    "删除「$lookName」后，该人物将从环形陈列中移除，购物袋里对应的单品也会一起清掉。",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 19.sp, color = Ink2),
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("取消", onCancel, Modifier.weight(1f))
                    SecondaryButton("删除", onConfirm, Modifier.weight(1f), danger = true)
                }
            }
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, emphasized: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (emphasized) 12.dp else 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = if (emphasized) Ink else Ink3), modifier = Modifier.weight(1f))
        Text(value, style = if (emphasized) AmountStyle else NumberStyle.copy(fontSize = 14.sp, color = Ink))
    }
}
