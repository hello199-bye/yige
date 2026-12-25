package com.yige.tablet.ui.diary

import android.net.Uri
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
import com.yige.tablet.data.prefs.encodeDiaryFilter
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.util.normalizeSeason
import com.yige.tablet.util.seasonLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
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

/** 某个季节的穿搭汇总 */
data class SeasonStat(val key: String, val label: String, val outfits: Int, val items: Int)

/** 某个月的穿搭汇总 */
data class MonthStat(val year: Int, val month: Int, val label: String, val outfits: Int, val items: Int)

/** 日记统计：本月 / 累计 / 按季节 / 近 N 个月 */
data class DiaryStats(
    val monthOutfits: Int,
    val monthItems: Int,
    val totalOutfits: Int,
    val totalItems: Int,
    val seasons: List<SeasonStat>,
    val months: List<MonthStat>,
)

/** 汇总统计（纯函数，便于单测）：季节按春→夏→秋→冬固定顺序，月份为截至 today 的最近 months 个月（旧→新） */
internal fun diaryStats(outfits: List<OutfitWithItems>, today: LocalDate = LocalDate.now(), months: Int = 6): DiaryStats {
    val current = YearMonth.from(today)
    val seasonKeys = listOf("SPRING", "SUMMER", "AUTUMN", "WINTER")
    val seasons = seasonKeys.map { key ->
        val list = outfits.filter { normalizeSeason(it.outfit.season) == key }
        SeasonStat(key = key, label = seasonLabel(key), outfits = list.size, items = list.sumOf { it.items.size })
    }
    val monthStats = (months - 1 downTo 0).map { back ->
        val target = current.minusMonths(back.toLong())
        val list = outfits.filter { YearMonth.from(it.outfit.date) == target }
        MonthStat(year = target.year, month = target.monthValue, label = "${target.monthValue}月", outfits = list.size, items = list.sumOf { it.items.size })
    }
    return DiaryStats(
        monthOutfits = outfits.count { YearMonth.from(it.outfit.date) == current },
        monthItems = outfits.filter { YearMonth.from(it.outfit.date) == current }.sumOf { it.items.size },
        totalOutfits = outfits.size,
        totalItems = outfits.sumOf { it.items.size },
        seasons = seasons,
        months = monthStats,
    )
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

    /** 正在生成 360° 形象的穿搭 id（进度条只显示给这一套） */
    var generatingOutfitId by mutableStateOf<String?>(null)
        private set

    /** 最近一次生成完成的穿搭 id（图片流刷新前短暂兜底，避免完成瞬间重复触发或提示丢失） */
    var lastCompletedOutfitId by mutableStateOf<String?>(null)
        private set

    private var generateJob: Job? = null

    fun isGenerating(outfitId: String): Boolean = generating && generatingOutfitId == outfitId

    init {
        // 恢复上次的筛选（季节 / 360° 形象 / 日期排序）
        viewModelScope.launch {
            val stored = container.settingsStore.settings.first().diaryFilter ?: return@launch
            val figure = runCatching { DiaryFigureFilter.valueOf(stored.figure) }.getOrDefault(DiaryFigureFilter.ALL)
            seasonFilter = stored.season
            figureFilter = figure
            oldestFirst = stored.oldestFirst
            filterFlow.value = DiaryFilter(season = stored.season, figure = figure, oldestFirst = stored.oldestFirst)
        }
    }

    private fun persistFilter() {
        val json = encodeDiaryFilter(seasonFilter, figureFilter.name, oldestFirst)
        viewModelScope.launch { container.settingsStore.setDiaryFilter(json) }
    }

    fun selectSeasonFilter(value: String?) {
        seasonFilter = value
        filterFlow.value = filterFlow.value.copy(season = value)
        persistFilter()
    }

    fun selectFigureFilter(value: DiaryFigureFilter) {
        figureFilter = value
        filterFlow.value = filterFlow.value.copy(figure = value)
        persistFilter()
    }

    fun selectOldestFirst(value: Boolean) {
        oldestFirst = value
        filterFlow.value = filterFlow.value.copy(oldestFirst = value)
        persistFilter()
    }

    fun resetFilter() {
        seasonFilter = null
        figureFilter = DiaryFigureFilter.ALL
        oldestFirst = false
        filterFlow.value = DiaryFilter()
        persistFilter()
    }

    fun generated(outfitId: String): Boolean =
        figures.value[outfitId]?.framesJson?.isNotBlank() == true

    /** 「生成 360° 立体形象」：进度随机递增（ceil(random*18)，每 220ms 一次，≥100 完成） */
    fun generate360(outfit: OutfitWithItems) {
        val outfitId = outfit.id
        if (generating || generated(outfitId) || lastCompletedOutfitId == outfitId) return
        generating = true
        generatingOutfitId = outfitId
        lastCompletedOutfitId = null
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
            val frames = buildJsonArray {
                repeat(Figure360.FRAME_COUNT) { add(JsonPrimitive(outfit.outfit.figureImage)) }
            }.toString()
            // 生成期间这套穿搭可能已被删除：还在才写入形象
            if (container.outfitRepository.getOutfit(outfitId) != null) {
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
                lastCompletedOutfitId = outfitId
            }
            generatingOutfitId = null
            generating = false
        }
    }

    /** 删除穿搭记录：同时移除 360° 形象与日记复制的图片文件（files/diary/outfit-<id>.png） */
    fun deleteOutfit(outfitId: String) {
        viewModelScope.launch {
            if (generatingOutfitId == outfitId) {
                generateJob?.cancel()
                generating = false
                generatingProgress = 0f
                generatingOutfitId = null
            }
            if (lastCompletedOutfitId == outfitId) lastCompletedOutfitId = null
            val outfit = container.outfitRepository.getOutfit(outfitId)?.outfit
            container.outfitRepository.delete(outfitId)
            val diaryDir = File(container.appContext.filesDir, "diary")
            val diaryDirPath = runCatching { diaryDir.canonicalPath }.getOrDefault(diaryDir.absolutePath)
            val ownFiles = listOfNotNull(outfit?.figureImage, outfit?.photoImage)
                .filter { it.startsWith("file:") }
                .mapNotNull { uri -> runCatching { Uri.parse(uri).path }.getOrNull()?.let(::File) }
                .filter { f -> runCatching { f.canonicalFile.parentFile?.path == diaryDirPath }.getOrDefault(false) && f.exists() }
                .distinct()
            if (ownFiles.isNotEmpty()) {
                withContext(Dispatchers.IO) { ownFiles.forEach { runCatching { it.delete() } } }
            }
        }
    }

    /** 重置数据后收尾：停止生成并清空生成状态 */
    fun resetAfterDataWipe() {
        generateJob?.cancel()
        generating = false
        generatingProgress = 0f
        generatingOutfitId = null
        lastCompletedOutfitId = null
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { DiaryViewModel(container) }
        }
    }
}
