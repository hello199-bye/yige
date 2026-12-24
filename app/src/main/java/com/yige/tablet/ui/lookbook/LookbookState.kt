package com.yige.tablet.ui.lookbook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * 组件对外选项（对应 ModelRingLookbookEngine 的 options）。
 * 嵌入衣格时：chrome = NONE、background = #F4F1EC、brand = "衣格"、
 * dropName = "2026 冬季系列"、currency = "¥"、bundleDiscount = 0.1、
 * autoplayInterval = 6000。
 */
data class LookbookOptions(
    val looks: List<Look> = defaultLooks,
    val active: Int = 0,
    val view: LookView = LookView.RING,
    val brand: String = "衣格",
    val tagline: String = "2026 冬季系列",
    val dropName: String = "2026 冬季系列",
    val receiptLine: String = "感谢光临 · 本次搭配已记录",
    val currency: String = "$",
    val bundleDiscount: Float = 0.1f,
    val background: Long = 0xFFF4F1EC,
    val autoplay: Boolean = true,
    val autoplayInterval: Int = 5000,
    val chrome: Chrome = Chrome.BAR,
    val reducedMotion: Boolean = false,
    val onSelect: (Look, Int) -> Unit = { _, _ -> },
    val onViewChange: (LookView) -> Unit = {},
    val onLookOpen: (Look, Int) -> Unit = { _, _ -> },
    val onCartChange: (List<CartEntry>) -> Unit = {},
    /** 已替换为自定义人体图的造型 id 集合（决定「恢复默认」是否可用） */
    val customLookIds: Set<String> = emptySet(),
    /** 请求为某套造型更换人体图（宿主负责选图与抠图） */
    val onReplaceFigure: (Look, Int) -> Unit = { _, _ -> },
    /** 请求恢复某套造型的默认人体图 */
    val onResetFigure: (Look, Int) -> Unit = { _, _ -> },
)

/**
 * 组件控制器：状态 + 操作。由宿主（衣格「陈列」页）在 view 级 remember 持有，
 * 切走再回来状态保留。多实例各自持有自己的 controller，互不共享。
 */
class LookbookController(initialActive: Int = 0) {

    var active by mutableStateOf(initialActive)
        internal set
    var view by mutableStateOf(LookView.RING)
        internal set
    var detail by mutableStateOf<Int?>(null)
        internal set
    var panel by mutableStateOf(false)
        internal set
    var cartOpen by mutableStateOf(false)
        internal set
    var cart by mutableStateOf<List<CartEntry>>(emptyList())
        internal set

    /** 自动播放是否处于用户暂停（▶ 恢复播放） */
    var userPaused by mutableStateOf(false)
        internal set

    /** 详情中需要聚焦展开尺码的单品（点胶囊 / 热点进入时设置） */
    var focusPieceId by mutableStateOf<String?>(null)

    val playing: Boolean get() = !userPaused

    fun next() = goTo(active + 1)

    fun prev() = goTo(active - 1)

    fun goTo(index: Int) {
        val n = defaultLooks.size
        active = ((index % n) + n) % n
    }

    fun setView(value: LookView) {
        view = value
    }

    fun openDetail(index: Int? = null) {
        detail = index ?: active
        cartOpen = false
    }

    fun closeDetail() {
        detail = null
    }

    fun openPanel() {
        panel = true
        cartOpen = false
    }

    fun closePanel() {
        panel = false
    }

    fun toggleCart() {
        cartOpen = !cartOpen
    }

    fun pause() {
        userPaused = true
    }

    fun resume() {
        userPaused = false
    }

    internal fun addToCart(entries: List<CartEntry>) {
        cart = cart + entries
    }

    internal fun clearCart() {
        cart = emptyList()
    }

    internal fun restoreCart(entries: List<CartEntry>) {
        cart = entries
    }
}

@Composable
fun rememberLookbookController(initialActive: Int = 0): LookbookController =
    remember { LookbookController(initialActive) }
