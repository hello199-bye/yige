package com.yige.tablet.ui.diary

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.util.seasonLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val posterCategoryZh = mapOf(
    "tops" to "上衣",
    "outerwear" to "外套",
    "bottoms" to "下装",
    "dress" to "连衣裙",
    "shoes" to "鞋履",
    "accessory" to "包配",
)

/**
 * 把一套穿搭画成 1080 宽的分享长图（PNG，浅色版式），写入 cache/exports 并存入相册 Pictures/YIGE。
 * 返回生成的图片文件；失败返回 null。
 */
suspend fun exportOutfitPoster(context: Context, outfit: OutfitWithItems): File? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = renderOutfitPoster(context, outfit)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "outfit-${outfit.id}-${System.currentTimeMillis()}.png")
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bitmap.recycle()
        runCatching { savePosterToGallery(context, file) }
        file
    }.getOrNull()
}

/** 调起系统分享面板分享长图 */
fun sharePoster(context: Context, file: File): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, "分享穿搭")
    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
    true
}.getOrDefault(false)

private fun savePosterToGallery(context: Context, file: File): Boolean = runCatching {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YIGE")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
    values.clear()
    values.put(MediaStore.Images.Media.IS_PENDING, 0)
    resolver.update(uri, values, null, null)
    true
}.getOrDefault(false)

private fun posterTextPaint(size: Float, color: Int, bold: Boolean = false): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

private fun parsePosterHex(hex: String, fallback: Int): Int = runCatching {
    val clean = hex.trim().removePrefix("#")
    when (clean.length) {
        6 -> (0xFF000000L or clean.toLong(16)).toInt()
        8 -> clean.toLong(16).toInt()
        else -> fallback
    }
}.getOrDefault(fallback)

private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    var end = text.length - 1
    while (end > 1) {
        val candidate = text.substring(0, end) + "…"
        if (paint.measureText(candidate) <= maxWidth) return candidate
        end--
    }
    return "…"
}

private fun loadPosterBitmap(context: Context, path: String): Bitmap? = runCatching {
    val p = path.trim()
    when {
        p.startsWith("file://") -> BitmapFactory.decodeFile(Uri.parse(p).path)
        p.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(p))?.use { BitmapFactory.decodeStream(it) }
        p.startsWith("/") -> BitmapFactory.decodeFile(p)
        p.startsWith("http") -> null
        else -> context.assets.open(p).use { BitmapFactory.decodeStream(it) }
    }
}.getOrNull()

private fun renderOutfitPoster(context: Context, outfit: OutfitWithItems): Bitmap {
    val w = 1080f
    val pad = 72f
    val date = outfit.outfit.date
    val weekday = date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.CHINESE)
    val dateText = "${date.year}年${date.monthValue}月${date.dayOfMonth}日 $weekday"
    val items = outfit.items
    val palette = outfit.palette.take(5)

    val brandPaint = posterTextPaint(34f, 0xFF6E6E73.toInt(), bold = true)
    val subPaint = posterTextPaint(28f, 0xFF8E8E93.toInt())
    val datePaint = posterTextPaint(50f, 0xFF1C1C1E.toInt(), bold = true)
    val titlePaint = posterTextPaint(56f, 0xFF1C1C1E.toInt(), bold = true)
    val metaPaint = posterTextPaint(30f, 0xFF6E6E73.toInt())
    val sectionPaint = posterTextPaint(26f, 0xFF8E8E93.toInt(), bold = true)
    val itemPaint = posterTextPaint(30f, 0xFF1C1C1E.toInt())
    val itemSubPaint = posterTextPaint(26f, 0xFF8E8E93.toInt())
    val footPaint = posterTextPaint(24f, 0xFF8E8E93.toInt())
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2F2F7.toInt() }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE8E8EC.toInt()
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    val swatchLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x241C1C1E
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    val cardTop = pad + 176f
    val cardH = 760f
    val labelTop = cardTop + cardH + 76f
    val paletteTop = labelTop + 132f
    val rowsTop = paletteTop + 44f + 64f
    val rowH = 60f
    val rowsCount = items.size.coerceAtLeast(1)
    val rowsH = rowH * rowsCount
    val footerTop = rowsTop + rowsH + 56f
    val totalH = (footerTop + 62f + pad * 0.7f).toInt()

    val bitmap = Bitmap.createBitmap(w.toInt(), totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFFF5F5F7.toInt())

    // 顶部：品牌 + 日期
    canvas.drawText("衣格 YIGE", pad, pad + 34f, brandPaint)
    subPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText("穿搭日记", w - pad, pad + 34f, subPaint)
    subPaint.textAlign = Paint.Align.LEFT
    canvas.drawText(ellipsize(dateText, datePaint, w - pad * 2), pad, pad + 104f, datePaint)

    // 人物图卡片
    val card = RectF(pad, cardTop, w - pad, cardTop + cardH)
    canvas.drawRoundRect(card, 40f, 40f, fillPaint)
    val figure = loadPosterBitmap(context, outfit.outfit.figureImage)
    if (figure != null) {
        val availW = card.width() - 120f
        val availH = card.height() - 48f
        val scale = minOf(availW / figure.width, availH / figure.height, 4f)
        val dw = figure.width * scale
        val dh = figure.height * scale
        val left = card.left + (card.width() - dw) / 2f
        val top = card.bottom - 24f - dh
        val dst = RectF(left, top, left + dw, top + dh)
        canvas.drawBitmap(figure, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        figure.recycle()
    }

    // 标题 + 季节件数
    canvas.drawText(ellipsize(outfit.outfit.label, titlePaint, w - pad * 2), pad, labelTop + 52f, titlePaint)
    canvas.drawText("${seasonLabel(outfit.outfit.season)} · ${items.size} 件单品", pad, labelTop + 100f, metaPaint)

    // 配色胶囊
    palette.forEachIndexed { index, hex ->
        val left = pad + index * 92f
        val rect = RectF(left, paletteTop, left + 78f, paletteTop + 44f)
        swatchPaint.color = parsePosterHex(hex, 0xFFE9E9EB.toInt())
        canvas.drawRoundRect(rect, 14f, 14f, swatchPaint)
        canvas.drawRoundRect(rect, 14f, 14f, swatchLinePaint)
    }

    // 单品清单
    canvas.drawText("单品清单", pad + 4f, rowsTop - 16f, sectionPaint)
    val listRect = RectF(pad, rowsTop, w - pad, rowsTop + rowsH)
    canvas.drawRoundRect(listRect, 32f, 32f, cardPaint)
    if (items.isEmpty()) {
        val baseline = rowsTop + rowH / 2f - (itemSubPaint.descent() + itemSubPaint.ascent()) / 2f
        canvas.drawText("暂未关联单品", pad + 40f, baseline, itemSubPaint)
    } else {
        items.forEachIndexed { index, item ->
            val rowTop = rowsTop + rowH * index
            val cy = rowTop + rowH / 2f
            dotPaint.color = if (item.swatchHex != 0L) {
                (0xFF000000L or (item.swatchHex and 0xFFFFFFL)).toInt()
            } else {
                0xFFE9E9EB.toInt()
            }
            canvas.drawCircle(pad + 44f, cy, 13f, dotPaint)
            val baseline = cy - (itemPaint.descent() + itemPaint.ascent()) / 2f
            val sub = "${posterCategoryZh[item.category] ?: item.category} · ${item.colorName}"
            itemSubPaint.textAlign = Paint.Align.RIGHT
            val subWidth = itemSubPaint.measureText(sub)
            canvas.drawText(ellipsize(sub, itemSubPaint, (w - pad * 2) * 0.42f), w - pad - 36f, baseline, itemSubPaint)
            itemSubPaint.textAlign = Paint.Align.LEFT
            val nameMax = w - pad * 2 - 78f - 36f - subWidth - 24f
            canvas.drawText(ellipsize(item.nameZh, itemPaint, nameMax), pad + 78f, baseline, itemPaint)
            if (index < items.lastIndex) {
                val ly = rowTop + rowH
                canvas.drawLine(pad + 36f, ly, w - pad - 36f, ly, linePaint)
            }
        }
    }

    // 底部落款
    canvas.drawText("衣格 YIGE · 记录每一天的穿搭", pad, footerTop + 40f, footPaint)
    return bitmap
}
