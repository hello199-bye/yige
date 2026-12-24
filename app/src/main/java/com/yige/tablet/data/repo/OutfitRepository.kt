package com.yige.tablet.data.repo

import androidx.room.withTransaction
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.OutfitEntity
import com.yige.tablet.data.db.OutfitItemEntity
import com.yige.tablet.data.db.OutfitItemJoin
import com.yige.tablet.data.db.YigeDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** 领域模型：日记套 + 按 position 排序的单品 */
data class OutfitWithItems(
    val outfit: OutfitEntity,
    val items: List<ItemEntity>,
) {
    val id: String get() = outfit.id
    val palette: List<String> get() = outfit.palette
    val itemCount: Int get() = items.size
}

class OutfitRepository(private val db: YigeDatabase) {

    private val dao = db.outfitDao()

    /** 以 outfits 表为主组装：关联单品缺失（被删 / 关联丢失）的搭配仍保留，items 为空列表 */
    fun observeOutfits(): Flow<List<OutfitWithItems>> =
        combine(dao.observeOutfits(), dao.observeJoin()) { outfits, rows ->
            val itemsByOutfit = rows.groupItemsByOutfit()
            outfits.map { outfit -> OutfitWithItems(outfit, itemsByOutfit[outfit.id].orEmpty()) }
        }

    suspend fun getOutfits(): List<OutfitWithItems> {
        val itemsByOutfit = dao.observeJoin().first().groupItemsByOutfit()
        return dao.getOutfits().map { outfit -> OutfitWithItems(outfit, itemsByOutfit[outfit.id].orEmpty()) }
    }

    suspend fun getOutfit(id: String): OutfitWithItems? =
        observeOutfits().first().firstOrNull { it.id == id }

    suspend fun save(outfit: OutfitEntity, itemIds: List<String>) {
        db.withTransaction {
            dao.upsert(outfit)
            dao.deleteLinks(outfit.id)
            dao.insertLinks(
                itemIds.mapIndexed { index, itemId ->
                    OutfitItemEntity(outfitId = outfit.id, itemId = itemId, position = index)
                }
            )
        }
    }

    suspend fun delete(id: String) {
        db.withTransaction {
            dao.deleteLinks(id)
            dao.delete(id)
            db.figureDao().deleteByOutfit(id)
        }
    }

    suspend fun toggleItemInOutfit(outfitId: String, itemId: String) {
        db.withTransaction {
            if (dao.contains(outfitId, itemId)) {
                dao.deleteLink(outfitId, itemId)
            } else {
                val pos = dao.maxPosition(outfitId) + 1
                dao.insertLink(OutfitItemEntity(outfitId = outfitId, itemId = itemId, position = pos))
            }
        }
    }

    suspend fun incrementWear(itemId: String) = db.itemDao().incrementWear(itemId)

    /** JOIN 行按 outfit 分组，items 保持 position 升序 */
    private fun List<OutfitItemJoin>.groupItemsByOutfit(): Map<String, List<ItemEntity>> =
        groupBy { it.oId }.mapValues { (_, rows) ->
            rows.sortedBy { it.position }.map { it.toItem() }
        }
}
