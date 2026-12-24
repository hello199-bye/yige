package com.yige.tablet.ui.lookbook

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * 临界阻尼弹簧（k = 95, c = 2√95, m = 1），
 * 半隐式 Euler × 3 子步；dt 上限 0.034s（首帧 0.016）；静止阈值 5e-4。
 * p 不取整、不取模（可越过 0 / N−1）；target 也是连续值。
 * 字段为 Compose 状态：graphicsLayer 内读取时只触发 draw/layer 阶段。
 */
class CriticalSpring(initial: Float = 0f) {

    var position by mutableFloatStateOf(initial)
        private set

    var target by mutableFloatStateOf(initial)
        private set

    var velocity by mutableFloatStateOf(0f)
        private set

    var settled by mutableStateOf(true)
        private set

    private var lastFrameNanos: Long = 0L

    fun snapTo(value: Float) {
        position = value
        target = value
        velocity = 0f
        settled = true
        lastFrameNanos = 0L
    }

    /** 弹簧驱动到新目标 */
    fun glideTo(value: Float) {
        if (value == target && settled) return
        target = value
        settled = false
        lastFrameNanos = 0L
    }

    /** 拖拽跟手：无弹簧延迟 */
    fun trackTo(value: Float) {
        position = value
        target = value
        velocity = 0f
        settled = true
    }

    fun stop() {
        velocity = 0f
        settled = true
    }

    /** @return true 表示仍在运动 */
    fun step(nowNanos: Long): Boolean {
        if (settled) return false
        val dtRaw = if (lastFrameNanos == 0L) 0.016f else (nowNanos - lastFrameNanos) / 1_000_000_000f
        lastFrameNanos = nowNanos
        val dt = min(dtRaw, 0.034f)
        val k = 95f
        val c = 2f * sqrt(95f)
        val m = 1f
        val h = dt / 3f
        repeat(3) {
            val a = (-k * (position - target) - c * velocity) / m
            velocity += a * h
            position += velocity * h
        }
        if (abs(position - target) < 0.0005f && abs(velocity) < 0.0005f) {
            position = target
            velocity = 0f
            settled = true
            return false
        }
        return true
    }
}
