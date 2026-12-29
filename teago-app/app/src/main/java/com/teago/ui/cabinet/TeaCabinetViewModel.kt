package com.teago.ui.cabinet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.repository.TeaRepository
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 茶柜首页 UI 状态模型。 */
data class TeaCabinetUiState(
    val totalCount: Int = 0,
    val statusCounts: Map<TeaStatus, Int> = emptyMap(),
    val selectedStatus: TeaStatus? = null,
    val selectedCategory: TeaCategory? = null,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val isGridView: Boolean = false,
    val filteredTeas: List<TeaItem> = emptyList(),
)

/** 茶柜首页 ViewModel：维护状态/茶类双层筛选、关键词搜索、视图切换与三级喜爱色标直选。 */
class TeaCabinetViewModel(private val repository: TeaRepository) : ViewModel() {

    private data class FilterState(
        val status: TeaStatus? = null,
        val category: TeaCategory? = null,
        val query: String = "",
        val searchVisible: Boolean = false,
        val gridView: Boolean = false,
    )

    private val filterState = MutableStateFlow(FilterState())

    val uiState: StateFlow<TeaCabinetUiState> = combine(
        repository.observeActiveTeas(),
        filterState,
    ) { teas, filter ->
        val counts = TeaStatus.entries.associateWith { status -> teas.count { it.status == status } }
        val query = filter.query.trim().lowercase()
        val filtered = teas.filter { tea ->
            val matchStatus = filter.status == null || tea.status == filter.status
            val matchCat = filter.category == null || tea.category == filter.category
            val matchQuery = query.isEmpty() ||
                tea.name.lowercase().contains(query) ||
                tea.brand.lowercase().contains(query) ||
                tea.origin.lowercase().contains(query) ||
                tea.standardCode.lowercase().contains(query) ||
                tea.manufacturer.lowercase().contains(query) ||
                tea.ingredients.lowercase().contains(query) ||
                tea.productionLicense.lowercase().contains(query) ||
                tea.flavorTags.any { it.lowercase().contains(query) }
            matchStatus && matchCat && matchQuery
        }
        TeaCabinetUiState(
            totalCount = teas.size,
            statusCounts = counts,
            selectedStatus = filter.status,
            selectedCategory = filter.category,
            searchQuery = filter.query,
            isSearchVisible = filter.searchVisible,
            isGridView = filter.gridView,
            filteredTeas = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeaCabinetUiState(),
    )

    fun selectStatus(status: TeaStatus?) {
        filterState.update { it.copy(status = status) }
    }

    fun selectCategory(category: TeaCategory?) {
        filterState.update { it.copy(category = category) }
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
        filterState.update { it.copy(gridView = !it.gridView) }
    }

    fun updatePreferenceTier(teaId: String, intent: RepurchaseIntent) {
        viewModelScope.launch {
            repository.updateRepurchaseIntent(teaId, intent)
        }
    }

    companion object {
        fun factory(repository: TeaRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TeaCabinetViewModel(repository) as T
            }
    }
}
