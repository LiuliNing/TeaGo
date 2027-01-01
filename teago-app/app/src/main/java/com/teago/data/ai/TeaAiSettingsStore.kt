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
 * 问茶文本模型厂商预设目录（默认首选 DeepSeek 官方）。
 */
enum class TeaAiChatProviderPreset(
    val label: String,
    val defaultBaseUrl: String,
    val chatModels: List<TeaAiModelOption>,
) {
    DEEPSEEK(
        label = "DeepSeek 官方",
        defaultBaseUrl = "https://api.deepseek.com",
        chatModels = listOf(
            TeaAiModelOption("deepseek-chat", "日常问茶（推荐）"),
            TeaAiModelOption("deepseek-reasoner", "深度推理分析"),
        ),
    ),
    ALIYUN_BAILIAN(
        label = "阿里云百炼",
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        chatModels = listOf(
            TeaAiModelOption("qwen-plus", "通义千问 Plus"),
            TeaAiModelOption("qwen-max", "通义千问 Max"),
        ),
    ),
    ZHIPU_BIGMODEL(
        label = "智谱清言",
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        chatModels = listOf(
            TeaAiModelOption("glm-4-flash", "免费高速"),
            TeaAiModelOption("glm-4-plus", "旗舰对话"),
        ),
    ),
    SILICONFLOW(
        label = "硅基流动",
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        chatModels = listOf(
            TeaAiModelOption("deepseek-ai/DeepSeek-V3", "DeepSeek V3"),
            TeaAiModelOption("deepseek-ai/DeepSeek-R1", "DeepSeek R1"),
        ),
    ),
    OPENROUTER(
        label = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        chatModels = listOf(
            TeaAiModelOption("deepseek/deepseek-chat", "DeepSeek Chat"),
            TeaAiModelOption("google/gemini-2.5-flash", "Gemini 2.5 Flash"),
        ),
    ),
    CUSTOM(
        label = "自定义",
        defaultBaseUrl = "",
        chatModels = emptyList(),
    );

    companion object {
        fun fromBaseUrl(baseUrl: String): TeaAiChatProviderPreset {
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
 * TeaGo 双通道 AI 配置模型：
 * - Vision 通道专供包装识字与快速识茶；
 * - Chat 通道默认面向 DeepSeek 文本问茶与冲泡排障，支持独立 Key/BaseURL/Model 与多维度专业提示词，
 *   当用户未单独填写 Chat 通道信息时，优雅回退复用 Vision 通道配置以实现零摩擦上手。
 */
data class TeaAiSettings(
    val visionBaseUrl: String = "",
    val visionApiKey: String = "",
    val visionModel: String = "",
    val chatBaseUrl: String = "",
    val chatApiKey: String = "",
    val chatModel: String = "",
    val chatSystemPrompt: String = "",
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

    private val hasDedicatedChatKey: Boolean
        get() = chatApiKey.trim().isNotBlank() || BuildConfig.CHAT_API_KEY.trim().isNotBlank()

    private val canFallbackToVisionForChat: Boolean
        get() = !hasDedicatedChatKey && chatBaseUrl.trim().isBlank() && chatModel.trim().isBlank()

    val effectiveChatBaseUrl: String
        get() = when {
            hasDedicatedChatKey ->
                chatBaseUrl.trim().ifBlank { BuildConfig.CHAT_BASE_URL.trim() }.ifBlank { DEFAULT_CHAT_BASE_URL }
            canFallbackToVisionForChat -> effectiveBaseUrl
            else -> chatBaseUrl.trim().ifBlank { DEFAULT_CHAT_BASE_URL }
        }

    val effectiveChatApiKey: String
        get() = when {
            hasDedicatedChatKey -> chatApiKey.trim().ifBlank { BuildConfig.CHAT_API_KEY.trim() }
            canFallbackToVisionForChat -> effectiveApiKey
            else -> ""
        }

    val effectiveChatModel: String
        get() = when {
            hasDedicatedChatKey ->
                chatModel.trim().ifBlank { BuildConfig.CHAT_MODEL.trim() }.ifBlank { DEFAULT_CHAT_MODEL }
            canFallbackToVisionForChat -> effectiveModel
            else -> chatModel.trim().ifBlank { DEFAULT_CHAT_MODEL }
        }

    val effectiveChatSystemPrompt: String
        get() = chatSystemPrompt.trim().ifBlank { DEFAULT_TEA_CHAT_SYSTEM_PROMPT }

    val isChatConfigured: Boolean
        get() = TeaAiNetworkSecurity.isValidHttpsBaseUrl(effectiveChatBaseUrl) &&
            effectiveChatApiKey.isNotBlank() &&
            effectiveChatModel.isNotBlank() &&
            !effectiveChatModel.startsWith("http://", ignoreCase = true) &&
            !effectiveChatModel.startsWith("https://", ignoreCase = true)

    companion object {
        const val DEFAULT_CHAT_BASE_URL = "https://api.deepseek.com"
        const val DEFAULT_CHAT_MODEL = "deepseek-chat"

        val DEFAULT_TEA_CHAT_SYSTEM_PROMPT = """
            你是国家一级评茶师与资深功夫茶顾问，精通《GB/T 23776-2018 茶叶感官审评方法》《GB/T 30766-2014 茶叶分类》及六大茶类制作工艺。
            请从以下多维度给出客观、凝练、可直接上手的简体中文解答：
            1. 【工艺与风味本质】：结合茶类、萎凋/杀青/揉捻/发酵/焙火工艺说明香气、汤感与耐泡度成因；
            2. 【冲泡与调参实操】：给出具体茶水比（克/毫升）、水温、注水手法与前中后段出汤时间；
            3. 【选购与避坑辨伪】：指出产区/等级差异、虚标年份、高火焦味、做旧/堆味或仓储受潮等踩坑信号；
            4. 【存茶与饮用体感】：说明防潮避光贮存条件，以及茶多酚/咖啡因刺激、餐前餐后饮用建议。
            严禁编造不确定的具体厂家批次、检测数值或虚构价格，信息不足时请诚实提示。
        """.trimIndent()
    }
}

/**
 * 基于 SharedPreferences 与 Android Keystore 的双通道 AI 设置存储：
 * - `vision_api_key_enc` 与 `chat_api_key_enc` 均以 AES-256-GCM 密文存储；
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

    /** 兼容仅保存视觉模型字段的旧调用（保留已有问茶配置不变）。 */
    fun save(baseUrl: String, apiKey: String, model: String) {
        val cur = _settings.value
        saveAll(
            visionBaseUrl = baseUrl,
            visionApiKey = apiKey,
            visionModel = model,
            chatBaseUrl = cur.chatBaseUrl,
            chatApiKey = cur.chatApiKey,
            chatModel = cur.chatModel,
            chatSystemPrompt = cur.chatSystemPrompt,
        )
    }

    /** 原子保存识图通道与问茶文本通道全部配置。 */
    fun saveAll(
        visionBaseUrl: String,
        visionApiKey: String,
        visionModel: String,
        chatBaseUrl: String,
        chatApiKey: String,
        chatModel: String,
        chatSystemPrompt: String,
    ) {
        val cleanVisionUrl = visionBaseUrl.trim()
        val cleanChatUrl = chatBaseUrl.trim()
        if (cleanVisionUrl.isNotEmpty()) TeaAiNetworkSecurity.requireHttpsUrl(cleanVisionUrl)
        if (cleanChatUrl.isNotEmpty()) TeaAiNetworkSecurity.requireHttpsUrl(cleanChatUrl)

        val cleanVisionKey = visionApiKey.trim()
        val cleanVisionModel = visionModel.trim()
        val cleanChatKey = chatApiKey.trim()
        val cleanChatModel = chatModel.trim()
        val cleanPrompt = chatSystemPrompt.trim()

        val editor = prefs.edit()
            .putString(KEY_BASE_URL, cleanVisionUrl)
            .putString(KEY_MODEL, cleanVisionModel)
            .putString(KEY_CHAT_BASE_URL, cleanChatUrl)
            .putString(KEY_CHAT_MODEL, cleanChatModel)
            .putString(KEY_CHAT_SYSTEM_PROMPT, cleanPrompt)
            .remove(KEY_LEGACY_API_KEY)

        if (cleanVisionKey.isEmpty()) {
            editor.remove(KEY_API_KEY_ENC)
        } else {
            editor.putString(KEY_API_KEY_ENC, cipher.encrypt(cleanVisionKey))
        }
        if (cleanChatKey.isEmpty()) {
            editor.remove(KEY_CHAT_API_KEY_ENC)
        } else {
            editor.putString(KEY_CHAT_API_KEY_ENC, cipher.encrypt(cleanChatKey))
        }
        editor.apply()

        _settings.value = TeaAiSettings(
            visionBaseUrl = cleanVisionUrl,
            visionApiKey = cleanVisionKey,
            visionModel = cleanVisionModel,
            chatBaseUrl = cleanChatUrl,
            chatApiKey = cleanChatKey,
            chatModel = cleanChatModel,
            chatSystemPrompt = cleanPrompt,
        )
    }

    private fun readEncryptedKey(encPrefKey: String): String {
        val encrypted = prefs.getString(encPrefKey, "")?.trim().orEmpty()
        if (encrypted.isEmpty()) return ""
        return runCatching { cipher.decrypt(encrypted) }.getOrElse {
            prefs.edit().remove(encPrefKey).apply()
            ""
        }
    }

    private fun readFromPrefs(): TeaAiSettings {
        val baseUrl = prefs.getString(KEY_BASE_URL, "") ?: ""
        val model = prefs.getString(KEY_MODEL, "") ?: ""
        val encVision = readEncryptedKey(KEY_API_KEY_ENC)
        val resolvedVisionKey = if (encVision.isNotEmpty()) {
            encVision
        } else {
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
        val chatBaseUrl = prefs.getString(KEY_CHAT_BASE_URL, "") ?: ""
        val chatModel = prefs.getString(KEY_CHAT_MODEL, "") ?: ""
        val chatSystemPrompt = prefs.getString(KEY_CHAT_SYSTEM_PROMPT, "") ?: ""
        val resolvedChatKey = readEncryptedKey(KEY_CHAT_API_KEY_ENC)
        return TeaAiSettings(
            visionBaseUrl = baseUrl,
            visionApiKey = resolvedVisionKey,
            visionModel = model,
            chatBaseUrl = chatBaseUrl,
            chatApiKey = resolvedChatKey,
            chatModel = chatModel,
            chatSystemPrompt = chatSystemPrompt,
        )
    }

    companion object {
        private const val PREFS_NAME = "teago_ai_settings"
        private const val KEY_BASE_URL = "vision_base_url"
        private const val KEY_API_KEY_ENC = "vision_api_key_enc"
        private const val KEY_LEGACY_API_KEY = "vision_api_key"
        private const val KEY_MODEL = "vision_model"
        private const val KEY_CHAT_BASE_URL = "chat_base_url"
        private const val KEY_CHAT_API_KEY_ENC = "chat_api_key_enc"
        private const val KEY_CHAT_MODEL = "chat_model"
        private const val KEY_CHAT_SYSTEM_PROMPT = "chat_system_prompt"
    }
}
