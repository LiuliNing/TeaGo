package com.teago.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 外观显示模式（浅色 / 深色「墨松茶室」/ 跟随系统）。
 */
enum class TeaThemeMode(val label: String) {
    LIGHT("浅色模式"),
    DARK("深色模式"),
    SYSTEM("跟随系统"),
}

/**
 * 全局主题配色预设目录（6 套东方茶席预设 + 自定义主色，均支持浅/深色自动适配）。
 */
enum class TeaThemePreset(
    val label: String,
    val primaryHex: String,
    val desc: String,
) {
    CELADON_PAPER("宣纸青瓷", "#2F664E", "默认宣纸茶席"),
    AMBER_OOLONG("琥珀岩韵", "#9A5518", "岩茶暖汤琥珀"),
    CRIMSON_BLACK("祁红朱砂", "#A63A32", "工夫红茶暖釉"),
    INDIGO_PORCELAIN("青花靛蓝", "#2B5B84", "景德镇青花瓷"),
    PURPLE_CLAY("紫砂古韵", "#6E3E4F", "宜兴紫砂陈韵"),
    INK_SLATE("松烟极简", "#3F4A47", "低打扰水墨灰"),
    CUSTOM("自定义", "#2F664E", "自选主色派生"),
}

/**
 * 页面底色风格（控制背景与卡片表面的色彩倾向）。
 */
enum class TeaSurfaceTone(
    val label: String,
    val desc: String,
) {
    WARM_PAPER("宣纸暖白", "柔和宣纸 / 墨松暖黑"),
    CRISP_NEUTRAL("素雅纯净", "干净素白 / 炭黑"),
    TINTED("主色微染", "底色融入主色调"),
}

/**
 * TeaGo 全局主题配色配置快照。
 *
 * @property themeMode 浅/深/跟随系统显示模式。
 * @property preset 主题配色预设；选择 [TeaThemePreset.CUSTOM] 时使用 [customPrimaryHex] 派生色盘。
 * @property customPrimaryHex 自定义主色 `#RRGGBB` 字符串。
 * @property surfaceTone 页面底色倾向。
 */
data class TeaThemeSettings(
    val themeMode: TeaThemeMode = TeaThemeMode.LIGHT,
    val preset: TeaThemePreset = TeaThemePreset.CELADON_PAPER,
    val customPrimaryHex: String = DEFAULT_PRIMARY_HEX,
    val surfaceTone: TeaSurfaceTone = TeaSurfaceTone.WARM_PAPER,
) {
    /** 当前是否全部处于默认「浅色 · 宣纸青瓷 · 宣纸暖白」配置。 */
    val isDefault: Boolean
        get() = themeMode == TeaThemeMode.LIGHT &&
            preset == TeaThemePreset.CELADON_PAPER &&
            customPrimaryHex.equals(DEFAULT_PRIMARY_HEX, ignoreCase = true) &&
            surfaceTone == TeaSurfaceTone.WARM_PAPER

    companion object {
        const val DEFAULT_PRIMARY_HEX = "#2F664E"
    }
}

/**
 * 基于 SharedPreferences 的全局主题配色持久化存储。
 *
 * 支持拖动滑块时以 `persist = false` 进行零磁盘 I/O 的实时预览，并在松手后落盘。
 */
class TeaThemeStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<TeaThemeSettings> = mutableSettings.asStateFlow()

    /**
     * 更新当前主题配置；[persist] 为 `true` 时异步写入 SharedPreferences。
     */
    fun update(
        persist: Boolean = true,
        transform: (TeaThemeSettings) -> TeaThemeSettings,
    ) {
        val next = transform(mutableSettings.value)
        mutableSettings.value = next
        if (persist) {
            saveToPrefs(next)
        }
    }

    /** 恢复为默认「宣纸青瓷」配色方案并持久化。 */
    fun resetDefaults() {
        val defaults = TeaThemeSettings()
        mutableSettings.value = defaults
        saveToPrefs(defaults)
    }

    private fun loadFromPrefs(): TeaThemeSettings {
        val mode = parseEnumOrDefault(prefs.getString(KEY_THEME_MODE, null), TeaThemeMode.LIGHT)
        val preset = parseEnumOrDefault(prefs.getString(KEY_PRESET, null), TeaThemePreset.CELADON_PAPER)
        val customHex = prefs.getString(KEY_CUSTOM_HEX, TeaThemeSettings.DEFAULT_PRIMARY_HEX)
            ?.trim()
            ?.takeIf { HEX_REGEX.matches(it) }
            ?.uppercase()
            ?: TeaThemeSettings.DEFAULT_PRIMARY_HEX
        val surfaceTone = parseEnumOrDefault(prefs.getString(KEY_SURFACE_TONE, null), TeaSurfaceTone.WARM_PAPER)
        return TeaThemeSettings(
            themeMode = mode,
            preset = preset,
            customPrimaryHex = customHex,
            surfaceTone = surfaceTone,
        )
    }

    private fun saveToPrefs(value: TeaThemeSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, value.themeMode.name)
            .putString(KEY_PRESET, value.preset.name)
            .putString(KEY_CUSTOM_HEX, value.customPrimaryHex.trim().uppercase())
            .putString(KEY_SURFACE_TONE, value.surfaceTone.name)
            .apply()
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(raw: String?, fallback: T): T {
        val name = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return fallback
        return enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: fallback
    }

    companion object {
        private const val PREFS_NAME = "teago_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PRESET = "theme_preset"
        private const val KEY_CUSTOM_HEX = "custom_primary_hex"
        private const val KEY_SURFACE_TONE = "surface_tone"
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    }
}
