package com.yige.tablet.data.repo

import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.YigeDatabase
import kotlinx.coroutines.flow.Flow

class ItemRepository(private val db: YigeDatabase) {
    private val dao = db.itemDao()

    fun observeItems(category: String? = null): Flow<List<ItemEntity>> = dao.observeByCategory(category)

    fun searchItems(category: String?, query: String): Flow<List<ItemEntity>> = dao.search(category, query)

    fun observeItem(id: String): Flow<ItemEntity?> = dao.observeItem(id)

    suspend fun get(id: String): ItemEntity? = dao.getItem(id)

    suspend fun add(item: ItemEntity) = dao.upsert(item)

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun incrementWear(id: String) = dao.incrementWear(id)
}
