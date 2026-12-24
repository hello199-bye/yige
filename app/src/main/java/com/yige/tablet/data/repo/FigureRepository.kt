package com.yige.tablet.data.repo

import com.yige.tablet.data.db.FigureEntity
import com.yige.tablet.data.db.YigeDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FigureRepository(private val db: YigeDatabase) {
    private val dao = db.figureDao()

    fun observeFigures(): Flow<Map<String, FigureEntity>> =
        dao.observeFigures().map { list -> list.associateBy { it.outfitId } }

    suspend fun getByOutfit(outfitId: String): FigureEntity? = dao.getByOutfit(outfitId)

    suspend fun save(figure: FigureEntity) = dao.upsert(figure)
}
