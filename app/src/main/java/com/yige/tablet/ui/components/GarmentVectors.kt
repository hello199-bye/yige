package com.yige.tablet.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * 18 件单品插画（原型的 GARMENT_SVG 转 ImageVector，viewBox 0 0 100 100）。
 * 描边统一 rgba(60,55,48,.22) 1.2；填色为单品自身色系。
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

    val trench: ImageVector by lazy {
        garment(
            "trench", 0xFFF3ECDD,
            "M34 12 L44 22 L50 18 L56 22 L66 12 L78 24 L74 36 L72 88 L28 88 L26 36 L22 24 Z",
            "M28 52 L72 52",
            "M50 18 L46 42",
            "M50 18 L54 42",
        )
    }

    val sweater: ImageVector by lazy {
        garment(
            "sweater", 0xFFF1EFE8,
            "M34 20 L42 24 L58 24 L66 20 L80 32 L74 44 L70 86 L30 86 L26 44 L20 32 Z",
            "M40 20 L60 20",
            "M40 28 L60 28",
            "M30 78 L70 78",
        )
    }

    val trousers: ImageVector by lazy {
        garment(
            "trousers", 0xFFE9E9E6,
            "M30 12 L70 12 L78 88 L54 88 L50 40 L46 88 L22 88 Z",
            "M50 12 L50 30",
            "M36 22 L64 22",
        )
    }

    val boots: ImageVector by lazy {
        garment(
            "boots", 0xFFE6E4E1,
            "M36 14 L60 14 L62 56 L76 62 Q86 64 84 74 L84 82 L34 82 L34 56 Z",
            "M34 74 L84 74",
            "M36 26 L60 26",
        )
    }

    val dress: ImageVector by lazy {
        garment(
            "dress", 0xFFEFE8DE,
            "M38 16 L44 26 L50 22 L56 26 L62 16 L64 26 L78 86 L22 86 L36 26 Z",
            "M36 46 L64 46",
            "M44 46 L40 86",
            "M56 46 L60 86",
        )
    }

    val shirt: ImageVector by lazy {
        garment(
            "shirt", 0xFFE6EDF5,
            "M34 16 L44 24 L50 22 L56 24 L66 16 L76 28 L70 38 L70 86 L30 86 L30 38 L24 28 Z",
            "M50 22 L50 86",
            "M44 24 L50 32 L56 24",
        )
    }

    val beanie: ImageVector by lazy {
        garment(
            "beanie", 0xFFE3E5D5,
            "M26 62 Q26 26 50 26 Q74 26 74 62 L74 70 L26 70 Z",
            "M26 62 L74 62",
            "M26 70 L74 70",
            "M26 78 Q50 84 74 78",
            "M50 26 L50 70",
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
        "trench" -> trench
        "sweater" -> sweater
        "trousers" -> trousers
        "boots" -> boots
        "dress" -> dress
        "shirt" -> shirt
        "beanie" -> beanie
        else -> cardigan
    }
}
