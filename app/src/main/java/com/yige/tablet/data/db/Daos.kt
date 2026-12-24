package com.yige.tablet.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE (:category IS NULL OR category = :category) ORDER BY createdAt ASC")
    fun observeByCategory(category: String?): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id")
    fun observeItem(id: String): Flow<ItemEntity?>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItem(id: String): ItemEntity?

    @Query("SELECT * FROM items WHERE id IN (:ids)")
    suspend fun getItems(ids: List<String>): List<ItemEntity>

    @Query(
        """
        SELECT * FROM items
        WHERE (:category IS NULL OR category = :category)
          AND (:query = '' OR nameZh LIKE '%' || :query || '%'
               OR nameEn LIKE '%' || :query || '%'
               OR colorName LIKE '%' || :query || '%')
        ORDER BY createdAt ASC
        """
    )
    fun search(category: String?, query: String): Flow<List<ItemEntity>>

    @Upsert
    suspend fun upsert(item: ItemEntity)

    @Upsert
    suspend fun upsertAll(items: List<ItemEntity>)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE items SET timesWorn = timesWorn + 1 WHERE id = :id")
    suspend fun incrementWear(id: String)

    @Query("UPDATE items SET timesWorn = timesWorn + 1 WHERE id IN (:ids)")
    suspend fun incrementWearAll(ids: List<String>)

    @Query("UPDATE items SET category = :category WHERE id IN (:ids)")
    suspend fun updateCategory(ids: List<String>, category: String)

    @Query("UPDATE items SET price = :price WHERE id IN (:ids)")
    suspend fun updatePrice(ids: List<String>, price: Double)

    @Query("DELETE FROM items WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<String>)

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int
}

@Dao
interface OutfitDao {
    @Query("SELECT * FROM outfits ORDER BY date DESC")
    fun observeOutfits(): Flow<List<OutfitEntity>>

    @Query("SELECT * FROM outfits ORDER BY date DESC")
    suspend fun getOutfits(): List<OutfitEntity>

    @Query("SELECT * FROM outfits WHERE id = :id")
    suspend fun getOutfit(id: String): OutfitEntity?

    @Query("SELECT COUNT(*) FROM outfits")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(outfit: OutfitEntity)

    @Upsert
    suspend fun upsertAll(outfits: List<OutfitEntity>)

    @Query("DELETE FROM outfits WHERE id = :id")
    suspend fun delete(id: String)

    @Query(
        """
        SELECT o.id AS oId, o.date AS oDate, o.season AS oSeason, o.label AS oLabel,
               o.figureImage AS oFigure, o.photoImage AS oPhoto, o.palette AS oPalette,
               o.createdAt AS oCreatedAt,
               oi.position AS position,
               i.id AS itemId, i.nameZh AS nameZh, i.nameEn AS nameEn, i.category AS category,
               i.colorName AS colorName, i.swatchHex AS swatchHex, i.imageKey AS imageKey,
               i.timesWorn AS timesWorn, i.createdAt AS itemCreatedAt, i.imagePath AS imagePath,
               i.price AS price
        FROM outfit_items oi
        JOIN items i ON i.id = oi.itemId
        JOIN outfits o ON o.id = oi.outfitId
        ORDER BY o.date DESC, oi.position ASC
        """
    )
    fun observeJoin(): Flow<List<OutfitItemJoin>>

    // ---- outfit_items ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<OutfitItemEntity>)

    @Query("DELETE FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun deleteLinks(outfitId: String)

    @Query("DELETE FROM outfit_items WHERE itemId IN (:itemIds)")
    suspend fun deleteLinksByItems(itemIds: List<String>)

    @Query("SELECT itemId FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun itemIdsOf(outfitId: String): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM outfit_items WHERE outfitId = :outfitId AND itemId = :itemId)")
    suspend fun contains(outfitId: String, itemId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: OutfitItemEntity)

    @Query("DELETE FROM outfit_items WHERE outfitId = :outfitId AND itemId = :itemId")
    suspend fun deleteLink(outfitId: String, itemId: String)

    @Query("SELECT COALESCE(MAX(position), -1) FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun maxPosition(outfitId: String): Int
}

@Dao
interface FigureDao {
    @Query("SELECT * FROM figures")
    fun observeFigures(): Flow<List<FigureEntity>>

    @Query("SELECT * FROM figures WHERE outfitId = :outfitId LIMIT 1")
    suspend fun getByOutfit(outfitId: String): FigureEntity?

    @Upsert
    suspend fun upsert(figure: FigureEntity)

    @Query("DELETE FROM figures WHERE outfitId = :outfitId")
    suspend fun deleteByOutfit(outfitId: String)
}
