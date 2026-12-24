package com.yige.tablet.data.closet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 衣橱自定义单品的衣物照片：导入时先走端侧 AI 抠图只保留衣服主体（透明背景 PNG），
 * 抠图失败或没识别到主体时回退原图 JPEG，统一存到 files/closet/；
 * 数据库只记文件名，避免相册临时 URI 授权过期后图片失效。
 */
object GarmentImageStore {

    private const val DIR = "closet"
    private const val MAX_SIDE = 1600

    /** 导入结果：fileName 为私有目录文件名；cutOut = true 表示已去除背景只保留衣服 */
    data class Imported(val fileName: String, val cutOut: Boolean)

    fun file(context: Context, imageName: String): File =
        File(File(context.applicationContext.filesDir, DIR), imageName)

    fun existing(context: Context, imageName: String?): File? =
        imageName?.takeIf { it.isNotBlank() }?.let { file(context, it) }?.takeIf { it.isFile }

    /** 解码相册 URI → AI 抠出衣服主体写入应用私有目录；失败返回 null */
    fun import(context: Context, uri: Uri): Imported? = runCatching {
        val decoded = decode(context, uri) ?: error("无法解码所选图片")
        try {
            persist(context, decoded)
        } finally {
            decoded.recycle()
        }
    }.getOrNull()

    /** 分享链接下载到的主图字节流 → AI 抠出衣服主体写入应用私有目录；失败返回 null */
    fun importBytes(context: Context, bytes: ByteArray): Imported? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
        try {
            persist(context, decoded)
        } finally {
            decoded.recycle()
        }
    }.getOrNull()

    /** 先尝试 AI 抠图（透明 PNG），失败 / 没识别到主体时回退原图（JPEG） */
    private fun persist(context: Context, decoded: Bitmap): Imported {
        val cut = GarmentCutout.cutout(context, decoded)
        if (cut != null) {
            try {
                return Imported(savePng(context, cut), cutOut = true)
            } catch (_: Throwable) {
                // 编码失败时继续走原图兜底
            } finally {
                cut.recycle()
            }
        }
        return Imported(saveJpeg(context, decoded), cutOut = false)
    }

    private fun saveJpeg(context: Context, bitmap: Bitmap): String =
        write(context, "garment-${UUID.randomUUID()}.jpg") { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

    private fun savePng(context: Context, bitmap: Bitmap): String =
        write(context, "garment-${UUID.randomUUID()}.png") { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

    private fun write(context: Context, name: String, compress: (java.io.OutputStream) -> Boolean): String {
        val dst = file(context, name)
        dst.parentFile?.mkdirs()
        val tmp = File(dst.parentFile, "${dst.name}.tmp")
        val ok = tmp.outputStream().use(compress)
        check(ok) { "image encode failed" }
        check(tmp.renameTo(dst)) { "rename failed" }
        return name
    }

    fun remove(context: Context, imageName: String?) {
        if (imageName.isNullOrBlank()) return
        runCatching { file(context, imageName).delete() }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder = runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longSide = max(info.size.width, info.size.height)
                    if (longSide > MAX_SIDE) {
                        val k = MAX_SIDE.toFloat() / longSide
                        decoder.setTargetSize(
                            max(1, (info.size.width * k).roundToInt()),
                            max(1, (info.size.height * k).roundToInt()),
                        )
                    }
                }
            }.getOrNull()
            if (fromDecoder != null) return fromDecoder
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}
