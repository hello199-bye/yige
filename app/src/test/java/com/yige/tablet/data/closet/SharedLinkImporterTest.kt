package com.yige.tablet.data.closet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedLinkImporterTest {

    @Test
    fun extractUrl_fromTaobaoShareText() {
        val text = "【淘宝】https://m.tb.cn/h.abc123?tk=xyz CZ0001 「纯棉宽松T恤男」点击链接直接打开"
        assertEquals("https://m.tb.cn/h.abc123?tk=xyz", SharedLinkImporter.extractUrl(text))
    }

    @Test
    fun extractUrl_trimsTrailingPunctuation() {
        assertEquals("https://example.com/p/1", SharedLinkImporter.extractUrl("看这个 https://example.com/p/1。"))
        assertEquals("https://example.com/p/1", SharedLinkImporter.extractUrl("(https://example.com/p/1)"))
        assertNull(SharedLinkImporter.extractUrl("没有链接的一段文字"))
    }

    @Test
    fun detectPlatform_mapsKnownHostsAndDefaultsToWeb() {
        assertEquals("淘宝/天猫", SharedLinkImporter.detectPlatform("https://item.taobao.com/item.htm?id=1"))
        assertEquals("淘宝/天猫", SharedLinkImporter.detectPlatform("https://m.tb.cn/h.abc"))
        assertEquals("淘宝/天猫", SharedLinkImporter.detectPlatform("https://detail.tmall.com/item.htm?id=1"))
        assertEquals("京东", SharedLinkImporter.detectPlatform("https://item.jd.com/100.html"))
        assertEquals("小红书", SharedLinkImporter.detectPlatform("https://www.xiaohongshu.com/explore/abc"))
        assertEquals("网页", SharedLinkImporter.detectPlatform("https://example.com/p/1"))
        // 后缀匹配不能误伤相似域名
        assertEquals("网页", SharedLinkImporter.detectPlatform("https://nottaobao.com/item"))
    }

    @Test
    fun blockedPlatform_onlyForShoppingApps() {
        assertTrue(SharedLinkImporter.isBlockedPlatform("淘宝/天猫"))
        assertTrue(SharedLinkImporter.isBlockedPlatform("京东"))
        assertFalse(SharedLinkImporter.isBlockedPlatform("网页"))
    }

    @Test
    fun cleanTitle_stripsPrefixSuffixAndTruncates() {
        assertEquals("纯棉宽松T恤男", SharedLinkImporter.cleanTitle("【新品】纯棉宽松T恤男 - 淘宝网"))
        assertEquals("黑色直筒牛仔裤", SharedLinkImporter.cleanTitle("  黑色直筒牛仔裤  "))
        val long = SharedLinkImporter.cleanTitle("这是一个非常非常非常长的商品标题用来测试截断行为是否正确")
        assertEquals(20, long.length)
    }

    @Test
    fun parsePage_readsOgTagsAndResolvesRelativeImage() {
        val html = """
            <html><head>
            <meta content="春季新品 针织开衫 - 示例商城" property="og:title">
            <meta property="og:image" content="/img/cover.jpg?a=1&amp;b=2">
            <title>无关标题</title>
            </head><body></body></html>
        """.trimIndent()
        val page = SharedLinkImporter.parsePage(html, "https://shop.example.com/goods/100")
        assertEquals("春季新品 针织开衫 - 示例商城", page.title)
        assertEquals("https://shop.example.com/img/cover.jpg?a=1&b=2", page.imageUrl)
    }

    @Test
    fun parsePage_fallsBackToTitleTagAndDecodesEntities() {
        val html = "<html><head><title>纯白衬衫 &amp; 领带 &#x2014; 示例</title></head></html>"
        val page = SharedLinkImporter.parsePage(html, "https://example.com/p/1")
        assertEquals("纯白衬衫 & 领带 — 示例", page.title)
        assertNull(page.imageUrl)
    }

    @Test
    fun resolveUrl_handlesProtocolRelativeAndAbsolute() {
        assertEquals("https://cdn.example.com/a.png", SharedLinkImporter.resolveUrl("https://example.com/p", "https://cdn.example.com/a.png"))
        assertEquals("https://cdn.example.com/a.png", SharedLinkImporter.resolveUrl("https://example.com/p", "//cdn.example.com/a.png"))
        assertEquals("https://example.com/p/img/a.png", SharedLinkImporter.resolveUrl("https://example.com/p/1", "img/a.png"))
        assertNull(SharedLinkImporter.resolveUrl("https://example.com/p", "   "))
    }

    @Test
    fun guessMeta_categoryAndColorFromTitle() {
        val jeans = SharedLinkImporter.guessMeta("黑色直筒牛仔裤")
        assertEquals("bottoms", jeans.category)
        assertEquals("黑色", jeans.colorName)

        val shoes = SharedLinkImporter.guessMeta("白色运动鞋")
        assertEquals("shoes", shoes.category)
        assertEquals("纯白", shoes.colorName)

        val cardigan = SharedLinkImporter.guessMeta("奶油白针织开衫")
        assertEquals("outerwear", cardigan.category)
        assertEquals("奶油白", cardigan.colorName)

        val tee = SharedLinkImporter.guessMeta("水洗蓝纯棉T恤")
        assertEquals("tops", tee.category)
        assertEquals("水洗蓝", tee.colorName)

        val bag = SharedLinkImporter.guessMeta("帆布托特包")
        assertEquals("accessory", bag.category)
        assertEquals("浅花灰", bag.colorName)
    }
}
