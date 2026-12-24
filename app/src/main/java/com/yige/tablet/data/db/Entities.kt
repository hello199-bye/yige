package com.yige.tablet.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey val id: String,
    val nameZh: String,
    val nameEn: String,
    val category: String,          // tops | outerwear | bottoms | dress | shoes | accessory
    val colorName: String,
    val swatchHex: Long,           // 0xFFF7F1E6 卡片底色
    val imageKey: String,          // GARMENT_SVG 键：cardigan / camisole / jeans …
    val timesWorn: Int,
    val createdAt: Long,
    val imagePath: String? = null, // 自定义衣物照片文件名（files/closet/ 下）；null 时用 imageKey 矢量图
    @ColumnInfo(defaultValue = "0")
    val price: Double = 0.0,       // 单品价格（0 = 未定价）；陈列页关联单品按此价格展示与合计
)

@Entity(tableName = "outfits")
data class OutfitEntity(
    @PrimaryKey val id: String,
    val date: LocalDate,
    val season: String,            // AUTUMN / SUMMER …
    val label: String,             // 12.23 开工日
    val figureImage: String,
    val photoImage: String,
    val palette: List<String>,     // 4 个 hex
    val createdAt: Long,
)

@Entity(tableName = "outfit_items")
data class OutfitItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val outfitId: String,
    val itemId: String,
    val position: Int,
)

@Entity(tableName = "figures")
data class FigureEntity(
    @PrimaryKey val id: String,
    val outfitId: String,
    val cutoutPath: String,
    val photoPath: String?,
    val framesJson: String?,       // 360° 12 帧本地路径 JSON；null = 单张静态
    val createdAt: Long,
)

/** JOIN 查询结果行：一次带出 outfit + item */
data class OutfitItemJoin(
    // outfit 字段
    val oId: String,
    val oDate: LocalDate,
    val oSeason: String,
    val oLabel: String,
    val oFigure: String,
    val oPhoto: String,
    val oPalette: List<String>,
    val oCreatedAt: Long,
    // link 字段
    val position: Int,
    // item 字段
    val itemId: String,
    val nameZh: String,
    val nameEn: String,
    val category: String,
    val colorName: String,
    val swatchHex: Long,
    val imageKey: String,
    val timesWorn: Int,
    val itemCreatedAt: Long,
    val imagePath: String?,
    val price: Double,
) {
    fun toOutfit() = OutfitEntity(oId, oDate, oSeason, oLabel, oFigure, oPhoto, oPalette, oCreatedAt)
    fun toItem() = ItemEntity(itemId, nameZh, nameEn, category, colorName, swatchHex, imageKey, timesWorn, itemCreatedAt, imagePath, price)
}
