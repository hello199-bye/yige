package com.yige.tablet.util

/** 兼容中文季节（种子数据用「秋季 / 夏季」）与英文写法，统一为 SPRING / SUMMER / AUTUMN / WINTER */
fun normalizeSeason(raw: String): String = when (val value = raw.trim().uppercase()) {
    "SPRING", "春", "春季" -> "SPRING"
    "SUMMER", "夏", "夏季" -> "SUMMER"
    "AUTUMN", "FALL", "秋", "秋季" -> "AUTUMN"
    "WINTER", "冬", "冬季" -> "WINTER"
    else -> value
}

fun seasonLabel(season: String): String = when (normalizeSeason(season)) {
    "SPRING" -> "春季"
    "SUMMER" -> "夏季"
    "AUTUMN" -> "秋季"
    "WINTER" -> "冬季"
    else -> season
}

/** 按月份推断季节：3-5 春、6-8 夏、9-11 秋、12/1/2 冬 */
fun seasonForMonth(month: Int): String = when (month) {
    in 3..5 -> "SPRING"
    in 6..8 -> "SUMMER"
    in 9..11 -> "AUTUMN"
    else -> "WINTER"
}

/** 筛选用的季节选项：标准化 key 与中文名 */
val seasonOptions = listOf(
    "SPRING" to "春季",
    "SUMMER" to "夏季",
    "AUTUMN" to "秋季",
    "WINTER" to "冬季",
)
