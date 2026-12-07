package com.example.myhealthapp.data.remote

const val DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1"
const val DEFAULT_OPENAI_MODEL = "gpt-4o-mini"

enum class AiProviderProtocol(val id: String) {
    GEMINI_NATIVE("gemini_native"),
    OPENAI_COMPATIBLE("openai_compatible");

    companion object {
        fun fromId(raw: String?): AiProviderProtocol {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == clean } ?: GEMINI_NATIVE
        }
    }
}

data class OpenAiProviderPreset(
    val id: String,
    val baseUrl: String,
    val defaultModelHint: String
)

val OPENAI_PROVIDER_PRESETS = listOf(
    OpenAiProviderPreset(
        id = "openai",
        baseUrl = "https://api.openai.com/v1",
        defaultModelHint = "gpt-4o-mini"
    ),
    OpenAiProviderPreset(
        id = "grok",
        baseUrl = "https://api.x.ai/v1",
        defaultModelHint = "grok-2-vision-latest"
    ),
    OpenAiProviderPreset(
        id = "claude",
        baseUrl = "https://api.anthropic.com/v1",
        defaultModelHint = "claude-sonnet-4-5"
    ),
    OpenAiProviderPreset(
        id = "deepseek",
        baseUrl = "https://api.deepseek.com/v1",
        defaultModelHint = "deepseek-chat"
    ),
    OpenAiProviderPreset(
        id = "doubao",
        baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModelHint = "ep-"
    ),
    OpenAiProviderPreset(
        id = "kimi",
        baseUrl = "https://api.moonshot.cn/v1",
        defaultModelHint = "moonshot-v1-8k"
    )
)
