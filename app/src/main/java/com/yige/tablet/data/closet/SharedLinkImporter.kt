package com.yige.tablet.data.closet

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 分享链接导入：从分享文本里提取链接，尽力读取通用网页的标题与主图。
 * 淘宝/天猫/京东/拼多多/小红书/抖音等平台有登录态与反爬风控，不尝试抓取，
 * 直接降级为「提示用户补充照片并填写名称」。
 */
object SharedLinkImporter {

    data class PageInfo(val title: String?, val imageUrl: String?)
    data class Fetched(val title: String?, val imageBytes: ByteArray?)
    data class MetaGuess(val category: String, val colorName: String)

    private const val MAX_IMAGE_BYTES = 8L * 1024 * 1024
    private const val MAX_HTML_CHARS = 400_000
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 13; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val platformDomains: List<Pair<String, List<String>>> = listOf(
        "淘宝/天猫" to listOf("taobao.com", "tb.cn", "tmall.com", "tmall.hk"),
        "京东" to listOf("jd.com", "jd.hk", "3.cn", "jingdong.com"),
        "拼多多" to listOf("pinduoduo.com", "yangkeduo.com"),
        "小红书" to listOf("xiaohongshu.com", "xhslink.com"),
        "抖音" to listOf("douyin.com", "iesdouyin.com"),
        "微博" to listOf("weibo.com", "weibo.cn", "t.cn"),
        "得物" to listOf("dewu.com", "poizon.com"),
        "唯品会" to listOf("vip.com"),
        "快手" to listOf("kuaishou.com", "gifshow.com"),
    )

    private val urlRegex = Regex("https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")

    /** 从分享文本里提取第一个 http(s) 链接，去掉末尾标点 */
    fun extractUrl(text: String): String? {
        val raw = urlRegex.find(text)?.value ?: return null
        return raw.trimEnd('.', ',', ';', ')', ']', '}', '。', '，', '！', '？')
            .takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    private fun hostOf(url: String): String? =
        Regex("^https?://([^/:?#]+)", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1)?.lowercase()

    /** 识别链接所属平台；普通网页返回「网页」 */
    fun detectPlatform(url: String): String {
        val host = hostOf(url) ?: return "网页"
        for ((label, domains) in platformDomains) {
            if (domains.any { host == it || host.endsWith(".$it") }) return label
        }
        return "网页"
    }

    /** 有登录态/反爬风控的平台不抓取，直接降级 */
    fun isBlockedPlatform(platform: String): Boolean = platform != "网页"

    /** 读取网页标题与主图（尽力而为，失败返回空字段） */
    fun fetch(url: String): Fetched = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use Fetched(null, null)
            val finalUrl = resp.request.url.toString()
            val html = resp.peekBody(MAX_HTML_CHARS.toLong()).string()
            val page = parsePage(html, finalUrl)
            val image = page.imageUrl?.let { downloadImage(it) }
            Fetched(page.title, image)
        }
    }.getOrElse { Fetched(null, null) }

    private fun downloadImage(url: String): ByteArray? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body ?: return@use null
            if (body.contentLength() > MAX_IMAGE_BYTES) return@use null
            val bytes = body.bytes()
            bytes.takeIf { it.isNotEmpty() && it.size <= MAX_IMAGE_BYTES }
        }
    }.getOrNull()

    /** 解析 HTML 里的 og:title / og:image / title（纯函数，便于单测） */
    internal fun parsePage(html: String, baseUrl: String): PageInfo {
        var ogTitle: String? = null
        var ogImage: String? = null
        val metaRegex = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
        val attrRegex = Regex("([a-zA-Z_:][-a-zA-Z0-9_:.]*)\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))")
        for (m in metaRegex.findAll(html)) {
            val attrs = mutableMapOf<String, String>()
            for (a in attrRegex.findAll(m.value)) {
                val key = a.groupValues[1].lowercase()
                val value = a.groupValues[3].ifEmpty { a.groupValues[4] }.ifEmpty { a.groupValues[5] }
                attrs[key] = value
            }
            val key = (attrs["property"] ?: attrs["name"] ?: attrs["itemprop"])?.lowercase() ?: continue
            val content = attrs["content"]?.trim().orEmpty()
            if (content.isEmpty()) continue
            when (key) {
                "og:title", "twitter:title" -> if (ogTitle == null) ogTitle = content
                "og:image", "og:image:url", "og:image:secure_url", "twitter:image", "twitter:image:src" ->
                    if (ogImage == null) ogImage = content
            }
        }
        val titleTag = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)
            ?.let { decodeEntities(it) }
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
        val title = ogTitle?.let { decodeEntities(it) }?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotBlank() }
            ?: titleTag?.takeIf { it.isNotBlank() }
        val image = ogImage?.let { decodeEntities(it) }?.let { resolveUrl(baseUrl, it) }
        return PageInfo(title, image)
    }

    internal fun resolveUrl(baseUrl: String, ref: String): String? {
        val r = ref.trim()
        if (r.isEmpty()) return null
        if (r.startsWith("http://") || r.startsWith("https://")) return r
        if (r.startsWith("//")) return "https:$r"
        return runCatching { baseUrl.toHttpUrl().resolve(r)?.toString() }.getOrNull()
    }

    private fun decodeEntities(input: String): String {
        var out = Regex("&#x([0-9a-fA-F]+);").replace(input) { m ->
            m.groupValues[1].toIntOrNull(16)?.let { cp -> runCatching { String(Character.toChars(cp)) }.getOrNull() } ?: m.value
        }
        out = Regex("&#(\\d+);").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.let { cp -> runCatching { String(Character.toChars(cp)) }.getOrNull() } ?: m.value
        }
        val named = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")
        return Regex("&([a-zA-Z]+);").replace(out) { m -> named[m.groupValues[1].lowercase()] ?: m.value }
    }

    /** 清理电商标题：合并空白、去掉「【】」前缀与平台后缀，截到 20 字 */
    fun cleanTitle(raw: String): String {
        var s = raw.replace(Regex("\\s+"), " ").trim()
        val suffixes = listOf(
            " - 淘宝网", "-淘宝网", " - 天猫", "-天猫", "_天猫", " - 天猫Tmall.com", " - 京东", "-京东",
            " - 拼多多", " - 唯品会", " - 小红书", " - 得物",
        )
        for (suf in suffixes) {
            if (s.endsWith(suf, ignoreCase = true)) s = s.dropLast(suf.length).trim()
        }
        s = s.replace(Regex("^【[^】]{0,10}】"), "").trim()
        return s.take(20)
    }

    /** 从标题猜测品类与主色（关键词命中，未命中给默认值） */
    fun guessMeta(title: String): MetaGuess {
        val category = when {
            listOf("鞋", "靴", "板鞋", "运动鞋", "帆布鞋", "拖鞋", "乐福鞋", "凉鞋").any { it in title } -> "shoes"
            listOf(
                "包", "帽", "围巾", "腰带", "皮带", "项链", "耳环", "耳钉", "手链", "戒指",
                "眼镜", "墨镜", "手表", "袜", "手套", "领带", "配饰",
            ).any { it in title } -> "accessory"
            listOf("裤", "裙").any { it in title } -> "bottoms"
            listOf("外套", "夹克", "大衣", "羽绒", "风衣", "西装", "棉服", "冲锋衣", "开衫", "马甲", "皮衣").any { it in title } -> "outerwear"
            else -> "tops"
        }
        val colorName = when {
            "黑" in title -> "黑色"
            "奶油白" in title -> "奶油白"
            "米白" in title -> "米白"
            "白" in title -> "纯白"
            "灰" in title -> "浅花灰"
            "蓝" in title -> "水洗蓝"
            "粉" in title -> "藕粉"
            "绿" in title -> "橄榄绿"
            listOf("燕麦", "卡其", "驼", "杏").any { it in title } -> "燕麦色"
            else -> "浅花灰"
        }
        return MetaGuess(category, colorName)
    }
}
