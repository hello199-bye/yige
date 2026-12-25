package com.yige.tablet.ui.lookbook

import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.util.Formats
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

/**
 * 环形陈列组件的数据模型。
 *
 * 9 套造型的图片使用原版陈列原型（model-ring-lookbook.html）中的 9 张原始人体图
 * （looks/look-1..9.png 与 thumbs/look-1..9.png），foot 与热点坐标按原版数据对齐到新图；
 * 款名 / 单品名 / 价格 / 尺码统一使用中文。每件单品通过 itemId 关联衣橱单品，
 * 由宿主用实时衣橱数据解析（见 LookbookWardrobe.kt），名称与价格以衣橱为准。
 */

data class Hotspot(val x: Float, val y: Float) // 百分比坐标 0..100

data class LookPiece(
    val id: String,
    val name: String,
    val price: Double,
    val sizes: List<String>? = null,
    val kind: String? = null,          // apparel | shoes | accessory
    val image: String? = null,
    val hotspot: Hotspot? = null,
    val itemId: String? = null,        // 默认关联的衣橱单品 id（回退价格也取自预置数据）
    val wardrobeItem: ItemEntity? = null, // 宿主解析后填入：非空表示已关联且衣橱里存在
)

data class Look(
    val id: String,
    val name: String,
    val image: String,
    val thumbnail: String? = null,
    val shadow: String? = null,
    val foot: Float = 0f,
    val pieces: List<LookPiece> = emptyList(),
)

data class CartEntry(
    val lookId: String,
    val lookName: String,
    val pieceId: String,
    val pieceName: String,
    val price: Double,
    val size: String,
)

enum class LookView { RING, GRID }

enum class Chrome { BAR, NONE }

/** 陈列页人物上限（含默认人物与自建人物） */
const val MAX_LOOKS = 9

/** 单品默认尺码表：shoes → 40..45；accessory → 均码；其它 → S M L XL */
fun defaultSizesFor(kind: String?): List<String> = when (kind) {
    "shoes" -> listOf("40", "41", "42", "43", "44", "45")
    "accessory" -> listOf("均码")
    else -> listOf("S", "M", "L", "XL")
}

fun LookPiece.sizesOrDefault(): List<String> = sizes ?: defaultSizesFor(kind)

/** 品类中文名（详情行副标题） */
fun kindLabel(kind: String?): String = when (kind) {
    "shoes" -> "鞋履"
    "accessory" -> "配饰"
    else -> "服装"
}

/** 兼容旧版购物袋里持久化的英文尺码 */
fun sizeLabel(size: String): String = if (size.equals("One size", ignoreCase = true)) "均码" else size

/** 购物袋金额汇总：小计、整套优惠与合计；一套造型的全部单品都在购物袋里时按 bundleDiscount 立减 */
internal data class CartSummary(
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    val discountedLookNames: List<String>,
)

internal fun summarizeCart(cart: List<CartEntry>, looks: List<Look>, bundleDiscount: Float): CartSummary {
    val subtotal = cart.sumOf { it.price }
    val rate = bundleDiscount.toDouble().coerceIn(0.0, 1.0)
    val discountedLookIds = mutableSetOf<String>()
    val names = mutableListOf<String>()
    looks.filter { it.pieces.isNotEmpty() }.forEach { look ->
        val pieceIds = look.pieces.map { it.id }.toSet()
        val entries = cart.filter { it.lookId == look.id }
        if (entries.isNotEmpty() && entries.map { it.pieceId }.toSet().containsAll(pieceIds)) {
            discountedLookIds.add(look.id)
            val name = entries.first().lookName.ifBlank { look.name }
            if (name.isNotBlank() && names.none { it == name }) names.add(name)
        }
    }
    val discount = roundMoney(cart.filter { it.lookId in discountedLookIds }.sumOf { it.price } * rate)
    return CartSummary(
        subtotal = roundMoney(subtotal),
        discount = discount,
        total = roundMoney(subtotal - discount),
        discountedLookNames = names,
    )
}

internal fun roundMoney(value: Double): Double = (value * 100.0).roundToInt() / 100.0

/** 复制 / 分享用的纯文本购物袋清单（含折扣明细） */
internal fun cartExportText(cart: List<CartEntry>, looks: List<Look>, currency: String, bundleDiscount: Float): String {
    val summary = summarizeCart(cart, looks, bundleDiscount)
    val pct = (bundleDiscount * 100f).roundToInt()
    val lines = mutableListOf<String>()
    lines.add("衣格 YIGE · 购物袋清单")
    cart.forEach { entry ->
        lines.add("· ${entry.pieceName}（${entry.lookName} · ${sizeLabel(entry.size)}） ${Formats.price(currency, entry.price)}")
    }
    lines.add("小计 ${Formats.price(currency, summary.subtotal)}")
    if (pct > 0) {
        if (summary.discountedLookNames.isNotEmpty()) {
            lines.add("整套优惠 -$pct%（${summary.discountedLookNames.joinToString("、")}） -${Formats.price(currency, summary.discount)}")
        } else {
            lines.add("整套优惠：同一套造型单品齐全立减 $pct%")
        }
    }
    lines.add("合计 ${Formats.price(currency, summary.total)}")
    return lines.joinToString("\n")
}

/** 购物袋持久化（SettingsStore.cartJson）：重启后恢复上次未结算的单品与尺码 */
internal fun encodeCart(cart: List<CartEntry>): String = buildJsonArray {
    cart.forEach { e ->
        add(
            buildJsonObject {
                put("lookId", JsonPrimitive(e.lookId))
                put("lookName", JsonPrimitive(e.lookName))
                put("pieceId", JsonPrimitive(e.pieceId))
                put("pieceName", JsonPrimitive(e.pieceName))
                put("price", JsonPrimitive(e.price))
                put("size", JsonPrimitive(e.size))
            }
        )
    }
}.toString()

internal fun parseCart(raw: String?): List<CartEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    val array = runCatching { Json.parseToJsonElement(raw).jsonArray }.getOrNull() ?: return emptyList()
    return array.mapNotNull { el ->
        runCatching {
            val o = el.jsonObject
            val lookId = o["lookId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            val pieceId = o["pieceId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            if (lookId == null || pieceId == null) return@runCatching null
            CartEntry(
                lookId = lookId,
                lookName = o["lookName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                pieceId = pieceId,
                pieceName = o["pieceName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                price = runCatching { o["price"]?.jsonPrimitive?.double }.getOrNull() ?: 0.0,
                size = o["size"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
        }.getOrNull()
    }
}

private fun piece(id: String, itemId: String, name: String, price: Double, kind: String, hx: Float, hy: Float, sizes: List<String>? = null) =
    LookPiece(
        id = id, name = name, price = price, kind = kind, sizes = sizes,
        image = null, hotspot = Hotspot(hx, hy), itemId = itemId,
    )

val defaultLooks: List<Look> = listOf(
    Look(
        id = "look-1", name = "请勿打扰",
        image = "looks/look-1.png", thumbnail = "thumbs/look-1.png", foot = 0.0406f,
        pieces = listOf(
            piece("p1", "cardigan", "针织开衫", 132.0, "apparel", 74f, 32f),
            piece("p2", "camisole", "吊带背心", 58.0, "apparel", 50f, 41f),
            piece("p3", "jeans", "直筒牛仔裤", 168.0, "apparel", 50f, 53f),
            piece("p4", "sneaker", "复古板鞋", 98.0, "shoes", 50f, 88f),
        ),
    ),
    Look(
        id = "look-2", name = "随机播放",
        image = "looks/look-2.png", thumbnail = "thumbs/look-2.png", foot = 0.095f,
        pieces = listOf(
            piece("p1", "hoodie", "宽松卫衣", 148.0, "apparel", 80f, 35f),
            piece("p2", "cargo", "工装裤", 128.0, "apparel", 41f, 67f),
            piece("p3", "retro", "复古跑鞋", 118.0, "shoes", 38f, 85f),
        ),
    ),
    Look(
        id = "look-3", name = "单曲循环",
        image = "looks/look-3.png", thumbnail = "thumbs/look-3.png", foot = 0.0506f,
        pieces = listOf(
            piece("p1", "camisole", "真丝吊带", 58.0, "apparel", 80f, 38f),
            piece("p2", "skirt", "荷叶边短裙", 96.0, "apparel", 27f, 74f),
            piece("p3", "chunky", "厚底运动鞋", 120.0, "shoes", 72f, 91f),
        ),
    ),
    Look(
        id = "look-4", name = "信号丢失",
        image = "looks/look-4.png", thumbnail = "thumbs/look-4.png", foot = 0.0813f,
        pieces = listOf(
            piece("p1", "trench", "长款风衣", 298.0, "apparel", 72f, 32f),
            piece("p2", "turtleneck", "高领针织衫", 88.0, "apparel", 45f, 36f),
            piece("p3", "wide-trousers", "阔腿西裤", 138.0, "apparel", 42f, 62f),
            piece("p4", "chelsea", "切尔西靴", 158.0, "shoes", 40f, 87f),
        ),
    ),
    Look(
        id = "look-5", name = "离线模式",
        image = "looks/look-5.png", thumbnail = "thumbs/look-5.png", foot = 0.0506f,
        pieces = listOf(
            piece("p1", "crew-hoodie", "宽松圆领卫衣", 218.0, "apparel", 62f, 32f),
            piece("p2", "canvas-shoes", "帆布鞋", 48.0, "shoes", 43f, 92f),
            piece("p3", "jeans", "直筒牛仔裤", 168.0, "apparel", 45f, 74f),
            piece("p4", "cap", "棒球帽", 38.0, "accessory", 50f, 2f),
        ),
    ),
    Look(
        id = "look-6", name = "白噪音",
        image = "looks/look-6.png", thumbnail = "thumbs/look-6.png", foot = 0.0125f,
        pieces = listOf(
            piece("p1", "shirt", "宽松衬衫", 118.0, "apparel", 80f, 38f),
            piece("p2", "pleated-skirt", "百褶短裙", 88.0, "apparel", 72f, 66f),
            piece("p3", "mary-jane", "玛丽珍鞋", 108.0, "shoes", 35f, 83f),
        ),
    ),
    Look(
        id = "look-7", name = "A 面",
        image = "looks/look-7.png", thumbnail = "thumbs/look-7.png", foot = 0.0919f,
        pieces = listOf(
            piece("p1", "slip-dress", "缎面吊带裙", 248.0, "apparel", 63f, 32f),
            piece("p2", "ankle-boots", "粗跟短靴", 98.0, "shoes", 73f, 86f),
        ),
    ),
    Look(
        id = "look-8", name = "飞行模式",
        image = "looks/look-8.png", thumbnail = "thumbs/look-8.png", foot = 0.0462f,
        pieces = listOf(
            piece("p1", "down-jacket", "短款羽绒服", 268.0, "apparel", 20f, 34f),
            piece("p2", "fleece-joggers", "抓绒束脚裤", 88.0, "apparel", 37f, 74f),
            piece("p3", "trail-shoes", "户外跑鞋", 128.0, "shoes", 56f, 90f),
            piece("p4", "beanie", "罗纹针织帽", 48.0, "accessory", 50f, 4f),
        ),
    ),
    Look(
        id = "look-9", name = "慢时光",
        image = "looks/look-9.png", thumbnail = "thumbs/look-9.png", foot = 0.0619f,
        pieces = listOf(
            piece("p1", "long-cardigan", "长款针织开衫", 108.0, "apparel", 72f, 36f),
            piece("p2", "lounge-pants", "休闲家居裤", 78.0, "apparel", 40f, 66f),
            piece("p3", "slippers", "居家拖鞋", 58.0, "shoes", 40f, 90f),
        ),
    ),
)
