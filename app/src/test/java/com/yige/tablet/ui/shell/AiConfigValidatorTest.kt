package com.yige.tablet.ui.shell

import com.yige.tablet.data.cutout.ExternalAiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiConfigValidatorTest {

    private val custom = ExternalAiClient.PROVIDER_CUSTOM
    private val local = ExternalAiClient.PROVIDER_LOCAL

    @Test
    fun local_alwaysValidRegardlessOfFields() {
        assertTrue(AiConfigValidator.invalidFields(local, "", "", "").isEmpty())
        assertNull(AiConfigValidator.errorMessage(local, "", "", ""))
        assertEquals("本机补全", AiConfigValidator.activeSummary(local, "", "", ""))
    }

    @Test
    fun custom_missingAllFields_listsEveryMissingField() {
        val invalid = AiConfigValidator.invalidFields(custom, "", "", "")
        assertEquals(
            setOf(
                AiConfigValidator.FIELD_API_KEY,
                AiConfigValidator.FIELD_BASE_URL,
                AiConfigValidator.FIELD_MODEL,
            ),
            invalid,
        )
        val msg = AiConfigValidator.errorMessage(custom, "", "", "")
        assertEquals("请先填写：API Key、Base URL、模型", msg)
    }

    @Test
    fun custom_missingModelOnly_reportsModel() {
        val invalid = AiConfigValidator.invalidFields(custom, "sk-test", "https://relay.example.com/v1", "")
        assertEquals(setOf(AiConfigValidator.FIELD_MODEL), invalid)
        assertEquals("请先填写：模型", AiConfigValidator.errorMessage(custom, "sk-test", "https://relay.example.com/v1", ""))
    }

    @Test
    fun custom_invalidScheme_reportsBaseUrlFormat() {
        val args = arrayOf("sk-test", "relay.example.com/v1", "gpt-image-1")
        assertEquals(setOf(AiConfigValidator.FIELD_BASE_URL), AiConfigValidator.invalidFields(custom, args[0], args[1], args[2]))
        assertEquals("Base URL 需以 http:// 或 https:// 开头", AiConfigValidator.errorMessage(custom, args[0], args[1], args[2]))
    }

    @Test
    fun custom_complete_trimsAndPasses() {
        assertTrue(AiConfigValidator.invalidFields(custom, " sk-test ", " https://relay.example.com/v1 ", " gpt-image-1 ").isEmpty())
        assertNull(AiConfigValidator.errorMessage(custom, "sk-test", "https://relay.example.com/v1", "gpt-image-1"))
    }

    @Test
    fun activeSummary_reflectsSavedProviderAndIncompleteState() {
        assertEquals(
            "自定义 · https://relay.example.com/v1 · gpt-image-1",
            AiConfigValidator.activeSummary(custom, "sk-test", "https://relay.example.com/v1", "gpt-image-1"),
        )
        assertEquals(
            "OpenAI · https://api.openai.com/v1 · gpt-image-1",
            AiConfigValidator.activeSummary("openai", "sk-test", "https://api.openai.com/v1", "gpt-image-1"),
        )
        assertEquals(
            "未完成配置（补全时将回退本机）",
            AiConfigValidator.activeSummary(custom, "sk-test", "", "gpt-image-1"),
        )
        assertEquals(
            "未完成配置（补全时将回退本机）",
            AiConfigValidator.activeSummary(custom, "", "https://relay.example.com/v1", "gpt-image-1"),
        )
    }
}
