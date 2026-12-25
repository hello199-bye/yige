package com.yige.tablet.data.cutout

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * 外部 AI 补全全身：OpenAI 兼容的 /images/edits 图像编辑接口（multipart）。
 *
 * 把用户照片按 [OutpaintLayout] 算好的构图贴在 1024×1536 画布上（人像占位对应自然全身比例），
 * 其余区域留白并用蒙版标记"待生成"，请求外部模型扩图为全身照；返回图片字节由调用方再抠图排版。
 * 接口不可用（未配置 / 地址不支持 / 模型不支持出图）时由上层回退本机模板补全。
 */
object ExternalAiClient {

    const val PROVIDER_LOCAL = "local"
    const val PROVIDER_OPENAI = "openai"
    const val PROVIDER_DEEPSEEK = "deepseek"
    const val PROVIDER_CUSTOM = "custom"

    data class Config(
        val provider: String = PROVIDER_LOCAL,
        val apiKey: String = "",
        val baseUrl: String = "",
        val model: String = "",
    ) {
        /** 配置完整才启用外部 AI；本机模式 / 缺 Key / 缺地址或模型时走本机补全 */
        val usable: Boolean
            get() = provider != PROVIDER_LOCAL && apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()
    }

    sealed interface Result {
        class Success(val bitmap: Bitmap) : Result
        class Failure(val reason: String, val httpCode: Int? = null) : Result
    }

    private const val PROMPT =
        "Complete this half-body photo into a full-body standing portrait of the same person. " +
            "Keep the face, hair, upper body, clothing and their scale exactly unchanged. " +
            "Naturally generate the missing lower body, legs, feet and shoes continuing from the cut edge at the same scale, " +
            "with realistic adult body proportions: the total height is about 7 to 7.5 head heights, " +
            "the hips sit near the vertical middle of the figure, and the legs are straight and fully visible. " +
            "Match the lighting and photorealistic style, standing in a frontal pose with feet near the bottom of the frame " +
            "on a plain solid light background, vertical 2:3 full-body framing with the whole body visible."

    private val json = Json { ignoreUnknownKeys = true }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    /** 调用外部图像编辑接口把半身照扩图为全身照；任何失败返回 Failure 由上层回退本机补全 */
    fun edit(config: Config, source: Bitmap, subject: OutpaintLayout.Subject): Result {
        if (!config.usable) return Result.Failure("未配置外部 AI")
        val endpoint = endpointOf(config.baseUrl.trim())
        if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
            return Result.Failure("Base URL 格式不正确")
        }
        val (canvas, mask) = buildOutpaintInputs(source, subject)
        return try {
            val imageBytes = pngBytes(canvas)
            val maskBytes = pngBytes(mask)
            // 先带蒙版请求；部分兼容接口不认 mask 字段（400/422）时去掉蒙版重试一次
            when (val first = request(endpoint, config, imageBytes, maskBytes)) {
                is Result.Success -> first
                is Result.Failure -> if (first.httpCode == 400 || first.httpCode == 422) {
                    request(endpoint, config, imageBytes, null)
                } else {
                    first
                }
            }
        } finally {
            canvas.recycle()
            mask.recycle()
        }
    }

    private fun endpointOf(baseUrl: String): String {
        val base = baseUrl.trimEnd('/')
        return if (base.endsWith("/images/edits")) base else "$base/images/edits"
    }

    /** 按人像包围盒摆放照片（人像头顶对齐画布 4%），其余区域交给 AI 生成；蒙版不透明区 = 保留原图 */
    private fun buildOutpaintInputs(source: Bitmap, subject: OutpaintLayout.Subject): Pair<Bitmap, Bitmap> {
        val p = OutpaintLayout.plan(subject)
        val rect = RectF(p.left, p.top, p.left + p.width, p.top + p.height)

        val canvas = Bitmap.createBitmap(OutpaintLayout.OUT_W, OutpaintLayout.OUT_H, Bitmap.Config.ARGB_8888)
        val cc = Canvas(canvas)
        cc.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        cc.drawBitmap(source, null, rect, paint)

        val mask = Bitmap.createBitmap(OutpaintLayout.OUT_W, OutpaintLayout.OUT_H, Bitmap.Config.ARGB_8888)
        val mc = Canvas(mask)
        mc.drawColor(Color.TRANSPARENT)
        val opaque = Paint().apply { color = Color.BLACK }
        mc.drawRect(rect, opaque)
        return canvas to mask
    }

    private fun pngBytes(bitmap: Bitmap): ByteArray =
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }

    private fun request(endpoint: String, config: Config, imageBytes: ByteArray, maskBytes: ByteArray?): Result {
        val builder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", config.model.trim())
            .addFormDataPart("prompt", PROMPT)
            .addFormDataPart("n", "1")
            .addFormDataPart("size", "${OutpaintLayout.OUT_W}x${OutpaintLayout.OUT_H}")
            .addFormDataPart("image", "half_body.png", imageBytes.toRequestBody("image/png".toMediaType()))
        if (maskBytes != null) {
            builder.addFormDataPart("mask", "mask.png", maskBytes.toRequestBody("image/png".toMediaType()))
        }
        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${config.apiKey.trim()}")
            .header("Accept", "application/json")
            .post(builder.build())
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val bodyText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = errorDetail(bodyText)
                    return@runCatching Result.Failure(
                        "HTTP ${resp.code}" + if (detail != null) "：$detail" else "",
                        resp.code,
                    )
                }
                val bytes = extractImageBytes(bodyText)
                    ?: return@runCatching Result.Failure("响应中没有图片数据")
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: return@runCatching Result.Failure("返回图片无法解码")
                Result.Success(bmp)
            }
        }.getOrElse { Result.Failure(it.message ?: "网络请求失败") }
    }

    /** 兼容 data[0].b64_json 与 data[0].url 两种返回格式 */
    private fun extractImageBytes(body: String): ByteArray? {
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val arr = obj["data"]?.jsonArray ?: return null
        if (arr.isEmpty()) return null
        val first = arr[0].jsonObject
        first["b64_json"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { b64 ->
            val clean = b64.substringAfter("base64,", b64).trim()
            return runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull()
        }
        val url = first["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.bytes() else null
            }
        }.getOrNull()
    }

    private fun errorDetail(body: String): String? {
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        val msg = obj?.get("error")?.let { err ->
            runCatching { err.jsonObject["message"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        } ?: obj?.get("message")?.let { m -> runCatching { m.jsonPrimitive.contentOrNull }.getOrNull() }
        return (msg ?: body.takeIf { it.isNotBlank() })?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
    }
}
