package com.teago.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.repository.TeaRepository
import com.teago.domain.GbCategoryWeights
import com.teago.domain.GbScoringEngine
import com.teago.domain.TastingSession
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaCostSummary
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 茶品详情页 UI 状态。 */
data class TeaDetailUiState(
    val tea: TeaItem? = null,
    val tastings: List<TastingSession> = emptyList(),
    val weights: GbCategoryWeights? = null,
    val costSummary: TeaCostSummary? = null,
)

/** 茶品详情页 ViewModel：聚合主卡信息、国标权数进度条与品饮时间线。 */
class TeaDetailViewModel(
    private val repository: TeaRepository,
    private val teaId: String,
) : ViewModel() {

    val uiState: StateFlow<TeaDetailUiState> = combine(
        repository.observeTeaById(teaId),
        repository.observeTastingsForTea(teaId),
    ) { tea, tastings ->
        TeaDetailUiState(
            tea = tea,
            tastings = tastings,
            weights = tea?.let { GbScoringEngine.weightsFor(it.category) },
            costSummary = tea?.let { TeaCostCalculator.calculate(it.purchasePrice, it.netWeightG) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeaDetailUiState(),
    )

    fun updateStatus(status: TeaStatus) {
        viewModelScope.launch {
            repository.updateTeaStatus(teaId, status)
        }
    }

    fun deleteTasting(sessionId: String) {
        viewModelScope.launch {
            repository.deleteTastingSession(sessionId, teaId)
        }
    }

    fun deleteTea(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.softDeleteTea(teaId)
            onDeleted()
        }
    }

    companion object {
        fun factory(repository: TeaRepository, teaId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TeaDetailViewModel(repository, teaId) as T
            }
    }
}
