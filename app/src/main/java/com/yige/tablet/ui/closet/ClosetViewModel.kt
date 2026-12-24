package com.yige.tablet.ui.closet

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yige.tablet.AppContainer
import com.yige.tablet.data.closet.GarmentImageStore
import com.yige.tablet.data.closet.SharePrefill
import com.yige.tablet.data.closet.SharedLinkImporter
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.util.Formats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ClosetSort(val label: String) {
    DEFAULT("默认"),
    PRICE_ASC("价格从低到高"),
    PRICE_DESC("价格从高到低"),
    WORN_DESC("穿过最多"),
    NEWEST("最近添加"),
}

enum class PriceBand(val label: String) {
    ALL("全部"),
    UNPRICED("未定价"),
    UNDER_100("100 以下"),
    FROM_100_TO_200("100–200"),
    OVER_200("200 以上"),
}

data class ClosetFilter(
    val category: String? = null,
    val query: String = "",
    val priceBand: PriceBand = PriceBand.ALL,
    val colorName: String? = null,
    val sort: ClosetSort = ClosetSort.DEFAULT,
)

/** 在数据库查询（品类 + 关键词）结果上叠加价格区间 / 颜色 / 排序 */
internal fun applyClosetFilter(items: List<ItemEntity>, filter: ClosetFilter): List<ItemEntity> {
    val filtered = items.filter { item ->
        val priceOk = when (filter.priceBand) {
            PriceBand.ALL -> true
            PriceBand.UNPRICED -> item.price <= 0.0
            PriceBand.UNDER_100 -> item.price > 0.0 && item.price < 100.0
            PriceBand.FROM_100_TO_200 -> item.price >= 100.0 && item.price <= 200.0
            PriceBand.OVER_200 -> item.price > 200.0
        }
        val colorOk = filter.colorName == null || item.colorName == filter.colorName
        priceOk && colorOk
    }
    return when (filter.sort) {
        ClosetSort.DEFAULT -> filtered
        ClosetSort.PRICE_ASC -> filtered.sortedWith(
            compareBy<ItemEntity> { if (it.price <= 0.0) Double.MAX_VALUE else it.price }.thenBy { it.createdAt },
        )
        ClosetSort.PRICE_DESC -> filtered.sortedWith(
            compareByDescending<ItemEntity> { it.price }.thenByDescending { it.createdAt },
        )
        ClosetSort.WORN_DESC -> filtered.sortedWith(
            compareByDescending<ItemEntity> { it.timesWorn }.thenBy { it.createdAt },
        )
        ClosetSort.NEWEST -> filtered.sortedByDescending { it.createdAt }
    }
}

/** 复制衣橱清单用的纯文本：每行「名称 · 品类 · 颜色 · 价格」 */
internal fun closetExportText(items: List<ItemEntity>, currency: String): String =
    items.joinToString("\n") { item ->
        val category = closetCategoryZh[item.category] ?: item.category
        val price = if (item.price > 0.0) Formats.price(currency, item.price) else "未定价"
        "${item.nameZh} · $category · ${item.colorName} · $price"
    }

@OptIn(ExperimentalCoroutinesApi::class)
class ClosetViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow(ClosetFilter())

    val items: StateFlow<List<ItemEntity>> = filter
        .flatMapLatest { f ->
            container.itemRepository.searchItems(f.category, f.query.trim())
                .map { list -> applyClosetFilter(list, f) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 全部单品（供筛选面板列出可选颜色） */
    val allItems: StateFlow<List<ItemEntity>> = container.itemRepository.observeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var category by mutableStateOf<String?>(null)
        private set

    var query by mutableStateOf("")
        private set

    var priceBand by mutableStateOf(PriceBand.ALL)
        private set

    var colorName by mutableStateOf<String?>(null)
        private set

    var sort by mutableStateOf(ClosetSort.DEFAULT)
        private set

    /** 筛选面板里生效的条件（不含页面上直接可见的品类胶囊与搜索词） */
    val hasActiveSheetFilters: Boolean
        get() = priceBand != PriceBand.ALL || colorName != null || sort != ClosetSort.DEFAULT

    /** 任一筛选 / 搜索条件生效 */
    val hasAnyFilter: Boolean
        get() = category != null || query.isNotEmpty() || hasActiveSheetFilters

    var selected by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 待添加单品的衣物照片文件名（已导入私有目录）；null = 还在导入或导入失败 */
    var pendingImageName by mutableStateOf<String?>(null)
        private set

    var importingImage by mutableStateOf(false)
        private set

    /** 分享链接导入时的提示文案（平台风控降级 / 已读取成功等），显示在添加弹层内 */
    var shareHint by mutableStateOf<String?>(null)
        private set

    /** 分享链接解析出的预填字段（名称 / 品类 / 主色） */
    var sharePrefill by mutableStateOf<SharePrefill?>(null)
        private set

    var toastMessage by mutableStateOf<String?>(null)
        private set

    private var importSeq = 0

    fun consumeToast() {
        toastMessage = null
    }

    fun selectCategory(value: String?) {
        category = value
        filter.value = filter.value.copy(category = value)
    }

    fun updateQuery(value: String) {
        query = value
        filter.value = filter.value.copy(query = value)
    }

    fun selectPriceBand(value: PriceBand) {
        priceBand = value
        filter.value = filter.value.copy(priceBand = value)
    }

    fun selectColorName(value: String?) {
        colorName = value
        filter.value = filter.value.copy(colorName = value)
    }

    fun selectSort(value: ClosetSort) {
        sort = value
        filter.value = filter.value.copy(sort = value)
    }

    /** 只重置筛选面板里的条件（价格 / 颜色 / 排序），保留品类胶囊与搜索词 */
    fun resetSheetFilters() {
        priceBand = PriceBand.ALL
        colorName = null
        sort = ClosetSort.DEFAULT
        filter.value = filter.value.copy(priceBand = PriceBand.ALL, colorName = null, sort = ClosetSort.DEFAULT)
    }

    /** 重置全部筛选条件（品类 / 搜索 / 价格 / 颜色 / 排序） */
    fun resetAllFilters() {
        category = null
        query = ""
        priceBand = PriceBand.ALL
        colorName = null
        sort = ClosetSort.DEFAULT
        filter.value = ClosetFilter()
    }

    fun toggleSelect(id: String) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun clearSelection() {
        selected = emptySet()
    }

    /** 选完图后调用：把相册 URI 导入应用私有目录（先 AI 抠出衣服主体），供「添加单品」弹层预览与持久化 */
    fun prepareImage(uri: Uri) {
        discardPendingImage()
        shareHint = null
        val seq = ++importSeq
        importingImage = true
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) { GarmentImageStore.import(container.appContext, uri) }
            if (seq != importSeq) {
                if (imported != null) withContext(Dispatchers.IO) { GarmentImageStore.remove(container.appContext, imported.fileName) }
                return@launch
            }
            importingImage = false
            if (imported != null) {
                pendingImageName = imported.fileName
                if (imported.cutOut) {
                    shareHint = shareHint?.let { "$it · 已自动去除背景" } ?: "已自动去除背景，只保留衣服"
                }
            } else {
                toastMessage = "无法读取所选图片，请换一张"
            }
        }
    }

    /** 确认添加后调用：照片归新单品所有，不再作为待添加临时图清理 */
    fun commitPendingImage() {
        importSeq++
        pendingImageName = null
        importingImage = false
    }

    /** 取消添加 / 关闭弹层：删除已导入的临时照片 */
    fun discardPendingImage() {
        importSeq++
        importingImage = false
        val name = pendingImageName
        pendingImageName = null
        if (name != null) {
            viewModelScope.launch(Dispatchers.IO) { GarmentImageStore.remove(container.appContext, name) }
        }
    }

    /** 关闭弹层时清空分享导入的提示与预填 */
    fun clearShareState() {
        shareHint = null
        sharePrefill = null
    }

    fun updateShareHint(text: String?) {
        shareHint = text
    }

    /**
     * 从其他 App 分享的文本里导入单品：提取链接 → 识别平台。
     * 淘宝等强风控平台不抓取，只给提示；普通网页尽力读取标题与主图。
     * 返回 false 表示文本里没有链接。
     */
    fun importFromSharedText(text: String): Boolean {
        val url = SharedLinkImporter.extractUrl(text) ?: return false
        discardPendingImage()
        clearShareState()
        val platform = SharedLinkImporter.detectPlatform(url)
        if (SharedLinkImporter.isBlockedPlatform(platform)) {
            shareHint = "链接来自${platform}，需要登录无法自动读取，请补充照片并填写名称"
            return true
        }
        val seq = ++importSeq
        importingImage = true
        viewModelScope.launch {
            val fetched = withContext(Dispatchers.IO) { SharedLinkImporter.fetch(url) }
            if (seq != importSeq) return@launch
            val imported = fetched.imageBytes?.let {
                withContext(Dispatchers.IO) { GarmentImageStore.importBytes(container.appContext, it) }
            }
            if (seq != importSeq) {
                if (imported != null) withContext(Dispatchers.IO) { GarmentImageStore.remove(container.appContext, imported.fileName) }
                return@launch
            }
            importingImage = false
            pendingImageName = imported?.fileName
            val cleaned = fetched.title?.let { SharedLinkImporter.cleanTitle(it) }.orEmpty()
            if (cleaned.isNotEmpty()) {
                val guess = SharedLinkImporter.guessMeta(cleaned)
                sharePrefill = SharePrefill(name = cleaned, category = guess.category, colorName = guess.colorName)
            }
            val cut = imported?.cutOut == true
            shareHint = when {
                cleaned.isNotEmpty() && imported != null ->
                    if (cut) "已从链接读取标题与图片，并自动去除背景，请核对后添加" else "已从链接读取标题与图片，请核对后添加"
                cleaned.isNotEmpty() -> "已读取标题，未找到商品图，请补充照片"
                imported != null ->
                    if (cut) "已读取商品图并自动去除背景，请填写名称" else "已读取商品图，请填写名称"
                else -> "未能读取该网页的商品信息，请补充照片并填写名称"
            }
        }
        return true
    }

    fun addItem(item: ItemEntity) {
        viewModelScope.launch {
            container.itemRepository.add(item)
            // 新单品的品类/名称/价格可能不匹配当前筛选，清掉所有筛选与搜索，保证添加后立刻可见
            if (category != null) selectCategory(null)
            if (query.isNotEmpty()) updateQuery("")
            resetSheetFilters()
        }
    }

    /** 编辑已有单品；换了照片时保存后清理旧图片文件 */
    fun updateItem(item: ItemEntity, replacedImageName: String?) {
        viewModelScope.launch {
            container.itemRepository.add(item)
            if (replacedImageName != null && replacedImageName != item.imagePath) {
                withContext(Dispatchers.IO) { GarmentImageStore.remove(container.appContext, replacedImageName) }
            }
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            val imageName = container.itemRepository.get(id)?.imagePath
            container.itemRepository.delete(id)
            if (imageName != null) {
                withContext(Dispatchers.IO) { GarmentImageStore.remove(container.appContext, imageName) }
            }
        }
    }

    fun itemsForFit(): List<String> = selected.take(4)

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ClosetViewModel(container) }
        }
    }
}
