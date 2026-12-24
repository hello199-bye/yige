package com.yige.tablet.data.cutout

import android.content.Context
import android.graphics.Bitmap
import java.io.File

/** 自定义人体图的本地存储：files/looks/<lookId>.png（全身）+ files/thumbs/<lookId>.png（缩略图） */
object LookFigureStore {

    fun fullFile(context: Context, lookId: String): File = File(File(context.filesDir, "looks"), "$lookId.png")

    fun thumbFile(context: Context, lookId: String): File = File(File(context.filesDir, "thumbs"), "$lookId.png")

    /** 带 mtime 版本号的 file:// 地址，文件内容更新后 Coil 缓存键随之变化 */
    fun fileUri(file: File): String = "file://${file.absolutePath}?v=${file.lastModified()}"

    /** 先写临时文件再改名，避免半截 PNG 被 Coil 读到 */
    fun save(context: Context, lookId: String, cutout: PersonCutout.Cutout): Boolean = runCatching {
        writeAtomically(fullFile(context, lookId), cutout.canvas)
        writeAtomically(thumbFile(context, lookId), cutout.thumb)
        true
    }.getOrDefault(false)

    fun remove(context: Context, lookId: String) {
        runCatching {
            fullFile(context, lookId).delete()
            thumbFile(context, lookId).delete()
        }
    }

    private fun writeAtomically(dst: File, bitmap: Bitmap) {
        dst.parentFile?.mkdirs()
        val tmp = File(dst.parentFile, "${dst.name}.tmp")
        tmp.outputStream().use { out ->
            val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            check(ok) { "PNG encode failed" }
        }
        if (dst.exists()) dst.delete()
        check(tmp.renameTo(dst)) { "rename failed" }
    }
}
