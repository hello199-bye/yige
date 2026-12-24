package com.yige.tablet.ui.diary

import kotlinx.serialization.json.Json

/** 360° 形象渲染姿态：rotationY 倾角 + 是否水平镜像（背面） */
data class FigurePose(val rotationY: Float, val mirrored: Boolean)

/** 「生成 360° 立体形象」：12 帧视角与偏航角换算 */
object Figure360 {
    const val FRAME_COUNT = 12
    const val FRAME_STEP_DEG = 360f / FRAME_COUNT
    /** 每 dp 水平拖动对应的旋转角度：拖动约 360dp 转一整圈 */
    const val DEG_PER_DP = 1f
    /** 伪 3D 最大倾角：接近正侧面时停在 ±68°，避免人物被压成一条线或完全消失 */
    const val MAX_TILT_DEG = 68f

    private val json = Json { ignoreUnknownKeys = true }

    fun parseFrames(framesJson: String?): List<String> {
        val raw = framesJson?.takeIf { it.isNotBlank() } ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
            .filter { it.isNotBlank() }
    }

    /** 归一化到 [0, 360) */
    fun wrap(angle: Float): Float {
        val m = angle % 360f
        return if (m < 0f) m + 360f else m
    }

    /** 当前偏航角对应的帧下标：每帧覆盖 ±15° */
    fun frameIndex(yaw: Float, frameCount: Int = FRAME_COUNT): Int {
        if (frameCount <= 1) return 0
        val step = 360f / frameCount
        return ((wrap(yaw + step / 2f)) / step).toInt() % frameCount
    }

    /**
     * 偏航角（0–360）→ 伪 3D 姿态：正面两侧倾斜到 ±MAX_TILT_DEG，
     * 背面（90–270）用水平镜像 + 反向倾斜表示，整圈连续且人物始终可见。
     */
    fun pose(yaw: Float, maxTilt: Float = MAX_TILT_DEG): FigurePose {
        val a = wrap(yaw)
        return when {
            a < 90f -> FigurePose(maxTilt * a / 90f, mirrored = false)
            a < 270f -> FigurePose(maxTilt * (a - 180f) / 90f, mirrored = true)
            else -> FigurePose(-maxTilt * (360f - a) / 90f, mirrored = false)
        }
    }
}
