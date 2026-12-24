package com.yige.tablet.ui.diary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
 * 人物预览区：浅灰底、圆角 10；横向拖动 ±55° rotateY，松手 500ms 回弹。
 * 右下角一行小字提示「拖动旋转」，不放大图占满屏幕。
 */
@Composable
fun FigurePreview(
    outfit: OutfitWithItems,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    var angle by remember(outfit.id) { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val rebound = remember { Animatable(0f) }
    val displayAngle = if (dragging) angle else rebound.value

    fun release() {
        dragging = false
        scope.launch {
            rebound.snapTo(angle)
            rebound.animateTo(0f, tween(Motion.ROTATE_REBOUND_MS, easing = Motion.RotateRebound))
        }
    }

    Box(
        modifier = modifier
            .clip(InnerShape)
            .background(backgroundColor)
            .pointerInput(outfit.id) {
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        scope.launch { rebound.stop() }
                    },
                    onDragEnd = { release() },
                    onDragCancel = { release() },
                ) { change, drag ->
                    angle = (angle + drag.x * 0.45f).coerceIn(-55f, 55f)
                    change.consume()
                }
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data("file:///android_asset/${outfit.outfit.figureImage}")
                .build(),
            contentDescription = "${outfit.outfit.label} 的人物",
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .graphicsLayer {
                    rotationY = displayAngle
                    cameraDistance = 12f * density
                    val scale = 1f - abs(displayAngle) / 900f
                    scaleX = scale
                    scaleY = scale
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
            Text("拖动旋转", style = TextStyle(fontFamily = YigeSans, fontSize = 11.sp, color = Ink3))
        }
    }
}
