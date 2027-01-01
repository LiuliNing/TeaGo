package com.teago.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Base64
import com.teago.domain.TeaCategory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** 茶叶包装视觉识别抽取结果（未清晰印出的字段为 null，绝不臆造）。 */
data class TeaPackagingExtract(
    val name: String? = null,
    val category: TeaCategory? = null,
    val brand: String? = null,
    val origin: String? = null,
    val harvestYear: Int? = null,
    val standardCode: String? = null,
    val grade: String? = null,
    val craftFeatures: String? = null,
    val netWeightG: Double? = null,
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
 * 复用 WalkGo 视觉防线的茶叶包装识字服务：
 * - 校验网络与视觉模型配置，禁止静默降级盲答；
 * - 将 1~2 张包装正反面照片编码为 ≤1280px JPEG Data URL 调用 OpenAI 兼容多模态接口；
 * - 针对 DeepSeek 非推理模型自动注入 `thinking: {"type":"disabled"}` 并在 400/422 时回退重试。
 */
class TeaPackagingVisionService(
    private val context: Context,
    private val settingsStore: TeaAiSettingsStore,
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {

    suspend fun extractFromPackagingUris(uris: List<Uri>): Result<TeaPackagingExtract> =
        extractInternal {
            val targetUris = uris.distinct().take(2)
            require(targetUris.isNotEmpty()) { "请先拍摄或选择至少 1 张茶叶包装照片" }
            targetUris.map(::encodeUriAsJpegDataUrl)
        }

    /** 直接从本地已持久化压缩图片文件列表提取包装文字与详细标签。 */
    suspend fun extractFromPackagingFiles(files: List<File>): Result<TeaPackagingExtract> =
        extractInternal {
            encodeFilesToJpegDataUrls(files, maxCount = 2)
        }

    /** 将本地图片文件编码为 ≤1280px JPEG Data URL 列表（供包装识图与快速识茶复用）。 */
    internal fun encodeFilesToJpegDataUrls(files: List<File>, maxCount: Int = 2): List<String> {
        val targetFiles = files.filter { it.exists() }.distinct().take(maxCount)
        require(targetFiles.isNotEmpty()) { "请先拍摄或选择至少 1 张照片" }
        return targetFiles.map(::encodeFileAsJpegDataUrl)
    }

    /** 执行 OpenAI 兼容多模态/文本对话补全，统一校验网络与配置并处理 DeepSeek thinking 回退。 */
    internal fun executeVisionOrTextChat(
        messages: JSONArray,
        temperature: Double = 0.15,
        maxTokens: Int = 1800,
        checkVisionRefusal: Boolean = true,
    ): String {
        ensureNetworkAvailable()
        val settings = settingsStore.settings.value
        val baseUrl = settings.effectiveBaseUrl
        val apiKey = settings.effectiveApiKey
        val model = settings.effectiveModel
        check(
            baseUrl.isNotBlank() &&
                apiKey.isNotBlank() &&
                model.isNotBlank() &&
                !model.startsWith("http://", ignoreCase = true) &&
                !model.startsWith("https://", ignoreCase = true),
        ) {
            "请先返回首页右上角设置（⚙️）填写有效的视觉模型地址、API Key 与模型名"
        }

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
                throw IllegalStateException("视觉识图请求超时，请检查网络或切换模型", ex)
            } catch (ex: InterruptedIOException) {
                throw IllegalStateException("视觉识图请求中断，请重试", ex)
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
        return unwrapCompletionContent(httpCode, rawBody, checkVisionRefusal)
    }

    private suspend fun extractInternal(buildDataUrls: () -> List<String>): Result<TeaPackagingExtract> =
        withContext(Dispatchers.IO) {
            try {
                val dataUrls = buildDataUrls()
                val userContent = JSONArray().apply {
                    put(
                        JSONObject()
                            .put("type", "text")
                            .put(
                                "text",
                                "请识别图中茶叶包装正反面的印刷文字，提取茶品档案 JSON。" +
                                    "对于照片中未印出或完全看不清的字段，请返回 null，严禁猜测或编造。",
                            ),
                    )
                    dataUrls.forEach { dataUrl ->
                        put(
                            JSONObject()
                                .put("type", "image_url")
                                .put("image_url", JSONObject().put("url", dataUrl)),
                        )
                    }
                }
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                    .put(JSONObject().put("role", "user").put("content", userContent))
                val content = executeVisionOrTextChat(
                    messages = messages,
                    temperature = 0.15,
                    maxTokens = 1800,
                    checkVisionRefusal = true,
                )
                Result.success(parsePackagingExtractJson(content))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun unwrapCompletionContent(
        httpCode: Int,
        rawBody: String,
        checkVisionRefusal: Boolean = true,
    ): String {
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
        if (checkVisionRefusal && VISION_REFUSAL_PHRASES.any { content.contains(it, ignoreCase = true) }) {
            error("当前配置的模型不支持图像输入，请在首页右上角设置（⚙️）中切换多模态视觉模型（如 qwen-vl-plus / deepseek-flash）")
        }
        return content
    }

    private fun encodeUriAsJpegDataUrl(uri: Uri): String {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取所选包装图片")
        return encodeBytesAsJpegDataUrl(rawBytes)
    }

    private fun encodeFileAsJpegDataUrl(file: File): String =
        encodeBytesAsJpegDataUrl(file.readBytes())

    private fun encodeBytesAsJpegDataUrl(rawBytes: ByteArray): String {
        val orientation = rawBytes.inputStream().use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: error("包装图片解码失败")

        val oriented = applyOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()
        val scaled = scaleMaxEdge(oriented, MAX_EDGE_PX)
        if (scaled !== oriented) oriented.recycle()

        val jpegBytes = ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
        scaled.recycle()
        return "data:image/jpeg;base64,${Base64.encodeToString(jpegBytes, Base64.NO_WRAP)}"
    }

    private fun ensureNetworkAvailable() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!connected) error("当前无网络连接，请联网后再试")
    }

    private fun computeInSampleSize(w: Int, h: Int, maxEdge: Int): Int {
        var sample = 1
        var curW = w
        var curH = h
        while (maxOf(curW, curH) / 2 >= maxEdge) {
            curW /= 2
            curH /= 2
            sample *= 2
        }
        return sample
    }

    private fun scaleMaxEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxEdge || longest <= 0) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        private const val MAX_EDGE_PX = 1280
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val VISION_REFUSAL_PHRASES = listOf(
            "无法查看图片",
            "看不到图片",
            "无法看到图片",
            "作为纯文本",
            "纯文本模型",
            "不具备识图",
            "不支持查看图片",
            "unable to view image",
            "cannot see the image",
        )

        private val SYSTEM_PROMPT = """
            你是严谨的茶叶包装标签文字抽取助手。仅输出严格合法的 RFC 8259 纯 JSON 对象，禁止 Markdown 代码块或任何多余文字。
            提取规则：
            - 只提取包装上明确印刷的文字信息；包装未出现或模糊不清的字段一律填 null，严禁猜测。
            - category 必须是 GREEN / WHITE / YELLOW / OOLONG / BLACK / DARK / PUERH / null 之一（依据产品名称、配料或国标判定：岩茶/铁观音/单丛/水仙归 OOLONG，滇红/正山小种归 BLACK，普洱茶/生茶/熟茶或执行标准 GB/T 22111 归 PUERH，安化黑茶/六堡茶/茯砖等其余黑茶归 DARK，龙井/毛峰归 GREEN，白牡丹/寿眉归 WHITE）。
            - brand 优先提取独立商标/品牌名；若无独立品牌可填 null 或厂家简称，完整企业全称填入 manufacturer。
            - origin 对应食品产地/原料产地原文（如“云南省临沧市”或“福建武夷山”）。
            - standardCode 规范写为产品标准号/国标或企标编号（如 "GB/T 22111" 或 "GB/T 18745-2006"）。
            - grade 尽量规范为 "特级" / "一级" / "二级" 或包装原文等级。
            - craftFeatures 提取包装上明确印出的季别或工艺特征（如 "明前"、"春茶"、"秋茶"、"特制熟茶"、"轻火"、"足火"、"饼茶" 等，多项用空格分隔），无则 null。
            - rawMaterialDate 填包装印刷的原料日期原文（如 "2018年9月18日"）；productionDate 填生产日期原文（如 "2022年9月24日"）。
            - harvestYear 为 4 位整数年份：若同时印有原料日期和生产日期，优先提取原料日期年份；否则提取采摘或生产年份；无则 null。
            - netWeightG 为净含量数值（单位统一换算为克，如 357克 / 357g -> 357.0，1kg -> 1000.0），无则 null。
            - ingredients 对应配料原文；productionLicense 对应食品生产许可证号（如 SC 编号）；manufacturer 对应生产厂名/生产者名称；manufacturerAddress 对应生产地址；shelfLife 对应保质期原文；storageCondition 对应贮存条件原文。
            JSON 结构：
            {
              "name": string|null,
              "category": "GREEN"|"WHITE"|"YELLOW"|"OOLONG"|"BLACK"|"DARK"|"PUERH"|null,
              "brand": string|null,
              "origin": string|null,
              "harvestYear": number|null,
              "standardCode": string|null,
              "grade": string|null,
              "craftFeatures": string|null,
              "netWeightG": number|null,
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

        /** 供未配置 API Key 用户复制到免费网页版 AI（豆包 / Kimi / ChatGPT / Gemini）使用的识图提示词。 */
        val MANUAL_WEB_AI_PROMPT: String by lazy {
            """
            请仔细查看我上传的 1~2 张茶叶包装正反面照片，并严格按以下规则提取字段：

            $SYSTEM_PROMPT
            """.trimIndent()
        }

        private fun defaultHttpClient(): OkHttpClient =
            TeaAiNetworkSecurity.buildHttpsOnlyClient(
                connectTimeoutSec = 12,
                readTimeoutSec = 60,
                writeTimeoutSec = 30,
                callTimeoutSec = 75,
            )

        private val KNOWN_EXTRACT_KEYS = setOf(
            "name", "category", "brand", "origin", "harvestYear", "standardCode",
            "grade", "craftFeatures", "netWeightG", "ingredients", "productionLicense",
            "manufacturer", "manufacturerAddress", "rawMaterialDate", "productionDate",
            "shelfLife", "storageCondition",
        )

        /** 解析模型返回的茶叶包装 JSON（自动剥离 Markdown 围栏、前后客套话，并容错中文全角引号与尾随逗号）。 */
        fun parsePackagingExtractJson(raw: String): TeaPackagingExtract {
            val trimmed = raw.trim()
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            require(start >= 0 && end > start) { "未找到可解析的 JSON 对象（需包含 { ... }）" }
            val jsonSlice = trimmed.substring(start, end + 1)
            val obj = parseJsonObjectLenient(jsonSlice)

            fun optCleanString(key: String): String? =
                if (obj.isNull(key)) null else obj.optString(key).trim().takeIf {
                    it.isNotEmpty() && !it.equals("null", ignoreCase = true)
                }

            val rawCategory = optCleanString("category")
            val category = mapTeaCategory(rawCategory)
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

            return TeaPackagingExtract(
                name = optCleanString("name"),
                category = category,
                brand = optCleanString("brand"),
                origin = optCleanString("origin"),
                harvestYear = yearVal,
                standardCode = optCleanString("standardCode"),
                grade = optCleanString("grade"),
                craftFeatures = optCleanString("craftFeatures"),
                netWeightG = weightVal,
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

        private fun parseJsonObjectLenient(jsonSlice: String): JSONObject {
            val direct = runCatching { JSONObject(jsonSlice) }.getOrNull()
            if (direct != null && KNOWN_EXTRACT_KEYS.any { direct.has(it) }) {
                return direct
            }
            val noTrailingComma = jsonSlice.replace(Regex(""",\s*([}\]])"""), "$1")
            val retriedComma = runCatching { JSONObject(noTrailingComma) }.getOrNull()
            if (retriedComma != null && KNOWN_EXTRACT_KEYS.any { retriedComma.has(it) }) {
                return retriedComma
            }
            val normalizedQuotes = noTrailingComma
                .replace('“', '"')
                .replace('”', '"')
                .replace('‘', '\'')
                .replace('’', '\'')
            return runCatching {
                JSONObject(normalizedQuotes)
            }.getOrElse { parseErr ->
                throw IllegalArgumentException("JSON 格式有误，请确认完整复制了 AI 返回的 {...} 内容：${parseErr.message}")
            }
        }

        internal fun mapTeaCategory(raw: String?): TeaCategory? {
            val v = raw?.trim()?.uppercase() ?: return null
            return when {
                v == "GREEN" || v.contains("绿茶") -> TeaCategory.GREEN
                v == "WHITE" || v.contains("白茶") -> TeaCategory.WHITE
                v == "YELLOW" || v.contains("黄茶") -> TeaCategory.YELLOW
                v == "OOLONG" || v.contains("乌龙") || v.contains("青茶") -> TeaCategory.OOLONG
                v == "BLACK" || v.contains("红茶") -> TeaCategory.BLACK
                v == "PUERH" || v.contains("普洱") -> TeaCategory.PUERH
                v == "DARK" || v.contains("黑茶") -> TeaCategory.DARK
                else -> null
            }
        }
    }
}
