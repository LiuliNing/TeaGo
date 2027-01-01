package com.teago.data.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 全局「AI 问茶」本地轻量对话持久化存储（仅保存在手机本机，绝不同步至 Obsidian 知识库）。
 */
class TeaGlobalChatStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadMessages(): List<TeaAiChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val role = item.optString("role").trim()
                    val content = item.optString("content").trim()
                    if (role.isNotEmpty() && content.isNotEmpty()) {
                        add(
                            TeaAiChatMessage(
                                role = role,
                                content = content,
                                createdAt = item.optString("createdAt"),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveMessages(messages: List<TeaAiChatMessage>) {
        val trimmed = messages.takeLast(MAX_MESSAGES)
        val arr = JSONArray()
        trimmed.forEach { msg ->
            arr.put(
                JSONObject()
                    .put("role", msg.role)
                    .put("content", msg.content)
                    .put("createdAt", msg.createdAt),
            )
        }
        prefs.edit().putString(KEY_MESSAGES, arr.toString()).apply()
    }

    fun loadReferencedTeaId(): String? =
        prefs.getString(KEY_REFERENCED_TEA_ID, null)?.takeIf { it.isNotBlank() }

    fun saveReferencedTeaId(teaId: String?) {
        if (teaId.isNullOrBlank()) {
            prefs.edit().remove(KEY_REFERENCED_TEA_ID).apply()
        } else {
            prefs.edit().putString(KEY_REFERENCED_TEA_ID, teaId).apply()
        }
    }

    fun clearMessages() {
        prefs.edit().remove(KEY_MESSAGES).apply()
    }

    companion object {
        private const val PREFS_NAME = "teago_global_ai_chat"
        private const val KEY_MESSAGES = "messages_json"
        private const val KEY_REFERENCED_TEA_ID = "referenced_tea_id"
        private const val MAX_MESSAGES = 40
    }
}
