package com.yige.tablet.util

import androidx.compose.ui.graphics.Color
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.roundToInt

object Formats {
    private val money = DecimalFormat("0.00")
    private val moneyInt = DecimalFormat("0")

    /** ¥132 / ¥246.60 —— 有角分显示两位，否则整数 */
    fun price(currency: String, value: Double): String =
        if (value % 1.0 == 0.0) "$currency${moneyInt.format(value)}" else "$currency${money.format(value)}"

    fun price(currency: String, value: Float): String = price(currency, value.toDouble())

    /** 价格输入框回填文本：0 / 负数为空；整数不带小数，小数最多两位并去掉末尾 0 */
    fun priceInput(value: Double): String {
        if (value <= 0.0) return ""
        val cents = (value * 100).roundToInt()
        return if (cents % 100 == 0) (cents / 100).toString()
        else String.format(Locale.US, "%d.%02d", cents / 100, cents % 100).trimEnd('0')
    }

    /** 解析价格输入：空白 / 非法 / 负数 → 0.0；四舍五入到分 */
    fun parsePrice(raw: String): Double {
        val v = raw.trim().toDoubleOrNull() ?: return 0.0
        if (!v.isFinite() || v < 0.0) return 0.0
        return (v * 100).roundToInt() / 100.0
    }

    fun parseHex(hex: String, fallback: Color = Color(0xFFEDE7DE)): Color = runCatching {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrDefault(fallback)

    fun weekdayEn(date: java.time.LocalDate): String =
        date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH).uppercase()

    fun mmdd(date: java.time.LocalDate): String = "%02d.%02d".format(date.monthValue, date.dayOfMonth)

    fun ymd(date: java.time.LocalDate): String = "%d.%02d.%02d".format(date.year, date.monthValue, date.dayOfMonth)
}

/** 单次穿着成本：未定价或未穿过时无意义，返回 null */
fun costPerWear(price: Double, timesWorn: Int): Double? =
    if (price <= 0.0 || timesWorn <= 0) null else price / timesWorn
