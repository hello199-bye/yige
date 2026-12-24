package com.yige.tablet.data.db

import java.time.LocalDate

/**
 * 预置数据：11 件基础衣橱单品 + 3 套日记（首次启动且表空时写入）；
 * 另有 18 件「陈列补充」单品（[lookbookExtras]），对应环形陈列 9 套造型里基础衣橱没有的单品，
 * 迁移 3→4 时自动补进已有衣橱，保证陈列页每件单品都能关联到衣橱并同步价格。
 *
 * 日记人物图直接复用陈列页的 9 张原始人体模型图（looks/look-1..9.png）：
 * 开工日 → look-1（针织开衫 + 吊带 + 牛仔裤 + 板鞋）、见朋友 → look-3（吊带 + 短裙 + 厚底鞋）、
 * 通勤 → look-2（卫衣 + 工装裤 + 复古跑鞋），与原型中三套日记的搭配一一对应。
 */
object Seed {

    data class ItemSeed(
        val id: String, val nameZh: String, val nameEn: String,
        val category: String, val colorName: String, val hex: Long, val imageKey: String,
        val price: Double = 0.0,
    )

    val baseItems = listOf(
        ItemSeed("cardigan", "米白短款针织开衫", "Crop Knit Cardigan", "outerwear", "奶油白", 0xFFF7F1E6, "cardigan", 132.0),
        ItemSeed("camisole", "白色罗纹吊带", "Ribbed Cami Top", "tops", "本白", 0xFFF6F4EE, "camisole", 58.0),
        ItemSeed("jeans", "浅蓝直筒牛仔裤", "Light Straight Jeans", "bottoms", "水洗蓝", 0xFFEDF1F7, "jeans", 168.0),
        ItemSeed("sneaker", "白色复古板鞋", "White Court Sneaker", "shoes", "纯白", 0xFFF6F4EF, "sneaker", 98.0),
        ItemSeed("skirt", "白色荷叶边短裙", "Tiered Ruffle Skirt", "bottoms", "本白", 0xFFF8F1F3, "skirt", 96.0),
        ItemSeed("chunky", "粉色厚底运动鞋", "Chunky Platform Sneaker", "shoes", "藕粉", 0xFFFBEFF2, "chunky", 120.0),
        ItemSeed("bag", "米色腋下包", "Shoulder Bag", "accessory", "燕麦色", 0xFFF8F1E6, "bag", 198.0),
        ItemSeed("hoodie", "浅灰宽松卫衣", "Oversized Hoodie", "tops", "浅花灰", 0xFFF1F1EE, "hoodie", 148.0),
        ItemSeed("cargo", "橄榄绿工装裤", "Cargo Pants", "bottoms", "橄榄绿", 0xFFEFF0E7, "cargo", 128.0),
        ItemSeed("cap", "橄榄绿棒球帽", "Baseball Cap", "accessory", "橄榄绿", 0xFFEFF0E7, "cap", 38.0),
        ItemSeed("retro", "米色复古跑鞋", "Retro Runner", "shoes", "米白", 0xFFF7F3E9, "retro", 118.0),
    )

    /** 环形陈列其余造型用到的单品（look-4..9 等），迁移 3→4 时补进衣橱 */
    val lookbookExtras = listOf(
        ItemSeed("trench", "奶油白长款风衣", "Long Trench Coat", "outerwear", "奶油白", 0xFFF7F1E6, "trench", 298.0),
        ItemSeed("turtleneck", "本白高领针织衫", "Turtleneck Knit", "tops", "本白", 0xFFF6F4EE, "sweater", 88.0),
        ItemSeed("wide-trousers", "浅花灰阔腿西裤", "Wide-leg Trousers", "bottoms", "浅花灰", 0xFFF1F1EE, "trousers", 138.0),
        ItemSeed("chelsea", "黑色切尔西靴", "Chelsea Boots", "shoes", "黑色", 0xFFE2E2E4, "boots", 158.0),
        ItemSeed("crew-hoodie", "燕麦色圆领卫衣", "Crew Sweatshirt", "tops", "燕麦色", 0xFFF8F1E6, "sweater", 218.0),
        ItemSeed("canvas-shoes", "纯白帆布鞋", "Canvas Sneakers", "shoes", "纯白", 0xFFF6F4EF, "sneaker", 48.0),
        ItemSeed("shirt", "水洗蓝宽松衬衫", "Relaxed Shirt", "tops", "水洗蓝", 0xFFEDF1F7, "shirt", 118.0),
        ItemSeed("pleated-skirt", "浅花灰百褶短裙", "Pleated Mini Skirt", "bottoms", "浅花灰", 0xFFF1F1EE, "skirt", 88.0),
        ItemSeed("mary-jane", "黑色玛丽珍鞋", "Mary Jane Shoes", "shoes", "黑色", 0xFFE2E2E4, "chunky", 108.0),
        ItemSeed("slip-dress", "燕麦色缎面吊带裙", "Satin Slip Dress", "dress", "燕麦色", 0xFFF8F1E6, "dress", 248.0),
        ItemSeed("ankle-boots", "黑色粗跟短靴", "Block-heel Ankle Boots", "shoes", "黑色", 0xFFE2E2E4, "boots", 98.0),
        ItemSeed("down-jacket", "黑色短款羽绒服", "Cropped Down Jacket", "outerwear", "黑色", 0xFFE0DFDD, "trench", 268.0),
        ItemSeed("fleece-joggers", "浅花灰抓绒束脚裤", "Fleece Joggers", "bottoms", "浅花灰", 0xFFF1F1EE, "cargo", 88.0),
        ItemSeed("trail-shoes", "米白户外跑鞋", "Trail Running Shoes", "shoes", "米白", 0xFFF7F3E9, "retro", 128.0),
        ItemSeed("beanie", "橄榄绿罗纹针织帽", "Ribbed Beanie", "accessory", "橄榄绿", 0xFFEFF0E7, "beanie", 48.0),
        ItemSeed("long-cardigan", "燕麦色长款针织开衫", "Long Knit Cardigan", "outerwear", "燕麦色", 0xFFF8F1E6, "cardigan", 108.0),
        ItemSeed("lounge-pants", "本白休闲家居裤", "Lounge Pants", "bottoms", "本白", 0xFFF6F4EE, "trousers", 78.0),
        ItemSeed("slippers", "藕粉居家拖鞋", "House Slippers", "shoes", "藕粉", 0xFFFBEFF2, "chunky", 58.0),
    )

    val items = baseItems + lookbookExtras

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
                        price = s.price,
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
