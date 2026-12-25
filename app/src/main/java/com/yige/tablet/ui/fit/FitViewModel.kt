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
import com.yige.tablet.data.prefs.FitRecord
import com.yige.tablet.data.prefs.encodeFitFilter
import com.yige.tablet.data.prefs.encodeFitHistory
import com.yige.tablet.data.repo.OutfitWithItems
import com.yige.tablet.util.Formats
import com.yige.tablet.util.normalizeSeason
import com.yige.tablet.util.seasonForMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val MAX_FIT_HISTORY = 20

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

    /** 试穿历史（最新在前，最多 20 条，持久化在 DataStore） */
    val history: StateFlow<List<FitRecord>> = container.settingsStore.settings
        .map { it.fitHistory }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // 恢复上次的搭配季节筛选
        viewModelScope.launch {
            val stored = container.settingsStore.settings.first().fitFilter?.season
            if (stored != null) {
                seasonFilter = stored
                seasonFilterFlow.value = stored
            }
        }
    }

    fun selectSeasonFilter(value: String?) {
        seasonFilter = value
        seasonFilterFlow.value = value
        viewModelScope.launch { container.settingsStore.setFitFilter(encodeFitFilter(value)) }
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

    /** 本次换装使用的原图（用于「原图 vs 结果」对比） */
    var originalPhoto by mutableStateOf<Uri?>(null)
        private set

    /** 当前 Done 结果是否已存入日记 */
    var diarySaved by mutableStateOf(false)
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
        originalPhoto = uri
        diarySaved = false
        phase = FitPhase.Ready(uri)
    }

    fun useSamplePhoto() {
        generateJob?.cancel()
        lastPhoto = SAMPLE_PHOTO
        originalPhoto = SAMPLE_PHOTO
        diarySaved = false
        phase = FitPhase.Ready(SAMPLE_PHOTO)
        toast("已使用示例照片")
    }

    fun setPendingItems(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val byId = container.database.itemDao().getItems(ids).associateBy { it.id }
            // IN 查询不保证顺序：按衣橱里点选的顺序重排，已删单品自动忽略
            val items = ids.distinct().mapNotNull { byId[it] }
            if (items.isEmpty()) {
                toast("所选单品已不在衣橱中")
                return@launch
            }
            // 从衣橱带来的单品覆盖当前搭配，取消「选择搭配」的高亮
            selectedOutfitId = null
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
            val usedItems = if (fitItems.isNotEmpty()) fitItems else baseOutfit.items
            originalPhoto = ready.photo
            phase = FitPhase.Generating(stage = 0, progress = 0.25f)
            val result = container.fitService.generate(ready.photo, baseOutfit, fitItems) { stage ->
                phase = FitPhase.Generating(stage = stage, progress = (stage + 1) / 4f)
            }
            result.fold(
                onSuccess = { uri ->
                    delay(350)
                    diarySaved = false
                    phase = FitPhase.Done(uri, saved = false)
                    recordFitSuccess(resultUri = uri, photo = ready.photo, baseOutfit = baseOutfit, usedItems = usedItems)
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

    /** 生成成功：写入试穿历史 + 自动累加所穿单品的穿着次数 */
    private suspend fun recordFitSuccess(resultUri: Uri, photo: Uri, baseOutfit: OutfitWithItems, usedItems: List<ItemEntity>) {
        val now = System.currentTimeMillis()
        val id = "fit-$now"
        val record = FitRecord(
            id = id,
            createdAt = now,
            resultUri = resultUri.toString(),
            photoUri = storeInputPhoto(photo, id),
            outfitLabel = baseOutfit.outfit.label,
            itemIds = usedItems.map { it.id }.distinct(),
            itemNames = usedItems.map { it.nameZh }.distinct(),
            savedToDiary = false,
        )
        runCatching {
            val existing = container.settingsStore.settings.first().fitHistory
            val all = listOf(record) + existing
            container.settingsStore.setFitHistory(encodeFitHistory(all.take(MAX_FIT_HISTORY)))
            val dropped = all.drop(MAX_FIT_HISTORY)
            if (dropped.isNotEmpty()) {
                withContext(Dispatchers.IO) { dropped.forEach { cleanupRecordFiles(it) } }
            }
        }
        if (usedItems.isNotEmpty()) {
            runCatching { container.itemRepository.incrementWear(usedItems.map { it.id }.distinct()) }
        }
    }

    /** 相册选的照片复制到私有目录持久化（示例图直接用 asset 路径） */
    private fun storeInputPhoto(photo: Uri, id: String): String {
        val raw = photo.toString()
        if (raw.startsWith("file:///android_asset/") || raw.startsWith("file:///android_res/")) return raw
        return runCatching {
            val dir = File(container.appContext.filesDir, "fit_inputs").apply { mkdirs() }
            val target = File(dir, "$id.jpg")
            if (photo.scheme == "file") {
                val src = File(photo.path ?: return@runCatching raw)
                if (src.absolutePath.startsWith(dir.parentFile?.absolutePath ?: "")) return@runCatching raw
                src.copyTo(target, overwrite = true)
            } else {
                val input = container.appContext.contentResolver.openInputStream(photo) ?: return@runCatching raw
                input.use { src -> target.outputStream().use { out -> src.copyTo(out) } }
            }
            Uri.fromFile(target).toString()
        }.getOrDefault(raw)
    }

    /** 删除记录在私有目录里的结果图 / 原图（不碰 assets 与已存入日记的图） */
    private fun cleanupRecordFiles(record: FitRecord) {
        if (record.savedToDiary) return
        listOf(record.resultUri, record.photoUri).forEach { uriString ->
            val path = when {
                uriString.startsWith("file://") -> runCatching { Uri.parse(uriString).path }.getOrNull()
                uriString.startsWith("/") -> uriString
                else -> null
            } ?: return@forEach
            val root = container.appContext.filesDir.absolutePath
            if (path.startsWith(root)) runCatching { File(path).delete() }
        }
    }

    /** 把当前 Done 结果存入穿搭日记 */
    fun saveCurrentToDiary() {
        val done = phase as? FitPhase.Done ?: return
        if (diarySaved) {
            toast("已存入日记")
            return
        }
        viewModelScope.launch {
            val existing = history.value.firstOrNull { it.resultUri == done.result.toString() }
            val fallback = FitRecord(
                id = "fit-${System.currentTimeMillis()}",
                createdAt = System.currentTimeMillis(),
                resultUri = done.result.toString(),
                photoUri = (originalPhoto ?: lastPhoto ?: SAMPLE_PHOTO).toString(),
                outfitLabel = currentOutfitLabel(),
                itemIds = fitItems.map { it.id },
                itemNames = fitItems.map { it.nameZh },
            )
            val record = existing ?: fallback
            val ok = saveRecordToDiaryInternal(record, markHistory = existing != null)
            if (ok) {
                diarySaved = true
                toast("已存入日记")
            } else {
                toast("存入日记失败，请重试")
            }
        }
    }

    /** 把历史里的某次换装存入穿搭日记 */
    fun saveRecordToDiary(record: FitRecord) {
        if (record.savedToDiary) {
            toast("已存入日记")
            return
        }
        viewModelScope.launch {
            val ok = saveRecordToDiaryInternal(record, markHistory = true)
            toast(if (ok) "已存入日记" else "存入日记失败，请重试")
        }
    }

    private suspend fun saveRecordToDiaryInternal(record: FitRecord, markHistory: Boolean): Boolean = runCatching {
        val items = if (record.itemIds.isNotEmpty()) container.database.itemDao().getItems(record.itemIds) else emptyList()
        val timestamp = if (record.createdAt > 0L) record.createdAt else System.currentTimeMillis()
        val date: LocalDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        val palette = items
            .map { item -> "#%06X".format(0xFFFFFF and item.swatchHex.toInt()) }
            .take(4)
            .ifEmpty { listOf("#E9E1D2", "#A9BFD8", "#8A8F6A", "#3A3A3C") }
        val diaryFigure = withContext(Dispatchers.IO) { persistDiaryImage(record.resultUri, record.id) }
        val outfit = OutfitEntity(
            id = record.id,
            date = date,
            season = seasonForMonth(date.monthValue),
            label = "${Formats.mmdd(date)} 试穿",
            figureImage = diaryFigure,
            photoImage = record.photoUri.ifBlank { diaryFigure },
            palette = palette,
            createdAt = timestamp,
        )
        container.outfitRepository.save(outfit, items.map { it.id })
        if (markHistory) {
            val cur = container.settingsStore.settings.first().fitHistory
            val updated = cur.map { if (it.id == record.id) it.copy(savedToDiary = true) else it }
            container.settingsStore.setFitHistory(encodeFitHistory(updated))
        }
        true
    }.getOrDefault(false)

    /** 结果图复制一份到 files/diary/，避免清除缓存或删除历史记录后日记里图片失效 */
    private fun persistDiaryImage(resultUri: String, recordId: String): String = runCatching {
        val dir = File(container.appContext.filesDir, "diary").apply { mkdirs() }
        val target = File(dir, "outfit-$recordId.png")
        if (resultUri.startsWith("file://")) {
            val src = File(Uri.parse(resultUri).path ?: return@runCatching resultUri)
            if (src.exists()) {
                src.copyTo(target, overwrite = true)
                return@runCatching Uri.fromFile(target).toString()
            }
        }
        container.appContext.contentResolver.openInputStream(Uri.parse(resultUri))?.use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        }
        if (target.exists()) Uri.fromFile(target).toString() else resultUri
    }.getOrDefault(resultUri)

    /** 删除一条试穿历史（已存入日记的保留图片文件） */
    fun deleteRecord(record: FitRecord) {
        viewModelScope.launch {
            val cur = container.settingsStore.settings.first().fitHistory
            container.settingsStore.setFitHistory(encodeFitHistory(cur.filterNot { it.id == record.id }))
            withContext(Dispatchers.IO) { cleanupRecordFiles(record) }
            toast("已删除这条试穿记录")
        }
    }

    private fun currentOutfitLabel(): String {
        val cached = outfits.value
        return (cached.firstOrNull { it.id == selectedOutfitId } ?: cached.firstOrNull())?.outfit?.label.orEmpty()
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

    /** 重置数据后收尾：取消生成、清空带入单品与当前结果，回到初始状态 */
    fun resetAfterDataWipe() {
        generateJob?.cancel()
        fitItems = emptyList()
        selectedOutfitId = null
        lastPhoto = null
        originalPhoto = null
        diarySaved = false
        phase = FitPhase.Idle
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
