package com.yige.tablet.ui.lookbook

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.yige.tablet.ui.theme.Card
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.util.Formats
import kotlin.math.abs
import kotlin.math.roundToInt

/** 默认人体图是 assets 相对路径；自定义人体图是 files 目录的 file:// 绝对地址（带 ?v= 版本参数） */
private fun resolveLookImage(path: String): String =
    if (path.startsWith("file:") || path.startsWith("content:") || path.startsWith("http")) path
    else "file:///android_asset/$path"

/**
 * 环形 / GRID 层：9 个人物节点。
 * 几何全部写在 graphicsLayer lambda 中（只触发 draw/layer 阶段），
 * 每帧仅更新 layer 属性，不重组。
 */
@Composable
internal fun LookbookRingLayer(
    options: LookbookOptions,
    controller: LookbookController,
    spring: CriticalSpring,
    frameTick: State<Int>,
    morphTs: List<Animatable<Float, *>>,
    captionTs: List<Animatable<Float, *>>,
    blurTs: List<Animatable<Float, *>>,
    detailT: Animatable<Float, *>,
    metrics: RingMath.Metrics,
    widthPx: Float,
    heightPx: Float,
    density: Float,
    isMobile: Boolean,
    fullReady: MutableSet<Int>,
    clickWindowOpen: () -> Boolean,
    onNodeClick: (Int) -> Unit,
) {
    val n = options.looks.size
    val context = LocalContext.current
    var readyVersion by remember { mutableIntStateOf(0) }

    val nodeWDp = (metrics.nodeW / density).dp
    val nodeMDp = (metrics.M / density).dp

    // GRID 静态摆位（纯函数，随尺寸 / 数量变化重算）
    val gridPoses = remember(widthPx, heightPx, density, isMobile, n) {
        List(n) { i ->
            RingMath.gridPose(
                i = i, n = n, widthPx = widthPx, heightPx = heightPx,
                density = density, isMobile = isMobile, mPx = metrics.M,
                theta = RingMath.wrapPi((i - spring.position) * RingMath.TWO_PI / n),
            )
        }
    }
    // GRID 卡片矩形（与 gridPose 同源，供卡片背板与文字层使用）
    val gridCells = remember(widthPx, heightPx, density, isMobile, n) {
        RingMath.gridCells(n, widthPx, heightPx, density, isMobile)
    }

    // 每节点 zIndex 派生值：仅在取整结果变化时触发重组（morphTs / 尺寸 / 数量变化后重建，避免闭包引用旧列表）
    val zIndices = List(n) { i ->
        val holder = remember(i, n, morphTs, widthPx, heightPx, density, isMobile) {
            derivedStateOf {
                val ringZ = RingMath.ringPose(
                    i, spring.position, n, widthPx, heightPx, density, isMobile, metrics.B,
                ).zIndex
                val t = morphTs[i].value
                val blended = RingMath.lerp(ringZ, gridPoses[i].zIndex, t).roundToInt().toFloat()
                val detailIndex = controller.detail
                when (detailIndex) {
                    null -> blended
                    i -> 10_000f
                    else -> blended
                }
            }
        }
        holder
    }

    Box(Modifier.fillMaxSize()) {
        // GRID 卡片背板：白卡片 + 轻底影 + 当前选中描边；点卡片空白区域等同点人物
        Box(
            Modifier
                .fillMaxSize()
                .zIndex(-1f)
                .pointerInput(widthPx, heightPx, isMobile, n) {
                    detectTapGestures { pos ->
                        if (controller.view == LookView.GRID && controller.detail == null && clickWindowOpen()) {
                            val idx = gridCells.indexOfFirst { c ->
                                pos.x >= c.x && pos.x <= c.x + c.w && pos.y >= c.y && pos.y <= c.y + c.h
                            }
                            if (idx >= 0) onNodeClick(idx)
                        }
                    }
                }
                .drawBehind {
                    val radius = CornerRadius(18.dp.toPx())
                    // 打开单人详情时卡片整体淡出，只留人物与详情面板
                    val detailFactor = if (controller.detail != null) 0f else 1f
                    for (i in gridCells.indices) {
                        val a = morphTs[i].value * detailFactor
                        if (a <= 0.001f) continue
                        val c = gridCells[i]
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.05f),
                            topLeft = Offset(c.x, c.y + 2.dp.toPx()),
                            size = Size(c.w, c.h),
                            cornerRadius = radius,
                            alpha = a,
                        )
                        drawRoundRect(
                            color = Card,
                            topLeft = Offset(c.x, c.y),
                            size = Size(c.w, c.h),
                            cornerRadius = radius,
                            alpha = a,
                        )
                        if (controller.active == i) {
                            drawRoundRect(
                                color = Ink,
                                topLeft = Offset(c.x, c.y),
                                size = Size(c.w, c.h),
                                cornerRadius = radius,
                                style = Stroke(width = 1.5.dp.toPx()),
                                alpha = a,
                            )
                        }
                    }
                },
        )
        options.looks.forEachIndexed { i, look ->
            val theta = RingMath.wrapPi((i - spring.position) * RingMath.TWO_PI / n)
            val u = abs(theta) / (RingMath.TWO_PI / n)
            val lookFull = u <= 1.05f || fullReady.contains(i) || readyVersion < 0
            val isActive = controller.active == i
            val dimmed = controller.detail != null && controller.detail != i

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(zIndices[i].value)
                    .width(nodeWDp)
                    .height(nodeMDp)
                    .graphicsLayer {
                        @Suppress("UNUSED_EXPRESSION")
                        frameTick.value
                        val ringPose = RingMath.ringPose(
                            i, spring.position, n, widthPx, heightPx, density, isMobile, metrics.B,
                        )
                        val grid = gridPoses[i]
                        val t = morphTs[i].value
                        val x = RingMath.lerp(ringPose.x, grid.x, t)
                        val y = RingMath.lerp(ringPose.y, grid.y, t)
                        val s = RingMath.lerp(ringPose.scale, grid.scale, t)
                        translationX = x - metrics.nodeW / 2f
                        translationY = y - metrics.M
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        alpha = if (dimmed) 0f else 1f
                        // 环形离焦模糊：blur dp → RenderEffect（API 31+），GRID 时过渡到 0。
                        // 详情节点必须清掉模糊：RenderEffect 的离屏缓冲按节点自身尺寸裁切，
                        // 而详情 FLIP 会把人物平移到节点边界之外，残留模糊会导致人物整块被裁掉（被遮挡）
                        if (android.os.Build.VERSION.SDK_INT >= 31) {
                            val inDetailNode = controller.detail == i
                            val blurDp = if (inDetailNode) 0f else ringPose.blurDp * (1f - blurTs[i].value)
                            renderEffect = if (blurDp > 0.05f) {
                                androidx.compose.ui.graphics.BlurEffect(
                                    blurDp * density * 0.6f,
                                    blurDp * density * 0.6f,
                                    androidx.compose.ui.graphics.TileMode.Decal,
                                )
                            } else {
                                null
                            }
                        }
                    }
                    .then(
                        if (dimmed) {
                            Modifier
                        } else {
                            Modifier
                                .focusable()
                                .onKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) {
                                        false
                                    } else {
                                        when (event.key) {
                                            Key.Enter, Key.Spacebar -> {
                                                onNodeClick(i); true
                                            }
                                            Key.DirectionLeft -> {
                                                controller.prev(); true
                                            }
                                            Key.DirectionRight -> {
                                                controller.next(); true
                                            }
                                            else -> false
                                        }
                                    }
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "${look.name}，第 ${i + 1} 套，共 $n 套"
                                    stateDescription = if (isActive) "当前" else ""
                                }
                                .clickable(interactionSource = null, indication = null) {
                                    if (clickWindowOpen()) onNodeClick(i)
                                }
                        }
                    )
            ) {
                // 节点内部图层：详情 FLIP 的 transform-origin = (0, 1)
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            @Suppress("UNUSED_EXPRESSION")
                            frameTick.value
                            transformOrigin = TransformOrigin(0f, 1f)
                            if (controller.detail != null && controller.detail == i) {
                                val t = detailT.value
                                val base = if (controller.view == LookView.RING) {
                                    RingMath.ringPose(
                                        i, spring.position, n, widthPx, heightPx, density, isMobile, metrics.B,
                                    )
                                } else {
                                    val g = gridPoses[i]
                                    RingMath.RingPose(0f, 0f, 0f, 0f, g.scale, g.x, g.y, 0f, 0f)
                                }
                                val stage = RingMath.stageRect(widthPx, heightPx, density, isMobile)
                                val baseLeft = base.x - metrics.nodeW * base.scale / 2f
                                val baseBottom = base.y
                                val k = stage.h / (metrics.M * base.scale)
                                val dx = (stage.x - baseLeft) / base.scale
                                val dy = ((stage.y + stage.h) - baseBottom) / base.scale
                                translationX = dx * t
                                translationY = dy * t
                                scaleX = 1f + (k - 1f) * t
                                scaleY = 1f + (k - 1f) * t
                            }
                        }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(resolveLookImage(if (lookFull) look.image else (look.thumbnail ?: look.image)))
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        onSuccess = {
                            if (fullReady.add(i)) readyVersion++
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                // 接地阴影（.lb-shadow：径向黑 → 透明）；单人陈列时脚下保留更柔和的椭圆阴影
                                val inDetail = controller.detail == i
                                val shadowW = size.width * (if (inDetail) 0.62f else 0.54f)
                                val shadowH = (if (inDetail) 16.dp else 12.dp).toPx()
                                val center = Offset(size.width / 2f, size.height - shadowH / 2f + 2.dp.toPx())
                                val alpha = if (inDetail) 0.20f else 0.26f
                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.Black.copy(alpha = alpha), Color.Transparent),
                                        center = center,
                                        radius = shadowW / 2f,
                                    ),
                                    topLeft = Offset(center.x - shadowW / 2f, center.y - shadowH / 2f),
                                    size = Size(shadowW, shadowH),
                                )
                            },
                    )
                }

            }
        }

        // GRID 卡片文字：名称 + 件数/整套价，固定卡片底部（不随人物缩放），由 captionTs 驱动淡入
        val captionDp = RingMath.gridCaptionDp(isMobile)
        options.looks.forEachIndexed { i, look ->
            val cell = gridCells[i]
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(9000f)
                    .offset { IntOffset(cell.x.roundToInt(), (cell.y + cell.h - captionDp * density).roundToInt()) }
                    .width((cell.w / density).dp)
                    .height(captionDp.dp)
                    .graphicsLayer {
                        alpha = captionTs[i].value * (if (controller.detail != null) 0f else 1f)
                    }
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = look.name,
                    fontFamily = YigeSans,
                    fontSize = if (isMobile) 12.sp else 14.sp,
                    fontWeight = FontWeight.W600,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (look.pieces.isEmpty()) "自建人物"
                    else "${look.pieces.size} 件 · ${Formats.price(options.currency, look.pieces.sumOf { it.price })}",
                    style = com.yige.tablet.ui.theme.NumberStyle.copy(fontSize = 11.sp, lineHeight = 14.sp, color = Ink3),
                    maxLines = 1,
                )
            }
        }
    }
}
