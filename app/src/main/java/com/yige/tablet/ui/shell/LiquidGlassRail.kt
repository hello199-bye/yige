package com.yige.tablet.ui.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.koaidev.backdrop.Backdrop
import com.koaidev.backdrop.backdrops.layerBackdrop
import com.koaidev.backdrop.backdrops.rememberCombinedBackdrop
import com.koaidev.backdrop.backdrops.rememberLayerBackdrop
import com.koaidev.backdrop.drawBackdrop
import com.koaidev.backdrop.effects.blur
import com.koaidev.backdrop.effects.lens
import com.koaidev.backdrop.effects.vibrancy
import com.koaidev.backdrop.highlight.Highlight
import com.koaidev.backdrop.shadow.InnerShadow
import com.koaidev.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.yige.tablet.ui.components.IconButton
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.Dimens
import com.yige.tablet.ui.theme.FillGray
import com.yige.tablet.ui.theme.Ink
import com.yige.tablet.ui.theme.Ink2
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.YigeSans
import com.yige.tablet.ui.theme.isYigeDark
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 左侧液态玻璃任务栏尺寸。
 * 对照演示版底栏参数：栏宽 62（原栏高 62）、外边距 21、内容内边距 4、按压透镜按 78/56 放大。
 */
internal object RailGlassSpec {
    val CapsuleWidth = 62.dp
    val Margin = 21.dp
    val ContentPadding = 4.dp
    val TabHeight = 58.dp
    const val PressedScale = 78f / 56f
    const val PressedContentScale = 1.2f
}

private val RailContainerColor: Color
    get() = if (isYigeDark) Color(0xFF1C2421).copy(alpha = 0.62f) else Color(0xFFFAFAFA).copy(alpha = 0.5f)
private val RailIndicatorColor: Color
    get() = if (isYigeDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
private val RailAccent: Color
    get() = Ink

/**
 * 液态玻璃左侧任务栏（Kyant backdrop 垂直版）：
 * - 胶囊玻璃面：vibrancy + blur + lens 折射页面内容
 * - 选中透镜：按压升起放大（带色散 / 高光 / 阴影 / 内阴影），可上下拖动，松手吸附最近一项
 * - 入口仍为 YigeView 四项 + 设置 + 头像，图标沿用项目 YigeIcons
 */
@Composable
internal fun YigeRail(
    current: YigeView,
    onSelect: (YigeView) -> Unit,
    onSettings: () -> Unit,
    nickname: String,
    avatarFile: java.io.File?,
    onAvatarClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val tabs = YigeView.entries
    val selectedIndex = tabs.indexOf(current).coerceAtLeast(0)
    val lastIndex = tabs.lastIndex
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val tabHeightPx = with(density) { RailGlassSpec.TabHeight.toPx() }
    val trackHeightPx = tabHeightPx * tabs.size

    val indicatorPos = remember { Animatable(selectedIndex.toFloat()) }
    val press = remember { Animatable(0f) }
    val panelShift = remember { Animatable(0f) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selectedIndex)

    // 外部切换（如顶栏搜索跳到衣橱）时，透镜滑到新位置
    LaunchedEffect(selectedIndex) {
        indicatorPos.animateTo(selectedIndex.toFloat(), spring(dampingRatio = 0.72f, stiffness = 380f))
    }

    fun snapToNearest() {
        val target = indicatorPos.value.roundToInt().coerceIn(0, lastIndex)
        if (target != currentSelected) {
            currentOnSelect(tabs[target])
        } else {
            scope.launch {
                indicatorPos.animateTo(target.toFloat(), spring(dampingRatio = 0.72f, stiffness = 380f))
            }
        }
        scope.launch {
            dragVelocity = 0f
            panelShift.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 300f))
        }
    }

    val tabsBackdrop = rememberLayerBackdrop()

    Box(
        modifier = modifier
            // 拖动时整个胶囊沿纵向轻微顺移，松手回弹
            .graphicsLayer {
                val fraction = (panelShift.value / trackHeightPx).coerceIn(-1f, 1f)
                translationY = 4.dp.toPx() * sign(fraction) * EaseOut.transform(abs(fraction))
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(8.dp.toPx())
                    // attach 时 effectScope.size 还是 Unspecified，此时 lens 取形状圆角会崩溃；首帧 draw 后会自动重算
                    if (size.isSpecified) lens(24.dp.toPx(), 24.dp.toPx())
                },
                onDrawSurface = { drawRect(RailContainerColor) },
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(RailGlassSpec.ContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            RailBrand()
            Spacer(Modifier.height(9.dp))
            Box(Modifier.width(22.dp).height(1.dp).background(Ink.copy(alpha = 0.10f)))
            Spacer(Modifier.height(8.dp))

            // 标签区：主列 + 隐藏着色副本（透镜折射源）+ 透镜指示器
            Box(Modifier.fillMaxWidth().height(RailGlassSpec.TabHeight * tabs.size)) {
                // 1) 主标签列：正常显示，点击切换
                Column(Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == selectedIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(RailGlassSpec.TabHeight)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                ) { currentOnSelect(tab) },
                            contentAlignment = Alignment.Center,
                        ) {
                            RailTabContent(tab = tab, selected = selected)
                        }
                    }
                }

                // 2) 隐藏副本：alpha 0 但绘制进 tabsBackdrop，染色后成为透镜里看到的内容
                Box(
                    modifier = Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = press.value
                                vibrancy()
                                blur(8.dp.toPx())
                                if (size.isSpecified) lens(24.dp.toPx() * progress, 24.dp.toPx() * progress)
                            },
                            highlight = { Highlight.Default.copy(alpha = press.value) },
                            onDrawSurface = { drawRect(RailContainerColor) },
                        )
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(RailAccent, blendMode = BlendMode.SrcIn)
                        },
                ) {
                    Column(Modifier.fillMaxSize()) {
                        tabs.forEach { tab ->
                            Box(
                                modifier = Modifier.fillMaxWidth().height(RailGlassSpec.TabHeight),
                                contentAlignment = Alignment.Center,
                            ) {
                                RailTabContent(
                                    tab = tab,
                                    selected = true,
                                    modifier = Modifier.graphicsLayer {
                                        val s = lerp(1f, RailGlassSpec.PressedContentScale, press.value)
                                        scaleX = s
                                        scaleY = s
                                    },
                                )
                            }
                        }
                    }
                }

                // 3) 透镜指示器：压在选中项上，按压升起可拖动，松手吸附
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = indicatorPos.value * tabHeightPx }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                scope.launch {
                                    press.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 700f))
                                }
                                // 拖动时事件会被拖动识别器 consume，这里只等所有手指抬起/取消，不吃事件
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) break
                                }
                                scope.launch {
                                    press.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f))
                                }
                            }
                        }
                        .pointerInput(tabs.size) {
                            val tracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (indicatorPos.value + dragAmount.y / tabHeightPx)
                                        .coerceIn(0f, lastIndex.toFloat())
                                    scope.launch { indicatorPos.snapTo(next) }
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    dragVelocity = tracker.calculateVelocity().y
                                    scope.launch {
                                        panelShift.snapTo(
                                            (panelShift.value + dragAmount.y).coerceIn(-trackHeightPx, trackHeightPx)
                                        )
                                    }
                                },
                                onDragEnd = { snapToNearest() },
                                onDragCancel = { snapToNearest() },
                            )
                        }
                        .drawBackdrop(
                            backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                            shape = { Capsule() },
                            effects = {
                                val progress = press.value
                                if (size.isSpecified) {
                                    lens(
                                        10.dp.toPx() * progress,
                                        14.dp.toPx() * progress,
                                        chromaticAberration = true,
                                    )
                                }
                            },
                            highlight = {
                                val progress = press.value
                                Highlight.Default.copy(alpha = progress)
                            },
                            shadow = {
                                val progress = press.value
                                Shadow(alpha = progress)
                            },
                            innerShadow = {
                                val progress = press.value
                                InnerShadow(radius = 8.dp * progress, alpha = progress)
                            },
                            layerBlock = {
                                val progress = press.value
                                val scale = lerp(1f, RailGlassSpec.PressedScale, progress)
                                scaleX = scale
                                scaleY = scale
                                // 拖动速度带来的轻微拉伸
                                val v = dragVelocity / tabHeightPx / 10f
                                scaleY /= 1f - (v * 0.75f).coerceIn(-0.2f, 0.2f)
                                scaleX *= 1f - (v * 0.25f).coerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = press.value
                                drawRect(RailIndicatorColor, alpha = 1f - progress)
                                drawRect(
                                    if (isYigeDark) Color.White.copy(alpha = 0.05f * progress)
                                    else Color.Black.copy(alpha = 0.03f * progress),
                                )
                            },
                        )
                        .fillMaxWidth()
                        .height(RailGlassSpec.TabHeight),
                )
            }

            Spacer(Modifier.weight(1f))

            IconButton(YigeIcons.Settings, onClick = onSettings, contentDescription = "设置", tint = Ink2)

            Spacer(Modifier.height(10.dp))
            // 个人资料入口：点击更换头像与昵称
            Box(
                modifier = Modifier
                    .size(Dimens.AvatarSize)
                    .clip(CircleShape)
                    .background(FillGray)
                    .clickable(role = Role.Button, onClick = onAvatarClick)
                    .semantics { contentDescription = "编辑头像和昵称" },
                contentAlignment = Alignment.Center,
            ) {
                if (avatarFile != null) {
                    AsyncImage(
                        model = avatarFile,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        com.yige.tablet.data.profile.AvatarStore.initials(nickname),
                        style = TextStyle(fontFamily = YigeSans, fontSize = 12.sp, fontWeight = FontWeight.W600, color = Ink),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RailBrand() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        "衣格".forEach { c ->
            Text(
                c.toString(),
                style = TextStyle(
                    fontFamily = YigeSans,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.W600,
                    color = Ink,
                ),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "二〇二六",
            style = TextStyle(
                fontFamily = YigeSans,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.12.em,
                color = Ink3,
            ),
        )
    }
}

@Composable
private fun RailTabContent(
    tab: YigeView,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = if (selected) Ink else Ink2
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        com.yige.tablet.ui.components.YigeIcon(
            icon = tab.icon(),
            size = 20.dp,
            tint = color,
            contentDescription = tab.label,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            tab.label,
            style = TextStyle(
                fontFamily = YigeSans,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.W600 else FontWeight.W500,
                color = color,
            ),
        )
    }
}
