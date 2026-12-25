package com.yige.tablet.data.cutout

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 端侧人像抠图：MODNet (ONNX Runtime) 推理 → alpha 后处理 → 贴到 4:7 透明画布。
 * 与桌面端批量处理脚本同一套参数：长边 1024 输入、去噪/填洞/收边，主体高 1773 底部留白 129，保证热点坐标口径一致。
 */
object PersonCutout {

    const val CANVAS_W = 1161
    const val CANVAS_H = 2031
    const val THUMB_W = 340
    const val THUMB_H = 595
    private const val MARGIN_TOP = 129
    private const val MARGIN_BOTTOM = 129
    private const val MAX_SUBJECT_W = (CANVAS_W * 0.86f).toInt()
    private const val MODEL_ASSET = "models/modnet.onnx"
    private const val MAX_DECODE_SIDE = 2048

    /** completed = true 表示原图是半身/局部照，已经过 AI 补全成全身；byExternal = 由外部 AI 补全 */
    class Cutout(
        val canvas: Bitmap,
        val thumb: Bitmap,
        val completed: Boolean = false,
        val byExternal: Boolean = false,
    )

    /** 原图坐标系下的人像蒙版（alpha 0..255，逐像素） */
    class SourceMatte(val width: Int, val height: Int, val alpha: ByteArray)

    private fun assetPathOf(uri: Uri): String? {
        val path = uri.path ?: return null
        return if (uri.scheme == "file" && path.startsWith("/android_asset/")) {
            path.removePrefix("/android_asset/")
        } else null
    }

    private var cachedSession: OrtSession? = null

    @Synchronized
    private fun session(context: Context): OrtSession {
        cachedSession?.let { return it }
        val bytes = context.applicationContext.assets.open(MODEL_ASSET).use { it.readBytes() }
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        return OrtEnvironment.getEnvironment().createSession(bytes, opts).also { cachedSession = it }
    }

    /** 解码相册 URI：自动处理 EXIF 旋转，长边压到 2048 以内，输出软件位图。 */
    fun decode(context: Context, uri: Uri): Bitmap? {
        val assetPath = assetPathOf(uri)
        if (assetPath != null) {
            val am = context.applicationContext.assets
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            am.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODE_SIDE) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return am.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
        }
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longSide = max(info.size.width, info.size.height)
                if (longSide > MAX_DECODE_SIDE) {
                    val k = MAX_DECODE_SIDE.toFloat() / longSide
                    decoder.setTargetSize(
                        max(1, (info.size.width * k).roundToInt()),
                        max(1, (info.size.height * k).roundToInt()),
                    )
                }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODE_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    /** 计算原图坐标系下的人像蒙版；画面里没有可分离的人像时返回 null。 */
    fun matte(context: Context, source: Bitmap): SourceMatte? {
        val rgb = if (source.config == Bitmap.Config.ARGB_8888) source else source.copy(Bitmap.Config.ARGB_8888, false)
        try {
            val w = rgb.width
            val h = rgb.height
            val k = 1024f / max(w, h)
            val nw = max(32, ((w * k) / 32f).roundToInt() * 32)
            val nh = max(32, ((h * k) / 32f).roundToInt() * 32)

            // 1) 缩放到网络输入并归一化到 [-1, 1]，NCHW
            val scaled = Bitmap.createScaledBitmap(rgb, nw, nh, true)
            val px = IntArray(nw * nh)
            scaled.getPixels(px, 0, nw, 0, 0, nw, nh)
            if (scaled !== rgb) scaled.recycle()
            val plane = nw * nh
            val input = FloatArray(3 * plane)
            val lum = IntArray(plane)
            for (i in px.indices) {
                val p = px[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                input[i] = (r / 255f - 0.5f) / 0.5f
                input[plane + i] = (g / 255f - 0.5f) / 0.5f
                input[2 * plane + i] = (b / 255f - 0.5f) / 0.5f
                lum[i] = (77 * r + 150 * g + 29 * b) shr 8
            }

            // 2) MODNet 推理
            val s = session(context)
            val raw = FloatArray(plane)
            OnnxTensor.createTensor(
                OrtEnvironment.getEnvironment(),
                FloatBuffer.wrap(input),
                longArrayOf(1, 3, nh.toLong(), nw.toLong()),
            ).use { tensor ->
                s.run(mapOf(s.inputNames.first() to tensor)).use { result ->
                    (result.get(0) as OnnxTensor).floatBuffer.get(raw)
                }
            }
            var mn = Float.MAX_VALUE
            var mx = -Float.MAX_VALUE
            for (v in raw) {
                if (v < mn) mn = v
                if (v > mx) mx = v
            }
            // 输出几乎是常数 → 画面里没有可分离的人像
            if (mx - mn < 0.05f) return null

            // 3) 归一化到 0..255 并做后处理
            val alpha = IntArray(plane)
            val range = mx - mn
            var fgCount = 0
            for (i in raw.indices) {
                val a = ((raw[i] - mn) / range * 255f).roundToInt().coerceIn(0, 255)
                alpha[i] = a
                if (a > 24) fgCount++
            }
            if (fgCount < plane * 0.015f) return null
            cleanupAlpha(alpha, lum, nw, nh)
            for (i in alpha.indices) {
                val v = alpha[i]
                alpha[i] = when {
                    v < 10 -> 0
                    v > 245 -> 255
                    else -> ((v - 10) * 255 + 117) / 235
                }
            }
            val eroded = minFilter3(alpha, nw, nh)
            val smooth = blur121(eroded, nw, nh)

            // 4) 蒙版放大回原图尺寸
            val mattePx = IntArray(plane) { (smooth[it] shl 24) or 0x00FFFFFF }
            val matteSmall = Bitmap.createBitmap(mattePx, nw, nh, Bitmap.Config.ARGB_8888)
            val matteFull = Bitmap.createScaledBitmap(matteSmall, w, h, true)
            matteSmall.recycle()
            val mpx = IntArray(w * h)
            matteFull.getPixels(mpx, 0, w, 0, 0, w, h)
            if (matteFull !== matteSmall) matteFull.recycle()

            // 5) 有效性校验：包围盒不能过小
            var minX = w
            var minY = h
            var maxX = -1
            var maxY = -1
            val bytes = ByteArray(w * h)
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    val a = (mpx[row + x] ushr 24) and 0xFF
                    bytes[row + x] = a.toByte()
                    if (a > 24) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
            if (maxX < 0) return null
            val sw = maxX - minX + 1
            val sh = maxY - minY + 1
            if (sw < w * 0.05f || sh < h * 0.08f) return null
            return SourceMatte(w, h, bytes)
        } finally {
            if (rgb !== source) rgb.recycle()
        }
    }

    /**
     * 抠出人像并排版到透明画布；半身 / 局部照会 AI 补全为全身，未识别到有效人像时返回 null。
     * @param lookId 本机补全时取默认全身人像作为补全底座（缺失时回退 look-1）
     * @param onCompleting 识别为半身照、开始补全时回调（可用于更新进度文案）
     * @param externalComplete 外部 AI 补全回调（传入原图和人像包围盒，返回全身图）；返回 null 或抛异常时回退本机补全
     */
    fun cutout(
        context: Context,
        source: Bitmap,
        lookId: String? = null,
        onCompleting: () -> Unit = {},
        externalComplete: ((Bitmap, OutpaintLayout.Subject) -> Bitmap?)? = null,
    ): Cutout? {
        val m = matte(context, source) ?: return null
        val b = boundsOf(m.alpha, m.width, m.height) ?: return null
        val sw = b.w
        val sh = b.h
        val cut = extractCut(source, m, b)

        return try {
            if (needsBodyCompletion(sw, sh, b.maxY, m.height)) {
                onCompleting()
                // 1) 配置了外部 AI：先交给外部图像编辑接口扩图，成功则用其结果重新抠图排版
                if (externalComplete != null) {
                    val subject = OutpaintLayout.Subject(b.minX, b.minY, sw, sh, m.width, m.height)
                    val generated = runCatching { externalComplete(source, subject) }.getOrNull()
                    if (generated != null) {
                        try {
                            val external = layoutGenerated(context, generated)
                            if (external != null) return external
                        } finally {
                            generated.recycle()
                        }
                    }
                }
                // 2) 外部未配置 / 失败：本机模板补全
                val template = loadDefaultFigure(context, lookId)
                if (template != null) {
                    try {
                        completeUpperBody(cut, template, sw, sh)
                    } finally {
                        template.recycle()
                    }
                } else {
                    layoutFullBody(cut, sw, sh)
                }
            } else {
                layoutFullBody(cut, sw, sh)
            }
        } finally {
            cut.recycle()
        }
    }

    private class Bounds(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int) {
        val w: Int get() = maxX - minX + 1
        val h: Int get() = maxY - minY + 1
    }

    private fun boundsOf(alpha: ByteArray, w: Int, h: Int): Bounds? {
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if ((alpha[row + x].toInt() and 0xFF) > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        return if (maxX < 0) null else Bounds(minX, minY, maxX, maxY)
    }

    /** 裁出只含前景的 RGBA 图（透明背景） */
    private fun extractCut(source: Bitmap, m: SourceMatte, b: Bounds): Bitmap {
        val w = m.width
        val sw = b.w
        val sh = b.h
        val srcPx = IntArray(w * m.height)
        source.getPixels(srcPx, 0, w, 0, 0, w, m.height)
        val cutPx = IntArray(sw * sh)
        for (y in 0 until sh) {
            val srcRow = (b.minY + y) * w + b.minX
            val dstRow = y * sw
            for (x in 0 until sw) {
                val a = m.alpha[srcRow + x].toInt() and 0xFF
                if (a == 0) continue
                cutPx[dstRow + x] = (a shl 24) or (srcPx[srcRow + x] and 0x00FFFFFF)
            }
        }
        return Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888).apply {
            setPixels(cutPx, 0, sw, 0, 0, sw, sh)
        }
    }

    /** 外部 AI 返回的全身图：抠出人像并排版成标准画布；抠不出或结果仍不是全身时返回 null 回退本机 */
    private fun layoutGenerated(context: Context, generated: Bitmap): Cutout? {
        val m = matte(context, generated) ?: return null
        val b = boundsOf(m.alpha, m.width, m.height) ?: return null
        if (b.h.toFloat() / b.w < 2.2f) return null
        val cut = extractCut(generated, m, b)
        return try {
            layoutFullBody(cut, b.w, b.h, completed = true, byExternal = true)
        } finally {
            cut.recycle()
        }
    }

    /** 剪影过"矮"，或贴住照片底边被裁断且不够修长 → 视为半身 / 局部照，需要补全 */
    private fun needsBodyCompletion(sw: Int, sh: Int, maxY: Int, h: Int): Boolean {
        val aspect = sh.toFloat() / sw
        val bottomMargin = h - 1 - maxY
        val touchesBottom = bottomMargin <= max(2, (h * 0.015f).roundToInt())
        return !(aspect >= 2.8f || (aspect >= 2.45f && !touchesBottom))
    }

    /** 全身照：按 4:7 画布排版，主体高 1773、底部留白 129、水平居中 */
    private fun layoutFullBody(
        cut: Bitmap,
        sw: Int,
        sh: Int,
        completed: Boolean = false,
        byExternal: Boolean = false,
    ): Cutout {
        val targetH = CANVAS_H - MARGIN_TOP - MARGIN_BOTTOM
        val scale = min(targetH / sh.toFloat(), MAX_SUBJECT_W / sw.toFloat())
        val dw = max(1, (sw * scale).roundToInt())
        val dh = max(1, (sh * scale).roundToInt())
        val dstX = (CANVAS_W - dw) / 2
        val dstY = CANVAS_H - MARGIN_BOTTOM - dh
        val canvas = Bitmap.createBitmap(CANVAS_W, CANVAS_H, Bitmap.Config.ARGB_8888)
        Canvas(canvas).drawBitmap(
            cut,
            Rect(0, 0, sw, sh),
            Rect(dstX, dstY, dstX + dw, dstY + dh),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        val thumb = Bitmap.createScaledBitmap(canvas, THUMB_W, THUMB_H, true)
        return Cutout(canvas, thumb, completed, byExternal)
    }

    private fun loadDefaultFigure(context: Context, lookId: String?): Bitmap? {
        val am = context.applicationContext.assets
        fun open(id: String): Bitmap? =
            runCatching { am.open("looks/$id.png").use { BitmapFactory.decodeStream(it) } }.getOrNull()
        return (lookId?.let { open(it) }) ?: open("look-1")
    }

    /**
     * 半身照 AI 补全全身：
     * 1) 以陈列默认全身人像为"人体底座"（同一套 4:7 透明画布）；
     * 2) 用剪影宽高比匹配用户照片覆盖到全身的比例，头顶对齐、中心对齐；
     * 3) 接缝处用户轮廓平滑收敛到模板轮廓、底部 alpha 渐隐，与模板下半身自然融合。
     */
    private fun completeUpperBody(user: Bitmap, template: Bitmap, uw: Int, uh: Int): Cutout {
        val W = template.width
        val H = template.height
        val tPx = IntArray(W * H)
        template.getPixels(tPx, 0, W, 0, 0, W, H)
        val uPx = IntArray(uw * uh)
        user.getPixels(uPx, 0, uw, 0, 0, uw, uh)

        // 模板人像包围盒与逐行左右边界
        var tx1 = -1
        var ty0 = H
        var ty1 = -1
        val tLeft = IntArray(H) { -1 }
        val tRight = IntArray(H) { -1 }
        for (y in 0 until H) {
            val row = y * W
            var l = -1
            var r = -1
            for (x in 0 until W) {
                if (((tPx[row + x] ushr 24) and 0xFF) > 24) {
                    if (l < 0) l = x
                    r = x
                }
            }
            tLeft[y] = l
            tRight[y] = r
            if (l >= 0) {
                if (r > tx1) tx1 = r
                if (y < ty0) ty0 = y
                ty1 = y
            }
        }
        if (tx1 < 0) return layoutFullBody(user, uw, uh)
        val TH = ty1 - ty0 + 1

        // 用户逐行左右边界
        val uLeft = IntArray(uh) { -1 }
        val uRight = IntArray(uh) { -1 }
        for (y in 0 until uh) {
            val row = y * uw
            var l = -1
            var r = -1
            for (x in 0 until uw) {
                if (((uPx[row + x] ushr 24) and 0xFF) > 24) {
                    if (l < 0) l = x
                    r = x
                }
            }
            uLeft[y] = l
            uRight[y] = r
        }

        // 1) 剪影宽高比匹配：模板从头顶向下截到 bestY 的剪影宽高比 ≈ 用户人像宽高比
        val userAspect = uh.toFloat() / uw
        var bestY = ty0 + (0.30f * TH).roundToInt()
        var bestDiff = Float.MAX_VALUE
        var maxW = 1
        for (y in ty0..ty1) {
            if (tLeft[y] >= 0) maxW = max(maxW, tRight[y] - tLeft[y] + 1)
            val a = (y - ty0 + 1).toFloat() / maxW
            val d = kotlin.math.abs(a - userAspect)
            if (d < bestDiff) {
                bestDiff = d
                bestY = y
            }
            if (a > userAspect + 0.4f) break
        }
        val coverH = (bestY - ty0 + 1).toFloat()
        val scale = coverH / uh
        val dstY = ty0.toFloat()
        val dstH = uh * scale
        val yUserEnd = dstY + dstH

        // 2) 横向对齐：用户中轴 → 模板"头到接缝"区段的中轴
        var tCxSum = 0.0
        var tCxN = 0
        for (y in (ty0 + (0.14f * TH).roundToInt())..bestY) {
            if (tLeft[y] >= 0) {
                tCxSum += (tLeft[y] + tRight[y]) / 2.0
                tCxN++
            }
        }
        val tCx = if (tCxN > 0) (tCxSum / tCxN).toFloat() else tx1 / 2f
        var uCxSum = 0.0
        var uCxN = 0
        for (y in (0.20f * uh).toInt() until uh) {
            if (uLeft[y] >= 0) {
                uCxSum += (uLeft[y] + uRight[y]) / 2.0
                uCxN++
            }
        }
        val uCx = if (uCxN > 0) (uCxSum / uCxN).toFloat() else uw / 2f
        val offX = tCx - uCx * scale

        // 3) 接缝区间：接缝前模板上半身擦除，接缝内模板渐显；用户底部同步渐隐
        val seamStart = (yUserEnd - 0.07f * dstH).toInt()
        val seamEnd = min(H - 1, (yUserEnd + 0.025f * TH).toInt())
        val seamSpan = max(1, seamEnd - seamStart)

        val outPx = IntArray(W * H)
        for (y in seamStart until H) {
            val row = y * W
            val factor = if (y < seamEnd) (y - seamStart).toFloat() / seamSpan else 1f
            for (x in 0 until W) {
                val p = tPx[row + x]
                val a = (p ushr 24) and 0xFF
                if (a == 0) continue
                outPx[row + x] = if (factor >= 1f) p else (((a * factor).toInt().coerceIn(0, 255)) shl 24) or (p and 0x00FFFFFF)
            }
        }

        // 4) 用户人像逐行贴入：轮廓向模板轮廓收敛 + 底部渐隐
        val y0 = max(0, dstY.roundToInt())
        val y1 = min(H - 1, yUserEnd.roundToInt())
        val fadeSpan = max(1f, yUserEnd - seamStart)
        for (Y in y0..y1) {
            val iy = ((Y - dstY) / scale).toInt()
            if (iy < 0 || iy >= uh) continue
            val ul = uLeft[iy]
            if (ul < 0) continue
            val ur = uRight[iy]
            val wBlend = if (Y >= seamStart) ((Y - seamStart) / fadeSpan).coerceIn(0f, 1f) else 0f
            var lDst = offX + ul * scale
            var rDst = offX + ur * scale
            if (wBlend > 0f && tLeft[Y] >= 0) {
                lDst += (tLeft[Y] - lDst) * wBlend
                rDst += (tRight[Y] - rDst) * wBlend
            }
            val L = max(0, kotlin.math.ceil(lDst.toDouble()).toInt())
            val R = min(W - 1, kotlin.math.floor(rDst.toDouble()).toInt())
            if (R < L) continue
            val fade = if (Y > seamStart) (1f - (Y - seamStart) / fadeSpan).coerceIn(0f, 1f) else 1f
            val uRow = iy * uw
            val outRow = Y * W
            for (X in L..R) {
                val t = if (R > L) (X - L).toFloat() / (R - L) else 0.5f
                val ix = (ul + t * (ur - ul)).roundToInt().coerceIn(0, uw - 1)
                val u = uPx[uRow + ix]
                val ua = (((u ushr 24) and 0xFF) * fade) / 255f
                if (ua <= 0.004f) continue
                val tPix = outPx[outRow + X]
                val tb = ((tPix ushr 24) and 0xFF) / 255f * (1f - ua)
                val oa = ua + tb
                if (oa <= 0f) continue
                val r = (((u shr 16) and 0xFF) * ua + ((tPix shr 16) and 0xFF) * tb) / oa
                val g = (((u shr 8) and 0xFF) * ua + ((tPix shr 8) and 0xFF) * tb) / oa
                val b = ((u and 0xFF) * ua + (tPix and 0xFF) * tb) / oa
                outPx[outRow + X] = ((oa * 255f).roundToInt().coerceIn(0, 255) shl 24) or
                    (r.roundToInt().coerceIn(0, 255) shl 16) or
                    (g.roundToInt().coerceIn(0, 255) shl 8) or
                    b.roundToInt().coerceIn(0, 255)
            }
        }

        val canvas = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        canvas.setPixels(outPx, 0, W, 0, 0, W, H)
        val finalCanvas = if (W == CANVAS_W && H == CANVAS_H) {
            canvas
        } else {
            Bitmap.createScaledBitmap(canvas, CANVAS_W, CANVAS_H, true).also { canvas.recycle() }
        }
        val thumb = Bitmap.createScaledBitmap(finalCanvas, THUMB_W, THUMB_H, true)
        return Cutout(finalCanvas, thumb, completed = true)
    }

    /**
     * 后处理（与桌面脚本 cleanup_alpha 等价）：
     * 1) 仅保留主要前景连通域；2) 填充被误判的暗色内部孔洞；3) 前景内部一律不透明。
     */
    private fun cleanupAlpha(alpha: IntArray, lum: IntArray, w: Int, h: Int) {
        val n = w * h
        val queue = IntArray(n)

        // 1) 前景连通域
        val labels = IntArray(n)
        val compSizes = ArrayList<Int>()
        compSizes.add(0)
        var next = 0
        for (start in 0 until n) {
            if (alpha[start] <= 24 || labels[start] != 0) continue
            next++
            var head = 0
            var tail = 0
            queue[tail++] = start
            labels[start] = next
            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % w
                val cy = cur / w
                if (cx > 0) {
                    val j = cur - 1
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cx < w - 1) {
                    val j = cur + 1
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cy > 0) {
                    val j = cur - w
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cy < h - 1) {
                    val j = cur + w
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
            }
            compSizes.add(tail)
        }
        if (next > 1) {
            var biggest = 0
            for (i in 1..next) if (compSizes[i] > biggest) biggest = compSizes[i]
            val minKeep = max(1, (biggest * 0.08f).toInt())
            for (i in 0 until n) {
                val l = labels[i]
                if (l != 0 && compSizes[l] < minKeep) alpha[i] = 0
            }
        }

        // 2) 孔洞填充：不与边界连通的透明区域
        val seen = IntArray(n)
        var fgTotal = 0
        for (a in alpha) if (a > 24) fgTotal++
        val holeMax = (fgTotal * 0.03f).toInt()
        var holeId = 0
        for (start in 0 until n) {
            if (alpha[start] > 24 || seen[start] != 0) continue
            holeId++
            var head = 0
            var tail = 0
            var touchesBorder = false
            var lumSum = 0L
            queue[tail++] = start
            seen[start] = holeId
            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % w
                val cy = cur / w
                if (cx == 0 || cy == 0 || cx == w - 1 || cy == h - 1) touchesBorder = true
                lumSum += lum[cur]
                if (cx > 0) {
                    val j = cur - 1
                    if (alpha[j] <= 24 && seen[j] == 0) { seen[j] = holeId; queue[tail++] = j }
                }
                if (cx < w - 1) {
                    val j = cur + 1
                    if (alpha[j] <= 24 && seen[j] == 0) { seen[j] = holeId; queue[tail++] = j }
                }
                if (cy > 0) {
                    val j = cur - w
                    if (alpha[j] <= 24 && seen[j] == 0) { seen[j] = holeId; queue[tail++] = j }
                }
                if (cy < h - 1) {
                    val j = cur + w
                    if (alpha[j] <= 24 && seen[j] == 0) { seen[j] = holeId; queue[tail++] = j }
                }
            }
            if (touchesBorder || tail > holeMax) continue
            if (lumSum / tail < 150) {
                // 填实并向外膨胀 2px，避免留下半透明描边
                for (q in 0 until tail) {
                    val cur = queue[q]
                    val cx = cur % w
                    val cy = cur / w
                    val x0 = max(0, cx - 2)
                    val x1 = min(w - 1, cx + 2)
                    val y0 = max(0, cy - 2)
                    val y1 = min(h - 1, cy + 2)
                    for (yy in y0..y1) {
                        val base = yy * w
                        for (xx in x0..x1) alpha[base + xx] = 255
                    }
                }
            }
        }

        // 3) 前景内部（离边缘 3px 以上）一律不透明，消除半透明涂抹
        var fg = BooleanArray(n) { alpha[it] > 24 }
        var nextFg = BooleanArray(n)
        repeat(3) {
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    val i = row + x
                    nextFg[i] = fg[i] &&
                        (x == 0 || fg[i - 1]) && (x == w - 1 || fg[i + 1]) &&
                        (y == 0 || fg[i - w]) && (y == h - 1 || fg[i + w])
                }
            }
            val t = fg
            fg = nextFg
            nextFg = t
        }
        for (i in 0 until n) if (fg[i]) alpha[i] = 255
    }

    /** 3x3 最小值滤波：把边缘向内收 1px，去掉背景残边。 */
    private fun minFilter3(src: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var m = 255
                for (yy in y0..y1) {
                    val row = yy * w
                    for (xx in x0..x1) {
                        val v = src[row + xx]
                        if (v < m) m = v
                    }
                }
                out[y * w + x] = m
            }
        }
        return out
    }

    /** 可分离 [1,2,1]/4 模糊（≈ σ0.6 高斯），让蒙版边缘平滑抗锯齿。 */
    private fun blur121(src: IntArray, w: Int, h: Int): IntArray {
        val tmp = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val l = src[row + max(0, x - 1)]
                val c = src[row + x]
                val r = src[row + min(w - 1, x + 1)]
                tmp[row + x] = (l + c * 2 + r + 2) shr 2
            }
        }
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val r0 = max(0, y - 1) * w
            val r1 = y * w
            val r2 = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                out[r1 + x] = (tmp[r0 + x] + tmp[r1 + x] * 2 + tmp[r2 + x] + 2) shr 2
            }
        }
        return out
    }
}
