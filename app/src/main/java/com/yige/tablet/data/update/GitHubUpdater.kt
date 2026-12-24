package com.yige.tablet.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.yige.tablet.BuildConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 通过 GitHub Releases 检查并下载新版本 APK。
 * 更新源为公开仓库 owner/repo：优先读 API /releases/latest；
 * API 匿名限额（403/429）或不可用时自动改用 releases.atom + Release 网页资产列表作为备用更新源。
 */
object GitHubUpdater {

    data class Release(
        val tag: String,
        val version: String,
        val title: String,
        val notes: String,
        val pageUrl: String,
        val publishedAt: String,
        val apkName: String?,
        val apkUrl: String?,
        val apkSize: Long,
    )

    sealed interface CheckResult {
        data class UpToDate(val current: String, val latestTag: String) : CheckResult
        data class Newer(val release: Release, val current: String) : CheckResult
        data class Failure(val message: String) : CheckResult
    }

    private val json = Json { ignoreUnknownKeys = true }

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    /** 公开网页 / Atom 源客户端：api.github.com 受限时的备用更新源 */
    private val webClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    /** 备用源取到的 .apk 资产 */
    internal data class ApkAsset(val name: String, val url: String, val size: Long)

    /** 接受 owner/repo、github.com 链接（可带 /releases 等子路径），返回规范化 owner/repo；不合法返回 null */
    fun normalizeRepo(input: String): String? {
        var s = input.trim()
        if (s.isEmpty()) return null
        val isGithubUrl = s.contains("github.com/")
        if ((s.startsWith("http://") || s.startsWith("https://")) && !isGithubUrl) return null
        s = s.substringAfter("github.com/", s)
        s = s.trim('/').removeSuffix(".git")
        val parts = s.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        if (!isGithubUrl && parts.size != 2) return null
        val valid = Regex("^[A-Za-z0-9_.-]+$")
        if (!valid.matches(parts[0]) || !valid.matches(parts[1])) return null
        return "${parts[0]}/${parts[1]}"
    }

    /** 去掉前缀 v 与空白后按数字段比较：a > b 返回正数 */
    fun compareVersions(a: String, b: String): Int {
        fun nums(s: String): List<Int> = s.trim().trimStart('v', 'V')
            .split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.mapNotNull { it.toIntOrNull() }
        val x = nums(a)
        val y = nums(b)
        if (x.isEmpty() || y.isEmpty()) return 0
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    fun isNewer(latest: String, current: String): Boolean = compareVersions(latest, current) > 0

    fun checkForUpdate(repoInput: String, currentVersion: String): CheckResult {
        val repo = normalizeRepo(repoInput) ?: return CheckResult.Failure("更新仓库格式应为 owner/repo")
        var fallbackReason: String? = null
        val apiResult: CheckResult? = runCatching {
            apiClient.newCall(apiRequest("https://api.github.com/repos/$repo/releases/latest")).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful -> {
                        val release = parseRelease(body)
                            ?: return@use CheckResult.Failure("GitHub 返回的 Release 数据无法解析")
                        if (isNewer(release.version, currentVersion)) {
                            CheckResult.Newer(release, currentVersion)
                        } else {
                            CheckResult.UpToDate(currentVersion, release.tag)
                        }
                    }
                    resp.code == 404 -> {
                        val repoExists = runCatching {
                            apiClient.newCall(apiRequest("https://api.github.com/repos/$repo")).execute().use { it.isSuccessful }
                        }.getOrDefault(false)
                        if (repoExists) CheckResult.Failure("仓库 $repo 还没有发布 Release")
                        else CheckResult.Failure("仓库 $repo 不存在或为私有仓库")
                    }
                    resp.code == 403 || resp.code == 429 -> {
                        fallbackReason = apiLimitMessage(resp.code, resp.header("x-ratelimit-remaining"), resp.header("x-ratelimit-reset"), body)
                        null
                    }
                    resp.code >= 500 -> {
                        fallbackReason = "GitHub API 暂时不可用（HTTP ${resp.code}），请稍后重试"
                        null
                    }
                    else -> CheckResult.Failure("检查更新失败：HTTP ${resp.code}" + errorDetail(body))
                }
            }
        }.getOrElse {
            fallbackReason = "无法连接 GitHub：${it.message ?: "网络错误"}"
            null
        }
        if (apiResult != null) return apiResult
        // api.github.com 匿名请求限额（60 次/小时/IP）很容易被网络出口共享耗尽；
        // 受限或不可用时改走 github.com 公开的 releases.atom 与 Release 网页资产列表，不消耗 API 额度
        val webResult = runCatching { checkViaWeb(repo, currentVersion) }.getOrNull()
        return webResult ?: CheckResult.Failure(fallbackReason ?: "检查更新失败，请稍后重试")
    }

    /** 备用更新源：releases.atom 取最新 Release，Release 网页资产列表取第一个 .apk */
    internal fun checkViaWeb(repo: String, currentVersion: String): CheckResult {
        val atom = webClient.newCall(webRequest("https://github.com/$repo/releases.atom")).execute().use { resp ->
            if (!resp.isSuccessful) error("Atom 源 HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        val latest = parseAtomLatest(atom, repo) ?: error("Atom 源没有 Release 条目")
        val assetsHtml = runCatching {
            webClient.newCall(webRequest("https://github.com/$repo/releases/expanded_assets/${latest.tag}")).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")
        val apk = parseExpandedApk(assetsHtml)
        val release = latest.copy(apkName = apk?.name, apkUrl = apk?.url, apkSize = apk?.size ?: 0L)
        return if (isNewer(release.version, currentVersion)) CheckResult.Newer(release, currentVersion)
        else CheckResult.UpToDate(currentVersion, release.tag)
    }

    /** 解析 releases.atom 的第一个（最新）条目 */
    internal fun parseAtomLatest(atom: String, repo: String): Release? {
        val entry = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL).find(atom)?.groupValues?.get(1) ?: return null
        fun text(tag: String): String? = Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL)
            .find(entry)?.groupValues?.get(1)?.trim()
        val href = Regex("<link[^>]*href=\"([^\"]+)\"").find(entry)?.groupValues?.get(1).orEmpty()
        val tag = href.substringAfter("/releases/tag/", "").trim('/').ifEmpty {
            Regex("<id>([^<]+)</id>").find(entry)?.groupValues?.get(1)?.substringAfterLast('/', "").orEmpty()
        }
        if (tag.isEmpty()) return null
        val pageUrl = href.ifEmpty { "https://github.com/$repo/releases/tag/$tag" }
        return Release(
            tag = tag,
            version = tag.trimStart('v', 'V'),
            title = decodeEntities(text("title").orEmpty()).ifEmpty { tag },
            notes = htmlToNotes(text("content").orEmpty()),
            pageUrl = pageUrl,
            publishedAt = text("updated").orEmpty().take(10),
            apkName = null,
            apkUrl = null,
            apkSize = 0L,
        )
    }

    /** 解析 Release 页 expanded_assets 片段中的第一个 .apk 链接与显示大小 */
    internal fun parseExpandedApk(html: String): ApkAsset? {
        if (html.isBlank()) return null
        val m = Regex("href=\"(/(?!/)[^\"]*?/releases/download/[^\"]+?\\.apk)\"", RegexOption.IGNORE_CASE).find(html) ?: return null
        val path = m.groupValues[1]
        val name = runCatching { java.net.URLDecoder.decode(path.substringAfterLast('/'), "UTF-8") }
            .getOrDefault(path.substringAfterLast('/'))
        val url = "https://github.com$path"
        val tail = html.substring(m.range.last + 1, minOf(html.length, m.range.last + 1 + 4000))
        val size = Regex(">\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(Bytes|KB|MB|GB)\\s*<", RegexOption.IGNORE_CASE).find(tail)?.let { sm ->
            val v = sm.groupValues[1].toDoubleOrNull() ?: return@let 0L
            when (sm.groupValues[2].lowercase()) {
                "kb" -> (v * 1024).toLong()
                "mb" -> (v * 1048576).toLong()
                "gb" -> (v * 1073741824L).toLong()
                else -> v.toLong()
            }
        } ?: 0L
        return ApkAsset(name, url, size)
    }

    private fun webRequest(url: String): Request = Request.Builder()
        .url(url)
        .header("Accept", "application/atom+xml, text/html;q=0.9, */*;q=0.8")
        .header("User-Agent", "YigeTablet/${BuildConfig.VERSION_NAME}")
        .build()

    internal fun apiLimitMessage(code: Int, remaining: String?, resetEpoch: String?, body: String): String {
        val detail = errorDetail(body).removePrefix("：").takeIf { it.isNotBlank() }
        if (remaining == "0") {
            val resetText = resetEpoch?.toLongOrNull()?.let { epoch ->
                java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(epoch * 1000))
            }
            return "GitHub API 匿名请求额度已用尽（每小时 60 次）" + (resetText?.let { "，预计 $it 恢复" } ?: "") + "，请稍后重试"
        }
        return "GitHub API 访问受限（HTTP $code）" + (detail?.let { "：$it" } ?: "") + "，请稍后重试"
    }

    private fun htmlToNotes(raw: String): String {
        var s = decodeEntities(raw)
        s = s.replace(Regex("(?i)<br\\s*/?>"), "\n")
        s = s.replace(Regex("(?i)<li[^>]*>"), "· ")
        s = s.replace(Regex("(?i)</?(p|div|ul|ol|li|h[1-6])[^>]*>"), "\n")
        s = s.replace(Regex("<[^>]+>"), "")
        // Atom 的 content 是 XML 转义过的 HTML，& 等实体可能被双重转义（&amp;amp;），剥离标签后再解一次
        s = decodeEntities(s)
        return s.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    private fun decodeEntities(s: String): String {
        var out = s
            .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&#39;", "'").replace("&#x27;", "'").replace("&nbsp;", " ")
        out = Regex("&#(x?)([0-9a-fA-F]+);").replace(out) { m ->
            val code = m.groupValues[2].toIntOrNull(if (m.groupValues[1] == "x") 16 else 10)
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        return out.replace("&amp;", "&")
    }

    /** 下载 APK 到 updatesDir（先写 .part 再改名）；onProgress 回调 0..1，未知总长时为 -1 */
    fun downloadApk(release: Release, updatesDir: File, onProgress: (Float) -> Unit): Result<File> {
        val url = release.apkUrl ?: return Result.failure(IllegalStateException("该版本没有附带 APK 资产"))
        return runCatching {
            if (!updatesDir.exists()) updatesDir.mkdirs()
            val safeVer = release.version.ifBlank { "latest" }.replace(Regex("[^0-9A-Za-z._-]"), "_")
            val target = File(updatesDir, "yige-$safeVer.apk")
            val part = File(updatesDir, "yige-$safeVer.apk.part")
            val req = Request.Builder().url(url).header("User-Agent", "YigeTablet/${BuildConfig.VERSION_NAME}").build()
            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("下载失败：HTTP ${resp.code}")
                val body = resp.body ?: error("下载失败：响应为空")
                val total = body.contentLength().takeIf { it > 0 } ?: release.apkSize
                val done = part.outputStream().use { out ->
                    val input = body.byteStream()
                    val buf = ByteArray(64 * 1024)
                    var written = 0L
                    var lastPct = -2
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        written += n
                        val pct = if (total > 0) ((written * 100) / total).toInt() else -1
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(if (total > 0) (written.toFloat() / total).coerceIn(0f, 1f) else -1f)
                        }
                    }
                    out.flush()
                    written
                }
                if (done == 0L) error("下载失败：文件为空")
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target
        }
    }

    private fun apiRequest(url: String): Request = Request.Builder()
        .url(url)
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")
        .header("User-Agent", "YigeTablet/${BuildConfig.VERSION_NAME}")
        .build()

    internal fun parseRelease(body: String): Release? {
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        if (obj["draft"]?.jsonPrimitive?.booleanOrNull == true) return null
        val tag = obj.str("tag_name")?.trim().orEmpty().ifEmpty { obj.str("name")?.trim().orEmpty() }
        if (tag.isEmpty()) return null
        val assets = runCatching { obj["assets"]?.jsonArray }.getOrNull().orEmpty()
        val apk = assets.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            .firstOrNull { it.str("name")?.endsWith(".apk", ignoreCase = true) == true }
        return Release(
            tag = tag,
            version = tag.trimStart('v', 'V'),
            title = obj.str("name")?.takeIf { it.isNotBlank() } ?: tag,
            notes = obj.str("body")?.trim().orEmpty(),
            pageUrl = obj.str("html_url") ?: "https://github.com/",
            publishedAt = obj.str("published_at")?.take(10).orEmpty(),
            apkName = apk?.str("name"),
            apkUrl = apk?.str("browser_download_url"),
            apkSize = apk?.get("size")?.jsonPrimitive?.longOrNull ?: 0L,
        )
    }

    private fun JsonObject.str(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()

    private fun errorDetail(body: String): String {
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return ""
        val msg = obj.str("message") ?: return ""
        return "：${msg.take(100)}"
    }
}

/** APK 安装与系统权限跳转（未知来源安装 / FileProvider 授权） */
object ApkInstaller {

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun install(context: Context, apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openUrl(context: Context, url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
