package com.teago.ui.cabinet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.prefs.TeaCabinetPrefsStore
import com.teago.data.repository.TeaRepository
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCategory
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaItem
import com.teago.domain.TeaSampleCatalog
import com.teago.domain.TeaStatus
import com.teago.domain.isSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 茶柜排序模式枚举（默认智能排序：在喝 > 存茶 > 种草 > 已喝完）。 */
enum class TeaCabinetSort(val label: String) {
    SMART("智能默认"),
    CATEGORY("按茶类归类"),
    RECENT("最近更新"),
    PREFERENCE("口碑优先"),
    GB_SCORE("国标高分"),
    PRICE_ASC("克价低→高"),
    PRICE_DESC("克价高→低"),
    YEAR_DESC("年份新→旧");

    companion object {
        fun fromCode(code: String?): TeaCabinetSort =
            entries.firstOrNull { it.name == code } ?: SMART
    }
}

/** 性价比口粮推荐条目。 */
data class ValueTeaInsightItem(
    val teaId: String,
    val name: String,
    val category: TeaCategory,
    val intent: RepurchaseIntent,
    val pricePerGram: Double,
    val gbScore: Double?,
)

/** 茶柜轻量茶账本洞察数据。 */
data class TeaCabinetInsights(
    val totalCount: Int = 0,
    val drinkingCount: Int = 0,
    val agingCount: Int = 0,
    val ratedCount: Int = 0,
    val totalSpent: Double = 0.0,
    val avgPricePerGram: Double? = null,
    val categoryCounts: List<Pair<TeaCategory, Int>> = emptyList(),
    val preferenceCounts: List<Pair<RepurchaseIntent, Int>> = emptyList(),
    val valueTopTeas: List<ValueTeaInsightItem> = emptyList(),
    val topFlavors: List<Pair<String, Int>> = emptyList(),
    val isSampleOnly: Boolean = false,
    val excludedSampleCount: Int = 0,
)

/** 茶柜首页 UI 状态模型。 */
data class TeaCabinetUiState(
    val totalCount: Int = 0,
    val sampleCount: Int = 0,
    val realTeaCount: Int = 0,
    val shouldShowSampleOnboarding: Boolean = false,
    val statusCounts: Map<TeaStatus, Int> = emptyMap(),
    val categoryTotalCount: Int = 0,
    val categoryCounts: Map<TeaCategory, Int> = emptyMap(),
    val selectedStatus: TeaStatus? = null,
    val selectedCategory: TeaCategory? = null,
    val selectedPreference: RepurchaseIntent? = null,
    val sort: TeaCabinetSort = TeaCabinetSort.SMART,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val isGridView: Boolean = false,
    val filteredTeas: List<TeaItem> = emptyList(),
    val insights: TeaCabinetInsights = TeaCabinetInsights(),
)

/** 茶柜首页 ViewModel：维护状态/茶类/口碑筛选、排序（带持久化）、关键词搜索、视图切换与茶账本洞察。 */
class TeaCabinetViewModel(
    private val repository: TeaRepository,
    private val prefsStore: TeaCabinetPrefsStore? = null,
) : ViewModel() {

    private data class FilterState(
        val status: TeaStatus? = null,
        val category: TeaCategory? = null,
        val preference: RepurchaseIntent? = null,
        val sort: TeaCabinetSort = TeaCabinetSort.SMART,
        val query: String = "",
        val searchVisible: Boolean = false,
        val gridView: Boolean = false,
    )

    private val filterState = MutableStateFlow(
        FilterState(
            sort = TeaCabinetSort.fromCode(prefsStore?.loadSortName()),
            gridView = prefsStore?.loadIsGridView() ?: false,
        ),
    )

    private val onboardingHandled = MutableStateFlow(
        prefsStore?.hasHandledSampleOnboarding() ?: true,
    )

    val uiState: StateFlow<TeaCabinetUiState> = combine(
        repository.observeActiveTeas(),
        filterState,
        onboardingHandled,
    ) { teas, filter, handled ->
        if (teas.isNotEmpty() && !handled) {
            prefsStore?.markSampleOnboardingHandled()
            onboardingHandled.value = true
        }
        val shouldShowOnboarding = teas.isEmpty() && !handled
        val sampleCount = teas.count { it.isSample }
        val realTeaCount = teas.size - sampleCount

        val counts = TeaStatus.entries.associateWith { status -> teas.count { it.status == status } }
        val query = filter.query.trim().lowercase()

        // 先按状态 / 口碑 / 关键词过滤，用于统计 2×4 茶类矩阵各格实数
        val preCategoryTeas = teas.filter { tea ->
            val matchStatus = filter.status == null || tea.status == filter.status
            val matchPref = filter.preference == null || tea.repurchaseIntent == filter.preference
            val matchQuery = query.isEmpty() ||
                tea.name.lowercase().contains(query) ||
                tea.brand.lowercase().contains(query) ||
                tea.origin.lowercase().contains(query) ||
                tea.craftFeatures.lowercase().contains(query) ||
                tea.purchaseChannel.lowercase().contains(query) ||
                tea.standardCode.lowercase().contains(query) ||
                tea.manufacturer.lowercase().contains(query) ||
                tea.ingredients.lowercase().contains(query) ||
                tea.productionLicense.lowercase().contains(query) ||
                tea.flavorTags.any { it.lowercase().contains(query) }
            matchStatus && matchPref && matchQuery
        }

        val catCounts = TeaCategory.entries.associateWith { cat ->
            preCategoryTeas.count { it.category == cat }
        }
        val filtered = if (filter.category == null) {
            preCategoryTeas
        } else {
            preCategoryTeas.filter { it.category == filter.category }
        }

        TeaCabinetUiState(
            totalCount = teas.size,
            sampleCount = sampleCount,
            realTeaCount = realTeaCount,
            shouldShowSampleOnboarding = shouldShowOnboarding,
            statusCounts = counts,
            categoryTotalCount = preCategoryTeas.size,
            categoryCounts = catCounts,
            selectedStatus = filter.status,
            selectedCategory = filter.category,
            selectedPreference = filter.preference,
            sort = filter.sort,
            searchQuery = filter.query,
            isSearchVisible = filter.searchVisible,
            isGridView = filter.gridView,
            filteredTeas = sortTeas(filtered, filter.sort),
            insights = computeInsights(teas),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeaCabinetUiState(
            sort = filterState.value.sort,
            isGridView = filterState.value.gridView,
        ),
    )

    fun selectStatus(status: TeaStatus?) {
        filterState.update { it.copy(status = status) }
    }

    fun selectCategory(category: TeaCategory?) {
        filterState.update { it.copy(category = category) }
    }

    fun selectPreference(intent: RepurchaseIntent?) {
        filterState.update { it.copy(preference = if (it.preference == intent) null else intent) }
    }

    fun selectSort(sort: TeaCabinetSort) {
        prefsStore?.saveSortName(sort.name)
        filterState.update { it.copy(sort = sort) }
    }

    fun toggleSearch() {
        filterState.update {
            if (it.searchVisible) it.copy(searchVisible = false, query = "") else it.copy(searchVisible = true)
        }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(query = query) }
    }

    fun toggleViewMode() {
        filterState.update {
            val next = !it.gridView
            prefsStore?.saveIsGridView(next)
            it.copy(gridView = next)
        }
    }

    fun updatePreferenceTier(teaId: String, intent: RepurchaseIntent) {
        viewModelScope.launch {
            repository.updateRepurchaseIntent(teaId, intent)
        }
    }

    fun importSamplePack(pack: TeaSampleCatalog.TeaSamplePack, replaceExisting: Boolean = false) {
        markOnboardingHandled()
        viewModelScope.launch {
            repository.importSampleBundles(
                bundles = TeaSampleCatalog.bundlesForPack(pack),
                replaceExistingSamples = replaceExisting,
            )
        }
    }

    fun importSampleCategories(categories: Set<TeaCategory>, replaceExisting: Boolean = false) {
        if (categories.isEmpty()) return
        markOnboardingHandled()
        viewModelScope.launch {
            repository.importSampleBundles(
                bundles = TeaSampleCatalog.bundlesForCategories(categories),
                replaceExistingSamples = replaceExisting,
            )
        }
    }

    fun dismissSampleOnboarding() {
        markOnboardingHandled()
    }

    fun clearAllSampleTeas() {
        viewModelScope.launch {
            repository.clearAllSampleTeas()
        }
    }

    private fun markOnboardingHandled() {
        prefsStore?.markSampleOnboardingHandled()
        onboardingHandled.value = true
    }

    companion object {
        /**
         * 聚合茶账本洞察指标：
         * 存在用户自建茶卡时自动剔除示例茶以免干扰真实账本；全为示例茶时正常展示演示统计。
         */
        internal fun computeInsights(teas: List<TeaItem>): TeaCabinetInsights {
            if (teas.isEmpty()) return TeaCabinetInsights()
            val realTeas = teas.filterNot { it.isSample }
            val sampleCount = teas.size - realTeas.size
            val isSampleOnly = realTeas.isEmpty()
            val targetTeas = if (isSampleOnly) teas else realTeas
            val excludedSamples = if (isSampleOnly) 0 else sampleCount

            val totalSpent = targetTeas.mapNotNull { it.purchasePrice?.takeIf { p -> p > 0 } }.sum()
            val unitPrices = targetTeas.mapNotNull { TeaCostCalculator.calculate(it.purchasePrice, it.netWeightG)?.pricePerGram }
            val avgUnit = if (unitPrices.isNotEmpty()) unitPrices.average() else null
            val catCounts = TeaCategory.entries
                .map { cat -> cat to targetTeas.count { it.category == cat } }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
            val prefOrder = listOf(
                RepurchaseIntent.MUST_BUY,
                RepurchaseIntent.DAILY,
                RepurchaseIntent.NEUTRAL,
                RepurchaseIntent.AVOID,
            )
            val prefCounts = prefOrder.map { intent -> intent to targetTeas.count { it.repurchaseIntent == intent } }
                .filter { it.second > 0 }
            val valueTop = targetTeas.mapNotNull { tea ->
                val cost = TeaCostCalculator.calculate(tea.purchasePrice, tea.netWeightG) ?: return@mapNotNull null
                if (tea.repurchaseIntent == RepurchaseIntent.AVOID) return@mapNotNull null
                if (tea.repurchaseIntent != RepurchaseIntent.MUST_BUY &&
                    tea.repurchaseIntent != RepurchaseIntent.DAILY &&
                    tea.latestGbScore == null
                ) {
                    return@mapNotNull null
                }
                val tierBonus = when (tea.repurchaseIntent) {
                    RepurchaseIntent.MUST_BUY -> 1.35
                    RepurchaseIntent.DAILY -> 1.25
                    else -> 1.0
                }
                val baseScore = tea.latestGbScore ?: 84.0
                val valueIndex = (baseScore * tierBonus) / cost.pricePerGram.coerceAtLeast(0.15)
                valueIndex to ValueTeaInsightItem(
                    teaId = tea.teaId,
                    name = tea.name,
                    category = tea.category,
                    intent = tea.repurchaseIntent,
                    pricePerGram = cost.pricePerGram,
                    gbScore = tea.latestGbScore,
                )
            }.sortedByDescending { it.first }
                .take(3)
                .map { it.second }

            val flavorMap = LinkedHashMap<String, Int>()
            for (tea in targetTeas) {
                if (tea.repurchaseIntent == RepurchaseIntent.AVOID) continue
                for (tag in tea.flavorTags) {
                    flavorMap[tag] = (flavorMap[tag] ?: 0) + 1
                }
            }
            val topFlavors = flavorMap.entries
                .sortedByDescending { it.value }
                .take(6)
                .map { it.key to it.value }

            return TeaCabinetInsights(
                totalCount = targetTeas.size,
                drinkingCount = targetTeas.count { it.status == TeaStatus.DRINKING },
                agingCount = targetTeas.count { it.status == TeaStatus.AGING },
                ratedCount = targetTeas.count { it.latestGbScore != null },
                totalSpent = totalSpent,
                avgPricePerGram = avgUnit,
                categoryCounts = catCounts,
                preferenceCounts = prefCounts,
                valueTopTeas = valueTop,
                topFlavors = topFlavors,
                isSampleOnly = isSampleOnly,
                excludedSampleCount = excludedSamples,
            )
        }

        /** 按指定排序规则对茶卡列表排序（纯 Kotlin 实现，方便单元测试复用）。 */
        fun sortTeas(teas: List<TeaItem>, sort: TeaCabinetSort): List<TeaItem> = when (sort) {
            TeaCabinetSort.SMART -> teas.sortedWith(
                compareBy<TeaItem> { statusRank(it.status) }
                    .thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.CATEGORY -> teas.sortedWith(
                compareBy<TeaItem> { it.category.ordinal }
                    .thenBy { prefRank(it.repurchaseIntent) }
                    .thenByDescending { it.latestGbScore ?: -1.0 }
                    .thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.RECENT -> teas.sortedByDescending { it.updatedAt }
            TeaCabinetSort.PREFERENCE -> teas.sortedWith(
                compareBy<TeaItem> { prefRank(it.repurchaseIntent) }
                    .thenByDescending { it.latestGbScore ?: -1.0 }
                    .thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.GB_SCORE -> teas.sortedWith(
                compareByDescending<TeaItem> { it.latestGbScore ?: -1.0 }
                    .thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.PRICE_ASC -> teas.sortedWith(
                compareBy<TeaItem> {
                    TeaCostCalculator.calculate(it.purchasePrice, it.netWeightG)?.pricePerGram ?: Double.MAX_VALUE
                }.thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.PRICE_DESC -> teas.sortedWith(
                compareByDescending<TeaItem> {
                    TeaCostCalculator.calculate(it.purchasePrice, it.netWeightG)?.pricePerGram ?: -1.0
                }.thenByDescending { it.updatedAt },
            )
            TeaCabinetSort.YEAR_DESC -> teas.sortedWith(
                compareByDescending<TeaItem> { it.harvestYear ?: -1 }
                    .thenByDescending { it.updatedAt },
            )
        }

        private fun statusRank(status: TeaStatus): Int = when (status) {
            TeaStatus.DRINKING -> 0
            TeaStatus.AGING -> 1
            TeaStatus.WISHLIST -> 2
            TeaStatus.FINISHED -> 3
        }

        private fun prefRank(intent: RepurchaseIntent): Int = when (intent) {
            RepurchaseIntent.MUST_BUY -> 0
            RepurchaseIntent.DAILY -> 1
            RepurchaseIntent.NEUTRAL -> 2
            RepurchaseIntent.UNDECIDED -> 3
            RepurchaseIntent.AVOID -> 4
        }

        fun factory(
            repository: TeaRepository,
            prefsStore: TeaCabinetPrefsStore? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TeaCabinetViewModel(repository, prefsStore) as T
            }
    }
}
