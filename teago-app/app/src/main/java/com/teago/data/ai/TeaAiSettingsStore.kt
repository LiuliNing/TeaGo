package com.teago.data.ai

import android.content.Context
import com.teago.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 单个预设模型的编号与中文定位标签。 */
data class TeaAiModelOption(
    val id: String,
    val label: String,
)

/**
 * 复用 WalkGo 策略的 OpenAI 兼容多模态视觉模型厂商预设目录。
 */
enum class TeaAiProviderPreset(
    val label: String,
    val defaultBaseUrl: String,
    val visionModels: List<TeaAiModelOption>,
) {
    DEEPSEEK(
        label = "DeepSeek 官方",
        defaultBaseUrl = "https://api.deepseek.com",
        visionModels = listOf(
            TeaAiModelOption("deepseek-flash", "快速识图（推荐）"),
            TeaAiModelOption("deepseek-v4-pro", "高精度识图"),
        ),
    ),
    ALIYUN_BAILIAN(
        label = "阿里云百炼",
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        visionModels = listOf(
            TeaAiModelOption("qwen-vl-plus", "中文包装/牌匾识字（推荐）"),
            TeaAiModelOption("qwen-vl-max", "高精度识图"),
            TeaAiModelOption("qwen3-vl-plus", "新版视觉理解"),
        ),
    ),
    ZHIPU_BIGMODEL(
        label = "智谱清言",
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        visionModels = listOf(
            TeaAiModelOption("glm-4v-flash", "免费识图（推荐）"),
            TeaAiModelOption("glm-4v-plus", "高精度识图"),
        ),
    ),
    SILICONFLOW(
        label = "硅基流动",
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        visionModels = listOf(
            TeaAiModelOption("Qwen/Qwen2.5-VL-72B-Instruct", "Qwen2.5 VL 72B"),
            TeaAiModelOption("Qwen/Qwen2.5-VL-7B-Instruct", "轻量快速"),
        ),
    ),
    OPENROUTER(
        label = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        visionModels = listOf(
            TeaAiModelOption("google/gemini-2.5-flash", "Gemini 2.5 Flash"),
            TeaAiModelOption("openai/gpt-4o-mini", "GPT-4o mini"),
        ),
    ),
    CUSTOM(
        label = "自定义",
        defaultBaseUrl = "",
        visionModels = emptyList(),
    );

    companion object {
        fun fromBaseUrl(baseUrl: String): TeaAiProviderPreset {
            val normalized = baseUrl.trim().trimEnd('/')
            if (normalized.isEmpty()) return DEEPSEEK
            return entries.firstOrNull {
                it.defaultBaseUrl.isNotEmpty() &&
                    it.defaultBaseUrl.trimEnd('/').equals(normalized, ignoreCase = true)
            } ?: CUSTOM
        }
    }
}

/**
 * TeaGo 轻量 AI 视觉配置模型。
 *
 * 本地用户在弹窗保存的配置优先；留空时回退 `teago-app/local.properties` 编译注入的 `BuildConfig`。
 */
data class TeaAiSettings(
    val visionBaseUrl: String = "",
    val visionApiKey: String = "",
    val visionModel: String = "",
) {
    val effectiveBaseUrl: String
        get() = visionBaseUrl.trim().ifBlank { BuildConfig.VISION_BASE_URL.trim() }

    val effectiveApiKey: String
        get() = visionApiKey.trim().ifBlank { BuildConfig.VISION_API_KEY.trim() }

    val effectiveModel: String
        get() = visionModel.trim().ifBlank { BuildConfig.VISION_MODEL.trim() }

    val isConfigured: Boolean
        get() = effectiveBaseUrl.isNotBlank() &&
            effectiveApiKey.isNotBlank() &&
            effectiveModel.isNotBlank() &&
            !effectiveModel.startsWith("http://", ignoreCase = true) &&
            !effectiveModel.startsWith("https://", ignoreCase = true)
}

/** 基于 SharedPreferences 的轻量 AI 视觉设置存储。 */
class TeaAiSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<TeaAiSettings> = _settings.asStateFlow()

    fun save(baseUrl: String, apiKey: String, model: String) {
        val cleanUrl = baseUrl.trim()
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim()
        prefs.edit()
            .putString(KEY_BASE_URL, cleanUrl)
            .putString(KEY_API_KEY, cleanKey)
            .putString(KEY_MODEL, cleanModel)
            .apply()
        _settings.value = TeaAiSettings(
            visionBaseUrl = cleanUrl,
            visionApiKey = cleanKey,
            visionModel = cleanModel,
        )
    }

    private fun readFromPrefs(): TeaAiSettings = TeaAiSettings(
        visionBaseUrl = prefs.getString(KEY_BASE_URL, "") ?: "",
        visionApiKey = prefs.getString(KEY_API_KEY, "") ?: "",
        visionModel = prefs.getString(KEY_MODEL, "") ?: "",
    )

    companion object {
        private const val PREFS_NAME = "teago_ai_settings"
        private const val KEY_BASE_URL = "vision_base_url"
        private const val KEY_API_KEY = "vision_api_key"
        private const val KEY_MODEL = "vision_model"
    }
}
