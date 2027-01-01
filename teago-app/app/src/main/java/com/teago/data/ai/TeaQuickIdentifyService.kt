package com.teago.data.ai

import com.teago.data.codex.CodexTeaEntry
import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 快速识茶结果模型：
 * 面向包装、干茶、茶汤、茶饼棉纸等随手拍场景，兼顾识别置信度、冲泡方案、选购提示与包装元信息。
 */
data class TeaQuickIdentifyResult(
    val isTeaRelated: Boolean,
    val subjectType: String,
    val confidence: String,
    val teaName: String,
    val category: TeaCategory?,
    val origin: String? = null,
    val brand: String? = null,
    val harvestYear: Int? = null,
    val standardCode: String? = null,
    val grade: String? = null,
    val netWeightG: Double? = null,
    val summary: String,
    val flavorAndCraft: String,
    val vesselHint: BrewVessel,
    val dosageText: String,
    val tempText: String,
    val firstSteepText: String,
    val brewTip: String,
    val buyingAndTastingTip: String,
    val ingredients: String? = null,
    val productionLicense: String? = null,
    val manufacturer: String? = null,
    val manufacturerAddress: String? = null,
    val rawMaterialDate: String? = null,
    val productionDate: String? = null,
    val shelfLife: String? = null,
    val storageCondition: String? = null,
)

/**
 * 桌面快捷「快速识茶」通用识图与多轮追问服务：
 * - 复用 `TeaPackagingVisionService` 的网络校验、多模态编码与 OpenAI 兼容请求通道；
 * - 支持茶叶包装、干茶外形、茶汤叶底、茶饼棉纸等 1~2 张图片识别；
 * - 包装印刷字段严格遵循“未印出不臆造”，干茶/茶汤形态允许合理研判并标注把握度。
 */
class TeaQuickIdentifyService(
    private val visionService: TeaPackagingVisionService,
) {

    /** 对 1~2 张现场照片执行通用识茶，返回结构化茶情与冲泡建议。 */
    suspend fun identifyFromFiles(files: List<File>): Result<TeaQuickIdentifyResult> =
        withContext(Dispatchers.IO) {
            try {
                val dataUrls = visionService.encodeFilesToJpegDataUrls(files, maxCount = 2)
                val userContent = JSONArray().apply {
                    put(
                        JSONObject()
                            .put("type", "text")
                            .put(
                                "text",
                                "请识别图片中的茶叶信息（可能是茶叶包装、干茶外形、茶汤叶底或茶饼棉纸）。" +
                                    "请综合文字或形态特征判断茶品身份、风味工艺、推荐冲泡参数与品饮/选购提示，严格输出合法 JSON。",
                            ),
                    )
                    dataUrls.forEach { url ->
                        put(
                            JSONObject()
                                .put("type", "image_url")
                                .put("image_url", JSONObject().put("url", url)),
                        )
                    }
                }
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", IDENTIFY_SYSTEM_PROMPT))
                    .put(JSONObject().put("role", "user").put("content", userContent))

                val content = visionService.executeVisionOrTextChat(
                    messages = messages,
                    temperature = 0.2,
                    maxTokens = 2000,
                    checkVisionRefusal = true,
                )
                Result.success(parseQuickIdentifyJson(content))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    /** 基于本次快速识茶结果与命中的本地图鉴词条回答用户多轮追问。 */
    suspend fun askFollowUp(
        result: TeaQuickIdentifyResult,
        referenceCodex: CodexTeaEntry?,
        history: List<TeaAiChatMessage>,
        question: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanQuestion = question.trim()
            require(cleanQuestion.isNotEmpty()) { "请输入想了解的问题" }
            val messages = JSONArray().apply {
                put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", buildFollowUpSystemPrompt(result, referenceCodex)),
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

            val answer = visionService.executeVisionOrTextChat(
                messages = messages,
                temperature = 0.5,
                maxTokens = 1600,
                checkVisionRefusal = false,
            )
            Result.success(answer)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun buildFollowUpSystemPrompt(
        result: TeaQuickIdentifyResult,
        referenceCodex: CodexTeaEntry?,
    ): String = buildString {
        appendLine("你是专业的中国茶品鉴与选购顾问。用户刚刚通过拍照完成了快速识茶，请围绕以下识别上下文用简明、有条理的简体中文回答。")
        appendLine("如果把握度不高或图中信息有限，请坦诚提示需要看清哪些特征（例如叶底、条索、执行标准或干茶香气）再下结论。")
        appendLine()
        appendLine("【本次识茶结论】")
        appendLine("- 识别对象：${result.subjectType}（把握度：${result.confidence}）")
        appendLine("- 推测茶名：${result.teaName}")
        result.category?.let { appendLine("- 茶类：${it.label}") }
        result.brand?.let { appendLine("- 品牌：$it") }
        result.origin?.let { appendLine("- 产区：$it") }
        result.harvestYear?.let { appendLine("- 年份：$it") }
        result.standardCode?.let { appendLine("- 执行标准：$it") }
        result.grade?.let { appendLine("- 等级：$it") }
        appendLine("- 茶情摘要：${result.summary}")
        if (result.flavorAndCraft.isNotBlank()) appendLine("- 风味与工艺：${result.flavorAndCraft}")
        appendLine("- 推荐冲泡：${result.vesselHint.label} · ${result.dosageText} · ${result.tempText} · ${result.firstSteepText}")
        if (result.buyingAndTastingTip.isNotBlank()) appendLine("- 品饮/选购建议：${result.buyingAndTastingTip}")
        if (referenceCodex != null) {
            appendLine("- 命中本地茶谱词条：${referenceCodex.name}（${referenceCodex.group}/${referenceCodex.subCategory}，产地 ${referenceCodex.origin}）")
        }
    }

    companion object {
        private const val MAX_HISTORY_MESSAGES = 16

        private val IDENTIFY_SYSTEM_PROMPT = """
            你是专业且克制的中国茶识别与品鉴顾问。仅输出严格合法的 RFC 8259 纯 JSON 对象，禁止 Markdown 代码块或任何多余文字。
            识别原则：
            1. 通用识图：照片可能是茶叶包装/棉纸（有文字），也可能是散茶干茶、茶饼条索、茶汤或叶底（无文字）。
            2. 若照片明显与茶叶无关（如风景、人物、食物等），将 isTeaRelated 设为 false，subjectType 填 "其他"，teaName 填 "未识别到茶叶"，并在 summary 友好提示请对准茶叶包装、干茶或茶汤重新拍摄。
            3. 包装严谨原则：standardCode、grade、netWeightG、ingredients、productionLicense、manufacturer、manufacturerAddress、rawMaterialDate、productionDate、shelfLife、storageCondition、brand 等规格参数仅在包装明确印刷或可确凿读出时填写；拍干茶或茶汤未印出时一律返回 null，严禁编造！
            4. 干茶/茶汤推测原则：无文字时可根据条索色泽、发酵特征或汤色合理判断最可能的 teaName（如 "疑似浓香型铁观音" 或 "疑似滇红工夫茶"）、category 与 origin，并将 confidence 标注为 "中" 或 "低"。
            5. subjectType 只能取以下之一："茶叶包装" / "干茶外形" / "茶汤叶底" / "茶饼棉纸" / "其他"。
            6. confidence 只能取 "高" / "中" / "低" 之一。
            7. category 必须是 GREEN / WHITE / YELLOW / OOLONG / BLACK / DARK / PUERH / null 之一（普洱茶归 PUERH，安化黑茶/六堡茶等归 DARK）。
            8. vessel 必须是 EVAL_CUP / GAIWAN / ZISHA / MUG 之一。
            JSON 结构：
            {
              "isTeaRelated": true,
              "subjectType": "茶叶包装"|"干茶外形"|"茶汤叶底"|"茶饼棉纸"|"其他",
              "confidence": "高"|"中"|"低",
              "teaName": "字符串（尽量简明准确）",
              "category": "GREEN"|"WHITE"|"YELLOW"|"OOLONG"|"BLACK"|"DARK"|"PUERH"|null,
              "origin": string|null,
              "brand": string|null,
              "harvestYear": number|null,
              "standardCode": string|null,
              "grade": string|null,
              "netWeightG": number|null,
              "summary": "40~100字茶品身份与特点定位",
              "flavorAndCraft": "40~100字风味走向与工艺看点",
              "vessel": "GAIWAN",
              "dosageText": "如 约7g / 110ml",
              "tempText": "如 95~100℃",
              "firstSteepText": "如 首泡5~10秒",
              "brewTip": "1~2句实操冲泡要点",
              "buyingAndTastingTip": "品饮辨识要点或选购避坑建议",
              "ingredients": string|null,
              "productionLicense": string|null,
              "manufacturer": string|null,
              "manufacturerAddress": string|null,
              "rawMaterialDate": string|null,
              "productionDate": string|null,
              "shelfLife": string|null,
              "storageCondition": string|null
            }
        """.trimIndent()

        /** 纯 JVM 可测试的快速识茶 JSON 解析器（兼容代码块、缺省值及带单位数字）。 */
        fun parseQuickIdentifyJson(raw: String): TeaQuickIdentifyResult {
            val trimmed = raw.trim()
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            require(start >= 0 && end > start) { "AI 未返回可解析的 JSON 结果" }
            val obj = JSONObject(trimmed.substring(start, end + 1))

            fun optCleanString(key: String): String? =
                if (obj.isNull(key)) null else obj.optString(key).trim().takeIf {
                    it.isNotEmpty() && !it.equals("null", ignoreCase = true)
                }

            val isTeaRelated = obj.optBoolean("isTeaRelated", true)
            val subjectType = optCleanString("subjectType") ?: if (isTeaRelated) "茶叶识别" else "其他"
            val confidenceRaw = optCleanString("confidence") ?: "中"
            val confidence = when {
                confidenceRaw.contains("高") -> "高"
                confidenceRaw.contains("低") -> "低"
                else -> "中"
            }

            val category = TeaPackagingVisionService.mapTeaCategory(optCleanString("category"))
            val vessel = parseVessel(optCleanString("vessel").orEmpty())
            val teaName = optCleanString("teaName")
                ?: if (isTeaRelated) "未命名茶样" else "未识别到茶叶"

            val yearVal = if (obj.isNull("harvestYear")) {
                null
            } else {
                val s = obj.opt("harvestYear")?.toString().orEmpty()
                Regex("""(19|20)\d{2}""").find(s)?.value?.toIntOrNull()
            }
            val weightVal = if (obj.isNull("netWeightG")) {
                null
            } else {
                val rawW = obj.opt("netWeightG")?.toString().orEmpty()
                Regex("""\d+(\.\d+)?""").find(rawW)?.value?.toDoubleOrNull()?.takeIf { it > 0 }
            }

            val defaultDosage = run {
                val gStr = if (vessel.defaultGrams % 1.0 == 0.0) {
                    vessel.defaultGrams.toInt().toString()
                } else {
                    vessel.defaultGrams.toString()
                }
                "约${gStr}g / ${vessel.defaultVolumeMl}ml"
            }

            return TeaQuickIdentifyResult(
                isTeaRelated = isTeaRelated,
                subjectType = subjectType,
                confidence = confidence,
                teaName = teaName,
                category = category,
                origin = optCleanString("origin"),
                brand = optCleanString("brand"),
                harvestYear = yearVal,
                standardCode = optCleanString("standardCode"),
                grade = optCleanString("grade"),
                netWeightG = weightVal,
                summary = optCleanString("summary")
                    ?: if (isTeaRelated) "已完成基础识图分析，可结合茶汤与叶底进一步确认。" else "未在图中识别到清晰的茶叶或包装，请对准茶叶后重拍。",
                flavorAndCraft = optCleanString("flavorAndCraft").orEmpty(),
                vesselHint = vessel,
                dosageText = optCleanString("dosageText") ?: defaultDosage,
                tempText = optCleanString("tempText") ?: "${vessel.defaultTempC}℃",
                firstSteepText = optCleanString("firstSteepText") ?: "首泡快出",
                brewTip = optCleanString("brewTip").orEmpty(),
                buyingAndTastingTip = optCleanString("buyingAndTastingTip").orEmpty(),
                ingredients = optCleanString("ingredients"),
                productionLicense = optCleanString("productionLicense"),
                manufacturer = optCleanString("manufacturer"),
                manufacturerAddress = optCleanString("manufacturerAddress"),
                rawMaterialDate = optCleanString("rawMaterialDate"),
                productionDate = optCleanString("productionDate"),
                shelfLife = optCleanString("shelfLife"),
                storageCondition = optCleanString("storageCondition"),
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
