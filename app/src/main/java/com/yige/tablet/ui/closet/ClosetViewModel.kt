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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ClosetFilter(val category: String? = null, val query: String = "")

@OptIn(ExperimentalCoroutinesApi::class)
class ClosetViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow(ClosetFilter())

    val items: StateFlow<List<ItemEntity>> = filter
        .flatMapLatest { container.itemRepository.searchItems(it.category, it.query.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var category by mutableStateOf<String?>(null)
        private set

    var query by mutableStateOf("")
        private set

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
            // 新单品的品类/名称可能不匹配当前筛选，切回「全部」并清空搜索，保证添加后立刻可见
            if (category != null) selectCategory(null)
            if (query.isNotEmpty()) updateQuery("")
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
