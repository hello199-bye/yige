package com.yige.tablet.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 个人资料头像：相册选图 → 居中裁成方形 → 压到 256px 存 files/profile/avatar-<uuid>.jpg */
object AvatarStore {

    private const val DIR = "profile"
    private const val SIZE = 256
    private const val MAX_DECODE_SIDE = 1024

    fun file(context: Context, name: String): File =
        File(File(context.applicationContext.filesDir, DIR), name)

    fun existing(context: Context, name: String?): File? =
        name?.takeIf { it.isNotBlank() }?.let { file(context, it) }?.takeIf { it.isFile }

    /** 导入头像，返回文件名；失败返回 null */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val decoded = decode(context, uri) ?: return@runCatching null
        val side = min(decoded.width, decoded.height)
        if (side < 8) {
            decoded.recycle()
            return@runCatching null
        }
        val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
        val scaled = if (side != SIZE) Bitmap.createScaledBitmap(square, SIZE, SIZE, true) else square
        try {
            val name = "avatar-${UUID.randomUUID()}.jpg"
            val dst = file(context, name)
            dst.parentFile?.mkdirs()
            val tmp = File(dst.parentFile, "${dst.name}.tmp")
            val ok = tmp.outputStream().use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 90, out) }
            check(ok) { "JPEG encode failed" }
            check(tmp.renameTo(dst)) { "rename failed" }
            name
        } finally {
            if (scaled !== square) scaled.recycle()
            if (square !== decoded) square.recycle()
            decoded.recycle()
        }
    }.getOrNull()

    fun remove(context: Context, name: String?) {
        if (name.isNullOrBlank()) return
        runCatching { file(context, name).delete() }
    }

    /** 无头像时文字头像显示的内容：昵称留空默认「LX」；中文取首字，拉丁字母/数字取前两位大写 */
    fun initials(nickname: String): String {
        val name = nickname.trim()
        if (name.isEmpty()) return "LX"
        val first = name.codePointAt(0)
        if (Character.UnicodeScript.of(first) == Character.UnicodeScript.HAN) {
            return String(Character.toChars(first))
        }
        val letters = name.filter { it.isLetterOrDigit() }.uppercase()
        return letters.take(2).ifEmpty { String(Character.toChars(first)).uppercase() }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder = runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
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
            }.getOrNull()
            if (fromDecoder != null) return fromDecoder
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }
}
