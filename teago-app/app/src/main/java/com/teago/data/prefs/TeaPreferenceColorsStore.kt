package com.teago.data.prefs

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.teago.domain.RepurchaseIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 首页与评茶页「四档主观口碑色标」配置（必囤 / 口粮 / 无感 / 避坑 / 未标），支持在设置中自定义各档颜色。
 */
data class TeaPreferenceColors(
    val mustBuyArgb: Long = DEFAULT_MUST_BUY_ARGB,
    val dailyArgb: Long = DEFAULT_DAILY_ARGB,
    val neutralArgb: Long = DEFAULT_NEUTRAL_ARGB,
    val avoidArgb: Long = DEFAULT_AVOID_ARGB,
) {
    /** 返回对应口碑等级的颜色；未标 (`UNDECIDED`) 返回宣纸淡灰。 */
    fun colorFor(intent: RepurchaseIntent): Color = when (intent) {
        RepurchaseIntent.MUST_BUY -> Color(mustBuyArgb)
        RepurchaseIntent.DAILY -> Color(dailyArgb)
        RepurchaseIntent.NEUTRAL -> Color(neutralArgb)
        RepurchaseIntent.AVOID -> Color(avoidArgb)
        RepurchaseIntent.UNDECIDED -> Color(DEFAULT_UNDECIDED_ARGB)
    }

    /** 返回对应口碑等级的中文标签。 */
    fun labelFor(intent: RepurchaseIntent): String = intent.label

    companion object {
        const val DEFAULT_MUST_BUY_ARGB = 0xFF2F664EL
        const val DEFAULT_DAILY_ARGB = 0xFFD4942AL
        const val DEFAULT_NEUTRAL_ARGB = 0xFF8C867BL
        const val DEFAULT_AVOID_ARGB = 0xFFC94A38L
        const val DEFAULT_UNDECIDED_ARGB = 0xFFC6C1B8L

        /** 兼容旧版调用字段名。 */
        const val DEFAULT_LIKE_ARGB = DEFAULT_MUST_BUY_ARGB
        const val DEFAULT_DISLIKE_ARGB = DEFAULT_AVOID_ARGB

        /** 内置茶席色板预设（供四档自由点选）。 */
        val SWATCH_PALETTE: List<Pair<String, Long>> = listOf(
            "青瓷绿" to 0xFF2F664EL,
            "翠竹青" to 0xFF2E8B57L,
            "松烟墨" to 0xFF3E6B5CL,
            "琥珀金" to 0xFFD4942AL,
            "茶汤橙" to 0xFFE08224L,
            "缃叶黄" to 0xFFC9A227L,
            "浅黛灰" to 0xFF8C867BL,
            "朱砂红" to 0xFFC94A38L,
            "绛紫红" to 0xFF9E342DL,
            "靛青蓝" to 0xFF3A6B8CL,
            "紫檀棕" to 0xFF6E4E3BL,
        )
    }
}

/** 轻量持久化四档口碑色标设置（SharedPreferences，自动兼容旧三色键）。 */
class TeaPreferenceColorsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _colors = MutableStateFlow(loadFromPrefs())
    val colors: StateFlow<TeaPreferenceColors> = _colors.asStateFlow()

    fun save(
        mustBuyArgb: Long,
        dailyArgb: Long,
        neutralArgb: Long,
        avoidArgb: Long,
    ) {
        prefs.edit()
            .putLong(KEY_MUST_BUY, mustBuyArgb)
            .putLong(KEY_DAILY, dailyArgb)
            .putLong(KEY_NEUTRAL, neutralArgb)
            .putLong(KEY_AVOID, avoidArgb)
            .apply()
        _colors.value = TeaPreferenceColors(mustBuyArgb, dailyArgb, neutralArgb, avoidArgb)
    }

    fun resetDefaults() {
        save(
            TeaPreferenceColors.DEFAULT_MUST_BUY_ARGB,
            TeaPreferenceColors.DEFAULT_DAILY_ARGB,
            TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB,
            TeaPreferenceColors.DEFAULT_AVOID_ARGB,
        )
    }

    private fun loadFromPrefs(): TeaPreferenceColors = TeaPreferenceColors(
        mustBuyArgb = prefs.getLong(KEY_MUST_BUY, TeaPreferenceColors.DEFAULT_MUST_BUY_ARGB),
        dailyArgb = prefs.getLong(KEY_DAILY, TeaPreferenceColors.DEFAULT_DAILY_ARGB),
        neutralArgb = if (prefs.contains(KEY_DAILY)) {
            prefs.getLong(KEY_NEUTRAL, TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB)
        } else {
            TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB
        },
        avoidArgb = prefs.getLong(KEY_AVOID, TeaPreferenceColors.DEFAULT_AVOID_ARGB),
    )

    companion object {
        private const val PREFS_NAME = "teago_pref_colors"
        private const val KEY_MUST_BUY = "like_argb"
        private const val KEY_DAILY = "daily_argb"
        private const val KEY_NEUTRAL = "neutral_argb"
        private const val KEY_AVOID = "dislike_argb"
    }
}
