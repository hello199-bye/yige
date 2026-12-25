package com.yige.tablet.ui.shell

import com.yige.tablet.data.cutout.ExternalAiClient

/** AI 补全配置的校验与文案：设置弹层与单元测试共用 */
internal object AiConfigValidator {

    const val FIELD_API_KEY = "apiKey"
    const val FIELD_BASE_URL = "baseUrl"
    const val FIELD_MODEL = "model"

    fun providerLabel(provider: String): String = when (provider) {
        ExternalAiClient.PROVIDER_LOCAL -> "本机补全"
        ExternalAiClient.PROVIDER_OPENAI -> "OpenAI"
        ExternalAiClient.PROVIDER_DEEPSEEK -> "DeepSeek"
        ExternalAiClient.PROVIDER_CUSTOM -> "自定义"
        else -> provider
    }

    /** 返回需要高亮的字段集合；为空表示校验通过 */
    fun invalidFields(provider: String, apiKey: String, baseUrl: String, model: String): Set<String> {
        if (provider == ExternalAiClient.PROVIDER_LOCAL) return emptySet()
        val key = apiKey.trim()
        val base = baseUrl.trim()
        val name = model.trim()
        return buildSet {
            if (key.isEmpty()) add(FIELD_API_KEY)
            if (base.isEmpty() || !hasHttpScheme(base)) add(FIELD_BASE_URL)
            if (name.isEmpty()) add(FIELD_MODEL)
        }
    }

    /** 校验失败时的提示文案；通过返回 null */
    fun errorMessage(provider: String, apiKey: String, baseUrl: String, model: String): String? {
        if (provider == ExternalAiClient.PROVIDER_LOCAL) return null
        val invalid = invalidFields(provider, apiKey, baseUrl, model)
        if (invalid.isEmpty()) return null
        val base = baseUrl.trim()
        val parts = buildList {
            val missing = buildList {
                if (FIELD_API_KEY in invalid) add("API Key")
                if (FIELD_BASE_URL in invalid && base.isEmpty()) add("Base URL")
                if (FIELD_MODEL in invalid) add("模型")
            }
            if (missing.isNotEmpty()) add("请先填写：${missing.joinToString("、")}")
            if (FIELD_BASE_URL in invalid && base.isNotEmpty()) add("Base URL 需以 http:// 或 https:// 开头")
        }
        return parts.joinToString("；")
    }

    /** 当前已保存并生效的配置摘要 */
    fun activeSummary(provider: String, apiKey: String, baseUrl: String, model: String): String {
        if (provider == ExternalAiClient.PROVIDER_LOCAL) return providerLabel(provider)
        val key = apiKey.trim()
        val base = baseUrl.trim()
        val name = model.trim()
        return if (key.isNotEmpty() && base.isNotEmpty() && name.isNotEmpty() && hasHttpScheme(base)) {
            "${providerLabel(provider)} · $base · $name"
        } else {
            "未完成配置（补全时将回退本机）"
        }
    }

    private fun hasHttpScheme(url: String): Boolean =
        url.startsWith("http://") || url.startsWith("https://")
}
