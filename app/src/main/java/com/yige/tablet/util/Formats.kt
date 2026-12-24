package com.yige.tablet.util

import androidx.compose.ui.graphics.Color
import java.text.DecimalFormat
import java.util.Locale

object Formats {
    private val money = DecimalFormat("0.00")
    private val moneyInt = DecimalFormat("0")

    /** ¥132 / ¥246.60 —— 有角分显示两位，否则整数 */
    fun price(currency: String, value: Double): String =
        if (value % 1.0 == 0.0) "$currency${moneyInt.format(value)}" else "$currency${money.format(value)}"

    fun price(currency: String, value: Float): String = price(currency, value.toDouble())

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
