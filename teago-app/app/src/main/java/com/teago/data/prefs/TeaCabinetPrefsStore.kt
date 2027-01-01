package com.teago.data.prefs

import android.content.Context

/**
 * 持久化茶柜首页的排序方式与视图模式（列表 / 双列画廊），保证重启后延续用户习惯。
 */
class TeaCabinetPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSortName(): String = prefs.getString(KEY_SORT, DEFAULT_SORT) ?: DEFAULT_SORT

    fun saveSortName(sortName: String) {
        prefs.edit().putString(KEY_SORT, sortName).apply()
    }

    fun loadIsGridView(): Boolean = prefs.getBoolean(KEY_GRID_VIEW, false)

    fun saveIsGridView(isGrid: Boolean) {
        prefs.edit().putBoolean(KEY_GRID_VIEW, isGrid).apply()
    }

    fun hasHandledSampleOnboarding(): Boolean =
        prefs.getBoolean(KEY_SAMPLE_ONBOARDING_HANDLED, false)

    fun markSampleOnboardingHandled() {
        prefs.edit().putBoolean(KEY_SAMPLE_ONBOARDING_HANDLED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "teago_cabinet_prefs"
        private const val KEY_SORT = "cabinet_sort"
        private const val KEY_GRID_VIEW = "cabinet_grid_view"
        private const val KEY_SAMPLE_ONBOARDING_HANDLED = "sample_onboarding_handled"
        private const val DEFAULT_SORT = "SMART"
    }
}
