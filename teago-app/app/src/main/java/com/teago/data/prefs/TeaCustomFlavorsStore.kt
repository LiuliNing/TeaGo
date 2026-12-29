package com.teago.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * 持久化存储用户自定义的品饮风味词库（SharedPreferences），
 * 方便下次评不同茶时一键复用，也支持从词池中删去。
 */
class TeaCustomFlavorsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _customTags = MutableStateFlow(loadTags())
    val customTags: StateFlow<List<String>> = _customTags.asStateFlow()

    fun add(rawTag: String): String? {
        val clean = rawTag.trim().take(16)
        if (clean.isEmpty()) return null
        val cur = _customTags.value
        if (clean in cur) return clean
        val updated = listOf(clean) + cur
        saveTags(updated)
        return clean
    }

    fun remove(tag: String) {
        val updated = _customTags.value.filterNot { it == tag }
        if (updated.size != _customTags.value.size) {
            saveTags(updated)
        }
    }

    private fun saveTags(list: List<String>) {
        val arr = JSONArray(list)
        prefs.edit().putString(KEY_TAGS, arr.toString()).apply()
        _customTags.value = list
    }

    private fun loadTags(): List<String> {
        val raw = prefs.getString(KEY_TAGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "teago_custom_flavors"
        private const val KEY_TAGS = "custom_tags_json"
    }
}
