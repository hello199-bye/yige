package com.yige.tablet.data.db

import java.time.LocalDate

/**
 * 预置数据：11 件单品 + 3 套日记（首次启动且表空时写入）。
 *
 * 日记人物图直接复用陈列页的 9 张原始人体模型图（looks/look-1..9.png）：
 * 开工日 → look-1（针织开衫 + 吊带 + 牛仔裤 + 板鞋）、见朋友 → look-3（吊带 + 短裙 + 厚底鞋）、
 * 通勤 → look-2（卫衣 + 工装裤 + 复古跑鞋），与原型中三套日记的搭配一一对应。
 */
object Seed {

    data class ItemSeed(
        val id: String, val nameZh: String, val nameEn: String,
        val category: String, val colorName: String, val hex: Long, val imageKey: String,
    )

    val items = listOf(
        ItemSeed("cardigan", "米白短款针织开衫", "Crop Knit Cardigan", "outerwear", "奶油白", 0xFFF7F1E6, "cardigan"),
        ItemSeed("camisole", "白色罗纹吊带", "Ribbed Cami Top", "tops", "本白", 0xFFF6F4EE, "camisole"),
        ItemSeed("jeans", "浅蓝直筒牛仔裤", "Light Straight Jeans", "bottoms", "水洗蓝", 0xFFEDF1F7, "jeans"),
        ItemSeed("sneaker", "白色复古板鞋", "White Court Sneaker", "shoes", "纯白", 0xFFF6F4EF, "sneaker"),
        ItemSeed("skirt", "白色荷叶边短裙", "Tiered Ruffle Skirt", "bottoms", "本白", 0xFFF8F1F3, "skirt"),
        ItemSeed("chunky", "粉色厚底运动鞋", "Chunky Platform Sneaker", "shoes", "藕粉", 0xFFFBEFF2, "chunky"),
        ItemSeed("bag", "米色腋下包", "Shoulder Bag", "accessory", "燕麦色", 0xFFF8F1E6, "bag"),
        ItemSeed("hoodie", "浅灰宽松卫衣", "Oversized Hoodie", "tops", "浅花灰", 0xFFF1F1EE, "hoodie"),
        ItemSeed("cargo", "橄榄绿工装裤", "Cargo Pants", "bottoms", "橄榄绿", 0xFFEFF0E7, "cargo"),
        ItemSeed("cap", "橄榄绿棒球帽", "Baseball Cap", "accessory", "橄榄绿", 0xFFEFF0E7, "cap"),
        ItemSeed("retro", "米色复古跑鞋", "Retro Runner", "shoes", "米白", 0xFFF7F3E9, "retro"),
    )

    data class OutfitSeed(
        val id: String, val date: LocalDate, val season: String, val label: String,
        val palette: List<String>, val items: List<String>, val lookImage: String,
    )

    val outfits = listOf(
        OutfitSeed(
            "a", LocalDate.of(2026, 12, 23), "秋季", "12.23 开工日",
            listOf("#EFE7DA", "#A9BFD8", "#F7F5F0", "#D8CCBC"),
            listOf("cardigan", "camisole", "jeans", "sneaker"),
            lookImage = "looks/look-1.png",
        ),
        OutfitSeed(
            "b", LocalDate.of(2026, 12, 20), "夏季", "12.20 见朋友",
            listOf("#EBC9D2", "#FFFFFF", "#F5DCE0", "#D9C6DA"),
            listOf("camisole", "skirt", "chunky", "bag"),
            lookImage = "looks/look-3.png",
        ),
        OutfitSeed(
            "c", LocalDate.of(2026, 12, 18), "秋季", "12.18 通勤",
            listOf("#D9D9D5", "#707553", "#EFE9DC", "#C7C1B2"),
            listOf("hoodie", "cargo", "retro", "cap"),
            lookImage = "looks/look-2.png",
        ),
    )

    /** 每件单品的历史穿着次数：3 + (id.length * 7) % 9（与原型公式一致） */
    fun timesWorn(id: String): Int = 3 + (id.length * 7) % 9

    suspend fun seedIfEmpty(db: YigeDatabase) {
        val itemDao = db.itemDao()
        val outfitDao = db.outfitDao()
        if (itemDao.count() == 0) {
            val now = System.currentTimeMillis()
            itemDao.upsertAll(
                items.mapIndexed { index, s ->
                    ItemEntity(
                        id = s.id,
                        nameZh = s.nameZh,
                        nameEn = s.nameEn,
                        category = s.category,
                        colorName = s.colorName,
                        swatchHex = s.hex,
                        imageKey = s.imageKey,
                        timesWorn = timesWorn(s.id),
                        createdAt = now + index,
                    )
                }
            )
        }
        if (outfitDao.count() == 0) {
            val now = System.currentTimeMillis()
            outfitDao.upsertAll(
                outfits.mapIndexed { index, s ->
                    OutfitEntity(
                        id = s.id,
                        date = s.date,
                        season = s.season,
                        label = s.label,
                        figureImage = s.lookImage,
                        photoImage = "figures/photo-${s.id}.jpg",
                        palette = s.palette,
                        createdAt = now + index,
                    )
                }
            )
            outfitDao.insertLinks(
                outfits.flatMap { s ->
                    s.items.mapIndexed { pos, itemId ->
                        OutfitItemEntity(outfitId = s.id, itemId = itemId, position = pos)
                    }
                }
            )
        }
    }
}
