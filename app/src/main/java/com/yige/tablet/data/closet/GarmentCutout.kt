package com.yige.tablet.data.closet

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 端侧衣物抠图（BRIA RMBG-1.4 ONNX）：去除商品图背景，只保留衣服主体，
 * 输出透明背景位图（裁到主体包围盒）。模型加载/推理失败或未识别到有效主体时返回 null，由调用方回退原图。
 */
object GarmentCutout {

    private const val MODEL_ASSET = "models/bria-rmbg.onnx"
    private const val INPUT_SIZE = 1024

    private var cachedSession: OrtSession? = null

    /** 模型 ~176MB，先拷到私有目录再按文件路径加载，避免在 Java 堆里整块读入触发 OOM */
    private fun modelFile(context: Context): java.io.File {
        val dst = java.io.File(java.io.File(context.applicationContext.filesDir, "models"), "bria-rmbg.onnx")
        if (dst.isFile && dst.length() > 1024) return dst
        dst.parentFile?.mkdirs()
        val tmp = java.io.File(dst.parentFile, "${dst.name}.tmp")
        context.applicationContext.assets.open(MODEL_ASSET).use { input ->
            tmp.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
        }
        if (dst.exists()) dst.delete()
        check(tmp.renameTo(dst)) { "model rename failed" }
        return dst
    }

    @Synchronized
    private fun session(context: Context): OrtSession {
        cachedSession?.let { return it }
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        return OrtEnvironment.getEnvironment().createSession(modelFile(context).absolutePath, opts).also { cachedSession = it }
    }

    /** 只保留主体的透明背景裁切图；失败 / 无有效主体返回 null */
    fun cutout(context: Context, source: Bitmap): Bitmap? = runCatching {
        val rgb = if (source.config == Bitmap.Config.ARGB_8888) source else source.copy(Bitmap.Config.ARGB_8888, false)
        try {
            val w = rgb.width
            val h = rgb.height
            if (w < 16 || h < 16) return@runCatching null

            val scaled = Bitmap.createScaledBitmap(rgb, INPUT_SIZE, INPUT_SIZE, true)
            val px = IntArray(INPUT_SIZE * INPUT_SIZE)
            scaled.getPixels(px, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
            if (scaled !== rgb) scaled.recycle()

            // 1) RGB → 0..1，NCHW（该导出模型输入为原始 0..1，归一化已内置）
            val plane = INPUT_SIZE * INPUT_SIZE
            val input = FloatArray(3 * plane)
            for (i in px.indices) {
                val p = px[i]
                input[i] = ((p shr 16) and 0xFF) / 255f
                input[plane + i] = ((p shr 8) and 0xFF) / 255f
                input[2 * plane + i] = (p and 0xFF) / 255f
            }

            // 2) RMBG 推理 → 1×1×1024×1024 概率图
            val s = session(context)
            val raw = FloatArray(plane)
            OnnxTensor.createTensor(
                OrtEnvironment.getEnvironment(),
                FloatBuffer.wrap(input),
                longArrayOf(1, 3, INPUT_SIZE.toLong(), INPUT_SIZE.toLong()),
            ).use { tensor ->
                s.run(mapOf(s.inputNames.first() to tensor)).use { result ->
                    (result.get(0) as OnnxTensor).floatBuffer.get(raw)
                }
            }

            // 3) 蒙版后处理 + 合成透明背景裁切图
            val mask = buildMask(raw, INPUT_SIZE) ?: return@runCatching null
            compositeCutout(rgb, mask, INPUT_SIZE)
        } finally {
            if (rgb !== source) rgb.recycle()
        }
    }.onFailure { android.util.Log.w("GarmentCutout", "cutout failed", it) }.getOrNull()

    /**
     * 概率图 → 0..255 蒙版：
     * 1) 低置信度归零、高置信度拉满，中间线性过渡；
     * 2) 只保留主要前景连通域（面积 ≥ 最大块的 10%），去掉零散文字/角标噪点；
     * 3) 主体占比过小（< 2%）或几乎铺满（> 97%）视为无有效主体，返回 null。
     */
    internal fun buildMask(raw: FloatArray, size: Int): IntArray? {
        val n = size * size
        val alpha = IntArray(n)
        var fg = 0
        for (i in 0 until n) {
            val v = raw[i].coerceIn(0f, 1f) * 255f
            val a = when {
                v < 12f -> 0
                v > 240f -> 255
                else -> ((v - 12f) * 255f / 228f).roundToInt()
            }
            alpha[i] = a
            if (a > 24) fg++
        }
        if (fg < n * 0.02f || fg > n * 0.97f) return null

        val labels = IntArray(n)
        val compSizes = ArrayList<Int>()
        compSizes.add(0)
        val queue = IntArray(n)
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
                val cx = cur % size
                val cy = cur / size
                if (cx > 0) {
                    val j = cur - 1
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cx < size - 1) {
                    val j = cur + 1
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cy > 0) {
                    val j = cur - size
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
                if (cy < size - 1) {
                    val j = cur + size
                    if (alpha[j] > 24 && labels[j] == 0) { labels[j] = next; queue[tail++] = j }
                }
            }
            compSizes.add(tail)
        }
        if (next == 0) return null
        var biggest = 0
        for (i in 1..next) if (compSizes[i] > biggest) biggest = compSizes[i]
        if (biggest < n * 0.02f) return null
        val minKeep = max(1, (biggest * 0.1f).toInt())
        var kept = 0
        for (i in 0 until n) {
            val l = labels[i]
            if (l != 0 && compSizes[l] < minKeep) alpha[i] = 0
            if (alpha[i] > 24) kept++
        }
        return if (kept < n * 0.02f) null else alpha
    }

    /** 蒙版放大回原图尺寸 → 按主体包围盒（留 2% 边距）合成 RGBA 透明背景图 */
    private fun compositeCutout(source: Bitmap, mask: IntArray, maskSize: Int): Bitmap? {
        val w = source.width
        val h = source.height
        val maskPx = IntArray(maskSize * maskSize) { (mask[it] shl 24) or 0x00FFFFFF }
        val small = Bitmap.createBitmap(maskPx, maskSize, maskSize, Bitmap.Config.ARGB_8888)
        val full = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()
        val mpx = IntArray(w * h)
        full.getPixels(mpx, 0, w, 0, 0, w, h)
        if (full !== small) full.recycle()

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        var fgCount = 0
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val a = (mpx[row + x] ushr 24) and 0xFF
                if (a > 24) {
                    fgCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0) return null
        val total = w * h
        if (fgCount < total * 0.02f || fgCount > total * 0.97f) return null

        val pad = max(4, (max(maxX - minX + 1, maxY - minY + 1) * 0.02f).roundToInt())
        val x0 = max(0, minX - pad)
        val y0 = max(0, minY - pad)
        val x1 = min(w - 1, maxX + pad)
        val y1 = min(h - 1, maxY + pad)
        val cw = x1 - x0 + 1
        val ch = y1 - y0 + 1

        val srcPx = IntArray(total)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        val outPx = IntArray(cw * ch)
        for (y in 0 until ch) {
            val srcRow = (y0 + y) * w + x0
            val dstRow = y * cw
            for (x in 0 until cw) {
                val a = (mpx[srcRow + x] ushr 24) and 0xFF
                if (a <= 8) continue
                outPx[dstRow + x] = (a shl 24) or (srcPx[srcRow + x] and 0x00FFFFFF)
            }
        }
        return Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPx, 0, cw, 0, 0, cw, ch)
        }
    }
}
