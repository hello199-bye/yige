package com.yige.tablet.ui.closet

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.yige.tablet.AppContainer
import com.yige.tablet.data.closet.GarmentImageStore
import com.yige.tablet.data.closet.SharePrefill
import com.yige.tablet.data.closet.SharedImport
import com.yige.tablet.data.closet.SharedLinkImporter
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.ui.components.GarmentVectors
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IosModalSheet
import com.yige.tablet.ui.components.PageContainer
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeChip
import com.yige.tablet.ui.components.YigeConfirmDialog
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.components.YigeSearchField
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.DialogShape
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FieldShape
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import com.yige.tablet.util.ToastHost

private val chips = listOf(
    null to "全部",
    "tops" to "上衣",
    "outerwear" to "外套",
    "dress" to "连衣裙",
    "bottoms" to "下装",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

private val colorSwatches = listOf(
    "奶油白" to 0xFFF2EADB,
    "本白" to 0xFFF7F5F0,
    "纯白" to 0xFFFFFFFF,
    "米白" to 0xFFE9E1D2,
    "浅花灰" to 0xFFC9C9CC,
    "燕麦色" to 0xFFD8CCBC,
    "水洗蓝" to 0xFFA9BFD8,
    "藕粉" to 0xFFEBC9D2,
    "橄榄绿" to 0xFF8A8F6A,
    "黑色" to 0xFF3A3A3C,
)

private const val DEFAULT_COLOR = "浅花灰"

private val FieldLabelStyle: TextStyle
    get() = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500, color = Ink2)

/** 没有自定义照片时的兜底矢量图（正常都会带照片，仅极端情况用） */
private fun fallbackImageKey(category: String): String = when (category) {
    "tops" -> "camisole"
    "outerwear" -> "cardigan"
    "dress" -> "dress"
    "bottoms" -> "jeans"
    "shoes" -> "sneaker"
    else -> "bag"
}

@Composable
fun ClosetScreen(
    container: AppContainer,
    toastHost: ToastHost,
    searchFocusRequest: Int,
    onItemClick: (ItemEntity) -> Unit,
    onGoToFit: (List<String>) -> Unit,
    sharedImport: SharedImport? = null,
    onSharedImportConsumed: () -> Unit = {},
    currency: String = "¥",
) {
    val vm: ClosetViewModel = viewModel(factory = ClosetViewModel.factory(container))
    val items by vm.items.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var dialogOpen by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ItemEntity?>(null) }
    var revealItemId by remember { mutableStateOf<String?>(null) }
    var addMenuOpen by remember { mutableStateOf(false) }
    var linkDialogOpen by remember { mutableStateOf(false) }
    var batchCategoryOpen by remember { mutableStateOf(false) }
    var batchPriceOpen by remember { mutableStateOf(false) }
    var batchDeleteOpen by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<ItemEntity?>(null) }

    LaunchedEffect(searchFocusRequest) {
        if (searchFocusRequest > 0) runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(vm.toastMessage) {
        vm.toastMessage?.let {
            toastHost.show(it)
            vm.consumeToast()
        }
    }
    // 添加成功后滚动到新单品，避免落在网格末尾看不到
    LaunchedEffect(items, revealItemId) {
        val target = revealItemId ?: return@LaunchedEffect
        val index = items.indexOfFirst { it.id == target }
        if (index >= 0) {
            gridState.animateScrollToItem(index)
            revealItemId = null
        }
    }

    // 用 GetContent 而不是 PickVisualMedia：在部分国产平板上系统照片选择器不可用
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            if (dialogOpen) {
                // 弹层内「更换照片」：只替换待保存图片，关闭/取消时自动清理
                vm.prepareImage(uri)
            } else {
                editingItem = null
                vm.prepareImage(uri)
                dialogOpen = true
            }
        }
    }

    val closeDialog = {
        dialogOpen = false
        editingItem = null
        vm.discardPendingImage()
        vm.clearShareState()
    }

    // 其他 App 分享进来的链接 / 图片：切到衣橱后直接打开「添加单品」弹层
    LaunchedEffect(sharedImport) {
        val payload = sharedImport ?: return@LaunchedEffect
        onSharedImportConsumed()
        editingItem = null
        when (payload) {
            is SharedImport.Image -> {
                vm.clearShareState()
                vm.prepareImage(payload.uri)
                vm.updateShareHint("已导入分享的图片")
                dialogOpen = true
            }
            is SharedImport.Text -> {
                if (vm.importFromSharedText(payload.text)) {
                    dialogOpen = true
                } else {
                    toastHost.show("分享内容里没有找到商品链接")
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < Dimens.COMPACT_BREAKPOINT_DP.dp

        PageContainer(Modifier.fillMaxSize()) {
            // 搜索框（标题下方）
            YigeSearchField(
                query = vm.query,
                onQueryChange = { vm.updateQuery(it) },
                placeholder = "搜索单品 / 颜色",
                focusRequester = focusRequester,
                modifier = if (compact) Modifier.fillMaxWidth() else Modifier.width(320.dp),
            )
            Spacer(Modifier.height(10.dp))
            // 筛选胶囊一行横滑
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chips.forEach { (value, label) ->
                    YigeChip(label = label, selected = vm.category == value, onClick = { vm.selectCategory(value) })
                }
            }
            Spacer(Modifier.height(10.dp))
            val sheetSummary = buildList {
                if (vm.priceBand != PriceBand.ALL) add(vm.priceBand.label)
                vm.colorName?.let { add(it) }
                if (vm.sort != ClosetSort.DEFAULT) add(vm.sort.label)
            }.joinToString(" · ")
            val activeSummary = buildList {
                vm.category?.let { cat -> chips.firstOrNull { it.first == cat }?.let { add(it.second) } }
                vm.query.trim().takeIf { it.isNotEmpty() }?.let { add("“$it”") }
                if (sheetSummary.isNotEmpty()) add(sheetSummary)
            }.joinToString(" · ")
            if (activeSummary.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "已筛选：$activeSummary",
                        style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    // 一键把当前筛选结果带入试穿（不再受 4 件上限约束）
                    TextActionButton(
                        "带入试穿",
                        onClick = {
                            val ids = items.map { it.id }
                            if (ids.isNotEmpty()) {
                                vm.clearSelection()
                                onGoToFit(ids)
                            }
                        },
                        prominent = true,
                        enabled = items.isNotEmpty(),
                    )
                    TextActionButton("清除", onClick = { vm.resetAllFilters() })
                }
            }
            // 网格
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        if (vm.hasAnyFilter) "没有符合条件的单品" else "衣橱还是空的，点右下角「+」添加",
                        style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 20.sp, color = Ink3),
                    )
                    if (vm.hasAnyFilter) {
                        Spacer(Modifier.height(12.dp))
                        SecondaryButton("清除筛选", onClick = { vm.resetAllFilters() })
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(if (compact) Dimens.GridMinCellCompact else Dimens.GridMinCell),
                    state = gridState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.GridGap),
                    verticalArrangement = Arrangement.spacedBy(Dimens.GridGap),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        ItemCard(
                            item = item,
                            selected = item.id in vm.selected,
                            onClick = { vm.toggleSelect(item.id) },
                            onViewDetail = { onItemClick(item) },
                            onEdit = {
                                vm.discardPendingImage()
                                vm.clearShareState()
                                editingItem = item
                                dialogOpen = true
                            },
                            onDelete = { pendingDeleteItem = item },
                            currency = currency,
                        )
                    }
                }
            }
        }

        // 添加单品
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Dimens.PagePaddingHTablet, bottom = 24.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Ink)
                .clickable { addMenuOpen = true },
            contentAlignment = Alignment.Center,
        ) {
            YigeIcon(YigeIcons.Plus, tint = OnInk, contentDescription = "添加单品")
        }

        // 底部多选操作条：全选 / 批量改品类 / 批量调价 / 批量删除 / 去试穿 / 取消
        AnimatedVisibility(
            visible = vm.selected.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(ButtonShape)
                    .background(Ink)
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "已选 ${vm.selected.size} 件",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, fontWeight = FontWeight.W500, color = OnInk),
                )
                Spacer(Modifier.width(4.dp))
                BarPill("全选", enabled = items.isNotEmpty() && vm.selected.size < items.size, onClick = { vm.selectAll(items.map { it.id }) })
                BarPill("改品类", onClick = { batchCategoryOpen = true })
                BarPill("调价", onClick = { batchPriceOpen = true })
                BarPill("删除", danger = true, onClick = { batchDeleteOpen = true })
                BarPill("去试穿", prominent = true, onClick = {
                    val ids = vm.itemsForFit()
                    vm.clearSelection()
                    onGoToFit(ids)
                })
                BarPill("取消", onClick = { vm.clearSelection() })
            }
        }
    }

    if (batchCategoryOpen && vm.selected.isNotEmpty()) {
        BatchCategorySheet(
            count = vm.selected.size,
            onPick = { categoryValue ->
                batchCategoryOpen = false
                vm.batchUpdateCategory(categoryValue)
            },
            onDismiss = { batchCategoryOpen = false },
        )
    }

    if (batchPriceOpen && vm.selected.isNotEmpty()) {
        BatchPriceSheet(
            count = vm.selected.size,
            currency = currency,
            onConfirm = { price ->
                batchPriceOpen = false
                vm.batchUpdatePrice(price)
            },
            onDismiss = { batchPriceOpen = false },
        )
    }

    if (batchDeleteOpen && vm.selected.isNotEmpty()) {
        BatchDeleteDialog(
            count = vm.selected.size,
            onConfirm = {
                batchDeleteOpen = false
                vm.batchDelete()
            },
            onCancel = { batchDeleteOpen = false },
        )
    }

    pendingDeleteItem?.let { target ->
        YigeConfirmDialog(
            title = "删除单品",
            message = "删除「${target.nameZh}」后不可恢复，已保存的穿搭里这件单品也会一并移除。",
            onConfirm = {
                pendingDeleteItem = null
                vm.deleteItem(target.id)
                toastHost.show("已删除「${target.nameZh}」")
            },
            onCancel = { pendingDeleteItem = null },
        )
    }

    if (dialogOpen) {
        ItemEditorDialog(
            item = editingItem,
            currency = currency,
            pendingImageName = vm.pendingImageName,
            importing = vm.importingImage,
            prefill = if (editingItem == null) vm.sharePrefill else null,
            hint = vm.shareHint,
            onPickImage = { picker.launch("image/*") },
            onDismiss = closeDialog,
            onConfirm = { inputName, category, colorName, swatchHex, price ->
                val current = editingItem
                if (current == null) {
                    val imageName = vm.pendingImageName
                    if (imageName == null) {
                        toastHost.show(if (vm.importingImage) "图片还在导入，请稍候" else "请重新选择图片")
                    } else {
                        val finalName = inputName.trim().ifBlank { "新${closetCategoryZh[category] ?: "单品"}" }
                        vm.commitPendingImage()
                        val id = "custom-${System.currentTimeMillis()}"
                        vm.addItem(
                            ItemEntity(
                                id = id,
                                nameZh = finalName,
                                nameEn = "",
                                category = category,
                                colorName = colorName,
                                swatchHex = swatchHex,
                                imageKey = fallbackImageKey(category),
                                timesWorn = 1,
                                createdAt = System.currentTimeMillis(),
                                imagePath = imageName,
                                price = price,
                            )
                        )
                        closeDialog()
                        revealItemId = id
                        toastHost.show("已添加「$finalName」")
                    }
                } else {
                    val newImage = vm.pendingImageName
                    val oldImage = current.imagePath
                    val finalName = inputName.trim().ifBlank { current.nameZh }
                    val updated = current.copy(
                        nameZh = finalName,
                        category = category,
                        colorName = colorName,
                        swatchHex = swatchHex,
                        imagePath = newImage ?: oldImage,
                        price = price,
                    )
                    vm.commitPendingImage()
                    vm.updateItem(
                        item = updated,
                        replacedImageName = if (newImage != null && oldImage != null && newImage != oldImage) oldImage else null,
                    )
                    closeDialog()
                    toastHost.show("已更新「$finalName」")
                }
            },
        )
    }

    if (addMenuOpen) {
        AddItemMenuSheet(
            onPickImage = {
                addMenuOpen = false
                picker.launch("image/*")
            },
            onLinkImport = {
                addMenuOpen = false
                linkDialogOpen = true
            },
            onDismiss = { addMenuOpen = false },
        )
    }

    if (linkDialogOpen) {
        LinkImportDialog(
            onDismiss = { linkDialogOpen = false },
            onSubmit = { raw ->
                if (raw.isBlank()) {
                    toastHost.show("请先粘贴商品链接")
                } else {
                    linkDialogOpen = false
                    editingItem = null
                    if (vm.importFromSharedText(raw)) {
                        dialogOpen = true
                    } else {
                        toastHost.show("没有识别到商品链接")
                    }
                }
            },
        )
    }
}

/** 「+」入口菜单：相册选图 / 粘贴商品链接 */
@Composable
private fun AddItemMenuSheet(
    onPickImage: () -> Unit,
    onLinkImport: () -> Unit,
    onDismiss: () -> Unit,
) {
    IosModalSheet(title = "添加单品", onDismiss = onDismiss, cancelLabel = "取消") {
        GroupContainer(Modifier.fillMaxWidth()) {
            AddOptionRow("从相册选图", "选一张衣物照片或商品截图", onPickImage)
            Hairline()
            AddOptionRow("粘贴商品链接", "淘宝 / 京东 / 小红书等，或普通网页", onLinkImport)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "也可以直接在淘宝等 App 里点「分享」→ 选择「衣格」",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3),
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun AddOptionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, lineHeight = 19.sp, color = Ink))
            Text(subtitle, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 15.sp, color = Ink3))
        }
        YigeIcon(YigeIcons.AccessoryChevron, tint = Ink4, size = 14.dp)
    }
}

/** 粘贴商品链接弹层：输入框 + 读取剪贴板；剪贴板里已有链接时自动预填 */
@Composable
private fun LinkImportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var input by remember {
        mutableStateOf(clipboard.getText()?.text?.let { SharedLinkImporter.extractUrl(it) } ?: "")
    }
    IosModalSheet(
        title = "粘贴商品链接",
        onDismiss = onDismiss,
        confirmLabel = "读取",
        cancelLabel = "取消",
        onConfirm = { onSubmit(input) },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(FieldShape)
                .background(FillGray)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (input.isEmpty()) {
                Text(
                    "粘贴商品链接或分享文案，例如 https://...",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 20.sp, color = Ink3),
                )
            }
            BasicTextField(
                value = input,
                onValueChange = { input = it.take(2000) },
                textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, lineHeight = 20.sp, color = Ink),
                cursorBrush = SolidColor(Ink),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            "粘贴剪贴板",
            onClick = {
                val pasted = clipboard.getText()?.text?.trim().orEmpty()
                if (pasted.isNotEmpty()) {
                    input = SharedLinkImporter.extractUrl(pasted) ?: pasted
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "支持淘宝 / 京东 / 小红书 / 抖音等分享文案或商品链接。普通网页会自动读取标题和主图；淘宝等需要登录的平台读不到，会提示你补充一张商品截图。",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
        )
    }
}

/** 添加 / 编辑单品弹层：照片预览（可更换）、名称、价格、品类、主色 */
@Composable
private fun ItemEditorDialog(
    item: ItemEntity?,
    currency: String,
    pendingImageName: String?,
    importing: Boolean,
    prefill: SharePrefill?,
    hint: String?,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String, colorName: String, swatchHex: Long, price: Double) -> Unit,
) {
    val context = LocalContext.current
    var name by remember(item) { mutableStateOf(item?.nameZh ?: "") }
    var priceText by remember(item) { mutableStateOf(Formats.priceInput(item?.price ?: 0.0)) }
    var category by remember(item) { mutableStateOf(item?.category ?: "tops") }
    var colorName by remember(item) {
        mutableStateOf(item?.colorName?.takeIf { c -> colorSwatches.any { it.first == c } } ?: DEFAULT_COLOR)
    }
    // 分享链接异步解析完成后回填名称 / 品类 / 主色
    LaunchedEffect(prefill) {
        prefill?.let {
            if (it.name.isNotBlank()) name = it.name
            if (closetCategoryZh.containsKey(it.category)) category = it.category
            if (colorSwatches.any { c -> c.first == it.colorName }) colorName = it.colorName
        }
    }

    IosModalSheet(
        title = if (item == null) "添加单品" else "编辑单品",
        onDismiss = onDismiss,
        confirmLabel = if (item == null) "添加" else "保存",
        cancelLabel = "取消",
        onConfirm = {
            onConfirm(name, category, colorName, colorSwatches.first { it.first == colorName }.second, Formats.parsePrice(priceText))
        },
    ) {
        // 照片预览
        val previewFile = GarmentImageStore.existing(context, pendingImageName ?: item?.imagePath)
        Box(
            Modifier.fillMaxWidth().height(160.dp).clip(InnerShape).background(FillGray2),
            contentAlignment = Alignment.Center,
        ) {
            when {
                previewFile != null -> AsyncImage(
                    model = previewFile,
                    contentDescription = "单品照片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                importing -> Text("正在识别衣服并去除背景…", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2))
                item != null -> YigeIcon(
                    GarmentVectors.byKey(item.imageKey),
                    modifier = Modifier.align(Alignment.Center),
                    size = 96.dp,
                    tint = null,
                    contentDescription = item.nameZh,
                )
                else -> Text("未选择图片", style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink2))
            }
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(InnerShape)
                    .background(Card.copy(alpha = 0.92f))
                    .clickable(onClick = onPickImage)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YigeIcon(YigeIcons.Upload, tint = Ink, size = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (item == null && previewFile == null && !importing) "选择照片" else "更换照片",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink),
                )
            }
        }
        hint?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 16.sp, color = Ink3))
        }
        Spacer(Modifier.height(12.dp))

        Text("名称", style = FieldLabelStyle)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            singleLine = true,
            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().height(40.dp).clip(FieldShape).background(FillGray).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) {
                        Text(
                            if (item == null) "选填，默认「新${closetCategoryZh[category] ?: "单品"}」" else "单品名称",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3),
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.height(12.dp))

        Text("价格", style = FieldLabelStyle)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = priceText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }.take(10)
                if (Regex("^\\d{0,7}(\\.\\d{0,2})?$").matches(cleaned)) priceText = cleaned
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().height(40.dp).clip(FieldShape).background(FillGray).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(currency, style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink2))
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (priceText.isEmpty()) {
                            Text("选填，如 132", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3))
                        }
                        inner()
                    }
                }
            },
        )
        Spacer(Modifier.height(12.dp))

        Text("品类", style = FieldLabelStyle)
        Spacer(Modifier.height(6.dp))
        CategoryChips(selected = category, onSelect = { category = it })
        Spacer(Modifier.height(12.dp))

        Text("主色", style = FieldLabelStyle)
        Spacer(Modifier.height(6.dp))
        ColorSwatches(selected = colorName, onSelect = { colorName = it })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatches(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        colorSwatches.forEach { (label, hex) ->
            val active = selected == label
            Row(
                Modifier
                    .height(30.dp)
                    .clip(ButtonShape)
                    .background(if (active) Ink else FillGray)
                    .clickable { onSelect(label) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(1.dp, Ink4.copy(alpha = 0.6f), CircleShape),
                )
                Spacer(Modifier.width(6.dp))
                Text(label, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = if (active) OnInk else Ink))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChips(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.drop(1).forEach { (value, label) ->
            YigeChip(label = label, selected = selected == value, onClick = { onSelect(value ?: "tops") })
        }
    }
}

/** 多选操作条上的小胶囊：底色 OnInk（与 Ink 底相反），文字 Ink */
@Composable
private fun BarPill(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    danger: Boolean = false,
    prominent: Boolean = false,
) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(ButtonShape)
            .background(OnInk.copy(alpha = if (enabled) 1f else 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = TextStyle(
                fontFamily = YigeSans, fontSize = 12.sp,
                fontWeight = if (prominent) FontWeight.W600 else FontWeight.W500,
                color = when {
                    !enabled -> Ink.copy(alpha = 0.5f)
                    danger -> DangerText
                    else -> Ink
                },
            ),
        )
    }
}

/** 批量改品类弹层 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchCategorySheet(count: Int, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    IosModalSheet(title = "批量改品类", onDismiss = onDismiss, cancelLabel = "取消") {
        Text(
            "将已选的 $count 件单品移动到：",
            style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp, color = Ink2),
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.drop(1).forEach { (value, label) ->
                YigeChip(label = label, selected = false, onClick = { onPick(value ?: "tops") })
            }
        }
    }
}

/** 批量调价弹层：统一设置价格，留空或 0 清除价格 */
@Composable
private fun BatchPriceSheet(
    count: Int,
    currency: String,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var priceText by remember { mutableStateOf("") }
    IosModalSheet(
        title = "批量调价",
        onDismiss = onDismiss,
        confirmLabel = "保存",
        cancelLabel = "取消",
        onConfirm = { onConfirm(Formats.parsePrice(priceText)) },
    ) {
        Text(
            "为已选的 $count 件单品设置统一价格；留空或填 0 表示清除价格。",
            style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp, color = Ink2),
        )
        Spacer(Modifier.height(12.dp))
        Text("价格", style = FieldLabelStyle)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = priceText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }.take(10)
                if (Regex("^\\d{0,7}(\\.\\d{0,2})?$").matches(cleaned)) priceText = cleaned
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().height(40.dp).clip(FieldShape).background(FillGray).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(currency, style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink2))
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (priceText.isEmpty()) {
                            Text("留空表示清除价格", style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, color = Ink3))
                        }
                        inner()
                    }
                }
            },
        )
    }
}

/** 批量删除二次确认 */
@Composable
private fun BatchDeleteDialog(count: Int, onConfirm: () -> Unit, onCancel: () -> Unit) {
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
                Text("删除 $count 件单品", style = TextStyle(fontFamily = YigeSans, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, color = Ink))
                Spacer(Modifier.height(8.dp))
                Text(
                    "删除后不可恢复，已保存的穿搭里这些单品也会一并移除。",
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
