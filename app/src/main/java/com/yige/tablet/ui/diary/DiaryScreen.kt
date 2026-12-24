package com.yige.tablet.ui.diary

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.yige.tablet.AppContainer
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IosModalSheet
import com.yige.tablet.ui.components.PageContainer
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.SectionHeader
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.YigeCard
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.Motion
import com.yige.tablet.ui.theme.NumberLargeStyle
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import com.yige.tablet.util.ToastHost
import com.yige.tablet.util.seasonLabel
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val categoryZh = mapOf(
    "tops" to "上衣",
    "outerwear" to "外套",
    "bottoms" to "下装",
    "dress" to "连衣裙",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

private fun dateHeader(date: LocalDate): String {
    val weekday = date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.CHINESE)
    return "${date.year}年${date.monthValue}月${date.dayOfMonth}日  $weekday"
}

/** 列表小图走 thumbs/ 缩略图（与陈列页同一套人体模型图，仅尺寸更小） */
private fun figureThumb(path: String): String = path.replaceFirst("looks/", "thumbs/")

/**
 * 穿搭日记：按日期分组的列表（图左文右的白色卡片）；
 * 平板为左列表 + 右详情双栏，手机为单栏列表 + 底部弹层详情。
 */
@Composable
fun DiaryScreen(
    container: AppContainer,
    toastHost: ToastHost,
    onItemClick: (ItemEntity) -> Unit,
) {
    val vm: DiaryViewModel = viewModel(factory = DiaryViewModel.factory(container))
    val outfits by vm.visibleOutfits.collectAsState()
    val figures by vm.figures.collectAsState()

    var selectedId by remember { mutableStateOf<String?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
    val selected = outfits.firstOrNull { it.id == selectedId } ?: outfits.firstOrNull()
    val selectedFrames = remember(selected?.id, figures) {
        Figure360.parseFrames(selected?.let { figures[it.id]?.framesJson })
    }
    val generated = selectedFrames.isNotEmpty()

    // 生成结束时提示一次
    var prevGenerating by remember { mutableStateOf(false) }
    LaunchedEffect(vm.generating) {
        if (prevGenerating && !vm.generating && selected != null && vm.generated(selected.id)) {
            toastHost.show("360° 形象已完成，可左右拖动查看")
        }
        prevGenerating = vm.generating
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < Dimens.COMPACT_BREAKPOINT_DP.dp
        if (compact) {
            DiaryList(
                outfits = outfits,
                selectedId = selected?.id,
                onSelect = {
                    selectedId = it
                    sheetOpen = true
                },
                modifier = Modifier.fillMaxSize(),
                emptyTitle = if (vm.hasActiveFilter) "没有符合筛选条件的穿搭" else "还没有穿搭记录",
                emptyAction = if (vm.hasActiveFilter) {
                    { SecondaryButton("清除筛选", onClick = { vm.resetFilter() }) }
                } else null,
            )
            if (sheetOpen && selected != null) {
                IosModalSheet(
                    title = selected.outfit.label,
                    onDismiss = { sheetOpen = false },
                    confirmLabel = "完成",
                    onConfirm = { sheetOpen = false },
                ) {
                    DiaryDetail(
                        outfit = selected,
                        frames = selectedFrames,
                        generated = generated,
                        generating = vm.generating,
                        progress = vm.generatingProgress,
                        previewHeight = 260.dp,
                        onGenerate = { vm.generate360(selected) },
                        onShare = { toastHost.show("已保存到相册") },
                        onDelete = {
                            vm.deleteOutfit(selected.id)
                            sheetOpen = false
                            toastHost.show("已删除这一套记录")
                        },
                        onItemClick = onItemClick,
                    )
                }
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                DiaryList(
                    outfits = outfits,
                    selectedId = selected?.id,
                    onSelect = { selectedId = it },
                    modifier = Modifier.width(Dimens.DiaryListWidth).fillMaxHeight(),
                    emptyTitle = if (vm.hasActiveFilter) "没有符合筛选条件的穿搭" else "还没有穿搭记录",
                    emptyAction = if (vm.hasActiveFilter) {
                        { SecondaryButton("清除筛选", onClick = { vm.resetFilter() }) }
                    } else null,
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (selected != null) {
                        PageContainer(Modifier.fillMaxSize()) {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                DiaryDetail(
                                    outfit = selected,
                                    frames = selectedFrames,
                                    generated = generated,
                                    generating = vm.generating,
                                    progress = vm.generatingProgress,
                                    previewHeight = 300.dp,
                                    onGenerate = { vm.generate360(selected) },
                                    onShare = { toastHost.show("已保存到相册") },
                                    onDelete = {
                                        vm.deleteOutfit(selected.id)
                                        toastHost.show("已删除这一套记录")
                                    },
                                    onItemClick = onItemClick,
                                )
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                if (outfits.isEmpty() && vm.hasActiveFilter) "没有符合筛选条件的穿搭" else "选择左侧一套穿搭查看详情",
                                style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 按日期分组的列表 */
@Composable
private fun DiaryList(
    outfits: List<OutfitWithItems>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    emptyTitle: String = "还没有穿搭记录",
    emptyAction: (@Composable () -> Unit)? = null,
) {
    if (outfits.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                emptyTitle,
                style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3),
                textAlign = TextAlign.Center,
            )
            if (emptyAction != null) {
                Spacer(Modifier.height(12.dp))
                emptyAction()
            }
        }
        return
    }
    val grouped = remember(outfits) { outfits.groupBy { it.outfit.date } }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Dimens.PagePaddingH, vertical = 4.dp),
    ) {
        grouped.forEach { (date, list) ->
            item(key = "header-$date") { SectionHeader(dateHeader(date)) }
            item(key = "group-$date") {
                GroupContainer(Modifier.fillMaxWidth()) {
                    list.forEachIndexed { index, outfit ->
                        OutfitRow(
                            outfit = outfit,
                            selected = outfit.id == selectedId,
                            onClick = { onSelect(outfit.id) },
                        )
                        if (index < list.lastIndex) Hairline(startIndent = 80.dp)
                    }
                }
                Spacer(Modifier.height(Dimens.CardSpacing))
            }
        }
    }
}

/** 记录行：图片左、文字右，行高收紧 */
@Composable
private fun OutfitRow(
    outfit: OutfitWithItems,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) FillGray else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 68.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/${figureThumb(outfit.outfit.figureImage)}")
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(3.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                outfit.outfit.label,
                style = TextStyle(
                    fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 19.sp,
                    fontWeight = FontWeight.W600, fontFeatureSettings = com.yige.tablet.ui.theme.TABULAR, color = Ink,
                ),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${outfit.items.size} 件单品 · ${seasonLabel(outfit.outfit.season)}",
                style = com.yige.tablet.ui.theme.MetaStyle,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                outfit.palette.forEach { hex ->
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Formats.parseHex(hex)),
                    )
                }
            }
        }
        YigeIcon(YigeIcons.AccessoryChevron, tint = Ink3.copy(alpha = 0.6f), size = 12.dp)
    }
}

/** 详情：预览 + 配色 / 单品 / 统计 分组 + 操作 */
@Composable
private fun DiaryDetail(
    outfit: OutfitWithItems,
    frames: List<String>,
    generated: Boolean,
    generating: Boolean,
    progress: Float,
    previewHeight: androidx.compose.ui.unit.Dp,
    onGenerate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onItemClick: (ItemEntity) -> Unit,
) {
    var paletteIndex by remember(outfit.id) { mutableIntStateOf(-1) }
    val previewBg by animateColorAsState(
        targetValue = if (paletteIndex >= 0) Formats.parseHex(outfit.palette[paletteIndex]) else FillGray2,
        animationSpec = tween(Motion.CANVAS_COLOR_MS),
        label = "previewBg",
    )

    Column(Modifier.fillMaxWidth()) {
        FigurePreview(outfit = outfit, backgroundColor = previewBg, frames = frames, modifier = Modifier.fillMaxWidth().height(previewHeight))

        SectionHeader("配色")
        GroupContainer(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                outfit.palette.forEachIndexed { index, hex ->
                    val selected = index == paletteIndex
                    Box(
                        Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Formats.parseHex(hex))
                            .then(if (selected) Modifier.border(1.5.dp, Ink, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable { paletteIndex = if (selected) -1 else index },
                    )
                }
            }
        }

        SectionHeader("单品 · ${outfit.items.size} 件")
        GroupContainer(Modifier.fillMaxWidth()) {
            outfit.items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(item) }
                        .padding(horizontal = Dimens.RowPaddingH, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(width = 36.dp, height = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FillGray2),
                        contentAlignment = Alignment.Center,
                    ) {
                        GarmentImage(item, Modifier.fillMaxSize(), vectorSize = 30.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.nameZh, style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, color = Ink))
                        Text("${categoryZh[item.category] ?: item.category} · ${item.colorName}", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 15.sp, color = Ink3))
                    }
                    YigeIcon(YigeIcons.AccessoryChevron, tint = Ink3.copy(alpha = 0.6f), size = 12.dp)
                }
                if (index < outfit.items.lastIndex) Hairline(startIndent = 64.dp)
            }
        }

        SectionHeader("统计")
        GroupContainer(Modifier.fillMaxWidth()) {
            val count = outfit.items.size
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                StatCell("本月穿着", 8 + count * 2, Modifier.weight(1f))
                StatCell("重复穿搭", (count - 1).coerceAtLeast(0), Modifier.weight(1f))
                StatCell("新增单品", if (count > 3) 2 else 1, Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            generating -> {
                val animated by animateFloatAsState(progress, tween(220), label = "genProgress")
                GroupContainer(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("正在生成 12 帧视角… ${progress.toInt()}%", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2))
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(FillGray)) {
                            Box(Modifier.fillMaxWidth((animated / 100f).coerceIn(0f, 1f)).height(3.dp).background(Ink))
                        }
                    }
                }
            }
            generated -> SecondaryButton(
                text = "已生成 360° 形象 · 拖动试试",
                onClick = {},
                enabled = false,
                icon = YigeIcons.Rotate,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> PrimaryButton(
                text = "生成 360° 立体形象",
                onClick = onGenerate,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("分享", onShare, Modifier.weight(1f))
            SecondaryButton("删除", onDelete, Modifier.weight(1f), danger = true)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatCell(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text("$value", style = NumberLargeStyle)
        Text(label, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink3))
    }
}
