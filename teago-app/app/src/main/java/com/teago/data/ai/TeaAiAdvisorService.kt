package com.teago.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.teago.data.codex.CodexTeaEntry
import com.teago.domain.BrewVessel
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaItem
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * TeaGo 茶叶 AI 问答与茶情速查服务：
 * - 完全复用首页设置（`TeaAiSettingsStore`）中的 Base URL / API Key / Model；
 * - 支持对未收录或匹配不够准确的茶叶生成结构化速查卡，并基于茶品档案进行多轮问答；
 * - 针对 DeepSeek 非推理模型自动注入 `thinking: {"type":"disabled"}` 并在 400/422 时回退重试。
 */
class TeaAiAdvisorService(
    private val context: Context,
    private val settingsStore: TeaAiSettingsStore,
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {

    /** 结合本地档案与可选图鉴词条，生成该茶的结构化茶情与冲泡速查卡。 */
    suspend fun generateQuickCard(
        tea: TeaItem,
        referenceCodex: CodexTeaEntry?,
    ): Result<TeaAiQuickCard> = withContext(Dispatchers.IO) {
        try {
            val (baseUrl, apiKey, model) = requireValidConfig()
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", QUICK_CARD_SYSTEM_PROMPT))
                .put(JSONObject().put("role", "user").put("content", buildQuickCardPrompt(tea, referenceCodex)))

            val raw = callChatCompletions(
                baseUrl = baseUrl,
                apiKey = apiKey,
                model = model,
                messages = messages,
                temperature = 0.25,
                maxTokens = 1200,
            )
            Result.success(parseQuickCardJson(raw, Instant.now().toString()))
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /** 基于茶品档案、已有 AI 速查卡与近期多轮对话上下文回答用户提问。 */
    suspend fun askQuestion(
        tea: TeaItem,
        referenceCodex: CodexTeaEntry?,
        quickCard: TeaAiQuickCard?,
        history: List<TeaAiChatMessage>,
        question: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanQuestion = question.trim()
            require(cleanQuestion.isNotEmpty()) { "请输入想了解的问题" }
            val (baseUrl, apiKey, model) = requireValidConfig()

            val messages = JSONArray().apply {
                put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", buildChatSystemPrompt(tea, referenceCodex, quickCard)),
                )
                history.takeLast(MAX_HISTORY_MESSAGES).forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", msg.role)
                            .put("content", msg.content),
                    )
                }
                put(JSONObject().put("role", "user").put("content", cleanQuestion))
            }

            val answer = callChatCompletions(
                baseUrl = baseUrl,
                apiKey = apiKey,
                model = model,
                messages = messages,
                temperature = 0.5,
                maxTokens = 1600,
            )
            Result.success(answer)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /** 评茶现场「冲泡排障 AI 助手」：结合茶品工艺、当前泡茶参数与异常体感给出下一泡调参建议。 */
    suspend fun diagnoseBrewIssue(
        tea: TeaItem?,
        evalMode: TastingEvalMode,
        brewParamsSummary: String,
        issueTags: List<String>,
        extraNote: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanNote = extraNote.trim()
            require(issueTags.isNotEmpty() || cleanNote.isNotEmpty()) { "请至少选择一个排障现象或补充描述" }
            val (baseUrl, apiKey, model) = requireValidConfig()

            val sysPrompt = """
                你是资深功夫茶艺师与国家一级评茶师。用户正在茶桌旁现场冲泡，遇到口感或香气问题。
                请用简明、可直接上手的简体中文输出：
                1. 【可能原因】（1~2句，结合茶类工艺与当前水茶比/水温/出汤时间）；
                2. 【下一泡调参方案】（明确给出克重/注水温度/出汤秒数/注水与醒茶手法调整）；
                3. 【注意事项】（1句，避免越泡越涩或越闷）。
            """.trimIndent()

            val userPrompt = buildString {
                if (tea != null) {
                    appendLine("茶品：${tea.name}（${tea.category.label}）")
                    if (tea.origin.isNotBlank()) appendLine("产区：${tea.origin}")
                    if (tea.craftFeatures.isNotBlank()) appendLine("工艺特征：${tea.craftFeatures}")
                }
                appendLine("记录模式：${evalMode.label}")
                appendLine("当前冲泡参数：$brewParamsSummary")
                if (issueTags.isNotEmpty()) {
                    appendLine("出现现象：${issueTags.joinToString("、")}")
                }
                if (cleanNote.isNotEmpty()) {
                    appendLine("补充描述：$cleanNote")
                }
            }

            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", sysPrompt))
                .put(JSONObject().put("role", "user").put("content", userPrompt))

            val answer = callChatCompletions(
                baseUrl = baseUrl,
                apiKey = apiKey,
                model = model,
                messages = messages,
                temperature = 0.4,
                maxTokens = 900,
            )
            Result.success(answer)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * 全局「AI 问茶（DeepSeek 文本通道）」：注入多维度专业评茶师默认提示词，并可选携带 `@引用茶品` 完整档案与近期评测。
     */
    suspend fun askGlobalTeaQuestion(
        referencedTea: TeaItem?,
        referencedSessions: List<TastingSession>,
        history: List<TeaAiChatMessage>,
        question: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanQuestion = question.trim()
            require(cleanQuestion.isNotEmpty()) { "请输入想了解的茶叶问题" }
            val (baseUrl, apiKey, model) = requireValidConfig()
            val customSysPrompt = settingsStore.settings.value.effectiveChatSystemPrompt

            val systemContent = buildString {
                appendLine(customSysPrompt)
                if (referencedTea != null) {
                    appendLine()
                    appendLine("【用户本次 `@引用` 了茶柜中的这款茶，请结合其真实档案作答】")
                    appendTeaProfileLines(this, referencedTea, null)
                    TeaCostCalculator.calculate(referencedTea.purchasePrice, referencedTea.netWeightG)?.let { cost ->
                        appendLine("- 折合单价：¥${String.format("%.2f", cost.pricePerGram)}/g（约 ¥${String.format("%.2f", cost.pricePerBrew)}/泡）")
                    }
                    if (referencedTea.purchaseChannel.isNotBlank()) {
                        appendLine("- 购入渠道：${referencedTea.purchaseChannel}")
                    }
                    if (referencedTea.craftFeatures.isNotBlank()) {
                        appendLine("- 季别/工艺特征：${referencedTea.craftFeatures}")
                    }
                    referencedTea.latestGbScore?.let {
                        appendLine("- 已有国标审评分：${String.format("%.1f", it)}")
                    }
                    if (referencedTea.repurchaseIntent.label != "未标") {
                        appendLine("- 用户口碑标记：${referencedTea.repurchaseIntent.label}")
                    }
                    val recent = referencedSessions.firstOrNull()
                    if (recent != null) {
                        appendLine(
                            "- 最近一次品饮：${recent.tastedAt.take(10)} · ${recent.vessel.label} · " +
                                "${recent.leafGrams?.let { "${it}g" } ?: ""} ${recent.waterTempC?.let { "${it}℃" } ?: ""} " +
                                "${recent.waterType} ${recent.wakingState}".trim(),
                        )
                        if (recent.notes.isNotBlank()) appendLine("- 最近品饮短评：${recent.notes}")
                    }
                }
            }

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemContent))
                history.takeLast(MAX_HISTORY_MESSAGES).forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", msg.role)
                            .put("content", msg.content),
                    )
                }
                put(JSONObject().put("role", "user").put("content", cleanQuestion))
            }

            val answer = callChatCompletions(
                baseUrl = baseUrl,
                apiKey = apiKey,
                model = model,
                messages = messages,
                temperature = 0.55,
                maxTokens = 1800,
            )
            Result.success(answer)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun requireValidConfig(): Triple<String, String, String> {
        ensureNetworkAvailable()
        val settings = settingsStore.settings.value
        val baseUrl = settings.effectiveChatBaseUrl
        val apiKey = settings.effectiveChatApiKey
        val model = settings.effectiveChatModel
        check(
            baseUrl.isNotBlank() &&
                apiKey.isNotBlank() &&
                model.isNotBlank() &&
                !model.startsWith("http://", ignoreCase = true) &&
                !model.startsWith("https://", ignoreCase = true),
        ) {
            "请先点击「配置 / 提示词」或首页右上角 ⚙️ 填写有效的 DeepSeek 问茶模型地址、API Key 与模型名"
        }
        return Triple(TeaAiNetworkSecurity.requireHttpsUrl(baseUrl), apiKey, model)
    }

    private fun callChatCompletions(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: JSONArray,
        temperature: Double,
        maxTokens: Int,
    ): String {
        val cleanBase = TeaAiNetworkSecurity.requireHttpsUrl(baseUrl).trimEnd('/')
        val url = TeaAiNetworkSecurity.requireHttpsUrl(
            when {
                cleanBase.endsWith("/chat/completions") -> cleanBase
                Regex("""/v\d+$""").containsMatchIn(cleanBase) -> "$cleanBase/chat/completions"
                else -> "$cleanBase/v1/chat/completions"
            },
        )

        fun executeOnce(disableThinking: Boolean): Pair<Int, String> {
            val bodyObj = JSONObject()
                .put("model", model)
                .put("temperature", temperature)
                .put("max_tokens", maxTokens)
                .put("messages", messages)
            if (disableThinking && cleanBase.contains("deepseek", ignoreCase = true)) {
                bodyObj.put("thinking", JSONObject().put("type", "disabled"))
            }
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(bodyObj.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            return try {
                httpClient.newCall(req).execute().use { resp ->
                    resp.code to resp.body.string()
                }
            } catch (ex: SocketTimeoutException) {
                throw IllegalStateException("AI 问答请求超时，请检查网络或稍后重试", ex)
            } catch (ex: InterruptedIOException) {
                throw IllegalStateException("AI 问答请求中断，请重试", ex)
            }
        }

        val useDisableThinking = cleanBase.contains("deepseek", ignoreCase = true) &&
            !model.contains("reasoner", ignoreCase = true)
        var (httpCode, rawBody) = executeOnce(disableThinking = useDisableThinking)
        if (useDisableThinking && (httpCode == 400 || httpCode == 422)) {
            val fallback = executeOnce(disableThinking = false)
            httpCode = fallback.first
            rawBody = fallback.second
        }
        return unwrapCompletionContent(httpCode, rawBody)
    }

    private fun unwrapCompletionContent(httpCode: Int, rawBody: String): String {
        if (httpCode !in 200..299) {
            val msg = when (httpCode) {
                401, 403 -> "API Key 无效或无权限 ($httpCode)"
                404 -> "接口路径或模型名不存在 (404)"
                429 -> "请求过于频繁或额度不足 (429)"
                in 500..599 -> "模型服务端异常 ($httpCode)"
                else -> "请求失败 ($httpCode)"
            }
            error(msg)
        }
        val root = JSONObject(rawBody)
        root.optJSONObject("error")?.let { err ->
            error(err.optString("message").ifBlank { "模型返回错误" })
        }
        val firstChoice = root.optJSONArray("choices")?.optJSONObject(0)
            ?: error("模型未返回有效结果")
        val content = firstChoice.optJSONObject("message")?.opt("content")?.let { raw ->
            when (raw) {
                is String -> raw
                is JSONArray -> buildString {
                    for (i in 0 until raw.length()) {
                        val part = raw.optJSONObject(i) ?: continue
                        val text = part.optString("text")
                        if (text.isNotBlank()) append(text)
                    }
                }
                else -> ""
            }
        }.orEmpty().trim()
        if (content.isEmpty()) error("模型返回空内容，请重试")
        return content
    }

    private fun buildQuickCardPrompt(tea: TeaItem, referenceCodex: CodexTeaEntry?): String = buildString {
        appendLine("请结合以下茶叶档案，判断其实际品类/工艺背景（如本地图鉴未收录或匹配有偏差，请以茶叶实际名称和产区标准为准），输出严格 JSON 速查卡：")
        appendTeaProfileLines(this, tea, referenceCodex)
    }

    private fun buildChatSystemPrompt(
        tea: TeaItem,
        referenceCodex: CodexTeaEntry?,
        quickCard: TeaAiQuickCard?,
    ): String = buildString {
        appendLine("你是专业的中国茶品鉴与冲泡顾问。请围绕用户茶柜中的这款茶，用简明、清晰、有条理的简体中文回答。")
        appendLine("对于不能确定的特定批次细节，请如实说明不要编造。")
        appendLine()
        appendLine("【当前茶品档案】")
        appendTeaProfileLines(this, tea, referenceCodex)
        if (quickCard != null) {
            appendLine()
            appendLine("【已生成 AI 茶情摘要】")
            appendLine("简介：${quickCard.summary}")
            appendLine("推荐冲泡：${quickCard.vesselHint.label} · ${quickCard.dosageText} · ${quickCard.tempText} · ${quickCard.firstSteepText}")
            if (quickCard.sensoryHighlights.isNotBlank()) {
                appendLine("风味特点：${quickCard.sensoryHighlights}")
            }
        }
    }

    private fun appendTeaProfileLines(sb: StringBuilder, tea: TeaItem, referenceCodex: CodexTeaEntry?) {
        sb.appendLine("- 茶名：${tea.name}")
        sb.appendLine("- 茶类：${tea.category.label}")
        if (tea.brand.isNotBlank()) sb.appendLine("- 品牌：${tea.brand}")
        if (tea.origin.isNotBlank()) sb.appendLine("- 产区：${tea.origin}")
        tea.harvestYear?.let { sb.appendLine("- 年份：$it") }
        if (tea.standardCode.isNotBlank()) sb.appendLine("- 执行标准：${tea.standardCode}")
        if (tea.grade.isNotBlank()) sb.appendLine("- 等级：${tea.grade}")
        if (tea.ingredients.isNotBlank()) sb.appendLine("- 配料：${tea.ingredients}")
        if (tea.manufacturer.isNotBlank()) sb.appendLine("- 生产商：${tea.manufacturer}")
        if (tea.flavorTags.isNotEmpty()) sb.appendLine("- 已记录风味：${tea.flavorTags.joinToString("、")}")
        if (referenceCodex != null) {
            sb.appendLine("- 当前图鉴参考词条：${referenceCodex.name}（${referenceCodex.group}/${referenceCodex.subCategory}）")
        } else {
            sb.appendLine("- 当前图鉴状态：本地图鉴暂未收录或未命中")
        }
    }

    private fun ensureNetworkAvailable() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!connected) error("当前无网络连接，请联网后再试")
    }

    companion object {
        private const val MAX_HISTORY_MESSAGES = 16
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val QUICK_CARD_SYSTEM_PROMPT = """
            你是严谨的茶叶知识与冲泡专家。请仅输出严格合法的 RFC 8259 纯 JSON 对象，禁止 Markdown 代码块或任何多余文字。
            字段约束：
            - summary: 50~110字茶品背景、工艺特点与品质定位总结。
            - vessel: 必须是 EVAL_CUP / GAIWAN / ZISHA / MUG 之一（审评杯/盖碗/紫砂壶/大杯）。
            - leafGrams: 推荐投茶克数（纯数字，如 7.0）。
            - dosageText: 简短投茶说明（如 "约7g / 110ml"）。
            - waterTempC: 推荐水温整数（40~100，如 95）。
            - tempText: 水温区间文本（如 "95~100℃"）。
            - firstSteepText: 首泡建议（如 "首泡5~10秒出汤"）。
            - brewTip: 1~2句实操冲泡提醒（包含润茶/出汤节奏或防苦涩要点）。
            - sensoryHighlights: 核心干茶、香气、汤色与滋味审评要点。
            JSON 格式：
            {
              "summary": "...",
              "vessel": "GAIWAN",
              "leafGrams": 7.0,
              "dosageText": "约7g / 110ml",
              "waterTempC": 100,
              "tempText": "100℃",
              "firstSteepText": "首泡5~10秒",
              "brewTip": "...",
              "sensoryHighlights": "..."
            }
        """.trimIndent()

        private fun defaultHttpClient(): OkHttpClient =
            TeaAiNetworkSecurity.buildHttpsOnlyClient(
                connectTimeoutSec = 12,
                readTimeoutSec = 60,
                writeTimeoutSec = 30,
                callTimeoutSec = 75,
            )

        /** 纯 JVM 可测试的 AI 茶情速查卡 JSON 解析器（兼容代码块与带单位数字）。 */
        fun parseQuickCardJson(
            raw: String,
            updatedAt: String = Instant.now().toString(),
        ): TeaAiQuickCard {
            val trimmed = raw.trim()
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            require(start >= 0 && end > start) { "AI 未返回可解析的 JSON 结果" }
            val obj = JSONObject(trimmed.substring(start, end + 1))

            fun optStr(key: String): String =
                if (obj.isNull(key)) "" else obj.optString(key).trim().let {
                    if (it.equals("null", ignoreCase = true)) "" else it
                }

            val vessel = parseVessel(optStr("vessel"))
            val grams = if (obj.isNull("leafGrams")) {
                vessel.defaultGrams
            } else {
                val rawG = obj.opt("leafGrams")?.toString().orEmpty()
                Regex("""\d+(\.\d+)?""").find(rawG)?.value?.toDoubleOrNull()?.takeIf { it in 0.5..30.0 }
                    ?: vessel.defaultGrams
            }
            val tempC = if (obj.isNull("waterTempC")) {
                vessel.defaultTempC
            } else {
                val rawT = obj.opt("waterTempC")?.toString().orEmpty()
                Regex("""\d{2,3}""").find(rawT)?.value?.toIntOrNull()?.coerceIn(50, 100)
                    ?: vessel.defaultTempC
            }

            val summary = optStr("summary").ifBlank { "暂未获取到足够茶品背景介绍。" }
            val dosageText = optStr("dosageText").ifBlank {
                val gStr = if (grams % 1.0 == 0.0) grams.toInt().toString() else grams.toString()
                "${gStr}g / ${vessel.defaultVolumeMl}ml"
            }
            val tempText = optStr("tempText").ifBlank { "${tempC}℃" }
            val firstSteepText = optStr("firstSteepText").ifBlank { "首泡快出" }
            val brewTip = optStr("brewTip")
            val sensory = optStr("sensoryHighlights")

            return TeaAiQuickCard(
                summary = summary,
                vesselHint = vessel,
                leafGrams = grams,
                dosageText = dosageText,
                waterTempC = tempC,
                tempText = tempText,
                firstSteepText = firstSteepText,
                brewTip = brewTip,
                sensoryHighlights = sensory,
                updatedAt = updatedAt,
            )
        }

        private fun parseVessel(raw: String): BrewVessel {
            val u = raw.trim().uppercase()
            return when {
                u == "EVAL_CUP" || u.contains("审评") -> BrewVessel.EVAL_CUP
                u == "ZISHA" || u.contains("紫砂") -> BrewVessel.ZISHA
                u == "MUG" || u.contains("大杯") || u.contains("玻璃") -> BrewVessel.MUG
                else -> BrewVessel.GAIWAN
            }
        }
    }
}
