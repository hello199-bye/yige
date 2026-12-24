package com.yige.tablet.ui.lookbook

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.Motion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * ModelRingLookbook 原生复刻：环形轮播 + GRID 变形 + 详情 FLIP + 热点 + 小票 + 购物袋 + INDEX。
 *
 * 组件铺满给定区域（宽 = 屏宽 − Rail，高 = 屏高 − TopBar），
 * 尺寸变化（分屏 / 旋转）实时重算；支持多实例（状态在各自的 controller 中）。
 */
@Composable
fun ModelRingLookbook(
    modifier: Modifier = Modifier,
    options: LookbookOptions,
    state: LookbookController = rememberLookbookController(options.active),
) {
    val density = LocalDensity.current.density
    val n = options.looks.size
    // 宿主列表增删后先把控制器下标收敛到有效范围（必须在读取 looks[active] 之前）
    if (n > 0) state.syncLookCount(n)
    if (n == 0) {
        Box(modifier.clipToBounds().background(Color(options.background)))
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(Color(options.background)),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val isMobile = widthPx / density < Dimens.COMPACT_BREAKPOINT_DP
        val metrics = remember(widthPx, heightPx, isMobile) {
            RingMath.metrics(heightPx, density, isMobile, chromeBar = false)
        }
        val sceneHeightPx = heightPx - metrics.barH

        val spring = remember { CriticalSpring(state.active.toFloat()) }
        val frameTick = remember { mutableIntStateOf(0) }
        val springRun = remember { mutableStateOf(false) }
        val morphTs = remember(n) { List(n) { Animatable(0f) } }
        val captionTs = remember(n) { List(n) { Animatable(0f) } }
        val blurTs = remember(n) { List(n) { Animatable(0f) } }
        val detailT = remember { Animatable(0f) }
        val fullReady = remember { mutableSetOf<Int>() }
        var morphing by remember { mutableStateOf(false) }
        var suppressClickUntil by remember { mutableLongStateOf(0L) }
        var dragStartP by remember { mutableFloatStateOf(0f) }
        var wheelAcc by remember { mutableFloatStateOf(0f) }
        var lastWheelAt by remember { mutableLongStateOf(0L) }
        var appBackground by remember { mutableStateOf(false) }

        val rowsCache = remember { mutableStateMapOf<Int, androidx.compose.runtime.snapshots.SnapshotStateMap<String, ReceiptRowState>>() }
        val rows = remember(state.detail) {
            rowsCache.getOrPut(state.detail ?: -1) { mutableStateMapOf() }
        }

        // ---- 人物增删：按新数量重建的动画态对齐当前视图，清掉按下标缓存的加载/行状态 ----
        LaunchedEffect(n) {
            state.syncLookCount(n)
            rowsCache.clear()
            fullReady.clear()
            val toGrid = state.view == LookView.GRID
            val snap = if (toGrid) 1f else 0f
            morphTs.forEach { it.snapTo(snap) }
            captionTs.forEach { it.snapTo(snap) }
            blurTs.forEach { it.snapTo(snap) }
            spring.snapTo(state.active.toFloat())
            frameTick.intValue++
        }

        // ---- 列表增删 / 新增人物聚焦后，环形直接吸附到 active ----
        LaunchedEffect(state.snapSeq) {
            spring.snapTo(state.active.toFloat())
            frameTick.intValue++
        }

        fun pushSpring(target: Float) {
            spring.glideTo(target)
            springRun.value = true
        }

        // ---- 弹簧帧循环：仅在运动时运行 ----
        LaunchedEffect(Unit) {
            while (true) {
                snapshotFlow { springRun.value }.first { it }
                while (!spring.settled) {
                    androidx.compose.runtime.withFrameNanos { now ->
                        spring.step(now)
                        frameTick.intValue++
                    }
                }
                springRun.value = false
            }
        }

        // ---- 前后台 ----
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> appBackground = true
                    Lifecycle.Event.ON_START -> appBackground = false
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // ---- 自动播放 ----
        LaunchedEffect(
            state.view, state.detail, state.panel, state.cartOpen, state.userPaused,
            options.autoplay, options.reducedMotion, options.autoplayInterval, appBackground,
        ) {
            val shouldPlay = options.autoplay && !options.reducedMotion && !state.userPaused &&
                state.detail == null && !state.panel && !state.cartOpen &&
                !appBackground && options.looks.size > 1 && state.view == LookView.RING
            if (!shouldPlay) return@LaunchedEffect
            while (true) {
                delay(options.autoplayInterval.toLong())
                val nextIndex = state.active + 1
                state.goTo(nextIndex)
                pushSpring(spring.target + 1f)
                options.onSelect(options.looks[state.active], state.active)
            }
        }

        // ---- RING ↔ GRID 变形 ----
        LaunchedEffect(state.view) {
            val toGrid = state.view == LookView.GRID
            spring.stop()
            frameTick.intValue++
            val layers = List(n) { i ->
                val theta = RingMath.wrapPi((i - spring.position) * RingMath.TWO_PI / n)
                (abs(theta) / Math.PI.toFloat() * 4f).roundToInt()
            }
            val layerDelay = if (toGrid) Motion.MORPH_LAYER_DELAY_GRID_MS else Motion.MORPH_LAYER_DELAY_RING_MS
            morphing = true
            coroutineScope {
                morphTs.forEachIndexed { i, anim ->
                    launch {
                        if (options.reducedMotion) {
                            anim.snapTo(if (toGrid) 1f else 0f)
                        } else {
                            anim.animateTo(
                                if (toGrid) 1f else 0f,
                                tween(Motion.MORPH_MS, delayMillis = layers[i] * layerDelay, easing = Motion.MorphEasing),
                            )
                        }
                    }
                }
                captionTs.forEachIndexed { i, anim ->
                    launch {
                        if (options.reducedMotion) {
                            anim.snapTo(if (toGrid) 1f else 0f)
                        } else {
                            anim.animateTo(
                                if (toGrid) 1f else 0f,
                                tween(Motion.CAPTION_FADE_MS, delayMillis = layers[i] * layerDelay),
                            )
                        }
                    }
                }
                blurTs.forEach { anim ->
                    launch {
                        if (options.reducedMotion) {
                            anim.snapTo(if (toGrid) 1f else 0f)
                        } else {
                            anim.animateTo(if (toGrid) 1f else 0f, tween(Motion.MORPH_BLUR_MS, easing = LinearEasing))
                        }
                    }
                }
            }
            if (!toGrid) spring.snapTo(state.active.toFloat())
            frameTick.intValue++
            morphing = false
        }

        // ---- 详情 FLIP ----
        LaunchedEffect(state.detail) {
            val detailIndex = state.detail
            if (detailIndex != null) {
                // 拖拽 / 自动播放途中点开详情时弹簧可能停在半格：吸附到整格，
                // 让 FLIP 起点是正面居中的人体，关闭详情后环形也停在整数位
                spring.snapTo(detailIndex.toFloat())
                frameTick.intValue++
                val look = options.looks[detailIndex]
                options.onLookOpen(look, detailIndex)
                state.focusPieceId?.let { pieceId ->
                    val piece = look.pieces.firstOrNull { it.id == pieceId }
                    if (piece != null && rows[pieceId] == null) {
                        rows[pieceId] = ReceiptRowState(
                            expanded = true,
                            selectedSize = piece.sizesOrDefault().firstOrNull(),
                        )
                    }
                }
                if (options.reducedMotion) {
                    detailT.snapTo(1f)
                } else {
                    detailT.snapTo(0f)
                    detailT.animateTo(1f, tween(Motion.FLIP_MS, easing = Motion.FlipEasing))
                }
            } else {
                state.focusPieceId = null
                if (options.reducedMotion) {
                    detailT.snapTo(0f)
                } else {
                    detailT.animateTo(0f, tween(Motion.FLIP_MS, easing = Motion.FlipEasing))
                }
            }
        }

        // ---- 购物袋回调（跳过初次组合，避免进入视图即误报） ----
        var cartSynced by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            state.syncCart(options.looks)
            snapshotFlow { state.cart }.drop(1).collect { options.onCartChange(it) }
        }
        // 衣橱名称 / 价格变化后静默刷新购物袋里的名称与单价（首次由上面的 effect 同步，不弹提示）
        LaunchedEffect(options.looks) {
            if (cartSynced) state.syncCart(options.looks)
            cartSynced = true
        }

        // ---- 键盘 ----
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }

        val clickWindowOpen: () -> Boolean = {
            !morphing && SystemClock.uptimeMillis() >= suppressClickUntil
        }

        val onNodeClick: (Int) -> Unit = { i ->
            if (clickWindowOpen()) {
                if (state.view == LookView.GRID) {
                    state.goTo(i)
                    state.openDetail(i)
                } else if (i == state.active) {
                    state.openDetail(i)
                } else {
                    val theta = RingMath.wrapPi((i - spring.position) * RingMath.TWO_PI / n)
                    val delta = theta / (RingMath.TWO_PI / n)
                    pushSpring(spring.position + delta)
                    state.active = i
                    options.onSelect(options.looks[i], i)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> {
                            state.goTo(state.active - 1)
                            pushSpring(spring.target - 1f)
                            state.userPaused = true
                            true
                        }
                        Key.DirectionRight -> {
                            state.goTo(state.active + 1)
                            pushSpring(spring.target + 1f)
                            state.userPaused = true
                            true
                        }
                        Key.MoveHome -> {
                            state.goTo(0)
                            pushSpring(0f)
                            true
                        }
                        Key.MoveEnd -> {
                            state.goTo(n - 1)
                            pushSpring((n - 1).toFloat())
                            true
                        }
                        Key.Escape -> {
                            when {
                                state.detail != null -> state.closeDetail()
                                state.panel -> state.closePanel()
                                state.cartOpen -> state.toggleCart()
                                else -> return@onPreviewKeyEvent false
                            }
                            true
                        }
                        Key.Enter, Key.Spacebar -> {
                            if (state.userPaused) {
                                state.resume()
                                true
                            } else false
                        }
                        else -> false
                    }
                }
                .ringWheel { dx ->
                    val now = SystemClock.uptimeMillis()
                    wheelAcc += dx
                    if (abs(wheelAcc) > 45f * density && now - lastWheelAt > 520L) {
                        val dir = if (wheelAcc > 0f) 1 else -1
                        wheelAcc = 0f
                        lastWheelAt = now
                        state.userPaused = true
                        state.goTo(state.active + dir)
                        pushSpring(spring.target + dir)
                    }
                }
                .ringDrag(
                    enabled = {
                        state.view == LookView.RING && state.detail == null &&
                            !state.panel && !state.cartOpen && !morphing
                    },
                    onDown = {
                        spring.stop()
                        state.userPaused = true
                        frameTick.intValue++
                    },
                    onDragStart = {
                        dragStartP = spring.position
                    },
                    onDragMove = { dx ->
                        val den = max(widthPx * 0.3f, (if (isMobile) 90f else 120f) * density)
                        spring.trackTo(dragStartP - dx / den)
                        frameTick.intValue++
                    },
                    onRelease = { totalDx, velocityX ->
                        val den = max(widthPx * 0.3f, (if (isMobile) 90f else 120f) * density)
                        val target = dragStartP - totalDx / den
                        val v = velocityX / 1000f // px/ms
                        val projected = target + (-v / den) * 160f
                        val snapped = if (isMobile) {
                            if (abs(totalDx) < 30f * density && abs(v) < 0.3f) {
                                dragStartP.roundToInt().toFloat()
                            } else {
                                (target.roundToInt() + (if (v > 0f) -1 else 1)).toFloat()
                            }
                        } else {
                            projected.roundToInt().toFloat()
                        }
                        val clamped = snapped.coerceIn(
                            dragStartP.roundToInt() - 2f,
                            dragStartP.roundToInt() + 2f,
                        )
                        pushSpring(clamped)
                        val newActive = ((clamped.roundToInt() % n) + n) % n
                        if (newActive != state.active) {
                            state.active = newActive
                            options.onSelect(options.looks[newActive], newActive)
                        }
                        suppressClickUntil = SystemClock.uptimeMillis() + Motion.CLICK_SUPPRESS_MS
                    },
                ),
        ) {
            // 场景区
            Box(Modifier.fillMaxSize()) {
                val chromeAlpha = androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (state.detail != null) 0f else 1f,
                    animationSpec = tween(300),
                    label = "chromeAlpha",
                ).value

                LookbookRingLayer(
                    options = options,
                    controller = state,
                    spring = spring,
                    frameTick = frameTick,
                    morphTs = morphTs,
                    captionTs = captionTs,
                    blurTs = blurTs,
                    detailT = detailT,
                    metrics = metrics,
                    widthPx = widthPx,
                    heightPx = sceneHeightPx,
                    density = density,
                    isMobile = isMobile,
                    fullReady = fullReady,
                    clickWindowOpen = clickWindowOpen,
                    onNodeClick = onNodeClick,
                )

                // 常驻控件（详情时整体淡出）：顶部索引 / 分段 / 播放，底部胶囊切换
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    LookbookTopControls(
                        controller = state,
                        onOpenIndex = { state.openPanel() },
                        onReplaceFigure = { options.onReplaceFigure(options.looks[state.active], state.active) },
                        onAddFigure = { options.onAddFigure() },
                        customFigure = options.looks[state.active].id in options.customLookIds ||
                            options.looks[state.active].id in options.addedLookIds,
                        // 陈列页全幅铺满，顶部控件避让左侧悬浮玻璃任务栏
                        modifier = Modifier.align(Alignment.TopStart).padding(start = Dimens.RailWidth),
                    )
                    if (state.detail == null) {
                        LookbookBottomBar(
                            options = options,
                            controller = state,
                            onPrev = {
                                state.goTo(state.active - 1)
                                pushSpring(spring.target - 1f)
                                state.userPaused = true
                            },
                            onNext = {
                                state.goTo(state.active + 1)
                                pushSpring(spring.target + 1f)
                                state.userPaused = true
                            },
                            onPieceClick = { piece ->
                                state.focusPieceId = piece.id
                                state.openDetail(state.active)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                        )
                    }
                }

                // 详情层
                if (state.detail != null) {
                    LookbookDetailOverlay(
                        options = options,
                        controller = state,
                        widthPx = widthPx,
                        heightPx = sceneHeightPx,
                        density = density,
                        isMobile = isMobile,
                        rows = rows,
                        onRowChange = { pieceId, rowState -> rows[pieceId] = rowState },
                        onAddPiece = { piece, size ->
                            val look = options.looks[state.active]
                            state.addToCart(
                                listOf(
                                    CartEntry(
                                        lookId = look.id,
                                        lookName = look.name,
                                        pieceId = piece.id,
                                        pieceName = piece.name,
                                        price = piece.price,
                                        size = size,
                                    )
                                )
                            )
                        },
                        onAddFullLook = { missing ->
                            val look = options.looks[state.active]
                            state.addToCart(
                                missing.map { piece ->
                                    CartEntry(
                                        lookId = look.id,
                                        lookName = look.name,
                                        pieceId = piece.id,
                                        pieceName = piece.name,
                                        price = piece.price,
                                        size = rows[piece.id]?.selectedSize
                                            ?: piece.sizesOrDefault().firstOrNull() ?: "均码",
                                    )
                                }
                            )
                        },
                        onClose = { state.closeDetail() },
                        isCustomFigure = state.detail?.let {
                            options.looks[it].id in options.customLookIds || options.looks[it].id in options.addedLookIds
                        } ?: false,
                        isAddedFigure = state.detail?.let { options.looks[it].id in options.addedLookIds } ?: false,
                        canResetFigure = state.detail?.let { options.looks[it].id in options.customLookIds } ?: false,
                        onReplaceFigure = { state.detail?.let { options.onReplaceFigure(options.looks[it], it) } },
                        onResetFigure = { state.detail?.let { options.onResetFigure(options.looks[it], it) } },
                        onDeleteFigure = { state.detail?.let { options.onDeleteFigure(options.looks[it], it) } },
                    )
                }

                // INDEX 抽屉
                IndexPanel(
                    options = options,
                    controller = state,
                    onClosed = { state.closePanel() },
                )

                // 购物袋清单：点击购物袋以外的任意区域关闭
                if (state.cartOpen) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.08f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { state.toggleCart() },
                            ),
                    )
                    CartPopover(
                        options = options,
                        controller = state,
                        onClose = { state.toggleCart() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 52.dp, end = 16.dp),
                    )
                }
            }
        }
    }
}
