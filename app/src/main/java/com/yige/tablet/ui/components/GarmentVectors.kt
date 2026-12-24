package com.yige.tablet.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * 11 件单品插画（原型的 GARMENT_SVG 转 ImageVector，viewBox 0 0 100 100）。
 * 描边统一 rgba(60,55,48,.22) 1.2；填色为单品自身色系。
 * 若拿到原始 GARMENT_SVG 路径，直接替换对应 path 即可。
 */
object GarmentVectors {

    private val strokeColor = Color(0x383C3730)

    private fun garment(name: String, fillHex: Long, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(name, 100.dp, 100.dp, 100f, 100f)
        paths.forEach { path ->
            builder.addPath(
                pathData = addPathNodes(path),
                fill = SolidColor(Color(fillHex)),
                stroke = SolidColor(strokeColor),
                strokeLineWidth = 1.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    val cardigan: ImageVector by lazy {
        garment(
            "cardigan", 0xFFF3ECDD,
            "M32 16 L42 26 L47 20 L50 24 L53 20 L58 26 L68 16 L78 28 L72 38 L70 86 L30 86 L28 38 L22 28 Z",
            "M50 24 L50 86",
        )
    }

    val camisole: ImageVector by lazy {
        garment(
            "camisole", 0xFFF3F1EA,
            "M38 20 L46 28 L50 25 L54 28 L62 20 L64 26 L61 88 L39 88 L36 26 Z",
            "M42 26 L44 88",
            "M58 26 L56 88",
        )
    }

    val jeans: ImageVector by lazy {
        garment(
            "jeans", 0xFFE3EAF3,
            "M30 14 L70 14 L67 88 L55 88 L50 44 L45 88 L33 88 Z",
            "M50 14 L50 30",
            "M34 22 L66 22",
        )
    }

    val sneaker: ImageVector by lazy {
        garment(
            "sneaker", 0xFFF6F4EF,
            "M16 66 Q16 58 26 56 L44 50 Q54 44 62 50 L76 56 Q84 60 82 68 L80 76 L18 76 Z",
            "M18 68 L80 68",
            "M40 52 L42 60",
            "M50 48 L53 58",
            "M60 52 L62 60",
        )
    }

    val skirt: ImageVector by lazy {
        garment(
            "skirt", 0xFFF6EFF1,
            "M39 16 L61 16 L76 86 L24 86 Z",
            "M30 66 Q50 74 70 66",
            "M46 16 L46 34",
            "M54 16 L54 34",
        )
    }

    val chunky: ImageVector by lazy {
        garment(
            "chunky", 0xFFF7E9EE,
            "M16 60 Q16 52 26 50 L44 46 Q54 40 62 46 L76 52 Q84 56 82 64 L82 72 L18 72 Z",
            "M16 64 L82 64",
            "M40 48 L42 56",
            "M52 44 L54 54",
        )
    }

    val bag: ImageVector by lazy {
        garment(
            "bag", 0xFFF3ECDA,
            "M30 36 L70 36 L76 76 L24 76 Z",
            "M40 36 Q40 18 50 18 Q60 18 60 36",
            "M24 46 L32 46",
        )
    }

    val hoodie: ImageVector by lazy {
        garment(
            "hoodie", 0xFFEBEBE8,
            "M32 22 L42 30 L50 26 L58 30 L68 22 L78 34 L74 44 L72 86 L28 86 L26 44 L22 34 Z",
            "M42 30 Q50 42 58 30",
            "M40 66 L60 66",
        )
    }

    val cargo: ImageVector by lazy {
        garment(
            "cargo", 0xFFE2E4D6,
            "M30 14 L70 14 L67 88 L55 88 L50 44 L45 88 L33 88 Z",
            "M33 40 L40 40 L40 52 L33 52 Z",
            "M60 40 L67 40 L67 52 L60 52 Z",
        )
    }

    val cap: ImageVector by lazy {
        garment(
            "cap", 0xFFE3E5D5,
            "M28 56 Q28 28 50 28 Q72 28 72 56 L82 62 L28 62 Z",
            "M50 28 L50 56",
            "M28 56 L82 56",
        )
    }

    val retro: ImageVector by lazy {
        garment(
            "retro", 0xFFF5F0E3,
            "M16 62 Q16 54 26 52 L42 46 Q52 42 60 48 L74 54 Q82 58 80 66 L78 74 L18 74 Z",
            "M16 66 L80 66",
            "M36 52 L38 60",
            "M48 47 L50 57",
            "M60 50 L62 58",
        )
    }

    fun byKey(key: String): ImageVector = when (key) {
        "cardigan" -> cardigan
        "camisole" -> camisole
        "jeans" -> jeans
        "sneaker" -> sneaker
        "skirt" -> skirt
        "chunky" -> chunky
        "bag" -> bag
        "hoodie" -> hoodie
        "cargo" -> cargo
        "cap" -> cap
        "retro" -> retro
        else -> cardigan
    }
}
