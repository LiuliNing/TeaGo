package com.teago.ui.tasting

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.repository.TeaRepository
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbCategoryWeights
import com.teago.domain.GbFactorScores
import com.teago.domain.GbScoringEngine
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.platform.TeaPhotoEncoder
import java.time.OffsetDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 三态拍照槽位类型。 */
enum class PhotoSlot { DRY, LIQUOR, LEAF }

/** 国标与主观评茶页 UI 状态。 */
data class TastingEvalUiState(
    val teaId: String = "",
    val editingSessionId: String? = null,
    val teaName: String = "",
    val category: TeaCategory = TeaCategory.OOLONG,
    val vessel: BrewVessel = BrewVessel.GAIWAN,
    val leafGramsText: String = "7",
    val waterTempText: String = "100",
    val volumeMlText: String = "110",
    val factorScores: GbFactorScores = GbFactorScores(88, 88, 90, 88, 87),
    val personalScore: Int = 90,
    val endurance: EnduranceLevel = EnduranceLevel.EIGHT_PLUS,
    val aftertaste: AftertasteLevel = AftertasteLevel.STRONG,
    val caffeineLevel: CaffeineLevel = CaffeineLevel.LOW,
    val repurchaseIntent: RepurchaseIntent = RepurchaseIntent.MUST_BUY,
    val activeFlavorTabIdx: Int = 0,
    val selectedTags: List<String> = emptyList(),
    val notes: String = "",
    val dryPhotoRef: String? = null,
    val liquorPhotoRef: String? = null,
    val leafPhotoRef: String? = null,
    val isImportingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
) {
    val weights: GbCategoryWeights
        get() = GbScoringEngine.weightsFor(category)

    val liveGbScore: Double
        get() = GbScoringEngine.calculateWeightedScore(category, factorScores)

    val capturedCount: Int
        get() = listOfNotNull(dryPhotoRef, liquorPhotoRef, leafPhotoRef).size
}

/** 国标与主观评茶页 ViewModel。 */
class TastingEvalViewModel(
    private val repository: TeaRepository,
    private val photoEncoder: TeaPhotoEncoder,
    private val teaId: String,
    sessionId: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TastingEvalUiState(teaId = teaId, editingSessionId = sessionId))
    val uiState: StateFlow<TastingEvalUiState> = _uiState.asStateFlow()

    private var existingTastedAt: String? = null

    init {
        viewModelScope.launch {
            val tea = repository.getTeaById(teaId)
            val sess = sessionId?.let { repository.getTastingById(it) }
            _uiState.update { state ->
                var next = if (tea != null) {
                    state.copy(teaName = tea.name, category = tea.category)
                } else {
                    state
                }
                if (sess != null) {
                    existingTastedAt = sess.tastedAt
                    next = next.copy(
                        vessel = sess.vessel,
                        leafGramsText = sess.leafGrams?.let(::fmtNum) ?: "",
                        waterTempText = sess.waterTempC?.toString() ?: "",
                        volumeMlText = sess.volumeMl?.toString() ?: "",
                        factorScores = sess.factorScores,
                        personalScore = sess.personalScore,
                        endurance = sess.endurance,
                        aftertaste = sess.aftertaste,
                        caffeineLevel = sess.caffeineLevel,
                        repurchaseIntent = sess.repurchaseIntent,
                        selectedTags = sess.flavorTags,
                        notes = sess.notes,
                        dryPhotoRef = sess.dryPhotoRef,
                        liquorPhotoRef = sess.liquorPhotoRef,
                        leafPhotoRef = sess.leafPhotoRef,
                    )
                }
                next
            }
        }
    }

    fun selectVessel(vessel: BrewVessel) {
        _uiState.update {
            it.copy(
                vessel = vessel,
                leafGramsText = fmtNum(vessel.defaultGrams),
                waterTempText = vessel.defaultTempC.toString(),
                volumeMlText = vessel.defaultVolumeMl.toString(),
            )
        }
    }

    fun setLeafGrams(v: String) = _uiState.update { it.copy(leafGramsText = v) }
    fun setWaterTemp(v: String) = _uiState.update { it.copy(waterTempText = v.filter(Char::isDigit).take(3)) }
    fun setVolumeMl(v: String) = _uiState.update { it.copy(volumeMlText = v.filter(Char::isDigit).take(4)) }

    fun updateFactorScore(update: (GbFactorScores) -> GbFactorScores) {
        _uiState.update { it.copy(factorScores = update(it.factorScores)) }
    }

    fun setPersonalScore(score: Int) = _uiState.update { it.copy(personalScore = score.coerceIn(0, 100)) }
    fun setEndurance(level: EnduranceLevel) = _uiState.update { it.copy(endurance = level) }
    fun setAftertaste(level: AftertasteLevel) = _uiState.update { it.copy(aftertaste = level) }
    fun setCaffeineLevel(level: CaffeineLevel) = _uiState.update { it.copy(caffeineLevel = level) }
    fun setRepurchaseIntent(intent: RepurchaseIntent) = _uiState.update { it.copy(repurchaseIntent = intent) }
    fun selectFlavorTab(idx: Int) = _uiState.update { it.copy(activeFlavorTabIdx = idx) }
    fun setNotes(text: String) = _uiState.update { it.copy(notes = text) }

    fun toggleTag(tag: String) {
        val clean = tag.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val next = if (clean in state.selectedTags) {
                state.selectedTags - clean
            } else {
                state.selectedTags + clean
            }
            state.copy(selectedTags = next)
        }
    }

    fun addCustomTag(tag: String) {
        val clean = tag.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (clean in state.selectedTags) state else state.copy(selectedTags = state.selectedTags + clean)
        }
    }

    /** 双击风味标签：确保标签已选中并快速追加填入品饮短评。 */
    fun quickFillFlavorTag(tag: String) {
        val clean = tag.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val nextTags = if (clean in state.selectedTags) state.selectedTags else state.selectedTags + clean
            state.copy(
                selectedTags = nextTags,
                notes = appendFlavorToNotes(state.notes, clean),
            )
        }
    }

    fun importPhoto(slot: PhotoSlot, uri: Uri) {
        _uiState.update { it.copy(isImportingPhoto = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { photoEncoder.importAndCompress(uri) }
                .onSuccess { ref ->
                    _uiState.update { state ->
                        when (slot) {
                            PhotoSlot.DRY -> state.copy(dryPhotoRef = ref, isImportingPhoto = false)
                            PhotoSlot.LIQUOR -> state.copy(liquorPhotoRef = ref, isImportingPhoto = false)
                            PhotoSlot.LEAF -> state.copy(leafPhotoRef = ref, isImportingPhoto = false)
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isImportingPhoto = false, errorMessage = err.message ?: "图片处理失败") }
                }
        }
    }

    fun clearPhoto(slot: PhotoSlot) {
        _uiState.update { state ->
            when (slot) {
                PhotoSlot.DRY -> state.copy(dryPhotoRef = null)
                PhotoSlot.LIQUOR -> state.copy(liquorPhotoRef = null)
                PhotoSlot.LEAF -> state.copy(leafPhotoRef = null)
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        val s = _uiState.value
        val now = OffsetDateTime.now().toString()
        val session = TastingSession(
            sessionId = s.editingSessionId ?: TeaRepository.newSessionId(),
            teaId = teaId,
            tastedAt = existingTastedAt ?: now,
            vessel = s.vessel,
            leafGrams = s.leafGramsText.toDoubleOrNull(),
            waterTempC = s.waterTempText.toIntOrNull(),
            volumeMl = s.volumeMlText.toIntOrNull(),
            factorScores = s.factorScores,
            gbWeightedScore = s.liveGbScore,
            personalScore = s.personalScore,
            endurance = s.endurance,
            aftertaste = s.aftertaste,
            caffeineLevel = s.caffeineLevel,
            repurchaseIntent = s.repurchaseIntent,
            flavorTags = s.selectedTags,
            notes = s.notes.trim(),
            dryPhotoRef = s.dryPhotoRef,
            liquorPhotoRef = s.liquorPhotoRef,
            leafPhotoRef = s.leafPhotoRef,
            updatedAt = now,
        )
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveTastingSession(session)
            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    private fun fmtNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

    companion object {
        /** 将风味标签安全追加到短评末尾，自动以中文顿号分隔。 */
        fun appendFlavorToNotes(existingNotes: String, tag: String): String {
            val cleanTag = tag.trim()
            if (cleanTag.isEmpty()) return existingNotes
            if (existingNotes.isBlank()) return cleanTag
            val trimmedEnd = existingNotes.trimEnd()
            val lastChar = trimmedEnd.last()
            return if (lastChar in listOf('、', '，', ',', '。', '；', ';', '\n')) {
                "$trimmedEnd$cleanTag"
            } else {
                "$trimmedEnd、$cleanTag"
            }
        }

        fun factory(
            repository: TeaRepository,
            photoEncoder: TeaPhotoEncoder,
            teaId: String,
            sessionId: String?,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TastingEvalViewModel(repository, photoEncoder, teaId, sessionId) as T
        }
    }
}
