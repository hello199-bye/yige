package com.yige.tablet.data.cutout

import kotlin.math.max

/**
 * 半身照 → 全身扩图的构图（纯计算，便于单元测试）。
 *
 * 外部 AI 会按照片里上半身的比例继续画下半身，所以"照片放多大"直接决定成品身材比例：
 * 照片占位过大时下半身画不进画布，成品就会头大身短。这里按人像剪影宽高比估算
 * 已露出约几个头高，反推全身高度，让"头顶 → 脚底"落在画布 4% → 90% 的区间内。
 */
object OutpaintLayout {

    const val OUT_W = 1024
    const val OUT_H = 1536

    /** 成年人全身 ≈ 7.5 个头高 */
    const val HEADS_FULL = 7.5f

    /** 头顶离画布上边缘的比例 */
    const val TOP_RATIO = 0.04f

    /** 推测的全身高度占画布比例，给脚底留出余量避免出画 */
    const val FULL_RATIO = 0.86f

    private const val MAX_WIDTH_RATIO = 0.86f

    /** 原图中的人像包围盒（原图像素坐标） */
    data class Subject(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val imageW: Int,
        val imageH: Int,
    )

    /** 整张照片贴到画布上的位置（画布像素坐标，可能超出画布，绘制时自动裁剪） */
    data class Placement(
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float,
        /** 人像可见部分在画布上的高度（像素） */
        val visibleHeight: Float,
        /** 估算的照片里已露出几个头高 */
        val heads: Float,
    )

    /** 剪影越"矮宽"说明露出的身体越少：站姿人像宽高比 ≈ 已露出头数 / 肩宽头数 */
    fun estimateHeads(width: Int, height: Int): Float {
        val aspect = height.toFloat() / max(1, width)
        return (2.15f * aspect).coerceIn(1.8f, 6.8f)
    }

    fun plan(subject: Subject): Placement {
        val heads = estimateHeads(subject.width, subject.height)
        var visibleH = OUT_H * FULL_RATIO * heads / HEADS_FULL
        val maxVisibleW = OUT_W * MAX_WIDTH_RATIO
        if (visibleH * subject.width / max(1, subject.height) > maxVisibleW) {
            visibleH = maxVisibleW * subject.height / subject.width
        }
        val scale = visibleH / max(1, subject.height)
        val cx = subject.left + subject.width / 2f
        return Placement(
            left = OUT_W / 2f - cx * scale,
            top = OUT_H * TOP_RATIO - subject.top * scale,
            width = subject.imageW * scale,
            height = subject.imageH * scale,
            visibleHeight = subject.height * scale,
            heads = heads,
        )
    }
}
