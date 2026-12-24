package com.yige.tablet.data.repo

import androidx.room.withTransaction
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.OutfitEntity
import com.yige.tablet.data.db.OutfitItemEntity
import com.yige.tablet.data.db.OutfitItemJoin
import com.yige.tablet.data.db.YigeDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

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

    fun observeOutfits(): Flow<List<OutfitWithItems>> =
        dao.observeJoin().map { rows -> rows.groupToOutfits() }

    suspend fun getOutfits(): List<OutfitWithItems> = dao.observeJoin().first().groupToOutfits()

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

    /** JOIN 行 → 分组，outfit 保持 date 降序、items 保持 position 升序 */
    private fun List<OutfitItemJoin>.groupToOutfits(): List<OutfitWithItems> {
        if (isEmpty()) return emptyList()
        val result = LinkedHashMap<String, Pair<OutfitEntity, MutableList<Pair<Int, ItemEntity>>>>()
        for (row in this) {
            val entry = result.getOrPut(row.oId) { row.toOutfit() to mutableListOf() }
            entry.second.add(row.position to row.toItem())
        }
        return result.values.map { (outfit, list) ->
            OutfitWithItems(outfit, list.sortedBy { it.first }.map { it.second })
        }
    }
}
