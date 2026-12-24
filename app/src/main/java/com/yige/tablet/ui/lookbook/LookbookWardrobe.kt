package com.yige.tablet.ui.lookbook

import com.yige.tablet.data.db.ItemEntity

/** 陈列单品与衣橱单品的关联键：lookId/pieceId */
fun pieceKey(lookId: String, pieceId: String): String = "$lookId/$pieceId"

/** 衣橱品类 → 陈列尺码档位（shoes → 鞋履，accessory → 配饰，其它 → 服装） */
fun kindForCategory(category: String): String = when (category) {
    "shoes" -> "shoes"
    "accessory" -> "accessory"
    else -> "apparel"
}

/**
 * 用衣橱单品解析陈列单品：名称 / 价格 / 尺码档位都取自衣橱，缩略图用衣橱单品图。
 * 手动关联优先；手动关联的单品已从衣橱删除时回退到默认关联；都没有则保留静态数据并标记未关联。
 */
fun resolveLookPiece(
    lookId: String,
    piece: LookPiece,
    itemsById: Map<String, ItemEntity>,
    links: Map<String, String>,
): LookPiece {
    val override = links[pieceKey(lookId, piece.id)]
    val overrideItem = override?.let(itemsById::get)
    val defaultItem = if (overrideItem == null) piece.itemId?.let(itemsById::get) else null
    val item = overrideItem ?: defaultItem ?: return piece.copy(wardrobeItem = null)
    return piece.copy(
        name = item.nameZh,
        price = item.price,
        kind = kindForCategory(item.category),
        itemId = item.id,
        wardrobeItem = item,
    )
}

fun resolveLooks(looks: List<Look>, items: List<ItemEntity>, links: Map<String, String>): List<Look> {
    if (items.isEmpty() && links.isEmpty()) return looks
    val byId = items.associateBy { it.id }
    return looks.map { look ->
        look.copy(pieces = look.pieces.map { resolveLookPiece(look.id, it, byId, links) })
    }
}
