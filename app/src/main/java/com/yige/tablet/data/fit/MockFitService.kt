package com.yige.tablet.data.fit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import com.yige.tablet.data.cutout.LookFigureStore
import com.yige.tablet.data.cutout.PersonCutout
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.repo.OutfitWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * 默认实现（BuildConfig.FIT_BACKEND = "mock"）：端侧本地换装。
 *
 * 1. MODNet 抠出用户照片中的人像蒙版；逐行用两侧背景色插值补全人像区域（墙面 / 地面类背景最自然），再轻度模糊；
 * 2. 取与所选搭配对应的陈列模特图（优先使用用户在陈列页替换的自定义人体图），
 *    按用户人像的包围盒（高度 / 中心 / 脚底）等比贴合叠放；
 * 3. 输出合成结果到 filesDir/results/。
 */
class MockFitService(private val context: Context) : FitService {

    companion object {
        const val STAGE_DELAY_MS = 650L
        val STAGE_TEXTS = listOf(
            "解析人体与姿态…",
            "分割并替换衣物…",
            "匹配原始场景与光线…",
            "输出高清结果…",
        )

        /** 搭配 → 陈列造型：a 开工日 = look-1，b 见朋友 = look-3，c 通勤 = look-2 */
        fun lookIdFor(baseOutfit: OutfitWithItems): String {
            val ids = baseOutfit.items.map { it.id }.toSet()
            return when {
                "cardigan" in ids -> "look-1"
                "skirt" in ids -> "look-3"
                "cargo" in ids -> "look-2"
                else -> "look-1"
            }
        }
    }

    override suspend fun generate(
        photo: Uri,
        baseOutfit: OutfitWithItems,
        items: List<ItemEntity>,
        onStage: (Int) -> Unit,
    ): Result<Uri> = withContext(Dispatchers.Default) {
        runCatching {
            onStage(0)
            delay(STAGE_DELAY_MS)

            val source = PersonCutout.decode(context, photo) ?: error("无法读取所选照片")
            try {
                val matte = PersonCutout.matte(context, source)
                    ?: error("未识别到全身人像，请换一张正面站立的全身照")

                onStage(1)
                delay(STAGE_DELAY_MS)
                onStage(2)
                delay(STAGE_DELAY_MS)

                val look = loadOutfitLook(baseOutfit)
                val result = compose(source, matte, look)

                onStage(3)
                delay(STAGE_DELAY_MS)

                val dir = File(context.filesDir, "results").apply { mkdirs() }
                val out = File(dir, "fit-${UUID.randomUUID()}.png")
                out.outputStream().use { stream ->
                    check(result.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "结果写入失败" }
                }
                result.recycle()
                Uri.fromFile(out)
            } finally {
                source.recycle()
            }
        }
    }

    /** 读取搭配对应的陈列模特图（1161×2031 透明画布），自定义人体图优先 */
    private fun loadOutfitLook(baseOutfit: OutfitWithItems): Bitmap {
        val id = lookIdFor(baseOutfit)
        val custom = LookFigureStore.fullFile(context, id)
        val stream = if (custom.exists()) custom.inputStream() else context.assets.open("looks/$id.png")
        return stream.use { BitmapFactory.decodeStream(it) } ?: error("缺少搭配人物图 $id")
    }

    private fun compose(src: Bitmap, matte: PersonCutout.SourceMatte, look: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val srcPx = IntArray(w * h)
        src.getPixels(srcPx, 0, w, 0, 0, w, h)

        // 蒙版外扩 5px，把人物边缘光晕 / 接触阴影一并纳入擦除范围
        val erase = dilateAlpha(matte.alpha, w, h, 5)

        // 1) 人像 bbox + 逐行用两侧背景色线性插值填补人像区域
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        val fillPx = srcPx.copyOf()
        for (y in 0 until h) {
            val row = y * w
            var lx = -1
            var rx = -1
            for (x in 0 until w) {
                if (erase[row + x] > 24) {
                    if (lx < 0) lx = x
                    rx = x
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
            if (lx < 0) continue
            val left = if (lx > 0) srcPx[row + lx - 1] else srcPx[row + rx.coerceAtMost(w - 1)]
            val right = if (rx < w - 1) srcPx[row + rx + 1] else left
            val span = rx - lx + 1
            for (x in lx..rx) {
                val t = (x - lx + 1).toFloat() / (span + 1)
                fillPx[row + x] = blend(left, right, t)
            }
        }

        // 2) 填补后的背景轻度模糊，抹平插值条纹
        val fillBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        fillBmp.setPixels(fillPx, 0, w, 0, 0, w, h)
        val smallW = max(1, w / 9)
        val smallH = max(1, h / 9)
        val small = Bitmap.createScaledBitmap(fillBmp, smallW, smallH, true)
        val smoothed = Bitmap.createScaledBitmap(small, w, h, true)
        fillBmp.recycle()
        small.recycle()
        val bgPx = IntArray(w * h)
        smoothed.getPixels(bgPx, 0, w, 0, 0, w, h)
        smoothed.recycle()

        // 3) 按外扩后的蒙版把原人像区域过渡到补全后的背景
        val outPx = IntArray(w * h)
        for (i in srcPx.indices) {
            val t = (erase[i] * 1.6f).coerceAtMost(255f) / 255f
            outPx[i] = blend(srcPx[i], bgPx[i], t)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)

        // 4) 陈列模特图里的人像 bbox
        val lookPx = IntArray(look.width * look.height)
        look.getPixels(lookPx, 0, look.width, 0, 0, look.width, look.height)
        var lx0 = look.width
        var ly0 = look.height
        var lx1 = -1
        var ly1 = -1
        for (y in 0 until look.height) {
            val row = y * look.width
            for (x in 0 until look.width) {
                if ((lookPx[row + x] ushr 24) > 24) {
                    if (x < lx0) lx0 = x
                    if (x > lx1) lx1 = x
                    if (y < ly0) ly0 = y
                    if (y > ly1) ly1 = y
                }
            }
        }

        // 5) 按用户人像包围盒等比叠放新造型
        val personFound = maxX >= 0 && (maxY - minY + 1) >= h * 0.08f
        val lookAspect = if (ly1 >= ly0 && lx1 >= lx0) (lx1 - lx0 + 1f) / (ly1 - ly0 + 1f) else 0.45f
        val dstH: Float
        val dstW: Float
        val dstLeft: Float
        val dstBottom: Float
        if (personFound && lx1 > lx0 && ly1 > ly0) {
            val personH = maxY - minY + 1f
            dstH = personH * 1.04f
            dstW = dstH * lookAspect
            dstLeft = (minX + maxX) / 2f - dstW / 2f
            dstBottom = maxY + personH * 0.005f
        } else {
            dstH = h * 0.82f
            dstW = dstH * lookAspect
            dstLeft = (w - dstW) / 2f
            dstBottom = h * 0.95f
        }
        Canvas(out).drawBitmap(
            look,
            Rect(lx0, ly0, lx1 + 1, ly1 + 1),
            RectF(dstLeft, dstBottom - dstH, dstLeft + dstW, dstBottom),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        look.recycle()
        return out
    }

    /** 可分离最大值滤波，把蒙版向外膨胀 radius 像素 */
    private fun dilateAlpha(alpha: ByteArray, w: Int, h: Int, radius: Int): IntArray {
        val tmp = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var m = 0
                val x0 = max(0, x - radius)
                val x1 = kotlin.math.min(w - 1, x + radius)
                for (xx in x0..x1) {
                    val v = alpha[row + xx].toInt() and 0xFF
                    if (v > m) m = v
                }
                tmp[row + x] = m
            }
        }
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - radius)
            val y1 = kotlin.math.min(h - 1, y + radius)
            for (x in 0 until w) {
                var m = 0
                for (yy in y0..y1) {
                    val v = tmp[yy * w + x]
                    if (v > m) m = v
                }
                out[y * w + x] = m
            }
        }
        return out
    }

    /** ARGB 线性混合：t=0 取 a，t=1 取 b */
    private fun blend(a: Int, b: Int, t: Float): Int {
        if (t <= 0f) return a
        val inv = 1f - t
        val aa = ((a ushr 24) and 0xFF) * inv + ((b ushr 24) and 0xFF) * t
        val rr = ((a shr 16) and 0xFF) * inv + ((b shr 16) and 0xFF) * t
        val gg = ((a shr 8) and 0xFF) * inv + ((b shr 8) and 0xFF) * t
        val bb = (a and 0xFF) * inv + (b and 0xFF) * t
        return (aa.toInt().coerceIn(0, 255) shl 24) or
            (rr.toInt().coerceIn(0, 255) shl 16) or
            (gg.toInt().coerceIn(0, 255) shl 8) or
            bb.toInt().coerceIn(0, 255)
    }
}
