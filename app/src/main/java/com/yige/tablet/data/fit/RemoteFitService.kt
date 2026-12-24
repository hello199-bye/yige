package com.yige.tablet.data.fit

import android.content.Context
import android.net.Uri
import com.yige.tablet.data.db.ItemEntity
import com.yige.tablet.data.repo.OutfitWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 远程实现：POST {baseUrl}/fit multipart（photo 文件 + items JSON）。
 * 返回图片字节流，写入 filesDir/results/。
 * 失败抛异常 → ViewModel 转 FitPhase.Failed(retryable = true)。
 */
class RemoteFitService(
    private val context: Context,
    private val baseUrl: String,
) : FitService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val json = Json

    override suspend fun generate(
        photo: Uri,
        baseOutfit: OutfitWithItems,
        items: List<ItemEntity>,
        onStage: (Int) -> Unit,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            onStage(0)
            val photoFile = copyToCache(photo)
            val itemsJson = buildJsonObject {
                put("outfitId", baseOutfit.id)
                put("items", buildJsonArray {
                    items.forEach { item ->
                        add(buildJsonObject {
                            put("id", item.id)
                            put("name", item.nameEn)
                            put("category", item.category)
                        })
                    }
                })
            }.toString()

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "photo", photoFile.name,
                    photoFile.asRequestBody("image/*".toMediaType()),
                )
                .addFormDataPart("items", itemsJson)
                .build()

            onStage(1)
            val request = Request.Builder()
                .url(baseUrl.trimEnd('/') + "/fit")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                onStage(2)
                val bytes = response.body?.bytes() ?: error("empty body")
                val dir = File(context.filesDir, "results").apply { mkdirs() }
                val out = File(dir, "fit-${UUID.randomUUID()}.png")
                out.writeBytes(bytes)
                onStage(3)
                Uri.fromFile(out)
            }
        }
    }

    private fun copyToCache(uri: Uri): File {
        val dir = File(context.cacheDir, "fit_input").apply { mkdirs() }
        val out = File(dir, "photo-${UUID.randomUUID()}.jpg")
        val path = uri.path
        val input = if (uri.scheme == "file" && path != null && path.startsWith("/android_asset/")) {
            context.assets.open(path.removePrefix("/android_asset/"))
        } else {
            context.contentResolver.openInputStream(uri) ?: error("无法读取所选照片")
        }
        input.use { stream -> out.outputStream().use { output -> stream.copyTo(output) } }
        return out
    }

    companion object {
        /** 从 BuildConfig / DataStore 读取，设置页可改 */
        fun create(context: Context, backend: String = com.yige.tablet.BuildConfig.FIT_BACKEND): FitService =
            if (backend.startsWith("http")) RemoteFitService(context, backend) else MockFitService(context)
    }
}
