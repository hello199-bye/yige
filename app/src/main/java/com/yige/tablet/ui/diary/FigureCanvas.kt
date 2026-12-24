package com.yige.tablet.ui.diary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.ui.components.YigeIcon
import com.yige.tablet.ui.icons.YigeIcons
import com.yige.tablet.ui.theme.Ink3
import com.yige.tablet.ui.theme.InnerShape
import com.yige.tablet.ui.theme.Motion
import com.yige.tablet.ui.theme.YigeSans
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 人物预览区：浅灰底、圆角 10；不放大图占满屏幕。
 * - 未生成 360° 形象：横向拖动 ±55° rotateY，松手 500ms 回弹。
 * - 已生成 360° 形象：横向拖动连续旋转一整圈（无角度限制、无回弹，松手带惯性），
 *   按偏航角选取 12 帧视角并做 3D 透视；右下角提示「360° 拖动旋转」。
 */
@Composable
fun FigurePreview(
    outfit: OutfitWithItems,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    frames: List<String> = emptyList(),
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val is360 = frames.isNotEmpty()

    // 静态模式：±55° 回弹
    var staticAngle by remember(outfit.id) { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val rebound = remember { Animatable(0f) }
    val staticDisplayAngle = if (dragging) staticAngle else rebound.value

    // 360° 模式：累计偏航角 + 松手惯性
    var spinRaw by remember(outfit.id) { mutableFloatStateOf(0f) }
    var yaw by remember(outfit.id) { mutableFloatStateOf(0f) }
    val spinAnim = remember { Animatable(0f) }

    fun releaseStatic() {
        dragging = false
        scope.launch {
            rebound.snapTo(staticAngle)
            rebound.animateTo(0f, tween(Motion.ROTATE_REBOUND_MS, easing = Motion.RotateRebound))
        }
    }

    val imagePath = if (is360) frames[Figure360.frameIndex(yaw, frames.size)] else outfit.outfit.figureImage
    val pose = if (is360) Figure360.pose(yaw) else null

    Box(
        modifier = modifier
            .clip(InnerShape)
            .background(backgroundColor)
            .pointerInput(outfit.id, is360) {
                if (is360) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            scope.launch { spinAnim.stop() }
                            tracker.resetTracking()
                        },
                        onDragEnd = {
                            val degPerSec = tracker.calculateVelocity().x / density.density * Figure360.DEG_PER_DP
                            if (abs(degPerSec) > 30f) {
                                scope.launch {
                                    spinAnim.snapTo(spinRaw)
                                    spinAnim.animateDecay(
                                        initialVelocity = degPerSec,
                                        animationSpec = exponentialDecay(frictionMultiplier = 1.8f, absVelocityThreshold = 2f),
                                    ) {
                                        spinRaw = value
                                        yaw = Figure360.wrap(value)
                                    }
                                }
                            }
                        },
                        onDragCancel = { scope.launch { spinAnim.stop() } },
                    ) { change, drag ->
                        spinRaw += drag / density.density * Figure360.DEG_PER_DP
                        yaw = Figure360.wrap(spinRaw)
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                    }
                } else {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            scope.launch { rebound.stop() }
                        },
                        onDragEnd = { releaseStatic() },
                        onDragCancel = { releaseStatic() },
                    ) { change, drag ->
                        staticAngle = (staticAngle + drag.x * 0.45f).coerceIn(-55f, 55f)
                        change.consume()
                    }
                }
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(figureModel(imagePath))
                .build(),
            contentDescription = "${outfit.outfit.label} 的人物",
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .graphicsLayer {
                    cameraDistance = 12f * density.density
                    if (pose != null) {
                        rotationY = pose.rotationY
                        scaleX = if (pose.mirrored) -1f else 1f
                    } else {
                        rotationY = staticDisplayAngle
                        val scale = 1f - abs(staticDisplayAngle) / 900f
                        scaleX = scale
                        scaleY = scale
                    }
                },
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YigeIcon(YigeIcons.Rotate, tint = Ink3, size = 12.dp)
            Spacer(Modifier.width(4.dp))
            Text(
                if (is360) "360° · 左右拖动旋转" else "拖动旋转",
                style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3),
            )
        }
    }
}

private fun figureModel(path: String): String = when {
    path.startsWith("file:") || path.startsWith("content:") || path.startsWith("http") -> path
    path.startsWith("/") -> "file://$path"
    else -> "file:///android_asset/$path"
}
