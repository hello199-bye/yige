package com.yige.tablet.ui.lookbook

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp

/**
 * 环形拖拽 / 滚轮输入。
 * 捕获判据：|dx| > 8dp 且 |dx| > |dy| × 1.2 → 横向拖拽；
 * |dy| > 10dp 且 |dy| > |dx| → 放行（页面可滚动）；否则继续等待。
 */
internal fun Modifier.ringDrag(
    enabled: () -> Boolean,
    onDown: (x: Float) -> Unit,
    onDragStart: () -> Unit,
    onDragMove: (cumulativeDx: Float) -> Unit,
    onRelease: (totalDx: Float, velocityX: Float) -> Unit,
): Modifier = pointerInput(Unit) {
    val touchSlopX = 8.dp.toPx()
    val touchSlopY = 10.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!enabled()) return@awaitEachGesture
        val startX = down.position.x
        var lastX = startX
        var captured = false
        var abandoned = false
        val tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        onDown(startX)

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val dx = change.position.x - startX
            val dy = change.position.y - down.position.y
            if (!captured && !abandoned) {
                if (kotlin.math.abs(dx) > touchSlopX && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f) {
                    captured = true
                    onDragStart()
                } else if (kotlin.math.abs(dy) > touchSlopY && kotlin.math.abs(dy) > kotlin.math.abs(dx)) {
                    abandoned = true
                }
            }
            if (captured) {
                onDragMove(dx)
                change.consume()
            }
            lastX = change.position.x
            tracker.addPosition(change.uptimeMillis, change.position)
        }
        if (captured) {
            val velocity = tracker.calculateVelocity().x
            onRelease(lastX - startX, velocity)
        }
    }
}

/** 滚轮：仅处理 |Δy| ≤ |Δx| 且 Δx ≠ 0 的横向滚动 */
internal fun Modifier.ringWheel(onWheelX: (Float) -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Scroll) {
                val change = event.changes.firstOrNull() ?: continue
                val dx = change.scrollDelta.x
                val dy = change.scrollDelta.y
                if (kotlin.math.abs(dy) <= kotlin.math.abs(dx) && dx != 0f) {
                    onWheelX(dx)
                    change.consume()
                }
            }
        }
    }
}
