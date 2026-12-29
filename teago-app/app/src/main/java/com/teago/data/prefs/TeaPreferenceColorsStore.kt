package com.teago.data.prefs

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.teago.domain.RepurchaseIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 首页茶卡「个人喜爱三级色标」配置，支持在设置中自定义三种等级颜色（复用 `RepurchaseIntent` 语义）。
 */
data class TeaPreferenceColors(
    val likeArgb: Long = DEFAULT_LIKE_ARGB,
    val neutralArgb: Long = DEFAULT_NEUTRAL_ARGB,
    val dislikeArgb: Long = DEFAULT_DISLIKE_ARGB,
) {
    /** 返回对应喜爱等级的颜色；未标 (`UNDECIDED`) 返回宣纸淡灰。 */
    fun colorFor(intent: RepurchaseIntent): Color = when (intent) {
        RepurchaseIntent.MUST_BUY -> Color(likeArgb)
        RepurchaseIntent.NEUTRAL -> Color(neutralArgb)
        RepurchaseIntent.AVOID -> Color(dislikeArgb)
        RepurchaseIntent.UNDECIDED -> Color(DEFAULT_UNDECIDED_ARGB)
    }

    /** 返回对应喜爱等级的极简中文提示。 */
    fun labelFor(intent: RepurchaseIntent): String = when (intent) {
        RepurchaseIntent.MUST_BUY -> "喜欢"
        RepurchaseIntent.NEUTRAL -> "一般"
        RepurchaseIntent.AVOID -> "不喜"
        RepurchaseIntent.UNDECIDED -> "未标"
    }

    companion object {
        const val DEFAULT_LIKE_ARGB = 0xFF2F664EL
        const val DEFAULT_NEUTRAL_ARGB = 0xFFD4942AL
        const val DEFAULT_DISLIKE_ARGB = 0xFFC94A38L
        const val DEFAULT_UNDECIDED_ARGB = 0xFFC6C1B8L

        /** 内置茶席色板预设（供三档自由点选）。 */
        val SWATCH_PALETTE: List<Pair<String, Long>> = listOf(
            "青瓷绿" to 0xFF2F664EL,
            "翠竹青" to 0xFF2E8B57L,
            "松烟墨" to 0xFF3E6B5CL,
            "琥珀金" to 0xFFD4942AL,
            "茶汤橙" to 0xFFE08224L,
            "缃叶黄" to 0xFFC9A227L,
            "朱砂红" to 0xFFC94A38L,
            "绛紫红" to 0xFF9E342DL,
            "靛青蓝" to 0xFF3A6B8CL,
            "紫檀棕" to 0xFF6E4E3BL,
        )
    }
}

/** 轻量持久化首页喜爱三级颜色设置（SharedPreferences）。 */
class TeaPreferenceColorsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _colors = MutableStateFlow(loadFromPrefs())
    val colors: StateFlow<TeaPreferenceColors> = _colors.asStateFlow()

    fun save(likeArgb: Long, neutralArgb: Long, dislikeArgb: Long) {
        prefs.edit()
            .putLong(KEY_LIKE, likeArgb)
            .putLong(KEY_NEUTRAL, neutralArgb)
            .putLong(KEY_DISLIKE, dislikeArgb)
            .apply()
        _colors.value = TeaPreferenceColors(likeArgb, neutralArgb, dislikeArgb)
    }

    fun resetDefaults() {
        save(
            TeaPreferenceColors.DEFAULT_LIKE_ARGB,
            TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB,
            TeaPreferenceColors.DEFAULT_DISLIKE_ARGB,
        )
    }

    private fun loadFromPrefs(): TeaPreferenceColors = TeaPreferenceColors(
        likeArgb = prefs.getLong(KEY_LIKE, TeaPreferenceColors.DEFAULT_LIKE_ARGB),
        neutralArgb = prefs.getLong(KEY_NEUTRAL, TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB),
        dislikeArgb = prefs.getLong(KEY_DISLIKE, TeaPreferenceColors.DEFAULT_DISLIKE_ARGB),
    )

    companion object {
        private const val PREFS_NAME = "teago_pref_colors"
        private const val KEY_LIKE = "like_argb"
        private const val KEY_NEUTRAL = "neutral_argb"
        private const val KEY_DISLIKE = "dislike_argb"
    }
}
