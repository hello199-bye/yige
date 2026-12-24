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
}
