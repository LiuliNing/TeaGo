package com.teago.data.ai

import android.content.Context
import com.teago.domain.BrewVessel
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** AI 为单款茶品生成的结构化茶情与冲泡速查卡。 */
data class TeaAiQuickCard(
    val summary: String,
    val vesselHint: BrewVessel,
    val leafGrams: Double?,
    val dosageText: String,
    val waterTempC: Int?,
    val tempText: String,
    val firstSteepText: String,
    val brewTip: String,
    val sensoryHighlights: String,
    val updatedAt: String,
)

/** AI 问茶单条对话消息（role 为 "user" 或 "assistant"）。 */
data class TeaAiChatMessage(
    val role: String,
    val content: String,
    val createdAt: String,
)

/** 按茶品缓存的 AI 速查卡与多轮问答历史容器。 */
data class TeaAiCacheRecord(
    val quickCard: TeaAiQuickCard? = null,
    val messages: List<TeaAiChatMessage> = emptyList(),
)

/**
 * 按茶品 `teaId` 独立落盘的 AI 茶情与对话持久化存储（位于应用私有目录 `ai_tea_cache/`，零数据库迁移）。
 */
class TeaAiKnowledgeStore(
    private val cacheDir: File,
) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, CACHE_DIR_NAME))

    @Synchronized
    fun load(teaId: String): TeaAiCacheRecord {
        val file = fileFor(teaId)
        if (!file.exists()) return TeaAiCacheRecord()
        return runCatching {
            decodeRecordJson(file.readText(Charsets.UTF_8))
        }.getOrDefault(TeaAiCacheRecord())
    }

    @Synchronized
    fun saveQuickCard(teaId: String, card: TeaAiQuickCard): TeaAiCacheRecord {
        val current = load(teaId)
        val next = current.copy(quickCard = card)
        writeRecord(teaId, next)
        return next
    }

    @Synchronized
    fun saveMessages(teaId: String, messages: List<TeaAiChatMessage>): TeaAiCacheRecord {
        val current = load(teaId)
        val next = current.copy(messages = messages)
        writeRecord(teaId, next)
        return next
    }

    @Synchronized
    fun clearMessages(teaId: String): TeaAiCacheRecord {
        val current = load(teaId)
        val next = current.copy(messages = emptyList())
        if (next.quickCard == null) {
            deleteForTea(teaId)
        } else {
            writeRecord(teaId, next)
        }
        return next
    }

    @Synchronized
    fun deleteForTea(teaId: String) {
        val file = fileFor(teaId)
        if (file.exists()) {
            file.delete()
        }
    }

    private fun writeRecord(teaId: String, record: TeaAiCacheRecord) {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
        fileFor(teaId).writeText(encodeRecordJson(record), Charsets.UTF_8)
    }

    private fun fileFor(teaId: String): File {
        val safe = teaId.replace(Regex("""[^a-zA-Z0-9_\-]"""), "_").ifBlank { "unknown" }
        return File(cacheDir, "$safe.json")
    }

    companion object {
        private const val CACHE_DIR_NAME = "ai_tea_cache"

        fun encodeRecordJson(record: TeaAiCacheRecord): String {
            val root = JSONObject()
            record.quickCard?.let { card ->
                val cObj = JSONObject()
                    .put("summary", card.summary)
                    .put("vesselHint", card.vesselHint.name)
                    .put("leafGrams", card.leafGrams ?: JSONObject.NULL)
                    .put("dosageText", card.dosageText)
                    .put("waterTempC", card.waterTempC ?: JSONObject.NULL)
                    .put("tempText", card.tempText)
                    .put("firstSteepText", card.firstSteepText)
                    .put("brewTip", card.brewTip)
                    .put("sensoryHighlights", card.sensoryHighlights)
                    .put("updatedAt", card.updatedAt)
                root.put("quickCard", cObj)
            }
            val msgArr = JSONArray()
            record.messages.forEach { msg ->
                msgArr.put(
                    JSONObject()
                        .put("role", msg.role)
                        .put("content", msg.content)
                        .put("createdAt", msg.createdAt),
                )
            }
            root.put("messages", msgArr)
            return root.toString()
        }

        fun decodeRecordJson(raw: String): TeaAiCacheRecord {
            if (raw.isBlank()) return TeaAiCacheRecord()
            val root = JSONObject(raw)
            val cardObj = root.optJSONObject("quickCard")
            val card = cardObj?.let { o ->
                TeaAiQuickCard(
                    summary = o.optString("summary"),
                    vesselHint = BrewVessel.fromCode(o.optString("vesselHint")),
                    leafGrams = if (o.isNull("leafGrams")) null else o.optDouble("leafGrams").takeIf { !it.isNaN() && it > 0.0 },
                    dosageText = o.optString("dosageText"),
                    waterTempC = if (o.isNull("waterTempC")) null else o.optInt("waterTempC").takeIf { it in 40..100 },
                    tempText = o.optString("tempText"),
                    firstSteepText = o.optString("firstSteepText"),
                    brewTip = o.optString("brewTip"),
                    sensoryHighlights = o.optString("sensoryHighlights"),
                    updatedAt = o.optString("updatedAt"),
                )
            }
            val msgArr = root.optJSONArray("messages") ?: JSONArray()
            val messages = buildList(msgArr.length()) {
                for (i in 0 until msgArr.length()) {
                    val m = msgArr.optJSONObject(i) ?: continue
                    val role = m.optString("role")
                    val content = m.optString("content")
                    if (role.isNotBlank() && content.isNotBlank()) {
                        add(
                            TeaAiChatMessage(
                                role = role,
                                content = content,
                                createdAt = m.optString("createdAt"),
                            ),
                        )
                    }
                }
            }
            return TeaAiCacheRecord(quickCard = card, messages = messages)
        }
    }
}
