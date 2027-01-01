package com.teago.data.update

import android.content.Context
import android.content.SharedPreferences

/**
 * 应用更新本地偏好存储：
 * 持久化冷启动检查时间、自动弹窗冷却时间戳、用户忽略的远端 versionCode 与最近一次清单缓存。
 */
class TeaAppUpdatePrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastAutoCheckAtMs(): Long = prefs.getLong(KEY_LAST_AUTO_CHECK_AT_MS, 0L)

    fun recordAutoCheck(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_AUTO_CHECK_AT_MS, nowMs).apply()
    }

    fun getLastPromptAtMs(): Long = prefs.getLong(KEY_LAST_PROMPT_AT_MS, 0L)

    fun recordAutoPrompt(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_PROMPT_AT_MS, nowMs).apply()
    }

    fun getIgnoredVersionCode(): Int = prefs.getInt(KEY_IGNORED_VERSION_CODE, 0)

    fun ignoreVersion(versionCode: Int) {
        if (versionCode <= 0) return
        prefs.edit().putInt(KEY_IGNORED_VERSION_CODE, versionCode).apply()
    }

    fun clearIgnoredIfOlderThan(currentVersionCode: Int) {
        val ignored = getIgnoredVersionCode()
        if (ignored in 1..currentVersionCode) {
            prefs.edit().remove(KEY_IGNORED_VERSION_CODE).apply()
        }
    }

    fun getCachedManifestJson(): String? = prefs.getString(KEY_CACHED_MANIFEST_JSON, null)

    fun saveCachedManifest(rawJson: String) {
        prefs.edit().putString(KEY_CACHED_MANIFEST_JSON, rawJson).apply()
    }

    fun clearCachedManifest() {
        prefs.edit().remove(KEY_CACHED_MANIFEST_JSON).apply()
    }

    companion object {
        private const val PREFS_NAME = "teago_app_update_prefs"
        private const val KEY_LAST_AUTO_CHECK_AT_MS = "last_auto_check_at_ms"
        private const val KEY_LAST_PROMPT_AT_MS = "last_prompt_at_ms"
        private const val KEY_IGNORED_VERSION_CODE = "ignored_version_code"
        private const val KEY_CACHED_MANIFEST_JSON = "cached_manifest_json"
    }
}
