package com.yige.tablet.data.repo

import androidx.room.withTransaction
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.YigeDatabase
import kotlinx.coroutines.flow.Flow

class ItemRepository(private val db: YigeDatabase) {
    private val dao = db.itemDao()

    fun observeItems(category: String? = null): Flow<List<ItemEntity>> = dao.observeByCategory(category)

    fun searchItems(category: String?, query: String): Flow<List<ItemEntity>> = dao.search(category, query)

    fun observeItem(id: String): Flow<ItemEntity?> = dao.observeItem(id)

    suspend fun get(id: String): ItemEntity? = dao.getItem(id)

    suspend fun getItems(ids: List<String>): List<ItemEntity> = dao.getItems(ids)

    suspend fun add(item: ItemEntity) = dao.upsert(item)

    /** 删除单品时同步解除穿搭关联，避免 outfit_items 留下孤儿行 */
    suspend fun delete(id: String) {
        db.withTransaction {
            db.outfitDao().deleteLinksByItems(listOf(id))
            dao.delete(id)
        }
    }

    suspend fun deleteAll(ids: List<String>) {
        if (ids.isEmpty()) return
        db.withTransaction {
            db.outfitDao().deleteLinksByItems(ids)
            dao.deleteAll(ids)
        }
    }

    suspend fun updateCategory(ids: List<String>, category: String) {
        if (ids.isNotEmpty()) dao.updateCategory(ids, category)
    }

    suspend fun updatePrice(ids: List<String>, price: Double) {
        if (ids.isNotEmpty()) dao.updatePrice(ids, price)
    }

    suspend fun incrementWear(id: String) = dao.incrementWear(id)

    suspend fun incrementWear(ids: List<String>) {
        if (ids.isNotEmpty()) dao.incrementWearAll(ids.distinct())
    }
}
