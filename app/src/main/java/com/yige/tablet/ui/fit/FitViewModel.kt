package com.yige.tablet.ui.fit

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yige.tablet.AppContainer
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.db.OutfitEntity
import com.yige.tablet.data.db.Seed
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.util.normalizeSeason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class FitViewModel(private val container: AppContainer) : ViewModel() {

    val outfits: StateFlow<List<OutfitWithItems>> = container.outfitRepository.observeOutfits()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val seasonFilterFlow = MutableStateFlow<String?>(null)

    /** 按季节筛选展示的搭配（只影响「选择搭配」列表，不影响换装逻辑） */
    var seasonFilter by mutableStateOf<String?>(null)
        private set

    val visibleOutfits: StateFlow<List<OutfitWithItems>> =
        combine(outfits, seasonFilterFlow) { list, season ->
            if (season == null) list else list.filter { normalizeSeason(it.outfit.season) == season }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectSeasonFilter(value: String?) {
        seasonFilter = value
        seasonFilterFlow.value = value
    }

    fun clearFitItems() {
        fitItems = emptyList()
    }

    var phase by mutableStateOf<FitPhase>(FitPhase.Idle)
        private set

    var fitItems by mutableStateOf<List<ItemEntity>>(emptyList())
        private set

    var selectedOutfitId by mutableStateOf<String?>(null)
        private set

    var toastMessage by mutableStateOf<String?>(null)
        private set

    private var generateJob: Job? = null

    /** 最近一次选中的照片（用户上传或示例），重试 / 返回编辑 / 取消后回到这张 */
    private var lastPhoto: Uri? = null

    private fun resetToReady() {
        phase = FitPhase.Ready(lastPhoto ?: SAMPLE_PHOTO)
    }

    fun consumeToast() {
        toastMessage = null
    }

    private fun toast(message: String) {
        toastMessage = message
    }

    fun setPhoto(uri: Uri) {
        generateJob?.cancel()
        lastPhoto = uri
        phase = FitPhase.Ready(uri)
    }

    fun useSamplePhoto() {
        generateJob?.cancel()
        lastPhoto = SAMPLE_PHOTO
        phase = FitPhase.Ready(SAMPLE_PHOTO)
        toast("已使用示例照片")
    }

    fun setPendingItems(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val items = container.database.itemDao().getItems(ids)
            fitItems = items
            toast("已从衣橱带入 ${items.size} 件单品")
        }
    }

    fun selectOutfit(outfit: OutfitWithItems) {
        selectedOutfitId = outfit.id
        fitItems = outfit.items
    }

    fun removeItem(id: String) {
        fitItems = fitItems.filterNot { it.id == id }
    }

    fun startGenerate() {
        val ready = phase
        if (ready !is FitPhase.Ready) return
        if (generateJob?.isActive == true) return
        generateJob?.cancel()
        generateJob = viewModelScope.launch {
            val baseOutfit = resolveBaseOutfit()
            phase = FitPhase.Generating(stage = 0, progress = 0.25f)
            val result = container.fitService.generate(ready.photo, baseOutfit, fitItems) { stage ->
                phase = FitPhase.Generating(stage = stage, progress = (stage + 1) / 4f)
            }
            result.fold(
                onSuccess = { uri ->
                    delay(350)
                    phase = FitPhase.Done(uri, saved = false)
                    toast("换装完成 · 已保留原姿势与场景")
                },
                onFailure = { error ->
                    phase = FitPhase.Failed(
                        message = error.message ?: "生成失败，请重试",
                        retryable = true,
                    )
                    toast(error.message ?: "生成失败，请重试")
                },
            )
        }
    }

    /** 取当前选中的搭配；缓存为空时直接读库，库里一套都没有时用带入单品 + 预置造型兜底，换装始终可点可用 */
    private suspend fun resolveBaseOutfit(): OutfitWithItems {
        val cached = outfits.value
        cached.firstOrNull { it.id == selectedOutfitId }?.let { return it }
        cached.firstOrNull()?.let { return it }
        val fresh = container.outfitRepository.getOutfits()
        fresh.firstOrNull { it.id == selectedOutfitId }?.let { return it }
        fresh.firstOrNull()?.let { return it }
        val seed = Seed.outfits.first()
        return OutfitWithItems(
            outfit = OutfitEntity(
                id = seed.id,
                date = seed.date,
                season = seed.season,
                label = seed.label,
                figureImage = seed.lookImage,
                photoImage = "figures/photo-${seed.id}.jpg",
                palette = seed.palette,
                createdAt = 0L,
            ),
            items = fitItems,
        )
    }

    fun retry() {
        val failed = phase
        if (failed is FitPhase.Failed) {
            resetToReady()
        }
    }

    /** 切离视图 / 退后台：取消生成回到 Ready */
    fun cancelIfGenerating() {
        val generating = phase
        if (generating is FitPhase.Generating) {
            generateJob?.cancel()
            resetToReady()
            toast("已取消生成")
        }
    }

    fun backToEdit() {
        val done = phase
        if (done is FitPhase.Done) {
            resetToReady()
        }
    }

    /** 保存结果到 MediaStore（API 29+ 免权限；API 28 及以下需要 WRITE_EXTERNAL_STORAGE，写不出则提示） */
    fun saveToGallery() {
        val done = phase
        if (done !is FitPhase.Done) return
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = container.appContext.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "yige-${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= 29) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YIGE")
                        }
                    }
                    val collection = if (Build.VERSION.SDK_INT >= 29) {
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    }
                    val item = resolver.insert(collection, values) ?: error("无法写入相册")
                    resolver.openOutputStream(item)?.use { out ->
                        val source = if (done.result.scheme == "file") {
                            File(done.result.path!!).inputStream()
                        } else {
                            resolver.openInputStream(done.result) ?: error("无法读取结果图")
                        }
                        source.use { it.copyTo(out) }
                    } ?: error("无法写入相册")
                    "已保存到相册"
                }.getOrElse { "保存失败：${it.message}" }
            }
            toast(message)
            if (message == "已保存到相册") {
                phase = FitPhase.Done(done.result, saved = true)
            }
        }
    }

    companion object {
        private val SAMPLE_PHOTO: Uri = Uri.parse("file:///android_asset/figures/photo-a.jpg")

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { FitViewModel(container) }
        }
    }
}
