package com.yige.tablet.ui.shell

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.yige.tablet.AppContainer
import com.yige.tablet.BuildConfig
import com.yige.tablet.data.closet.SharedImportBus
import com.yige.tablet.data.profile.AvatarStore
import com.yige.tablet.data.cutout.ExternalAiClient
import com.yige.tablet.data.cutout.LookFigureStore
import com.yige.tablet.data.cutout.PersonCutout
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.Seed
import com.yige.tablet.data.prefs.AUTOPLAY_INTERVAL_OPTIONS
import com.yige.tablet.data.prefs.ExtraLook
import com.yige.tablet.data.prefs.FontScaleOption
import com.yige.tablet.data.prefs.ThemeMode
import com.yige.tablet.data.prefs.YigeSettings
import com.yige.tablet.data.prefs.resolveDark
import com.yige.tablet.data.update.ApkInstaller
import com.yige.tablet.data.update.GitHubUpdater
import com.yige.tablet.data.update.UpdateUiState
import com.yige.tablet.ui.closet.ClosetScreen
import com.yige.tablet.ui.closet.ClosetViewModel
import com.yige.tablet.ui.closet.closetExportText
import com.yige.tablet.ui.components.GroupContainer
import com.yige.tablet.ui.components.Hairline
import com.yige.tablet.ui.components.IconButton
import com.yige.tablet.ui.components.IosModalSheet
import com.yige.tablet.ui.components.IosSwitch
import com.yige.tablet.ui.components.ItemDetailSheet
import com.yige.tablet.ui.components.ListRow
import com.yige.tablet.ui.components.PrimaryButton
import com.yige.tablet.ui.components.SecondaryButton
import com.yige.tablet.ui.components.TextActionButton
import com.yige.tablet.ui.components.YigeChip
import com.yige.tablet.ui.components.YigeConfirmDialog
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.diary.DiaryScreen
import com.yige.tablet.ui.diary.DiaryViewModel
import com.yige.tablet.ui.diary.diaryExportText
import com.yige.tablet.ui.fit.FitScreen
import com.yige.tablet.ui.fit.FitViewModel
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.lookbook.Chrome
import com.yige.tablet.ui.lookbook.CutoutMode
import com.yige.tablet.ui.lookbook.CutoutPreviewDialog
import com.yige.tablet.ui.lookbook.CutoutProcessingDialog
import com.yige.tablet.ui.lookbook.CutoutUiState
import com.yige.tablet.ui.lookbook.LOOK_NICKNAME_MAX_LENGTH
import com.yige.tablet.ui.lookbook.Look
import com.yige.tablet.ui.lookbook.LookbookController
import com.yige.tablet.ui.lookbook.LookbookLinkSheet
import com.yige.tablet.ui.lookbook.LookbookOptions
import com.yige.tablet.ui.lookbook.LookView
import com.yige.tablet.ui.lookbook.MAX_LOOKS
import com.yige.tablet.ui.lookbook.ModelRingLookbook
import com.yige.tablet.ui.lookbook.defaultLooks
import com.yige.tablet.ui.lookbook.encodeCart
import com.yige.tablet.ui.lookbook.parseCart
import com.yige.tablet.ui.lookbook.pieceKey
import com.yige.tablet.ui.lookbook.resolveLooks
import com.yige.tablet.ui.theme.ButtonShape
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.CardShape
import com.yige.tablet.ui.theme.DangerText
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FieldShape
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.FillGray2
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.Ink4
import com.yige.tablet.ui.theme.LineColor
import com.yige.tablet.ui.theme.MenuShape
import com.yige.tablet.ui.theme.Motion
import com.yige.tablet.ui.theme.NumberStyle
import com.yige.tablet.ui.theme.OnInk
import com.yige.tablet.ui.theme.PageBg
import com.yige.tablet.ui.theme.SectionHeaderStyle
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import com.yige.tablet.util.ToastHost
import com.koaidev.backdrop.backdrops.layerBackdrop
import com.koaidev.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

enum class YigeView(val label: String) {
    DIARY("日记"),
    CLOSET("衣橱"),
    FIT("试穿"),
    LOOKBOOK("陈列"),
}

internal fun YigeView.icon(): ImageVector = when (this) {
    YigeView.DIARY -> YigeIcons.Diary
    YigeView.CLOSET -> YigeIcons.Closet
    YigeView.FIT -> YigeIcons.Fit
    YigeView.LOOKBOOK -> YigeIcons.Lookbook
}

@Composable
fun YigeShell(container: AppContainer) {
    val toastHost = remember { ToastHost() }
    var currentView by remember { mutableStateOf(YigeView.DIARY) }
    var settingsOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var pendingAvatarName by remember { mutableStateOf<String?>(null) }
    var sheetItem by remember { mutableStateOf<ItemEntity?>(null) }
    /** 陈列单品关联衣橱选择器目标：lookId to pieceId */
    var linkTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var searchFocusRequest by remember { mutableIntStateOf(0) }
    var pendingFitItemIds by remember { mutableStateOf<List<String>>(emptyList()) }
    val lookbookController = remember { LookbookController() }
    var lookbookRestored by remember { mutableStateOf(false) }
    var pendingActiveLookId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val railBackdrop = rememberLayerBackdrop()
    // 首帧先用占位设置渲染，真实 DataStore 值到达后（settingsState != null）再做依赖偏好的恢复动作
    val settingsState by container.settingsStore.settings.collectAsState(initial = null)
    val fallbackSettings = remember { YigeSettings() }
    val settings = settingsState ?: fallbackSettings
    val darkTheme = resolveDark(settings.themeMode, isSystemInDarkTheme())
    // 与各页面共用同一 ViewModel 实例（Activity 级），顶部筛选面板改的就是页面正在用的条件
    val closetVm: ClosetViewModel = viewModel(factory = ClosetViewModel.factory(container))
    val diaryVm: DiaryViewModel = viewModel(factory = DiaryViewModel.factory(container))
    val fitVm: FitViewModel = viewModel(factory = FitViewModel.factory(container))
    var filterSheetOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    // 人体图更换 / 添加人物：相册选图 → 端侧抠图 → 预览确认 → 写入 files/looks 并持久化
    val appContext = LocalContext.current
    var cutoutState by remember { mutableStateOf<CutoutUiState>(CutoutUiState.Idle) }
    var pendingReplaceLook by remember { mutableStateOf<Look?>(null) }
    var pendingAddFigure by remember { mutableStateOf(false) }
    var pendingAddedLookId by remember { mutableStateOf<String?>(null) }
    var lookImageRevision by remember { mutableIntStateOf(0) }
    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val replaceLook = pendingReplaceLook
        val adding = pendingAddFigure
        pendingReplaceLook = null
        pendingAddFigure = false
        if (uri == null || (!adding && replaceLook == null)) return@rememberLauncherForActivityResult
        val picked = uri
        val mode = if (adding) CutoutMode.ADD else CutoutMode.REPLACE
        val targetId = if (adding) "custom-${System.currentTimeMillis()}" else replaceLook!!.id
        val targetName = if (adding) nextCustomLookName(settings.addedLooks) else replaceLook!!.name
        val aiConfig = ExternalAiClient.Config(settings.aiProvider, settings.aiApiKey, settings.aiBaseUrl, settings.aiModel)
        cutoutState = CutoutUiState.Processing(targetId, targetName, mode = mode)
        scope.launch {
            var externalFailure: String? = null
            val cutout = withContext(Dispatchers.Default) {
                runCatching {
                    val bitmap = PersonCutout.decode(appContext, picked) ?: return@runCatching null
                    try {
                        // 半身照会被识别出来：配置了外部 AI 时先调外部图像编辑接口，失败再用本机模板补全
                        PersonCutout.cutout(
                            context = appContext,
                            source = bitmap,
                            lookId = targetId,
                            onCompleting = {
                                scope.launch {
                                    cutoutState = CutoutUiState.Processing(
                                        targetId, targetName,
                                        completing = true,
                                        external = aiConfig.usable,
                                        mode = mode,
                                    )
                                }
                            },
                            externalComplete = if (aiConfig.usable) { src, subject ->
                                when (val r = ExternalAiClient.edit(aiConfig, src, subject)) {
                                    is ExternalAiClient.Result.Success -> r.bitmap
                                    is ExternalAiClient.Result.Failure -> {
                                        externalFailure = r.reason
                                        null
                                    }
                                }
                            } else {
                                null
                            },
                        )
                    } finally {
                        bitmap.recycle()
                    }
                }.getOrNull()
            }
            cutoutState = if (cutout != null) {
                if (aiConfig.usable) {
                    toastHost.show(
                        if (cutout.byExternal) "已通过外部 AI 补全全身"
                        else "外部 AI 补全未成功（${externalFailure ?: "返回结果不可用"}），已用本机 AI 补全"
                    )
                }
                CutoutUiState.Ready(targetId, targetName, cutout, mode)
            } else {
                toastHost.show("未识别到人像，请换一张人像清晰、背景干净的照片")
                CutoutUiState.Idle
            }
        }
    }

    // 个人资料：相册选头像 → 居中裁方存私有目录；点「保存」才写入偏好设置
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = withContext(Dispatchers.IO) { AvatarStore.import(appContext, uri) }
                if (name != null) {
                    val old = pendingAvatarName
                    pendingAvatarName = name
                    if (old != null && old != settings.avatarName) {
                        withContext(Dispatchers.IO) { AvatarStore.remove(appContext, old) }
                    }
                } else {
                    toastHost.show("无法读取所选图片，请换一张")
                }
            }
        }
    }
    val dismissProfile: () -> Unit = {
        val pending = pendingAvatarName
        if (pending != null && pending.isNotBlank() && pending != settings.avatarName) {
            scope.launch(Dispatchers.IO) { AvatarStore.remove(appContext, pending) }
        }
        pendingAvatarName = null
        profileOpen = false
    }
    val saveProfile: (String) -> Unit = { inputName ->
        val finalAvatar = pendingAvatarName ?: settings.avatarName
        val oldAvatar = settings.avatarName
        pendingAvatarName = null
        profileOpen = false
        scope.launch {
            container.settingsStore.setProfile(inputName.trim().take(NICKNAME_MAX_LENGTH), finalAvatar)
            if (finalAvatar != oldAvatar && oldAvatar.isNotBlank()) {
                withContext(Dispatchers.IO) { AvatarStore.remove(appContext, oldAvatar) }
            }
        }
    }

    val outfits by container.outfitRepository.observeOutfits().collectAsState(initial = emptyList())
    val items by container.itemRepository.observeItems().collectAsState(initial = emptyList())
    // 顶栏副标题用：各页当前筛选结果数量
    val closetFiltered by closetVm.items.collectAsState()
    val diaryVisible by diaryVm.visibleOutfits.collectAsState()
    val addedLookIds = remember(settings.addedLooks) { settings.addedLooks.map { it.id }.toSet() }
    val lookbookLooks = remember(settings.customLookIds, settings.deletedLookIds, settings.addedLooks, settings.pieceLinks, settings.lookNicknames, settings.lookOrder, items, lookImageRevision) {
        val defaults = defaultLooks
            .filter { it.id !in settings.deletedLookIds }
            .map { look ->
                if (look.id in settings.customLookIds) {
                    val full = LookFigureStore.fullFile(appContext, look.id)
                    val thumb = LookFigureStore.thumbFile(appContext, look.id)
                    if (full.exists()) {
                        look.copy(
                            image = LookFigureStore.fileUri(full),
                            thumbnail = LookFigureStore.fileUri(if (thumb.exists()) thumb else full),
                        )
                    } else look
                } else look
            }
        val added = settings.addedLooks.mapNotNull { spec ->
            val full = LookFigureStore.fullFile(appContext, spec.id)
            if (!full.exists()) return@mapNotNull null
            val thumb = LookFigureStore.thumbFile(appContext, spec.id)
            Look(
                id = spec.id,
                name = spec.name,
                image = LookFigureStore.fileUri(full),
                thumbnail = LookFigureStore.fileUri(if (thumb.exists()) thumb else full),
            )
        }
        val base = (defaults + added).take(MAX_LOOKS)
        // 应用用户拖动调整过的人物顺序：按 lookOrder 排列，新出现的人物补在末尾
        val ordered = if (settings.lookOrder.isEmpty()) base else {
            val byId = base.associateBy { it.id }
            val picked = settings.lookOrder.distinct().mapNotNull { byId[it] }
            val pickedIds = picked.map { it.id }.toSet()
            picked + base.filter { it.id !in pickedIds }
        }
        // 陈列单品按关联的衣橱单品实时解析：名称 / 价格 / 尺码档位随衣橱变化
        resolveLooks(ordered, items, settings.pieceLinks).map { look ->
            // 自定义昵称覆盖默认款名，陈列各处（环形标题 / 索引 / 详情 / 购物袋）统一生效
            val nick = settings.lookNicknames[look.id]?.trim().orEmpty()
            if (nick.isEmpty()) look else look.copy(name = nick)
        }
    }
    // 新增人物保存后，环形陈列自动聚焦到新人物；拖动调整顺序后聚焦回原来的人物
    LaunchedEffect(lookbookLooks) {
        val addedTarget = pendingAddedLookId
        if (addedTarget != null) {
            val idx = lookbookLooks.indexOfFirst { it.id == addedTarget }
            if (idx >= 0) {
                pendingAddedLookId = null
                lookbookController.focusLook(idx)
            }
        }
        val activeTarget = pendingActiveLookId
        if (activeTarget != null) {
            val idx = lookbookLooks.indexOfFirst { it.id == activeTarget }
            pendingActiveLookId = null
            if (idx >= 0) lookbookController.focusLook(idx)
        }
    }
    val viewSlidePx = with(LocalDensity.current) { Motion.VIEW_SWITCH_OFFSET_DP.dp.roundToPx() }

    // 版本更新：检查 GitHub Release → 下载 APK → 调起系统安装器（未授权未知来源时先去授权，返回后自动继续）
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }
    val installApk: (File) -> Unit = { apk ->
        if (ApkInstaller.canInstall(appContext)) {
            pendingInstallApk = null
            if (!ApkInstaller.install(appContext, apk)) toastHost.show("无法唤起系统安装器")
        } else {
            pendingInstallApk = apk
            ApkInstaller.openInstallPermissionSettings(appContext)
            toastHost.show("请允许「衣格」安装未知应用，返回后自动继续")
        }
    }
    val checkUpdate: () -> Unit = {
        val repo = GitHubUpdater.normalizeRepo(BuildConfig.UPDATE_REPO)
        if (repo == null) {
            updateState = UpdateUiState.Failed("更新源配置无效，请检查应用版本")
        } else {
            updateState = UpdateUiState.Checking
            scope.launch {
                when (val r = withContext(Dispatchers.IO) { GitHubUpdater.checkForUpdate(repo, BuildConfig.VERSION_NAME) }) {
                    is GitHubUpdater.CheckResult.UpToDate -> updateState = UpdateUiState.UpToDate(r.current, r.latestTag)
                    is GitHubUpdater.CheckResult.Newer -> updateState = UpdateUiState.Available(r.release, r.current)
                    is GitHubUpdater.CheckResult.Failure -> updateState = UpdateUiState.Failed(r.message)
                }
            }
        }
    }
    val downloadUpdate: (GitHubUpdater.Release) -> Unit = { release ->
        if (release.apkUrl == null) {
            toastHost.show("该版本没有附带 APK 资产，请前往 GitHub 下载")
        } else {
            updateState = UpdateUiState.Downloading(release, 0f)
            scope.launch {
                val dir = File(appContext.cacheDir, "updates")
                val r = withContext(Dispatchers.IO) {
                    GitHubUpdater.downloadApk(release, dir) { p ->
                        scope.launch {
                            val cur = updateState
                            if (cur is UpdateUiState.Downloading && cur.release == release) {
                                updateState = UpdateUiState.Downloading(release, p)
                            }
                        }
                    }
                }
                r.onSuccess { apk ->
                    updateState = UpdateUiState.Downloaded(release, apk)
                    installApk(apk)
                }.onFailure {
                    updateState = UpdateUiState.Failed("下载失败：${it.message ?: "网络错误"}", release)
                }
            }
        }
    }
    val openReleaseUrl: (String) -> Unit = { url ->
        if (!ApkInstaller.openUrl(appContext, url)) toastHost.show("无法打开链接")
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val apk = pendingInstallApk
                if (apk != null && apk.exists() && ApkInstaller.canInstall(appContext)) {
                    pendingInstallApk = null
                    ApkInstaller.install(appContext, apk)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 其他 App 分享进来的链接/图片：切到衣橱页，由 ClosetScreen 打开添加弹层并取走载荷
    val sharedPending by SharedImportBus.pending.collectAsState()
    LaunchedEffect(sharedPending) {
        if (sharedPending != null) currentView = YigeView.CLOSET
    }

    // 真实设置读到后恢复上次停留的人物与购物袋；恢复完成前不回写，避免占位默认值覆盖已存数据
    LaunchedEffect(settingsState) {
        val loaded = settingsState ?: return@LaunchedEffect
        if (!lookbookRestored) {
            lookbookController.goTo(loaded.lookbookActive)
            val validLookIds = buildSet {
                addAll(defaultLooks.map { it.id })
                addAll(loaded.addedLooks.map { it.id })
                removeAll(loaded.deletedLookIds)
            }
            val restoredCart = parseCart(loaded.cartJson).filter { it.lookId in validLookIds }
            if (restoredCart.isNotEmpty()) lookbookController.restoreCart(restoredCart)
            lookbookRestored = true
        }
    }
    LaunchedEffect(lookbookController.active) {
        if (lookbookRestored) container.settingsStore.setLookbookActive(lookbookController.active)
    }
    LaunchedEffect(lookbookController.cart, lookbookRestored) {
        if (lookbookRestored) container.settingsStore.setCartJson(encodeCart(lookbookController.cart))
    }

    // 切换页面时收起更多菜单；离开陈列页时收起购物袋
    LaunchedEffect(currentView) {
        moreMenuOpen = false
        filterSheetOpen = false
        if (currentView != YigeView.LOOKBOOK) lookbookController.closeCart()
    }

    BackHandler(
        enabled = sheetItem != null || linkTarget != null || lookbookController.detail != null ||
            lookbookController.panel || lookbookController.cartOpen || settingsOpen || profileOpen || filterSheetOpen,
    ) {
        when {
            sheetItem != null -> sheetItem = null
            linkTarget != null -> linkTarget = null
            profileOpen -> dismissProfile()
            settingsOpen -> settingsOpen = false
            filterSheetOpen -> filterSheetOpen = false
            lookbookController.detail != null -> lookbookController.closeDetail()
            lookbookController.panel -> lookbookController.closePanel()
            lookbookController.cartOpen -> lookbookController.toggleCart()
        }
    }

    Box(Modifier.fillMaxSize().background(PageBg).systemBarsPadding()) {
        // 页面内容整体挂 layerBackdrop：左侧玻璃任务栏折射的才是真实页面内容
        Box(Modifier.fillMaxSize().layerBackdrop(railBackdrop)) {
            Column(Modifier.fillMaxSize()) {
                YigeTopBar(
                    view = currentView,
                    outfitCount = outfits.size,
                    itemCount = items.size,
                    closetFilteredCount = closetFiltered.size,
                    closetFiltering = closetVm.hasAnyFilter,
                    diaryFilteredCount = diaryVisible.size,
                    diaryFiltering = diaryVm.hasActiveFilter,
                    lookbookCount = lookbookController.cart.size,
                    lookbookGridView = lookbookController.view == LookView.GRID,
                    filterActive = when (currentView) {
                        YigeView.DIARY -> diaryVm.hasActiveFilter
                        YigeView.CLOSET -> closetVm.hasActiveSheetFilters
                        YigeView.FIT -> fitVm.seasonFilter != null
                        YigeView.LOOKBOOK -> false
                    },
                    onSearch = {
                        currentView = YigeView.CLOSET
                        searchFocusRequest++
                    },
                    onFilter = {
                        moreMenuOpen = false
                        filterSheetOpen = true
                    },
                    onBag = { lookbookController.toggleCart() },
                    moreExpanded = moreMenuOpen,
                    onMoreExpandedChange = { moreMenuOpen = it },
                    modifier = Modifier.padding(start = Dimens.RailWidth),
                ) {
                    when (currentView) {
                        YigeView.DIARY -> {
                            MoreMenuItem(
                                text = "复制全部穿搭记录",
                                subtitle = if (outfits.isEmpty()) "暂无记录" else "共 ${outfits.size} 套，可直接粘贴分享",
                                enabled = outfits.isNotEmpty(),
                            ) {
                                clipboard.setText(AnnotatedString(diaryExportText(outfits)))
                                moreMenuOpen = false
                                toastHost.show("已复制 ${outfits.size} 套穿搭记录")
                            }
                            if (diaryVm.hasActiveFilter) {
                                MoreMenuItem(text = "重置筛选") {
                                    diaryVm.resetFilter()
                                    moreMenuOpen = false
                                    toastHost.show("已重置筛选")
                                }
                            }
                        }
                        YigeView.CLOSET -> {
                            MoreMenuItem(
                                text = "复制衣橱清单",
                                subtitle = if (items.isEmpty()) "衣橱为空" else "共 ${items.size} 件，含名称与价格",
                                enabled = items.isNotEmpty(),
                            ) {
                                clipboard.setText(AnnotatedString(closetExportText(items, settings.currency)))
                                moreMenuOpen = false
                                toastHost.show("已复制衣橱清单")
                            }
                            if (closetVm.selected.isNotEmpty()) {
                                MoreMenuItem(text = "清除已选（${closetVm.selected.size} 件）") {
                                    closetVm.clearSelection()
                                    moreMenuOpen = false
                                    toastHost.show("已清除已选")
                                }
                            }
                            if (closetVm.hasAnyFilter) {
                                MoreMenuItem(text = "重置筛选") {
                                    closetVm.resetAllFilters()
                                    moreMenuOpen = false
                                    toastHost.show("已重置筛选")
                                }
                            }
                        }
                        YigeView.FIT -> {
                            MoreMenuItem(
                                text = "清空本次要穿的单品",
                                subtitle = if (fitVm.fitItems.isEmpty()) "当前没有已选单品" else "已选 ${fitVm.fitItems.size} 件",
                                enabled = fitVm.fitItems.isNotEmpty(),
                            ) {
                                fitVm.clearFitItems()
                                moreMenuOpen = false
                                toastHost.show("已清空本次要穿的单品")
                            }
                            if (fitVm.seasonFilter != null) {
                                MoreMenuItem(text = "重置季节筛选") {
                                    fitVm.selectSeasonFilter(null)
                                    moreMenuOpen = false
                                    toastHost.show("已重置筛选")
                                }
                            }
                        }
                        YigeView.LOOKBOOK -> {
                            MoreMenuItem(
                                text = "自动播放",
                                subtitle = if (settings.autoplay) "已开启 · 每 ${settings.autoplayIntervalSec} 秒切换一套" else "已关闭",
                            ) {
                                moreMenuOpen = false
                                scope.launch { container.settingsStore.setAutoplay(!settings.autoplay) }
                            }
                            MoreMenuItem(
                                text = "播放间隔",
                                subtitle = "当前 ${settings.autoplayIntervalSec} 秒 · 点按切换（4 / 6 / 10 秒）",
                            ) {
                                val options = AUTOPLAY_INTERVAL_OPTIONS
                                val idx = options.indexOf(settings.autoplayIntervalSec)
                                val next = options[if (idx >= 0) (idx + 1) % options.size else 0]
                                moreMenuOpen = false
                                scope.launch { container.settingsStore.setAutoplayIntervalSec(next) }
                                toastHost.show("自动播放间隔：每 $next 秒")
                            }
                            MoreMenuItem(
                                text = "减弱动效",
                                subtitle = if (settings.reduceMotion) "已开启" else "已关闭",
                            ) {
                                moreMenuOpen = false
                                scope.launch { container.settingsStore.setReduceMotion(!settings.reduceMotion) }
                            }
                            MoreMenuItem(
                                text = "清空购物袋",
                                subtitle = if (lookbookController.cart.isEmpty()) "购物袋是空的" else "共 ${lookbookController.cart.size} 件",
                                enabled = lookbookController.cart.isNotEmpty(),
                                danger = true,
                            ) {
                                moreMenuOpen = false
                                lookbookController.clearCart()
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentView,
                    transitionSpec = {
                        (fadeIn(tween(Motion.VIEW_SWITCH_MS)) + slideInVertically(tween(Motion.VIEW_SWITCH_MS)) { viewSlidePx })
                            .togetherWith(fadeOut(tween(120)))
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "viewSwitch",
                ) { view ->
                    when (view) {
                        YigeView.DIARY -> InsetContent {
                            DiaryScreen(
                                container = container,
                                toastHost = toastHost,
                                onItemClick = { sheetItem = it },
                            )
                        }
                        YigeView.CLOSET -> InsetContent {
                            ClosetScreen(
                                container = container,
                                toastHost = toastHost,
                                searchFocusRequest = searchFocusRequest,
                                onItemClick = { sheetItem = it },
                                onGoToFit = { ids ->
                                    pendingFitItemIds = ids
                                    currentView = YigeView.FIT
                                },
                                sharedImport = sharedPending,
                                onSharedImportConsumed = { SharedImportBus.consume() },
                                currency = settings.currency,
                            )
                        }
                        YigeView.FIT -> InsetContent {
                            FitScreen(
                                container = container,
                                toastHost = toastHost,
                                pendingItemIds = pendingFitItemIds,
                                onPendingConsumed = { pendingFitItemIds = emptyList() },
                                onGoToCloset = { currentView = YigeView.CLOSET },
                            )
                        }
                        YigeView.LOOKBOOK -> ModelRingLookbook(
                            // 陈列页全幅铺满，环形陈列从玻璃栏下穿过，透镜折射真实画面
                            modifier = Modifier.fillMaxSize(),
                            options = LookbookOptions(
                                looks = lookbookLooks,
                                chrome = Chrome.NONE,
                                background = if (darkTheme) 0xFF101413 else 0xFFF5F5F7,
                                brand = "衣格",
                                dropName = "2026 冬季系列",
                                currency = settings.currency,
                                bundleDiscount = 0.1f,
                                autoplay = settings.autoplay,
                                autoplayInterval = settings.autoplayIntervalSec * 1000,
                                reducedMotion = settings.reduceMotion || container.settingsStore.systemAnimationsDisabled(),
                                active = settings.lookbookActive,
                                onLookOpen = { look, _ ->
                                    if (look.pieces.isNotEmpty()) toastHost.show("${look.name} · 点圆点看单品")
                                },
                                customLookIds = settings.customLookIds,
                                addedLookIds = addedLookIds,
                                maxLooks = MAX_LOOKS,
                                onAddFigure = {
                                    if (lookbookLooks.size >= MAX_LOOKS) {
                                        toastHost.show("人物最多 $MAX_LOOKS 个，请先删除一个")
                                    } else {
                                        pendingReplaceLook = null
                                        pendingAddFigure = true
                                        pickImageLauncher.launch("image/*")
                                    }
                                },
                                onDeleteFigure = { look, _ ->
                                    val idx = lookbookLooks.indexOfFirst { it.id == look.id }
                                    when {
                                        lookbookLooks.size <= 1 -> toastHost.show("至少保留 1 个人物")
                                        idx < 0 -> Unit
                                        else -> {
                                            lookbookController.onLookRemoved(idx, look.id)
                                            val isDefault = defaultLooks.any { it.id == look.id }
                                            scope.launch {
                                                container.settingsStore.clearLookNickname(look.id)
                                                if (isDefault) {
                                                    container.settingsStore.addDeletedLookId(look.id)
                                                    container.settingsStore.removeCustomLookId(look.id)
                                                } else {
                                                    container.settingsStore.removeAddedLook(look.id)
                                                }
                                                withContext(Dispatchers.IO) { LookFigureStore.remove(appContext, look.id) }
                                                lookImageRevision++
                                                toastHost.show("已删除人物「${look.name}」")
                                            }
                                        }
                                    }
                                },
                                onReplaceFigure = { look, _ ->
                                    pendingAddFigure = false
                                    pendingReplaceLook = look
                                    pickImageLauncher.launch("image/*")
                                },
                                onResetFigure = { look, _ ->
                                    scope.launch {
                                        withContext(Dispatchers.IO) { LookFigureStore.remove(appContext, look.id) }
                                        container.settingsStore.removeCustomLookId(look.id)
                                        lookImageRevision++
                                        toastHost.show("已恢复「${look.name}」默认人体图")
                                    }
                                },
                                onCartChange = { cart ->
                                    toastHost.show(
                                        if (cart.isEmpty()) "购物袋已清空"
                                        else "购物袋 ${cart.size} 件 · ${Formats.price(settings.currency, cart.sumOf { it.price })}"
                                    )
                                },
                                onLinkPiece = { look, piece -> linkTarget = look.id to piece.id },
                                onRenameLook = { look, newName ->
                                    scope.launch {
                                        if (newName.isBlank()) {
                                            container.settingsStore.clearLookNickname(look.id)
                                            toastHost.show("已恢复默认昵称")
                                        } else {
                                            container.settingsStore.setLookNickname(look.id, newName.trim().take(LOOK_NICKNAME_MAX_LENGTH))
                                            toastHost.show("已修改昵称")
                                        }
                                    }
                                },
                                onReorderLooks = { from, to ->
                                    val ids = lookbookLooks.map { it.id }.toMutableList()
                                    if (from in ids.indices && to in ids.indices && from != to) {
                                        val activeId = lookbookLooks.getOrNull(lookbookController.active)?.id
                                        val moved = ids.removeAt(from)
                                        ids.add(to, moved)
                                        pendingActiveLookId = activeId
                                        scope.launch { container.settingsStore.setLookOrder(ids) }
                                        toastHost.show("已调整人物顺序")
                                    }
                                },
                            ),
                            state = lookbookController,
                        )
                    }
                }
            }
        }

        // 悬浮液态玻璃任务栏
        val railAvatarFile = remember(settings.avatarName) { AvatarStore.existing(appContext, settings.avatarName) }
        YigeRail(
            current = currentView,
            onSelect = { currentView = it },
            onSettings = { settingsOpen = true },
            nickname = settings.nickname,
            avatarFile = railAvatarFile,
            onAvatarClick = {
                pendingAvatarName = null
                profileOpen = true
            },
            backdrop = railBackdrop,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = RailGlassSpec.Margin, top = RailGlassSpec.Margin, bottom = RailGlassSpec.Margin)
                .fillMaxHeight()
                .width(RailGlassSpec.CapsuleWidth),
        )

        toastHost.Host()
    }

    sheetItem?.let { item ->
        // 以实时数据为准：换装 / 批量调价后穿着次数与单次成本立即刷新
        val liveItem = items.firstOrNull { it.id == item.id } ?: item
        ItemDetailSheet(
            item = liveItem,
            lastWornDate = outfits.firstOrNull { o -> o.items.any { it.id == liveItem.id } }?.outfit?.date?.let(Formats::ymd) ?: "—",
            onDismiss = { sheetItem = null },
            currency = settings.currency,
        )
    }

    linkTarget?.let { target ->
        val look = lookbookLooks.firstOrNull { it.id == target.first }
        val piece = look?.pieces?.firstOrNull { it.id == target.second }
        if (look != null && piece != null) {
            val key = pieceKey(look.id, piece.id)
            LookbookLinkSheet(
                look = look,
                piece = piece,
                items = items,
                currency = settings.currency,
                hasOverride = settings.pieceLinks.containsKey(key),
                onPick = { item ->
                    linkTarget = null
                    scope.launch { container.settingsStore.setPieceLink(key, item.id) }
                    toastHost.show("已关联「${item.nameZh}」")
                },
                onReset = {
                    linkTarget = null
                    scope.launch { container.settingsStore.clearPieceLink(key) }
                    toastHost.show("已恢复默认关联")
                },
                onDismiss = { linkTarget = null },
            )
        }
    }

    // 重置数据：清空数据库并重新种子 + 清理用户文件与陈列/试穿/筛选持久化，再复位内存状态
    val resetAllData: () -> Unit = {
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    container.database.clearAllTables()
                    Seed.seedIfEmpty(container.database)
                }
                listOf("diary", "results", "fit_inputs", "closet", "looks", "thumbs").forEach { dir ->
                    runCatching { File(appContext.filesDir, dir).listFiles()?.forEach { it.deleteRecursively() } }
                }
            }
            container.settingsStore.resetUserData()
            lookbookController.clearCart()
            lookbookController.goTo(0)
            closetVm.clearSelection()
            closetVm.discardPendingImage()
            closetVm.resetAllFilters()
            diaryVm.resetFilter()
            diaryVm.resetAfterDataWipe()
            fitVm.selectSeasonFilter(null)
            fitVm.resetAfterDataWipe()
            lookImageRevision++
            toastHost.show("数据已重置")
        }
    }

    if (settingsOpen) {
        SettingsSheet(
            container = container,
            onDismiss = { settingsOpen = false },
            toastHost = toastHost,
            updateState = updateState,
            onCheckUpdate = checkUpdate,
            onDownloadUpdate = downloadUpdate,
            onInstallUpdate = installApk,
            onOpenUrl = openReleaseUrl,
            onResetData = resetAllData,
        )
    }

    if (profileOpen) {
        val avatarName = pendingAvatarName ?: settings.avatarName
        val avatarFile = remember(avatarName, profileOpen) { AvatarStore.existing(appContext, avatarName) }
        ProfileSheet(
            nickname = settings.nickname,
            avatarFile = avatarFile,
            onPickAvatar = { avatarPicker.launch("image/*") },
            onRemoveAvatar = {
                val old = pendingAvatarName
                if (old != null && old.isNotBlank() && old != settings.avatarName) {
                    scope.launch(Dispatchers.IO) { AvatarStore.remove(appContext, old) }
                }
                pendingAvatarName = ""
            },
            onDismiss = dismissProfile,
            onSave = saveProfile,
        )
    }

    if (filterSheetOpen) {
        when (currentView) {
            YigeView.CLOSET -> ClosetFilterSheet(vm = closetVm, onDismiss = { filterSheetOpen = false })
            YigeView.DIARY -> DiaryFilterSheet(vm = diaryVm, onDismiss = { filterSheetOpen = false })
            YigeView.FIT -> FitFilterSheet(vm = fitVm, onDismiss = { filterSheetOpen = false })
            YigeView.LOOKBOOK -> Unit
        }
    }

    when (val cs = cutoutState) {
        is CutoutUiState.Idle -> Unit
        is CutoutUiState.Processing -> CutoutProcessingDialog(cs.lookName, cs.completing, cs.external)
        is CutoutUiState.Ready -> CutoutPreviewDialog(
            state = cs,
            onApply = {
                cutoutState = CutoutUiState.Idle
                pendingReplaceLook = null
                pendingAddFigure = false
                val addingFigure = cs.mode == CutoutMode.ADD
                val currentTotal = defaultLooks.count { it.id !in settings.deletedLookIds } + settings.addedLooks.size
                if (addingFigure && currentTotal >= MAX_LOOKS) {
                    toastHost.show("人物最多 $MAX_LOOKS 个，请先删除一个")
                } else {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { LookFigureStore.save(appContext, cs.lookId, cs.cutout) }
                        if (!ok) {
                            toastHost.show("保存人体图失败，请重试")
                        } else if (addingFigure) {
                            container.settingsStore.addAddedLook(ExtraLook(cs.lookId, cs.lookName))
                            pendingAddedLookId = cs.lookId
                            lookImageRevision++
                            toastHost.show("已添加人物「${cs.lookName}」")
                        } else {
                            if (defaultLooks.any { it.id == cs.lookId }) {
                                container.settingsStore.addCustomLookId(cs.lookId)
                            }
                            lookImageRevision++
                            toastHost.show("已更换「${cs.lookName}」人体图")
                        }
                    }
                }
            },
            onRetry = {
                cutoutState = CutoutUiState.Idle
                if (cs.mode == CutoutMode.ADD) {
                    pendingReplaceLook = null
                    pendingAddFigure = true
                    pickImageLauncher.launch("image/*")
                } else {
                    val look = lookbookLooks.firstOrNull { it.id == cs.lookId }
                    if (look != null) {
                        pendingAddFigure = false
                        pendingReplaceLook = look
                        pickImageLauncher.launch("image/*")
                    }
                }
            },
            onCancel = {
                cutoutState = CutoutUiState.Idle
                pendingReplaceLook = null
                pendingAddFigure = false
            },
        )
    }
}

/** 自建人物默认名：「自建人物 N」，N 为已有自建人物最大编号 + 1 */
private fun nextCustomLookName(existing: List<ExtraLook>): String {
    val max = existing.mapNotNull { it.name.removePrefix("自建人物 ").toIntOrNull() }.maxOrNull() ?: 0
    return "自建人物 ${max + 1}"
}

/** 页面内容避让左侧悬浮玻璃任务栏 */
@Composable
private fun InsetContent(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(start = Dimens.RailWidth)) {
        content()
    }
}

@Composable
private fun YigeTopBar(
    view: YigeView,
    outfitCount: Int,
    itemCount: Int,
    closetFilteredCount: Int,
    closetFiltering: Boolean,
    diaryFilteredCount: Int,
    diaryFiltering: Boolean,
    lookbookCount: Int,
    lookbookGridView: Boolean,
    filterActive: Boolean,
    onSearch: () -> Unit,
    onFilter: () -> Unit,
    onBag: () -> Unit,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    moreContent: @Composable ColumnScope.() -> Unit,
) {
    val title = when (view) {
        YigeView.DIARY -> "穿搭日记"
        YigeView.CLOSET -> "衣橱"
        YigeView.FIT -> "虚拟试穿"
        YigeView.LOOKBOOK -> "环形陈列"
    }
    val subtitle = when (view) {
        YigeView.DIARY -> if (diaryFiltering) "筛选出 $diaryFilteredCount 套 · 共 $outfitCount 套" else "共 $outfitCount 套"
        YigeView.CLOSET -> if (closetFiltering) "筛选出 $closetFilteredCount 件 · 共 $itemCount 件" else "$itemCount 件单品"
        YigeView.FIT -> "保留姿势与场景"
        YigeView.LOOKBOOK -> if (lookbookGridView) "点人物看整套与单品" else "拖动旋转 · 点人物看单品"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.TopBarHeight)
            .padding(horizontal = Dimens.PagePaddingHTablet),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(title, style = com.yige.tablet.ui.theme.TopBarTitleStyle)
            Text(subtitle, style = com.yige.tablet.ui.theme.TopBarSubtitleStyle)
        }
        Spacer(Modifier.weight(1f))
        if (view == YigeView.LOOKBOOK) {
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(ButtonShape)
                    .background(FillGray)
                    .clickable(onClick = onBag)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YigeIcon(YigeIcons.Bag, tint = Ink, size = 14.dp)
                Spacer(Modifier.width(6.dp))
                Text("购物袋 $lookbookCount", style = com.yige.tablet.ui.theme.NumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.W500, color = Ink))
            }
            Spacer(Modifier.width(8.dp))
        }
        IconButton(YigeIcons.Search, onClick = onSearch, contentDescription = "搜索")
        if (view != YigeView.LOOKBOOK) {
            Box {
                IconButton(YigeIcons.Filter, onClick = onFilter, contentDescription = "筛选")
                if (filterActive) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Ink),
                    )
                }
            }
        }
        Box {
            IconButton(YigeIcons.More, onClick = { onMoreExpandedChange(true) }, contentDescription = "更多")
            DropdownMenu(
                expanded = moreExpanded,
                onDismissRequest = { onMoreExpandedChange(false) },
                shape = MenuShape,
                containerColor = Card,
            ) {
                moreContent()
            }
        }
    }
}

/** 顶部「更多」菜单项：主标题 + 可选副标题，支持禁用与危险色 */
@Composable
private fun MoreMenuItem(
    text: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        enabled = enabled,
        text = {
            Column {
                Text(
                    text,
                    style = TextStyle(
                        fontFamily = YigeSans,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.W500,
                        color = when {
                            !enabled -> Ink4
                            danger -> DangerText
                            else -> Ink
                        },
                    ),
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 15.sp, color = if (enabled) Ink3 else Ink4),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

private data class AiProviderPreset(val id: String, val label: String, val baseUrl: String, val model: String)

private val aiProviderPresets = listOf(
    AiProviderPreset(ExternalAiClient.PROVIDER_LOCAL, "本机补全", "", ""),
    AiProviderPreset(ExternalAiClient.PROVIDER_OPENAI, "OpenAI", "https://api.openai.com/v1", "gpt-image-1"),
    AiProviderPreset(ExternalAiClient.PROVIDER_DEEPSEEK, "DeepSeek", "https://api.deepseek.com", "deepseek-chat"),
    AiProviderPreset(ExternalAiClient.PROVIDER_CUSTOM, "自定义", "", ""),
)

/** 设置：iOS 分组列表 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheet(
    container: AppContainer,
    onDismiss: () -> Unit,
    toastHost: ToastHost,
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (GitHubUpdater.Release) -> Unit,
    onInstallUpdate: (File) -> Unit,
    onOpenUrl: (String) -> Unit,
    onResetData: () -> Unit,
) {
    val settings by container.settingsStore.settings.collectAsState(initial = com.yige.tablet.data.prefs.YigeSettings())
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var aiProvider by remember(settings.aiProvider) { mutableStateOf(settings.aiProvider) }
    var aiApiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var aiBaseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var aiModel by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    // 弹层内联反馈：toast 渲染在主窗口，会被 Dialog 弹层遮住，保存结果必须直接显示在表单里
    var aiErrorFields by remember { mutableStateOf(emptySet<String>()) }
    var aiFeedback by remember { mutableStateOf<String?>(null) }
    var aiFeedbackIsError by remember { mutableStateOf(false) }
    var currencyPickerOpen by remember { mutableStateOf(false) }
    var confirmResetOpen by remember { mutableStateOf(false) }

    IosModalSheet(title = "设置", onDismiss = onDismiss, confirmLabel = "完成", onConfirm = onDismiss, toastHost = toastHost) {
        Text(
            "显示与无障碍",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W600, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        GroupContainer(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("外观", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W500, color = Ink2))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        YigeChip(
                            label = mode.label,
                            selected = settings.themeMode == mode,
                            onClick = { scope.launch { container.settingsStore.setThemeMode(mode) } },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("界面字号", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W500, color = Ink2))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontScaleOption.entries.forEach { option ->
                        YigeChip(
                            label = option.label,
                            selected = settings.fontScale == option,
                            onClick = { scope.launch { container.settingsStore.setFontScale(option) } },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "示例：衣橱 29 件单品 · 记录每一天的穿搭",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 18.sp, color = Ink3),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        GroupContainer(Modifier.fillMaxWidth()) {
            ListRow("自动播放", subtitle = "陈列页每 ${settings.autoplayIntervalSec} 秒切换一套", trailing = {
                IosSwitch(checked = settings.autoplay, onCheckedChange = { v -> scope.launch { container.settingsStore.setAutoplay(v) } })
            })
            Hairline()
            ListRow("减弱动效", trailing = {
                IosSwitch(checked = settings.reduceMotion, onCheckedChange = { v -> scope.launch { container.settingsStore.setReduceMotion(v) } })
            })
            Hairline()
            ListRow("默认货币", value = settings.currency, showChevron = true, onClick = { currencyPickerOpen = true })
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "AI 补全全身（半身照 → 全身照）",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W600, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        GroupContainer(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    aiProviderPresets.forEach { preset ->
                        YigeChip(
                            label = preset.label,
                            selected = aiProvider == preset.id,
                            onClick = {
                                aiProvider = preset.id
                                aiErrorFields = emptySet()
                                aiFeedback = null
                                if (preset.id == ExternalAiClient.PROVIDER_OPENAI || preset.id == ExternalAiClient.PROVIDER_DEEPSEEK) {
                                    aiBaseUrl = preset.baseUrl
                                    aiModel = preset.model
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    when (aiProvider) {
                        ExternalAiClient.PROVIDER_LOCAL -> "使用本机模板补全，离线可用、不消耗额度。"
                        ExternalAiClient.PROVIDER_DEEPSEEK ->
                            "DeepSeek 官方接口目前为对话模型，不直接出图；如该地址/模型不支持图像编辑，会自动回退本机 AI 补全。也可填写支持 /images/edits 的中转地址。"
                        ExternalAiClient.PROVIDER_CUSTOM ->
                            "调用自定义的 OpenAI 兼容 /images/edits 图像编辑接口，API Key、Base URL、模型三项均需填写；失败时自动回退本机 AI 补全。"
                        else -> "调用 OpenAI 兼容的 /images/edits 图像编辑接口，把半身照扩图为全身照；失败时自动回退本机 AI 补全。"
                    },
                    style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                )
                if (aiProvider != ExternalAiClient.PROVIDER_LOCAL) {
                    Spacer(Modifier.height(10.dp))
                    SettingsField(
                        label = "API Key",
                        value = aiApiKey,
                        onValueChange = {
                            aiApiKey = it.trim()
                            aiErrorFields = aiErrorFields - AiConfigValidator.FIELD_API_KEY
                            if (aiFeedbackIsError) aiFeedback = null
                        },
                        placeholder = "例如：sk-...",
                        masked = true,
                        isError = AiConfigValidator.FIELD_API_KEY in aiErrorFields,
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingsField(
                        label = "Base URL",
                        value = aiBaseUrl,
                        onValueChange = {
                            aiBaseUrl = it.trim()
                            aiErrorFields = aiErrorFields - AiConfigValidator.FIELD_BASE_URL
                            if (aiFeedbackIsError) aiFeedback = null
                        },
                        placeholder = "例如：https://api.openai.com/v1",
                        isError = AiConfigValidator.FIELD_BASE_URL in aiErrorFields,
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingsField(
                        label = "模型",
                        value = aiModel,
                        onValueChange = {
                            aiModel = it.trim()
                            aiErrorFields = aiErrorFields - AiConfigValidator.FIELD_MODEL
                            if (aiFeedbackIsError) aiFeedback = null
                        },
                        placeholder = "例如：gpt-image-1",
                        isError = AiConfigValidator.FIELD_MODEL in aiErrorFields,
                    )
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    text = "保存 AI 配置",
                    onClick = {
                        val provider = aiProvider
                        val key = aiApiKey.trim()
                        val base = aiBaseUrl.trim()
                        val model = aiModel.trim()
                        val error = AiConfigValidator.errorMessage(provider, key, base, model)
                        if (error != null) {
                            aiErrorFields = AiConfigValidator.invalidFields(provider, key, base, model)
                            aiFeedback = error
                            aiFeedbackIsError = true
                        } else {
                            aiErrorFields = emptySet()
                            aiFeedback = null
                            aiFeedbackIsError = false
                            scope.launch {
                                container.settingsStore.setAiConfig(provider, key, base, model)
                                aiFeedback = if (provider == ExternalAiClient.PROVIDER_LOCAL) {
                                    "已切换为本机 AI 补全"
                                } else {
                                    "已保存，补全全身时将使用：${AiConfigValidator.activeSummary(provider, key, base, model)}"
                                }
                                toastHost.show(
                                    if (provider == ExternalAiClient.PROVIDER_LOCAL) "已切换为本机 AI 补全"
                                    else "外部 AI 配置已保存"
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                aiFeedback?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (aiFeedbackIsError) msg else "✓ $msg",
                        style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.W500, color = if (aiFeedbackIsError) DangerText else Ink),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "当前生效：${AiConfigValidator.activeSummary(settings.aiProvider, settings.aiApiKey, settings.aiBaseUrl, settings.aiModel)}",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 16.sp, color = Ink3),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "· API Key 仅保存在本机，不会上传到其他服务器\n· 仅在替换人体图并识别为半身照时调用",
                    style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 16.sp, color = Ink3),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "版本更新",
            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W600, color = Ink3),
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        GroupContainer(Modifier.fillMaxWidth()) {
            ListRow("当前版本", subtitle = "通过 GitHub Releases 更新", value = "v${BuildConfig.VERSION_NAME}")
            Hairline()
            Column(Modifier.padding(12.dp)) {
                when (val st = updateState) {
                    is UpdateUiState.Idle -> {
                        Text(
                            "点击「检查更新」读取仓库最新 Release；有新版本时下载 APK 并调起系统安装器。",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("检查更新", onClick = onCheckUpdate, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUiState.Checking -> {
                        Text("正在检查 GitHub 最新版本…", style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3))
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("正在检查…", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUiState.UpToDate -> {
                        Text(
                            "已是最新版本（当前 v${st.current}，仓库最新 ${st.latestTag}）",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("重新检查", onClick = onCheckUpdate, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUiState.Available -> {
                        val r = st.release
                        ReleaseInfo(r)
                        Spacer(Modifier.height(10.dp))
                        if (r.apkUrl != null) {
                            PrimaryButton(
                                text = "下载并安装 v${r.version}" + if (r.apkSize > 0) "（${formatBytes(r.apkSize)}）" else "",
                                onClick = { onDownloadUpdate(r) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            SecondaryButton("查看 GitHub 发布页", onClick = { onOpenUrl(r.pageUrl) }, modifier = Modifier.fillMaxWidth())
                        } else {
                            Text(
                                "该 Release 未附带 .apk 资产，请在发布页手动下载安装，或重新上传带 APK 的 Release。",
                                style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                            )
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton("前往 GitHub 发布页", onClick = { onOpenUrl(r.pageUrl) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        Text(
                            if (st.progress >= 0f) "正在下载 v${st.release.version}… ${(st.progress * 100).roundToInt()}%"
                            else "正在下载 v${st.release.version}…",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink2),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(ButtonShape).background(FillGray)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(if (st.progress >= 0f) st.progress.coerceIn(0f, 1f) else 0.2f)
                                    .fillMaxHeight()
                                    .background(Ink),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("正在下载…", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUiState.Downloaded -> {
                        Text(
                            "已下载 v${st.release.version}（${st.apk.name}）。如未弹出系统安装器，请点击下方按钮。",
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("打开系统安装器", onClick = { onInstallUpdate(st.apk) }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton("查看 GitHub 发布页", onClick = { onOpenUrl(st.release.pageUrl) }, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUiState.Failed -> {
                        Text(
                            st.message,
                            style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = DangerText),
                        )
                        Spacer(Modifier.height(10.dp))
                        val r = st.release
                        if (r != null && r.apkUrl != null) {
                            PrimaryButton("重试下载 v${r.version}", onClick = { onDownloadUpdate(r) }, modifier = Modifier.fillMaxWidth())
                        } else {
                            PrimaryButton("重新检查", onClick = onCheckUpdate, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "· 更新包从 GitHub 公开仓库的 Releases 下载，安装时由系统校验签名\n· 若提示「不允许安装未知应用」，按系统引导授权后会自动继续",
            style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, lineHeight = 16.sp, color = Ink3),
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(16.dp))
        GroupContainer(Modifier.fillMaxWidth()) {
            ListRow("清除缓存", subtitle = "只清理临时文件，不影响衣橱、日记与试穿结果", showChevron = true, onClick = {
                scope.launch(Dispatchers.IO) {
                    runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                    withContext(Dispatchers.Main) { toastHost.show("缓存已清除") }
                }
            })
            Hairline()
            ListRow("重置数据", titleColor = DangerText, showChevron = true, onClick = { confirmResetOpen = true })
        }
    }

    if (currencyPickerOpen) {
        IosModalSheet(
            title = "默认货币",
            onDismiss = { currencyPickerOpen = false },
            cancelLabel = "取消",
        ) {
            Text(
                "衣橱价格、陈列购物袋与分享清单统一使用该货币符号，已填写的数值不会自动换算。",
                style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, lineHeight = 19.sp, color = Ink2),
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                currencyOptions.forEach { (symbol, label) ->
                    YigeChip(
                        label = "$symbol $label",
                        selected = settings.currency == symbol,
                        onClick = {
                            currencyPickerOpen = false
                            if (symbol != settings.currency) {
                                scope.launch {
                                    container.settingsStore.setCurrency(symbol)
                                    toastHost.show("默认货币已切换为 $symbol")
                                }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmResetOpen) {
        YigeConfirmDialog(
            title = "重置数据",
            message = "将清空衣橱单品、穿搭日记、试穿历史与自建人物（含相关图片），并恢复初始示例数据；此操作不可恢复。",
            confirmLabel = "重置",
            onConfirm = {
                confirmResetOpen = false
                onResetData()
            },
            onCancel = { confirmResetOpen = false },
        )
    }
}

private val currencyOptions = listOf(
    "¥" to "人民币",
    "$" to "美元",
    "€" to "欧元",
    "£" to "英镑",
)

/** 设置项输入框：浅灰底圆角，可密码掩码；校验未通过时红框高亮 */
@Composable
private fun SettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    masked: Boolean = false,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            label,
            style = TextStyle(
                fontFamily = YigeSans,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.W500,
                color = if (isError) DangerText else Ink2,
            ),
        )
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink),
            cursorBrush = SolidColor(Ink),
            visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(FieldShape)
                        .background(if (isError) DangerText.copy(alpha = 0.08f) else FillGray)
                        .then(if (isError) Modifier.border(1.dp, DangerText, FieldShape) else Modifier)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = TextStyle(fontFamily = YigeSans, fontSize = 13.sp, color = Ink3))
                    }
                    inner()
                }
            },
        )
    }
}

/** 新版本信息：版本号、标题、发布说明（最多 6 行） */
@Composable
private fun ReleaseInfo(release: GitHubUpdater.Release) {
    Column(
        Modifier.fillMaxWidth().clip(FieldShape).background(FillGray).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "发现新版本 ${release.tag}",
                style = TextStyle(fontFamily = YigeSans, fontSize = 14.sp, fontWeight = FontWeight.W600, color = Ink),
                modifier = Modifier.weight(1f),
            )
            if (release.publishedAt.isNotBlank()) {
                Text(release.publishedAt, style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3))
            }
        }
        if (release.title.isNotBlank() && release.title != release.tag) {
            Spacer(Modifier.height(2.dp))
            Text(release.title, style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, color = Ink2))
        }
        if (release.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                release.notes,
                style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink2),
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private const val NICKNAME_MAX_LENGTH = 16

/** 个人资料弹层：点击左下角头像进入，可更换头像（相册选图，居中裁方）与昵称 */
@Composable
private fun ProfileSheet(
    nickname: String,
    avatarFile: File?,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var inputName by remember { mutableStateOf(nickname) }
    var nicknameFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val pressInteraction = remember { MutableInteractionSource() }
    val pressed by pressInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "avatarPress",
    )
    val ringColor by animateColorAsState(
        targetValue = if (nicknameFocused) Ink.copy(alpha = 0.24f) else Color.Transparent,
        animationSpec = tween(160),
        label = "nicknameRing",
    )
    val fullName = inputName.length >= NICKNAME_MAX_LENGTH

    IosModalSheet(
        title = "个人资料",
        onDismiss = onDismiss,
        confirmLabel = "保存",
        cancelLabel = "取消",
        onConfirm = {
            focusManager.clearFocus()
            onSave(inputName)
        },
    ) {
        Column(
            Modifier.fillMaxWidth().animateContentSize(tween(220)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(4.dp))
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Ink.copy(alpha = 0.18f),
                            spotColor = Ink.copy(alpha = 0.22f),
                        )
                        .clip(CircleShape)
                        .background(FillGray2)
                        .border(3.dp, Card, CircleShape)
                        .clickable(
                            interactionSource = pressInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onPickAvatar,
                        )
                        .semantics { contentDescription = "更换头像" },
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(
                        targetState = avatarFile,
                        modifier = Modifier.clearAndSetSemantics {},
                        animationSpec = tween(220),
                        label = "avatarCrossfade",
                    ) { file ->
                        if (file != null) {
                            AsyncImage(
                                model = file,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(FillGray2, FillGray))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    AvatarStore.initials(inputName),
                                    style = TextStyle(
                                        fontFamily = YigeSans, fontSize = 34.sp, lineHeight = 40.sp,
                                        fontWeight = FontWeight.W600, letterSpacing = 0.5.sp, color = Ink,
                                    ),
                                )
                            }
                        }
                    }
                }
                // 右下角相机角标：提示头像可点击更换
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(30.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Ink.copy(alpha = 0.20f),
                            spotColor = Ink.copy(alpha = 0.20f),
                        )
                        .clip(CircleShape)
                        .background(Card)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(Ink)
                        .clickable(role = Role.Button, onClick = onPickAvatar)
                        .semantics { contentDescription = "更换头像" },
                    contentAlignment = Alignment.Center,
                ) {
                    YigeIcon(YigeIcons.Photo, tint = OnInk, size = 14.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextActionButton("更换头像", onClick = onPickAvatar, prominent = true)
                AnimatedVisibility(
                    visible = avatarFile != null,
                    enter = fadeIn(tween(160)) + expandHorizontally(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(12.dp).background(LineColor))
                        TextActionButton("移除头像", onClick = onRemoveAvatar, danger = true)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Text(
                "昵称",
                style = SectionHeaderStyle,
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CardShape)
                    .background(Card)
                    .border(1.dp, ringColor, CardShape),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = inputName,
                        onValueChange = { inputName = it.take(NICKNAME_MAX_LENGTH) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, color = Ink),
                        cursorBrush = SolidColor(Ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.weight(1f).onFocusChanged { nicknameFocused = it.isFocused },
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                if (inputName.isEmpty()) {
                                    Text(
                                        "输入昵称",
                                        style = TextStyle(fontFamily = YigeSans, fontSize = 15.sp, color = Ink3),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (inputName.isNotEmpty()) {
                        IconButton(
                            icon = YigeIcons.Close,
                            onClick = { inputName = "" },
                            contentDescription = "清空昵称",
                            size = 28.dp,
                            tint = Ink4,
                        )
                        Text(
                            "${inputName.length}/$NICKNAME_MAX_LENGTH",
                            style = NumberStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = if (fullName) FontWeight.W600 else FontWeight.Normal,
                                color = if (fullName) Ink2 else Ink3,
                            ),
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "头像与昵称仅保存在本机；未设置头像时，左下角显示昵称首字。",
                style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, lineHeight = 17.sp, color = Ink3),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
    }
}
