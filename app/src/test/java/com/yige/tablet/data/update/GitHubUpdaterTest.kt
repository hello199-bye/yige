package com.yige.tablet.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdaterTest {

    @Test
    fun normalizeRepoAcceptsOwnerRepoAndUrls() {
        assertEquals("hello199-bye/yige", GitHubUpdater.normalizeRepo("hello199-bye/yige"))
        assertEquals("hello199-bye/yige", GitHubUpdater.normalizeRepo("  hello199-bye/yige/  "))
        assertEquals("hello199-bye/yige", GitHubUpdater.normalizeRepo("https://github.com/hello199-bye/yige"))
        assertEquals("hello199-bye/yige", GitHubUpdater.normalizeRepo("https://github.com/hello199-bye/yige.git"))
        assertEquals("hello199-bye/yige", GitHubUpdater.normalizeRepo("github.com/hello199-bye/yige/releases"))
    }

    @Test
    fun normalizeRepoRejectsInvalidInput() {
        assertNull(GitHubUpdater.normalizeRepo(""))
        assertNull(GitHubUpdater.normalizeRepo("yige"))
        assertNull(GitHubUpdater.normalizeRepo("a/b/c"))
        assertNull(GitHubUpdater.normalizeRepo("bad owner/repo"))
        assertNull(GitHubUpdater.normalizeRepo("https://gitlab.com/a/b"))
    }

    @Test
    fun isNewerComparesNumericSegments() {
        assertTrue(GitHubUpdater.isNewer("1.3.0", "1.2.9"))
        assertTrue(GitHubUpdater.isNewer("v1.2.10", "1.2.9"))
        assertTrue(GitHubUpdater.isNewer("2.0", "1.9.9"))
        assertFalse(GitHubUpdater.isNewer("v1.2.9", "1.2.9"))
        assertFalse(GitHubUpdater.isNewer("1.2.8", "1.2.9"))
        assertFalse(GitHubUpdater.isNewer("1.3", "1.3.0"))
        assertEquals(0, GitHubUpdater.compareVersions("V1.2.9", "1.2.9"))
    }

    @Test
    fun parseReleasePicksApkAsset() {
        val body = """
            {
              "tag_name": "v1.3.0",
              "name": "衣格 1.3.0",
              "body": "## 更新内容\n- 设置页支持 GitHub 更新",
              "html_url": "https://github.com/hello199-bye/yige/releases/tag/v1.3.0",
              "published_at": "2026-12-24T08:00:00Z",
              "draft": false,
              "assets": [
                {"name": "source.zip", "size": 100, "browser_download_url": "https://example.com/source.zip"},
                {"name": "yige-1.3.0.apk", "size": 12345678, "browser_download_url": "https://example.com/yige-1.3.0.apk"}
              ]
            }
        """.trimIndent()
        val r = GitHubUpdater.parseRelease(body)!!
        assertEquals("v1.3.0", r.tag)
        assertEquals("1.3.0", r.version)
        assertEquals("衣格 1.3.0", r.title)
        assertEquals("2026-12-24", r.publishedAt)
        assertEquals("yige-1.3.0.apk", r.apkName)
        assertEquals("https://example.com/yige-1.3.0.apk", r.apkUrl)
        assertEquals(12345678L, r.apkSize)
        assertTrue(r.notes.contains("GitHub 更新"))
    }

    @Test
    fun parseReleaseWithoutApkKeepsRelease() {
        val body = """{"tag_name":"1.4.0","html_url":"https://github.com/x/y/releases/tag/1.4.0","assets":[]}"""
        val r = GitHubUpdater.parseRelease(body)!!
        assertEquals("1.4.0", r.version)
        assertNull(r.apkUrl)
        assertNull(r.apkName)
    }

    @Test
    fun parseReleaseRejectsInvalidOrDraft() {
        assertNull(GitHubUpdater.parseRelease("not json"))
        assertNull(GitHubUpdater.parseRelease("""{"html_url":"https://github.com/x/y/releases/tag/1.0.0"}"""))
        assertNull(GitHubUpdater.parseRelease("""{"tag_name":"v1.0.0","draft":true}"""))
    }

    @Test
    fun parseAtomLatestReadsTagTitleNotesAndDate() {
        val atom = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Release notes from yige</title>
              <entry>
                <id>tag:github.com,2008:Repository/1/v1.4.0</id>
                <updated>2026-12-25T08:30:00Z</updated>
                <link rel="alternate" type="text/html" href="https://github.com/hello199-bye/yige/releases/tag/v1.4.0"/>
                <title>衣格 YIGE v1.4.0</title>
                <content type="html">&lt;h2&gt;衣格 YIGE v1.4.0&lt;/h2&gt;
&lt;ul&gt;
&lt;li&gt;修复 A &amp;amp; B 的问题&lt;/li&gt;
&lt;li&gt;新增 C&lt;/li&gt;
&lt;/ul&gt;</content>
              </entry>
              <entry>
                <id>tag:github.com,2008:Repository/1/v1.3.0</id>
                <link rel="alternate" type="text/html" href="https://github.com/hello199-bye/yige/releases/tag/v1.3.0"/>
                <title>旧版本</title>
              </entry>
            </feed>
        """.trimIndent()
        val r = GitHubUpdater.parseAtomLatest(atom, "hello199-bye/yige")!!
        assertEquals("v1.4.0", r.tag)
        assertEquals("1.4.0", r.version)
        assertEquals("衣格 YIGE v1.4.0", r.title)
        assertEquals("https://github.com/hello199-bye/yige/releases/tag/v1.4.0", r.pageUrl)
        assertEquals("2026-12-25", r.publishedAt)
        assertTrue(r.notes.contains("衣格 YIGE v1.4.0"))
        assertTrue(r.notes.contains("· 修复 A & B 的问题"))
        assertTrue(r.notes.contains("· 新增 C"))
        assertNull(r.apkUrl)
        assertNull(GitHubUpdater.parseAtomLatest("<feed></feed>", "hello199-bye/yige"))
    }

    @Test
    fun parseExpandedApkPicksFirstApkWithSize() {
        val html = """
            <div>
              <a href="/hello199-bye/yige/archive/refs/tags/v1.4.0.zip">zip</a>
              <a href="/hello199-bye/yige/releases/download/v1.4.0/app-debug.apk" rel="nofollow">
                <span class="text-bold">app-debug.apk</span>
              </a>
              <span class="color-fg-muted">279.5 MB</span>
              <a href="/hello199-bye/yige/releases/download/v1.4.0/other.apk">other</a>
              <span>1 KB</span>
            </div>
        """.trimIndent()
        val a = GitHubUpdater.parseExpandedApk(html)!!
        assertEquals("app-debug.apk", a.name)
        assertEquals("https://github.com/hello199-bye/yige/releases/download/v1.4.0/app-debug.apk", a.url)
        assertEquals((279.5 * 1048576).toLong(), a.size)
        assertNull(GitHubUpdater.parseExpandedApk(""))
        assertNull(GitHubUpdater.parseExpandedApk("""<a href="/x/y/releases/download/v1/a.zip">zip</a>"""))
    }

    @Test
    fun apiLimitMessageDistinguishesQuotaFromGenericForbidden() {
        val quota = GitHubUpdater.apiLimitMessage(403, "0", "1798124685", """{"message":"API rate limit exceeded"}""")
        assertTrue(quota.contains("额度已用尽"))
        assertTrue(quota.contains("每小时 60 次"))
        assertTrue(quota.contains("恢复"))
        val generic = GitHubUpdater.apiLimitMessage(403, "42", null, """{"message":"Forbidden"}""")
        assertTrue(generic.contains("HTTP 403"))
        assertTrue(generic.contains("Forbidden"))
        assertFalse(generic.contains("额度已用尽"))
    }
}
