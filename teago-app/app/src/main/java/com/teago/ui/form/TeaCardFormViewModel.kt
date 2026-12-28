package com.teago.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.repository.TeaRepository
import com.teago.domain.StandardPreset
import com.teago.domain.TeaCategory
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaCostSummary
import com.teago.domain.TeaDictionaries
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 新建/编辑茶卡表单状态。 */
data class TeaCardFormUiState(
    val editingTeaId: String? = null,
    val status: TeaStatus = TeaStatus.DRINKING,
    val name: String = "",
    val category: TeaCategory = TeaCategory.OOLONG,
    val brand: String = "",
    val origin: String = "",
    val harvestYearText: String = "",
    val standardCode: String = "",
    val grade: String = "",
    val purchasePriceText: String = "",
    val netWeightText: String = "",
    val remainingWeightText: String = "",
    val nameError: String? = null,
    val isSaving: Boolean = false,
) {
    val orderedStandardPresets: List<StandardPreset>
        get() = TeaDictionaries.orderedStandardsFor(category)

    val costSummary: TeaCostSummary?
        get() = TeaCostCalculator.calculate(
            purchasePrice = purchasePriceText.toDoubleOrNull(),
            netWeightG = netWeightText.toDoubleOrNull(),
        )
}

/** 新建/编辑茶卡 ViewModel。 */
class TeaCardFormViewModel(
    private val repository: TeaRepository,
    teaId: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeaCardFormUiState(editingTeaId = teaId))
    val uiState: StateFlow<TeaCardFormUiState> = _uiState.asStateFlow()

    private var existingItem: TeaItem? = null

    init {
        if (teaId != null) {
            viewModelScope.launch {
                val loaded = repository.getTeaById(teaId)
                if (loaded != null) {
                    existingItem = loaded
                    _uiState.update {
                        it.copy(
                            editingTeaId = loaded.teaId,
                            status = loaded.status,
                            name = loaded.name,
                            category = loaded.category,
                            brand = loaded.brand,
                            origin = loaded.origin,
                            harvestYearText = loaded.harvestYear?.toString() ?: "",
                            standardCode = loaded.standardCode,
                            grade = loaded.grade,
                            purchasePriceText = loaded.purchasePrice?.let(::formatNum) ?: "",
                            netWeightText = loaded.netWeightG?.let(::formatNum) ?: "",
                            remainingWeightText = loaded.remainingWeightG?.let(::formatNum) ?: "",
                        )
                    }
                }
            }
        }
    }

    fun setStatus(status: TeaStatus) = _uiState.update { it.copy(status = status) }
    fun setName(name: String) = _uiState.update { it.copy(name = name, nameError = null) }
    fun setCategory(category: TeaCategory) = _uiState.update { it.copy(category = category) }
    fun setBrand(brand: String) = _uiState.update { it.copy(brand = brand) }
    fun setOrigin(origin: String) = _uiState.update { it.copy(origin = origin) }
    fun setHarvestYear(year: String) = _uiState.update { it.copy(harvestYearText = year.filter(Char::isDigit).take(4)) }
    fun setStandardCode(code: String) = _uiState.update { it.copy(standardCode = code) }
    fun setGrade(grade: String) = _uiState.update { it.copy(grade = if (it.grade == grade) "" else grade) }
    fun setPurchasePrice(price: String) = _uiState.update { it.copy(purchasePriceText = price) }
    fun setNetWeight(weight: String) = _uiState.update { it.copy(netWeightText = weight) }
    fun setRemainingWeight(weight: String) = _uiState.update { it.copy(remainingWeightText = weight) }

    fun save(onSaved: (String) -> Unit) {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = "请输入茶品名称") }
            return
        }
        val netG = current.netWeightText.toDoubleOrNull()
        val remG = current.remainingWeightText.toDoubleOrNull() ?: if (existingItem == null) netG else null
        val targetId = current.editingTeaId ?: TeaRepository.newTeaId()
        val now = Instant.now().toString()

        val item = (existingItem ?: TeaItem(
            teaId = targetId,
            name = trimmedName,
            category = current.category,
            status = current.status,
            createdAt = now,
            updatedAt = now,
        )).copy(
            name = trimmedName,
            category = current.category,
            status = current.status,
            brand = current.brand.trim(),
            origin = current.origin.trim(),
            harvestYear = current.harvestYearText.toIntOrNull(),
            standardCode = current.standardCode.trim(),
            grade = current.grade.trim(),
            purchasePrice = current.purchasePriceText.toDoubleOrNull(),
            netWeightG = netG,
            remainingWeightG = remG,
        )

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveTea(item)
            _uiState.update { it.copy(isSaving = false) }
            onSaved(targetId)
        }
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

    companion object {
        fun factory(repository: TeaRepository, teaId: String?): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TeaCardFormViewModel(repository, teaId) as T
            }
    }
}
