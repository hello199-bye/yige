package com.yige.tablet.data.closet

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 从其他 App 分享进来的内容：文本（商品链接/口令）或图片（商品截图） */
sealed interface SharedImport {
    data class Text(val text: String) : SharedImport
    data class Image(val uri: Uri) : SharedImport
}

/** 链接导入后预填到「添加单品」弹层的字段 */
data class SharePrefill(
    val name: String = "",
    val category: String = "tops",
    val colorName: String = "浅花灰",
)

/** 进程内单次分享载荷：MainActivity 接收 Intent 后发布，衣橱页取走后清空 */
object SharedImportBus {
    private val _pending = MutableStateFlow<SharedImport?>(null)
    val pending: StateFlow<SharedImport?> = _pending

    fun publish(payload: SharedImport) {
        _pending.value = payload
    }

    fun consume() {
        _pending.value = null
    }
}
