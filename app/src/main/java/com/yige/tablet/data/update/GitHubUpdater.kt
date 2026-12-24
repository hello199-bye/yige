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
 * 更新源为公开仓库 owner/repo，读取 /releases/latest，资产里取第一个 .apk。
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
        val url = "https://api.github.com/repos/$repo/releases/latest"
        return runCatching {
            apiClient.newCall(apiRequest(url)).execute().use { resp ->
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
                    resp.code == 403 || resp.code == 429 -> CheckResult.Failure("GitHub API 访问受限（HTTP ${resp.code}），请稍后再试")
                    else -> CheckResult.Failure("检查更新失败：HTTP ${resp.code}" + errorDetail(body))
                }
            }
        }.getOrElse { CheckResult.Failure("无法连接 GitHub：${it.message ?: "网络错误"}") }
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
