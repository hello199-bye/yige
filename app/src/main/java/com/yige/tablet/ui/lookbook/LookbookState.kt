package com.yige.tablet.ui.lookbook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    /** 用户自建的人物 id 集合（没有默认人体图，不显示「恢复默认」） */
    val addedLookIds: Set<String> = emptySet(),
    /** 人物数量上限（默认人物 + 自建人物合计） */
    val maxLooks: Int = MAX_LOOKS,
    /** 请求为某套造型更换人体图（宿主负责选图与抠图） */
    val onReplaceFigure: (Look, Int) -> Unit = { _, _ -> },
    /** 请求恢复某套造型的默认人体图 */
    val onResetFigure: (Look, Int) -> Unit = { _, _ -> },
    /** 请求添加一个新人物（宿主负责选图、抠图与上限校验） */
    val onAddFigure: () -> Unit = {},
    /** 请求删除某个人物（宿主负责持久化与清理文件） */
    val onDeleteFigure: (Look, Int) -> Unit = { _, _ -> },
    /** 请求为陈列单品重新选择关联的衣橱单品（宿主弹出衣橱选择器） */
    val onLinkPiece: (Look, LookPiece) -> Unit = { _, _ -> },
    /** 请求修改人物昵称（name 为空串表示恢复默认名称） */
    val onRenameLook: (Look, String) -> Unit = { _, _ -> },
    /** 请求把人物从 from 位置移动到 to 位置（索引面板拖动排序） */
    val onReorderLooks: (Int, Int) -> Unit = { _, _ -> },
)

/**
 * 组件控制器：状态 + 操作。由宿主（衣格「陈列」页）在 view 级 remember 持有，
 * 切走再回来状态保留。多实例各自持有自己的 controller，互不共享。
 */
class LookbookController(initialActive: Int = 0) {

    /** 当前人物数量（宿主传入的列表长度）；goTo / 拖拽取模都依赖它 */
    var count by mutableIntStateOf(defaultLooks.size)
        private set

    /** 每次自增表示「环形吸附到 active」：列表增删、新增人物聚焦后由组件监听 */
    var snapSeq by mutableIntStateOf(0)
        private set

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
        val n = count.coerceAtLeast(1)
        active = ((index % n) + n) % n
    }

    /** 与宿主列表长度同步：越界的 active / detail 一并收敛（空列表忽略） */
    fun syncLookCount(n: Int) {
        if (n <= 0) return
        if (count != n) count = n
        if (active >= n) active = n - 1
        val d = detail
        if (d != null && d >= n) detail = null
    }

    /** 删除人物：立即修正下标、关闭被删人物的详情、清掉购物袋里它的单品并吸附环形 */
    fun onLookRemoved(index: Int, lookId: String) {
        val n = count
        if (n <= 1 || index !in 0 until n) return
        val newCount = n - 1
        count = newCount
        active = when {
            active > index -> active - 1
            active >= newCount -> newCount - 1
            else -> active
        }
        val d = detail
        if (d != null) detail = if (d == index) null else if (d > index) d - 1 else d
        cart = cart.filter { it.lookId != lookId }
        snapSeq++
    }

    /** 新增人物后聚焦到它（宿主在新列表生效后调用） */
    fun focusLook(index: Int) {
        if (count <= 0) return
        active = ((index % count) + count) % count
        detail = null
        snapSeq++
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

    fun closeCart() {
        cartOpen = false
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

    /** 衣橱里名称 / 价格或人物昵称调整后，刷新购物袋里已有条目的单品名、单价与人物名（按 lookId + pieceId 匹配） */
    fun syncCart(looks: List<Look>) {
        if (cart.isEmpty()) return
        val byLook = looks.associateBy { it.id }
        val updated = cart.map { entry ->
            val look = byLook[entry.lookId] ?: return@map entry
            val piece = look.pieces.firstOrNull { it.id == entry.pieceId } ?: return@map entry
            if (piece.name == entry.pieceName && piece.price == entry.price && look.name == entry.lookName) entry
            else entry.copy(lookName = look.name, pieceName = piece.name, price = piece.price)
        }
        if (updated != cart) cart = updated
    }
}

@Composable
fun rememberLookbookController(initialActive: Int = 0): LookbookController =
    remember { LookbookController(initialActive) }
