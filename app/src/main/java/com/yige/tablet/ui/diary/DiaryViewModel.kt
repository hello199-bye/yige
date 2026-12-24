package com.yige.tablet.ui.diary

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yige.tablet.AppContainer
import com.yige.tablet.data.db.FigureEntity
import com.yige.tablet.data.repo.OutfitWithItems
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.random.Random

class DiaryViewModel(private val container: AppContainer) : ViewModel() {

    val outfits: StateFlow<List<OutfitWithItems>> = container.outfitRepository.observeOutfits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val figures: StateFlow<Map<String, FigureEntity>> = container.figureRepository.observeFigures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    var currentIndex by mutableStateOf(0)
        private set

    var generating by mutableStateOf(false)
        private set

    var generatingProgress by mutableFloatStateOf(0f)
        private set

    private var generateJob: Job? = null

    val current: OutfitWithItems?
        get() = outfits.value.let { list ->
            if (list.isEmpty()) null else list[currentIndex.coerceIn(0, list.lastIndex)]
        }

    fun next() {
        val size = outfits.value.size
        if (size == 0) return
        currentIndex = (currentIndex + 1) % size
    }

    fun prev() {
        val size = outfits.value.size
        if (size == 0) return
        currentIndex = (currentIndex - 1 + size) % size
    }

    fun generated(outfitId: String): Boolean =
        figures.value[outfitId]?.framesJson?.isNotBlank() == true

    /** 「生成 360° 立体形象」：进度随机递增（ceil(random*18)，每 220ms 一次，≥100 完成） */
    fun generate360() {
        val outfit = current ?: return
        val outfitId = outfit.id
        if (generating || generated(outfitId)) return
        generating = true
        generatingProgress = 0f
        generateJob?.cancel()
        generateJob = viewModelScope.launch {
            var progress = 0f
            while (progress < 100f) {
                delay(220)
                progress += ceil(Random.nextFloat() * 18f)
                generatingProgress = progress.coerceAtMost(100f)
            }
            // 12 帧占位：同一张抠图重复 12 次（替换为真实 12 视角位图时改这里）
            val frames = (1..12).joinToString(",", "[", "]") { "\"${outfit.outfit.figureImage}\"" }
            container.figureRepository.save(
                FigureEntity(
                    id = "fig-$outfitId",
                    outfitId = outfitId,
                    cutoutPath = outfit.outfit.figureImage,
                    photoPath = outfit.outfit.photoImage,
                    framesJson = frames,
                    createdAt = System.currentTimeMillis(),
                )
            )
            generating = false
        }
    }

    fun deleteCurrent() {
        val outfit = current ?: return
        viewModelScope.launch {
            container.outfitRepository.delete(outfit.id)
            currentIndex = currentIndex.coerceAtMost((outfits.value.size - 1).coerceAtLeast(0))
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { DiaryViewModel(container) }
        }
    }
}
