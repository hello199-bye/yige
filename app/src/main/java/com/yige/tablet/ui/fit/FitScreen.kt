package com.yige.tablet.ui.fit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.yige.tablet.AppContainer
import com.yige.tablet.data.prefs.FitRecord
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.ui.components.GarmentImage
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.PageContainer
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeCard
import com.yige.tablet.ui.components.YigeConfirmDialog
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.TABULAR
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.ToastHost
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val CardHeaderStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.W500, color = Ink2)

private val recordTimeFormatter = DateTimeFormatter.ofPattern("MM.dd HH:mm")

private fun formatRecordTime(timestamp: Long): String =
    runCatching { Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(recordTimeFormatter) }.getOrDefault("")

@Composable
fun FitScreen(
    container: AppContainer,
    toastHost: ToastHost,
    pendingItemIds: List<String>,
    onPendingConsumed: () -> Unit,
    onGoToCloset: () -> Unit = {},
) {
    val vm: FitViewModel = viewModel(factory = FitViewModel.factory(container))
    val outfits by vm.visibleOutfits.collectAsState()
    val history by vm.history.collectAsState()
    var showCurrentCompare by remember { mutableStateOf(false) }
    var compareRecord by remember { mutableStateOf<FitRecord?>(null) }
    var pendingDeleteRecord by remember { mutableStateOf<FitRecord?>(null) }

    LaunchedEffect(vm.toastMessage) {
        vm.toastMessage?.let {
            toastHost.show(it)
            vm.consumeToast()
        }
    }
    LaunchedEffect(pendingItemIds) {
        if (pendingItemIds.isNotEmpty()) {
            vm.setPendingItems(pendingItemIds)
            onPendingConsumed()
        }
    }
    DisposableEffect(Unit) {
        onDispose { vm.cancelIfGenerating() }
    }
    LaunchedEffect(vm.phase) {
        if (vm.phase !is FitPhase.Done) showCurrentCompare = false
    }

    // 用 GetContent 而不是 PickVisualMedia：在部分国产平板上系统照片选择器不可用，GetContent 兼容性更好
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setPhoto(uri)
    }
    val pick = { picker.launch("image/*") }

    // 进入页面默认选中第一套搭配；筛选后原选中搭配不在列表里时改选列表第一套
    LaunchedEffect(outfits) {
        if (outfits.isEmpty()) return@LaunchedEffect
        val selected = vm.selectedOutfitId
        if (selected == null) {
            if (vm.fitItems.isEmpty()) vm.selectOutfit(outfits.first())
        } else if (outfits.none { it.id == selected } && vm.phase !is FitPhase.Generating && vm.phase !is FitPhase.Done) {
            vm.selectOutfit(outfits.first())
        }
    }

    val openHistoryRecord: (FitRecord) -> Unit = { compareRecord = it }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < Dimens.COMPACT_BREAKPOINT_DP.dp
        if (compact) {
            PageContainer(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                OutfitPickerCard(vm, outfits)
                Spacer(Modifier.height(Dimens.CardSpacing))
                // 外层已是 verticalScroll：卡片内部列表需有界高度，max 不能是 Infinity
                ItemsToWearCard(vm, onGoToCloset, Modifier.heightIn(min = 120.dp, max = 220.dp))
                Spacer(Modifier.height(Dimens.CardSpacing))
                PhotoCard(vm, pick, Modifier.fillMaxWidth().height(300.dp))
                Spacer(Modifier.height(Dimens.CardSpacing))
                ActionRow(vm, pick, onCompare = { showCurrentCompare = true })
                Spacer(Modifier.height(Dimens.CardSpacing))
                HistoryCard(history, openHistoryRecord, Modifier.fillMaxWidth(), listMaxHeight = 220.dp)
                Spacer(Modifier.height(16.dp))
            }
        } else {
            PageContainer(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Dimens.CardSpacing)) {
                    Column(Modifier.width(Dimens.FitLeftWidth).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing)) {
                        OutfitPickerCard(vm, outfits)
                        // 卡片贴合内容高度（最多约 4 行单品），不再拉伸留出大片空白
                        ItemsToWearCard(vm, onGoToCloset, Modifier.fillMaxWidth().heightIn(max = 280.dp))
                        HistoryCard(history, openHistoryRecord, Modifier.fillMaxWidth(), listMaxHeight = 116.dp)
                        Spacer(Modifier.weight(1f))
                        if (vm.phase is FitPhase.Done) {
                            SecondaryButton("保存到相册", { vm.saveToGallery() }, Modifier.fillMaxWidth())
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing)) {
                        PhotoCard(vm, pick, Modifier.weight(1f))
                        ActionRow(vm, pick, onCompare = { showCurrentCompare = true })
                    }
                }
            }
        }
    }

    val done = vm.phase as? FitPhase.Done
    if (showCurrentCompare && done != null) {
        FitCompareDialog(
            original = vm.originalPhoto ?: done.result,
            result = done.result,
            title = "原图对比",
            subtitle = vm.fitItems.joinToString("、") { it.nameZh }.ifEmpty { "本次换装" },
            diarySaved = vm.diarySaved,
            onSaveDiary = { vm.saveCurrentToDiary() },
            onDelete = null,
            onDismiss = { showCurrentCompare = false },
        )
    }

    val viewing = compareRecord
    if (viewing != null) {
        // 正在查看的记录以历史流里的最新状态为准（存入日记后徽标实时更新）
        val live = history.firstOrNull { it.id == viewing.id } ?: viewing
        FitCompareDialog(
            original = live.photoUri,
            result = live.resultUri,
            title = live.outfitLabel.ifBlank { "试穿记录" },
            subtitle = listOf(formatRecordTime(live.createdAt), live.itemNames.joinToString("、"))
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            diarySaved = live.savedToDiary,
            onSaveDiary = { vm.saveRecordToDiary(live) },
            onDelete = { pendingDeleteRecord = live },
            onDismiss = { compareRecord = null },
        )
    }

    pendingDeleteRecord?.let { record ->
        YigeConfirmDialog(
            title = "删除试穿记录",
            message = "删除后这条试穿结果将无法找回" + if (record.savedToDiary) "；日记里已存入的穿搭不受影响。" else "。",
            onConfirm = {
                pendingDeleteRecord = null
                compareRecord = null
                vm.deleteRecord(record)
            },
            onCancel = { pendingDeleteRecord = null },
        )
    }
}

/** 分组卡标题行 */
@Composable
private fun CardHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = CardHeaderStyle, modifier = Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

/** 选择搭配 */
@Composable
private fun OutfitPickerCard(vm: FitViewModel, outfits: List<OutfitWithItems>) {
    val context = LocalContext.current
    YigeCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        CardHeader("选择搭配")
        if (outfits.isEmpty()) {
            Text(
                if (vm.seasonFilter != null) "当前季节没有保存的搭配，将直接按本次所选单品换装"
                else "还没有保存的搭配，将直接按本次所选单品换装",
                style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
            )
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                outfits.forEach { outfit ->
                    val selected = vm.selectedOutfitId == outfit.id
                    val photoModel = when {
                        outfit.outfit.photoImage.startsWith("file:") || outfit.outfit.photoImage.startsWith("content:") -> outfit.outfit.photoImage
                        outfit.outfit.photoImage.startsWith("/") -> "file://${outfit.outfit.photoImage}"
                        else -> "file:///android_asset/${outfit.outfit.photoImage}"
                    }
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .aspectRatio(1f)
                            .clip(InnerShape)
                            .then(if (selected) Modifier.border(2.dp, Ink, InnerShape) else Modifier)
                            .clickable { vm.selectOutfit(outfit) },
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(photoModel).build(),
                            contentDescription = outfit.outfit.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            outfit.outfit.label,
                            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.W500, color = Ink),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Card.copy(alpha = 0.92f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 本次要穿的 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemsToWearCard(vm: FitViewModel, onGoToCloset: () -> Unit, modifier: Modifier = Modifier) {
    YigeCard(modifier.fillMaxWidth(), padding = 0.dp) {
        CardHeader("本次要穿的") {
            TextActionButton("去衣橱挑选", onClick = onGoToCloset)
        }
        Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp).fillMaxWidth().then(Modifier.verticalScroll(rememberScrollState()))) {
            if (vm.fitItems.isEmpty()) {
                Text(
                    "从衣橱挑几件，或直接选一套搭配",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp, color = Ink3),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    vm.fitItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(InnerShape)
                                .background(FillGray)
                                .clickable { vm.removeItem(item.id) }
                                .padding(start = 4.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(20.dp).clip(InnerShape).background(Card), contentAlignment = Alignment.Center) {
                                GarmentImage(item, Modifier.fillMaxSize(), vectorSize = 16.dp)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(item.nameZh, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink))
                            Spacer(Modifier.width(4.dp))
                            YigeIcon(YigeIcons.Close, tint = Ink3, size = 10.dp)
                        }
                    }
                }
            }
        }
    }
}

/** 试穿历史：保留最近生成的结果，点按进入原图对比 */
@Composable
private fun HistoryCard(
    history: List<FitRecord>,
    onOpen: (FitRecord) -> Unit,
    modifier: Modifier = Modifier,
    listMaxHeight: Dp = 200.dp,
) {
    val context = LocalContext.current
    YigeCard(modifier, padding = 0.dp) {
        CardHeader("试穿历史") {
            if (history.isNotEmpty()) {
                Text(
                    "${history.size} 条",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink3, fontFeatureSettings = TABULAR),
                )
            }
        }
        if (history.isEmpty()) {
            Text(
                "换装完成后会自动保留结果，可在这里对比原图并存入日记",
                style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
            )
        } else {
            Column(Modifier.fillMaxWidth().heightIn(max = listMaxHeight).verticalScroll(rememberScrollState())) {
                history.forEachIndexed { index, record ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(record) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(width = 38.dp, height = 50.dp).clip(InnerShape).background(FillGray2)) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(record.resultUri).build(),
                                contentDescription = "试穿结果",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    formatRecordTime(record.createdAt),
                                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, fontWeight = FontWeight.W600, color = Ink, fontFeatureSettings = TABULAR),
                                )
                                if (record.outfitLabel.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        record.outfitLabel,
                                        style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink2),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (record.itemNames.isEmpty()) "未关联单品" else record.itemNames.joinToString("、"),
                                style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (record.savedToDiary) {
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(FillGray).padding(horizontal = 6.dp, vertical = 3.dp)) {
                                Text("已存入日记", style = TextStyle(fontFamily = YigeSans, fontSize = 10.sp, color = Ink2))
                            }
                        } else {
                            Spacer(Modifier.width(4.dp))
                            YigeIcon(YigeIcons.ChevronRight, tint = Ink4, size = 12.dp)
                        }
                    }
                    if (index < history.lastIndex) Hairline(startIndent = 60.dp, endIndent = 12.dp)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** 上传 / 预览 / 生成中 / 结果 */
@Composable
private fun PhotoCard(vm: FitViewModel, onPick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val phase = vm.phase
    YigeCard(modifier, padding = 0.dp) {
        CardHeader("全身照") {
            if (phase is FitPhase.Ready || phase is FitPhase.Done) TextActionButton("换一张", onClick = onPick)
        }
        Box(
            Modifier
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp)
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (phase) {
                is FitPhase.Idle -> UploadZone(onClick = onPick, modifier = Modifier.fillMaxSize())
                is FitPhase.Ready -> PhotoBox(context, phase.photo, "已选照片", Modifier.fillMaxSize())
                is FitPhase.Generating -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    GeneratingStrip(phase, Modifier.padding(horizontal = 24.dp))
                }
                is FitPhase.Done -> PhotoBox(context, phase.result, "换装结果", Modifier.fillMaxSize(), badge = "已保留姿势与场景")
                is FitPhase.Failed -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(phase.message, style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2))
                    Spacer(Modifier.height(8.dp))
                    TextActionButton("重试", onClick = { vm.retry() }, prominent = true)
                }
            }
        }
    }
}

@Composable
private fun PhotoBox(context: android.content.Context, model: Any, description: String, modifier: Modifier, badge: String? = null) {
    Box(modifier.clip(InnerShape).background(FillGray2)) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(model).build(),
            contentDescription = description,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        if (badge != null) {
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(InnerShape)
                    .background(Card.copy(alpha = 0.92f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YigeIcon(YigeIcons.Check, tint = Ink, size = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text(badge, style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink))
            }
        }
    }
}

/** 生成中：细进度条 + 一行小字 */
@Composable
private fun GeneratingStrip(phase: FitPhase.Generating, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(phase.progress, tween(450), label = "fitProgress")
    Column(modifier.fillMaxWidth()) {
        Text(fitStageTexts[phase.stage.coerceIn(0, 3)], style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(FillGray)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).background(Ink))
        }
        Spacer(Modifier.height(4.dp))
        Text("生成期间请保持页面在前台", style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3))
    }
}

@Composable
private fun UploadZone(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(InnerShape)
            .background(FillGray2)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(50)).background(Card), contentAlignment = Alignment.Center) {
            YigeIcon(YigeIcons.Upload, tint = Ink, size = 22.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text("上传一张全身照", style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600, color = Ink))
        Spacer(Modifier.height(4.dp))
        Text("正面站立、光线均匀最好", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3), textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActionRow(vm: FitViewModel, onPick: () -> Unit, onCompare: () -> Unit) {
    val enabled = vm.phase is FitPhase.Ready
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton("用示例照片", { vm.useSamplePhoto() }, Modifier.width(128.dp))
        PrimaryButton(
            text = if (vm.phase is FitPhase.Generating) "生成中…" else "开始换装",
            onClick = { vm.startGenerate() },
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
    }
    if (vm.phase is FitPhase.Done) {
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextActionButton("原图对比", onClick = onCompare, prominent = true)
            Spacer(Modifier.width(10.dp))
            TextActionButton(
                label = if (vm.diarySaved) "已存入日记" else "存入日记",
                onClick = { vm.saveCurrentToDiary() },
                prominent = true,
                enabled = !vm.diarySaved,
            )
            Spacer(Modifier.width(10.dp))
            TextActionButton("返回编辑", onClick = { vm.backToEdit() })
        }
    }
}

/** 原图 vs 结果：全屏对比弹窗，拖动分割线查看 */
@Composable
private fun FitCompareDialog(
    original: Any,
    result: Any,
    title: String,
    subtitle: String,
    diarySaved: Boolean,
    onSaveDiary: () -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(0.86f)
                    .fillMaxHeight(0.92f)
                    .clip(DialogShape)
                    .background(PageBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, fontWeight = FontWeight.W600, color = Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink3), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TextActionButton(
                        label = if (diarySaved) "已存入日记" else "存入日记",
                        onClick = onSaveDiary,
                        prominent = true,
                        enabled = !diarySaved,
                    )
                    if (onDelete != null) {
                        Spacer(Modifier.width(8.dp))
                        TextActionButton("删除记录", onClick = onDelete, danger = true)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextActionButton("完成", onClick = onDismiss)
                }
                Spacer(Modifier.height(12.dp))
                CompareSlider(original, result, Modifier.fillMaxWidth().weight(1f))
                Spacer(Modifier.height(8.dp))
                Text(
                    "拖动分割线对比原图与换装结果",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 滑动对比：左侧显示原图、右侧显示换装结果 */
@Composable
private fun CompareSlider(original: Any, result: Any, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var fraction by remember { mutableFloatStateOf(0.5f) }
    BoxWithConstraints(
        modifier
            .clip(CardShape)
            .background(FillGray2)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.04f, 0.96f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.04f, 0.96f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.04f, 0.96f)
                    },
                )
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(result).build(),
            contentDescription = "换装结果",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        AsyncImage(
            model = ImageRequest.Builder(context).data(original).build(),
            contentDescription = "原图",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * fraction) {
                        this@drawWithContent.drawContent()
                    }
                },
        )
        // 分割线与拖动手柄
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = maxWidth * fraction - 1.dp)
                .fillMaxHeight()
                .width(2.dp)
                .background(Card.copy(alpha = 0.95f)),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = maxWidth * fraction - 20.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Card.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YigeIcon(YigeIcons.ChevronLeft, tint = Ink, size = 10.dp)
                YigeIcon(YigeIcons.ChevronRight, tint = Ink, size = 10.dp)
            }
        }
        // 两侧角标
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Card.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("原图", style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink))
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Card.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("换装结果", style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink))
        }
    }
}
