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
import com.yige.tablet.util.normalizeSeason
import com.yige.tablet.util.seasonLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.random.Random

enum class DiaryFigureFilter(val label: String) {
    ALL("全部"),
    GENERATED("已生成"),
    NOT_GENERATED("未生成"),
}

data class DiaryFilter(
    /** 标准化季节：SPRING / SUMMER / AUTUMN / WINTER；null = 全部 */
    val season: String? = null,
    val figure: DiaryFigureFilter = DiaryFigureFilter.ALL,
    val oldestFirst: Boolean = false,
)

/** 日记筛选：季节 + 360° 生成状态 + 日期排序 */
internal fun applyDiaryFilter(
    outfits: List<OutfitWithItems>,
    figures: Map<String, FigureEntity>,
    filter: DiaryFilter,
): List<OutfitWithItems> {
    val filtered = outfits.filter { o ->
        val seasonOk = filter.season == null || normalizeSeason(o.outfit.season) == filter.season
        val hasFigure = figures[o.id]?.framesJson?.isNotBlank() == true
        val figureOk = when (filter.figure) {
            DiaryFigureFilter.ALL -> true
            DiaryFigureFilter.GENERATED -> hasFigure
            DiaryFigureFilter.NOT_GENERATED -> !hasFigure
        }
        seasonOk && figureOk
    }
    return if (filter.oldestFirst) {
        filtered.sortedWith(compareBy<OutfitWithItems> { it.outfit.date }.thenBy { it.outfit.createdAt })
    } else {
        filtered.sortedWith(compareByDescending<OutfitWithItems> { it.outfit.date }.thenByDescending { it.outfit.createdAt })
    }
}

/** 复制 / 导出用的纯文本摘要：每套一行「日期 · 名称（季节，N 件）：单品1、单品2」 */
internal fun diaryExportText(outfits: List<OutfitWithItems>): String =
    outfits
        .sortedWith(compareByDescending<OutfitWithItems> { it.outfit.date }.thenByDescending { it.outfit.createdAt })
        .joinToString("\n") { o ->
            val date = o.outfit.date
            val head = "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · ${o.outfit.label}（${seasonLabel(o.outfit.season)}，${o.items.size} 件）"
            val names = o.items.joinToString("、") { it.nameZh }
            if (names.isEmpty()) head else "$head：$names"
        }

class DiaryViewModel(private val container: AppContainer) : ViewModel() {

    val outfits: StateFlow<List<OutfitWithItems>> = container.outfitRepository.observeOutfits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val figures: StateFlow<Map<String, FigureEntity>> = container.figureRepository.observeFigures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val filterFlow = MutableStateFlow(DiaryFilter())

    var seasonFilter by mutableStateOf<String?>(null)
        private set

    var figureFilter by mutableStateOf(DiaryFigureFilter.ALL)
        private set

    var oldestFirst by mutableStateOf(false)
        private set

    val hasActiveFilter: Boolean
        get() = seasonFilter != null || figureFilter != DiaryFigureFilter.ALL || oldestFirst

    /** 应用了季节 / 360° / 排序后的展示列表 */
    val visibleOutfits: StateFlow<List<OutfitWithItems>> =
        combine(outfits, figures, filterFlow) { list, figs, f -> applyDiaryFilter(list, figs, f) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var generating by mutableStateOf(false)
        private set

    var generatingProgress by mutableFloatStateOf(0f)
        private set

    private var generateJob: Job? = null

    fun selectSeasonFilter(value: String?) {
        seasonFilter = value
        filterFlow.value = filterFlow.value.copy(season = value)
    }

    fun selectFigureFilter(value: DiaryFigureFilter) {
        figureFilter = value
        filterFlow.value = filterFlow.value.copy(figure = value)
    }

    fun selectOldestFirst(value: Boolean) {
        oldestFirst = value
        filterFlow.value = filterFlow.value.copy(oldestFirst = value)
    }

    fun resetFilter() {
        seasonFilter = null
        figureFilter = DiaryFigureFilter.ALL
        oldestFirst = false
        filterFlow.value = DiaryFilter()
    }

    fun generated(outfitId: String): Boolean =
        figures.value[outfitId]?.framesJson?.isNotBlank() == true

    /** 「生成 360° 立体形象」：进度随机递增（ceil(random*18)，每 220ms 一次，≥100 完成） */
    fun generate360(outfit: OutfitWithItems) {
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

    fun deleteOutfit(outfitId: String) {
        viewModelScope.launch {
            container.outfitRepository.delete(outfitId)
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { DiaryViewModel(container) }
        }
    }
}
