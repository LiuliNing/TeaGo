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
        get() = TeaAiNetworkSecurity.isValidHttpsBaseUrl(effectiveBaseUrl) &&
            effectiveApiKey.isNotBlank() &&
            effectiveModel.isNotBlank() &&
            !effectiveModel.startsWith("http://", ignoreCase = true) &&
            !effectiveModel.startsWith("https://", ignoreCase = true)
}

/**
 * 基于 SharedPreferences 与 Android Keystore 的轻量 AI 视觉设置存储：
 * - `vision_api_key_enc` 以 AES-256-GCM 密文存储用户自定义 API Key；
 * - 读取旧版明文 `vision_api_key` 时自动静默迁移为密文并清除明文键；
 * - 支持在单测中注入自定义 [TeaSecretCipher]。
 */
class TeaAiSettingsStore(
    context: Context,
    private val cipher: TeaSecretCipher = AndroidKeystoreSecretCipher(),
) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<TeaAiSettings> = _settings.asStateFlow()

    fun save(baseUrl: String, apiKey: String, model: String) {
        val cleanUrl = baseUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            TeaAiNetworkSecurity.requireHttpsUrl(cleanUrl)
        }
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim()
        val editor = prefs.edit()
            .putString(KEY_BASE_URL, cleanUrl)
            .putString(KEY_MODEL, cleanModel)
            .remove(KEY_LEGACY_API_KEY)
        if (cleanKey.isEmpty()) {
            editor.remove(KEY_API_KEY_ENC)
        } else {
            editor.putString(KEY_API_KEY_ENC, cipher.encrypt(cleanKey))
        }
        editor.apply()
        _settings.value = TeaAiSettings(
            visionBaseUrl = cleanUrl,
            visionApiKey = cleanKey,
            visionModel = cleanModel,
        )
    }

    private fun readFromPrefs(): TeaAiSettings {
        val baseUrl = prefs.getString(KEY_BASE_URL, "") ?: ""
        val model = prefs.getString(KEY_MODEL, "") ?: ""
        val encryptedKey = prefs.getString(KEY_API_KEY_ENC, "")?.trim().orEmpty()
        val resolvedKey = when {
            encryptedKey.isNotEmpty() -> {
                runCatching { cipher.decrypt(encryptedKey) }.getOrElse {
                    prefs.edit().remove(KEY_API_KEY_ENC).apply()
                    ""
                }
            }
            else -> {
                val legacyPlainKey = prefs.getString(KEY_LEGACY_API_KEY, "")?.trim().orEmpty()
                if (legacyPlainKey.isNotEmpty()) {
                    runCatching { cipher.encrypt(legacyPlainKey) }
                        .onSuccess { encrypted ->
                            prefs.edit()
                                .putString(KEY_API_KEY_ENC, encrypted)
                                .remove(KEY_LEGACY_API_KEY)
                                .apply()
                        }
                    legacyPlainKey
                } else {
                    ""
                }
            }
        }
        return TeaAiSettings(
            visionBaseUrl = baseUrl,
            visionApiKey = resolvedKey,
            visionModel = model,
        )
    }

    companion object {
        private const val PREFS_NAME = "teago_ai_settings"
        private const val KEY_BASE_URL = "vision_base_url"
        private const val KEY_API_KEY_ENC = "vision_api_key_enc"
        private const val KEY_LEGACY_API_KEY = "vision_api_key"
        private const val KEY_MODEL = "vision_model"
    }
}
