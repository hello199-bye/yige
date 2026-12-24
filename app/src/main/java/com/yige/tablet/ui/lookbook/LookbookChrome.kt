package com.yige.tablet.ui.lookbook

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yige.tablet.ui.components.FloatingCapsule
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IconButton
import com.yige.tablet.ui.components.PageDots
import com.yige.tablet.ui.components.SegmentedCapsule
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.AmountStyle
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.NumberStyle
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal val defaultGarmentKeys = listOf(
    "cardigan", "camisole", "jeans", "sneaker", "skirt", "chunky",
    "bag", "hoodie", "cargo", "cap", "retro",
)

/**
 * 底部控制条：该套造型的全部单品小胶囊（超宽可横向滑动） + （‹ 款名 + 页码圆点 ›）。
 * 切换控件为 32dp 半透明胶囊，不遮挡人物。
 */
@Composable
internal fun LookbookBottomBar(
    options: LookbookOptions,
    controller: LookbookController,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPieceClick: (LookPiece) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = options.looks[controller.active]
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            look.pieces.forEachIndexed { index, piece ->
                val garmentKey = defaultGarmentKeys[(controller.active * 3 + index) % defaultGarmentKeys.size]
                Row(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(ButtonShape)
                        .background(Card)
                        .clickable { onPieceClick(piece) }
                        .padding(start = 4.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(PageBg), contentAlignment = Alignment.Center) {
                        val linked = piece.wardrobeItem
                        if (linked != null) {
                            GarmentImage(linked, Modifier.fillMaxSize().padding(2.dp), vectorSize = 16.dp)
                        } else {
                            YigeIcon(
                                com.yige.tablet.ui.components.GarmentVectors.byKey(garmentKey),
                                size = 16.dp, tint = null,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(piece.name, style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, fontWeight = FontWeight.W500, color = Ink))
                    Spacer(Modifier.width(5.dp))
                    Text(Formats.price(options.currency, piece.price), style = NumberStyle.copy(fontSize = 11.sp, color = Ink3))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FloatingCapsule(YigeIcons.ChevronLeft, onClick = onPrev, contentDescription = "上一套")
            Spacer(Modifier.width(14.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(look.name, style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600, letterSpacing = 0.2.sp, color = Ink))
                Spacer(Modifier.height(5.dp))
                PageDots(count = options.looks.size, active = controller.active)
            }
            Spacer(Modifier.width(14.dp))
            FloatingCapsule(YigeIcons.ChevronRight, onClick = onNext, contentDescription = "下一套")
        }
    }
}

/** 顶部控制：左索引、右分段控件 + 添加人物 + 更换人体图 + 播放/暂停 */
@Composable
internal fun LookbookTopControls(
    controller: LookbookController,
    onOpenIndex: () -> Unit,
    onReplaceFigure: () -> Unit,
    onAddFigure: () -> Unit,
    customFigure: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FloatingCapsule(YigeIcons.List, onClick = onOpenIndex, contentDescription = "索引", tint = Ink2)
        Spacer(Modifier.weight(1f))
        FloatingCapsule(
            icon = YigeIcons.Plus,
            onClick = onAddFigure,
            contentDescription = "添加人物",
            tint = Ink2,
        )
        Spacer(Modifier.width(8.dp))
        FloatingCapsule(
            icon = YigeIcons.Photo,
            onClick = onReplaceFigure,
            contentDescription = "更换人体图",
            tint = if (customFigure) Ink else Ink2,
        )
        Spacer(Modifier.width(8.dp))
        SegmentedCapsule(
            segments = listOf("环形" to (controller.view == LookView.RING), "网格" to (controller.view == LookView.GRID)),
            onSelect = { controller.setView(if (it == 0) LookView.RING else LookView.GRID) },
        )
        Spacer(Modifier.width(8.dp))
        FloatingCapsule(
            icon = if (controller.userPaused) YigeIcons.Play else YigeIcons.Rotate,
            onClick = { if (controller.userPaused) controller.resume() else controller.pause() },
            contentDescription = if (controller.userPaused) "恢复自动播放" else "暂停自动播放",
            tint = Ink2,
        )
    }
}

/** 购物袋清单：iOS 分组列表小面板 */
@Composable
internal fun CartPopover(
    options: LookbookOptions,
    controller: LookbookController,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }
    val summary = summarizeCart(controller.cart, options.looks, options.bundleDiscount)
    val pct = (options.bundleDiscount * 100).roundToInt()
    val exportText = cartExportText(controller.cart, options.looks, options.currency, options.bundleDiscount)
    Column(
        modifier = modifier
            .width(300.dp)
            .shadow(
                elevation = 12.dp,
                shape = CardShape,
                clip = false,
                ambientColor = Ink.copy(alpha = 0.12f),
                spotColor = Ink.copy(alpha = 0.18f),
            )
            .clip(CardShape)
            .background(PageBg)
            // 拦截弹层内部空白处的点击，避免穿透到外部遮罩把购物袋关掉
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("购物袋", style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, fontWeight = FontWeight.W600, color = Ink), modifier = Modifier.weight(1f))
            IconButton(
                icon = YigeIcons.Close,
                onClick = onClose,
                contentDescription = "关闭购物袋",
                size = 28.dp,
                tint = Ink2,
            )
        }
        Spacer(Modifier.height(8.dp))
        GroupContainer(Modifier.fillMaxWidth()) {
            if (controller.cart.isEmpty()) {
                Text("购物袋是空的", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink3), modifier = Modifier.padding(16.dp, 12.dp))
            } else {
                controller.cart.forEachIndexed { index, entry ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${(index + 1).toString().padStart(2, '0')}  ${entry.pieceName}", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink))
                            Text("尺码 ${sizeLabel(entry.size)}", style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3))
                        }
                        Text(Formats.price(options.currency, entry.price), style = NumberStyle.copy(fontSize = 13.sp, color = Ink))
                    }
                    Hairline()
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("小计", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink2), modifier = Modifier.weight(1f))
                    Text(Formats.price(options.currency, summary.subtotal), style = NumberStyle.copy(fontSize = 12.sp, color = Ink2))
                }
                if (pct > 0) {
                    Hairline()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (summary.discountedLookNames.isEmpty()) "整套优惠"
                            else "整套优惠 -$pct%（${summary.discountedLookNames.joinToString("、")}）",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = if (summary.discountedLookNames.isEmpty()) Ink3 else Ink2),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                        )
                        if (summary.discount > 0.0) {
                            Text("-${Formats.price(options.currency, summary.discount)}", style = NumberStyle.copy(fontSize = 12.sp, color = DangerText))
                        } else {
                            Text("同套齐全立减 $pct%", style = NumberStyle.copy(fontSize = 11.sp, color = Ink3))
                        }
                    }
                }
                Hairline()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("合计", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2), modifier = Modifier.weight(1f))
                    Text(Formats.price(options.currency, summary.total), style = AmountStyle)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextActionButton(
                label = if (copied) "已复制" else "复制清单",
                onClick = {
                    clipboard.setText(AnnotatedString(exportText))
                    copied = true
                },
                prominent = true,
                enabled = controller.cart.isNotEmpty(),
            )
            Spacer(Modifier.width(8.dp))
            TextActionButton(
                label = "分享",
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, exportText)
                    }
                    val chooser = Intent.createChooser(send, "分享购物袋清单")
                    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(chooser) }
                },
                enabled = controller.cart.isNotEmpty(),
            )
            Spacer(Modifier.weight(1f))
            TextActionButton("清空", onClick = { controller.clearCart() }, danger = true, enabled = controller.cart.isNotEmpty())
        }
    }
}

/** 索引抽屉：左侧白色分组列表 */
@Composable
internal fun IndexPanel(
    options: LookbookOptions,
    controller: LookbookController,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!controller.panel) return
    val rowHeight = 48.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    var dragIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.18f))
            .clickable(onClick = onClosed),
    ) {
        // 陈列页全幅铺满，抽屉需避让左侧悬浮玻璃任务栏，否则编号与名称会被遮挡
        Spacer(Modifier.width(Dimens.RailWidth))
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxHeight()
                .background(PageBg)
                .clickable(enabled = false) {}
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("索引", style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, fontWeight = FontWeight.W600, color = Ink), modifier = Modifier.weight(1f))
                TextActionButton("完成", onClick = onClosed, prominent = true)
            }
            Spacer(Modifier.height(8.dp))
            // fill = false：9 套能放下时卡片贴合内容，放不下时才在卡片内滚动
            GroupContainer(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.looks.forEachIndexed { index, look ->
                        val selected = index == controller.active
                        val dragging = dragIndex == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .graphicsLayer {
                                    translationY = if (dragging) dragOffset else 0f
                                    shape = CardShape
                                    shadowElevation = if (dragging) 8.dp.toPx() else 0f
                                }
                                .zIndex(if (dragging) 1f else 0f)
                                .background(
                                    when {
                                        dragging -> Card
                                        selected -> FillGray
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable {
                                    controller.goTo(index)
                                    controller.closePanel()
                                }
                                .padding(start = 16.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text((index + 1).toString().padStart(2, '0'), style = NumberStyle.copy(fontSize = 12.sp, lineHeight = 16.sp, color = Ink3), modifier = Modifier.width(28.dp))
                            Text(
                                look.name,
                                style = TextStyle(fontFamily = YigeSans, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = if (selected) FontWeight.W600 else FontWeight.W400, color = Ink),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            if (look.pieces.isEmpty()) {
                                Text("自建人物", style = NumberStyle.copy(fontSize = 11.sp, lineHeight = 13.sp, color = Ink3))
                            } else {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${look.pieces.size} 件", style = NumberStyle.copy(fontSize = 11.sp, lineHeight = 13.sp, color = Ink3))
                                    Text(Formats.price(options.currency, look.pieces.sumOf { it.price }), style = NumberStyle.copy(fontSize = 13.sp, lineHeight = 15.sp, color = Ink))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 34.dp, height = rowHeight)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                                    .pointerInput(options.looks.size, index) {
                                        detectDragGestures(
                                            onDragStart = {
                                                dragIndex = index
                                                dragOffset = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val min = -index * rowPx
                                                val max = (options.looks.lastIndex - index) * rowPx
                                                dragOffset = (dragOffset + dragAmount.y).coerceIn(min, max)
                                            },
                                            onDragEnd = {
                                                val target = (index + (dragOffset / rowPx).roundToInt())
                                                    .coerceIn(0, options.looks.lastIndex)
                                                dragIndex = -1
                                                dragOffset = 0f
                                                if (target != index) options.onReorderLooks(index, target)
                                            },
                                            onDragCancel = {
                                                dragIndex = -1
                                                dragOffset = 0f
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                YigeIcon(YigeIcons.DragHandle, tint = if (dragging) Ink else Ink4, size = 16.dp, contentDescription = "拖动调整顺序")
                            }
                        }
                        Hairline(startIndent = 44.dp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GroupContainer(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            controller.closePanel()
                            options.onAddFigure()
                        }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YigeIcon(YigeIcons.Plus, tint = Ink, size = 14.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("添加人物", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink), modifier = Modifier.weight(1f))
                    Text("${options.looks.size}/${options.maxLooks}", style = NumberStyle.copy(fontSize = 12.sp, lineHeight = 15.sp, color = Ink3))
                }
            }
        }
    }
}
