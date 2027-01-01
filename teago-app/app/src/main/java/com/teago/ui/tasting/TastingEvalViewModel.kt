package com.teago.ui.tasting

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiKnowledgeStore
import com.teago.data.ai.TeaAiQuickCard
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.prefs.TeaCustomFlavorsStore
import com.teago.data.repository.TeaRepository
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.DeskBrewEvalDraft
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbBrewProtocol
import com.teago.domain.GbCategoryWeights
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorKey
import com.teago.domain.GbFactorReviewCatalog
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.GbProductStandardSpec
import com.teago.domain.GbQualityTier
import com.teago.domain.GbScoringEngine
import com.teago.domain.GbStandardsCatalog
import com.teago.domain.RepurchaseIntent
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.platform.TeaPhotoEncoder
import java.time.OffsetDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 三态拍照槽位类型。 */
enum class PhotoSlot { DRY, LIQUOR, LEAF }

/** 评茶页 UI 状态（支持日常品饮轻记与国标审评双模式 + 功夫茶进阶参数与最佳泡法）。 */
data class TastingEvalUiState(
    val teaId: String = "",
    val editingSessionId: String? = null,
    val evalMode: TastingEvalMode = TastingEvalMode.DAILY,
    val teaName: String = "",
    val category: TeaCategory = TeaCategory.OOLONG,
    val gbEvalProfile: GbEvalProfile = GbEvalProfile.OOLONG,
    val vessel: BrewVessel = BrewVessel.GAIWAN,
    val leafGramsText: String = "7",
    val waterTempText: String = "100",
    val volumeMlText: String = "110",
    val waterType: String = "",
    val wakingState: String = "",
    val steepCurve: SteepCurveRecord = SteepCurveRecord(),
    val isSteepCurveExpanded: Boolean = false,
    val isBestBrew: Boolean = false,
    val bestBrewSession: TastingSession? = null,
    val factorScores: GbFactorScores = GbFactorScores(84, 84, 84, 84, 84),
    val factorSelections: GbFactorSelectionMap = GbFactorSelectionMap(),
    val expandedFactor: GbFactorKey? = GbFactorKey.SHAPE,
    val personalScore: Int = 90,
    val endurance: EnduranceLevel = EnduranceLevel.FIVE_PLUS,
    val aftertaste: AftertasteLevel = AftertasteLevel.MEDIUM,
    val caffeineLevel: CaffeineLevel = CaffeineLevel.LOW,
    val repurchaseIntent: RepurchaseIntent = RepurchaseIntent.UNDECIDED,
    val activeFlavorTabIdx: Int = 0,
    val selectedTags: List<String> = emptyList(),
    val customFlavorPool: List<String> = emptyList(),
    val notes: String = "",
    val dryPhotoRef: String? = null,
    val liquorPhotoRef: String? = null,
    val leafPhotoRef: String? = null,
    val isImportingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val linkedCodex: CodexTeaEntry? = null,
    val isSensoryRefExpanded: Boolean = false,
    val refTabIndex: Int = 0,
    val brewPresetTip: String? = null,
    val currentSteepIndex: Int = 0,
    val timerRemainingSec: Int = 120,
    val dailySteepNumber: Int = 1,
    val dailyTargetSec: Int = 8,
    val dailyRemainingSec: Int = 8,
    val isTimerRunning: Boolean = false,
    val timerFinished: Boolean = false,
    val timerFinishedEventId: Long = 0L,
    val matchedProductStandard: GbProductStandardSpec? = null,
    val isDiagnosingBrew: Boolean = false,
    val brewDiagnosisReply: String? = null,
    val brewDiagnosisError: String? = null,
) {
    val weights: GbCategoryWeights
        get() = GbScoringEngine.weightsFor(gbEvalProfile)

    val liveGbScore: Double
        get() = GbScoringEngine.calculateWeightedScore(gbEvalProfile, factorScores)

    val brewProtocol: GbBrewProtocol
        get() = GbStandardsCatalog.brewProtocolFor(gbEvalProfile)

    val ratedFactorCount: Int
        get() = factorSelections.ratedCount(gbEvalProfile)

    val totalEvaluatedFactorCount: Int
        get() = factorSelections.evaluatedFactorCount(gbEvalProfile)

    val capturedCount: Int
        get() = listOfNotNull(dryPhotoRef, liquorPhotoRef, leafPhotoRef).size
}

/** 评茶页 ViewModel：兼顾 30 秒日常轻记、GB/T 23776 国标审评、功夫茶最佳泡法记忆与 AI 冲泡排障。 */
class TastingEvalViewModel(
    private val repository: TeaRepository,
    private val photoEncoder: TeaPhotoEncoder,
    private val codexRepository: TeaCodexRepository,
    private val customFlavorsStore: TeaCustomFlavorsStore,
    private val teaId: String,
    sessionId: String?,
    initialEvalMode: TastingEvalMode = TastingEvalMode.DAILY,
    applyCodexOnOpen: Boolean = false,
    private val aiKnowledgeStore: TeaAiKnowledgeStore? = null,
    applyAiPresetOnOpen: Boolean = false,
    applyBestBrewOnOpen: Boolean = false,
    private val aiAdvisorService: TeaAiAdvisorService? = null,
    deskBrewDraft: DeskBrewEvalDraft? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TastingEvalUiState(
            teaId = teaId,
            editingSessionId = sessionId,
            evalMode = initialEvalMode,
            customFlavorPool = customFlavorsStore.customTags.value,
        ),
    )
    val uiState: StateFlow<TastingEvalUiState> = _uiState.asStateFlow()

    private var loadedTea: TeaItem? = null
    private var existingTastedAt: String? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            customFlavorsStore.customTags.collect { pool ->
                _uiState.update { it.copy(customFlavorPool = pool) }
            }
        }
        viewModelScope.launch {
            val tea = repository.getTeaById(teaId)
            loadedTea = tea
            val sess = sessionId?.let { repository.getTastingById(it) }
            val allTeaSessions = repository.observeTastingsForTea(teaId).first()
            val bestBrew = allTeaSessions.firstOrNull { it.isBestBrew }
            val matchedCodex = tea?.let { TeaCodexMatcher.resolveForTea(it, codexRepository.allTeas) }
            val inferredProfile = if (tea != null) {
                GbScoringEngine.inferProfile(
                    category = tea.category,
                    teaName = tea.name,
                    codexGroup = matchedCodex?.group.orEmpty(),
                    codexSubCategory = matchedCodex?.subCategory.orEmpty(),
                )
            } else {
                GbEvalProfile.OOLONG
            }
            val matchedStandard = tea?.let {
                GbStandardsCatalog.findMatchingProductStandard(
                    standardCode = it.standardCode,
                    teaName = it.name,
                    codexName = matchedCodex?.name.orEmpty(),
                )
            }

            _uiState.update { state ->
                val resolvedProfile = sess?.gbEvalProfile ?: inferredProfile
                val protocol = GbStandardsCatalog.brewProtocolFor(resolvedProfile)
                val initDuration = protocol.steps.firstOrNull()?.durationSec ?: 120
                val initDailySec = defaultDailySecFor(tea?.category ?: state.category)
                var next = if (tea != null) {
                    state.copy(
                        teaName = tea.name,
                        category = tea.category,
                        gbEvalProfile = resolvedProfile,
                        repurchaseIntent = tea.repurchaseIntent,
                        linkedCodex = matchedCodex,
                        matchedProductStandard = matchedStandard,
                        bestBrewSession = bestBrew,
                        currentSteepIndex = 0,
                        timerRemainingSec = initDuration,
                        dailyTargetSec = initDailySec,
                        dailyRemainingSec = initDailySec,
                    )
                } else {
                    state.copy(
                        gbEvalProfile = resolvedProfile,
                        bestBrewSession = bestBrew,
                        currentSteepIndex = 0,
                        timerRemainingSec = initDuration,
                        dailyTargetSec = initDailySec,
                        dailyRemainingSec = initDailySec,
                    )
                }
                if (sess != null) {
                    existingTastedAt = sess.tastedAt
                    val restoredSelections = if (sess.factorSelections.hasAnySelection) {
                        sess.factorSelections
                    } else {
                        GbFactorSelectionMap.fromLegacyScores(sess.factorScores, resolvedProfile)
                    }
                    next = next.copy(
                        evalMode = sess.evalMode,
                        vessel = sess.vessel,
                        leafGramsText = sess.leafGrams?.let(::fmtNum) ?: "",
                        waterTempText = sess.waterTempC?.toString() ?: "",
                        volumeMlText = sess.volumeMl?.toString() ?: "",
                        waterType = sess.waterType,
                        wakingState = sess.wakingState,
                        steepCurve = sess.steepCurve,
                        isSteepCurveExpanded = !sess.steepCurve.isBlank,
                        isBestBrew = sess.isBestBrew,
                        factorScores = sess.factorScores,
                        factorSelections = restoredSelections,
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
                } else if (deskBrewDraft != null) {
                    next = applyDeskBrewDraftToState(next, deskBrewDraft)
                } else if (applyBestBrewOnOpen && bestBrew != null) {
                    next = applyBestBrewToState(next, bestBrew)
                } else if (applyAiPresetOnOpen) {
                    val aiCard = aiKnowledgeStore?.load(teaId)?.quickCard
                    if (aiCard != null) {
                        next = applyAiBrewToState(next, aiCard)
                    } else if (matchedCodex != null) {
                        next = applyCodexBrewToState(next, matchedCodex)
                    }
                } else if (applyCodexOnOpen && matchedCodex != null) {
                    next = applyCodexBrewToState(next, matchedCodex)
                }
                next
            }
        }
    }

    /** 切换日常品饮（轻记）与国标审评（GB/T 23776）双模式，保留已填参数并停止当前倒计时。 */
    fun setEvalMode(mode: TastingEvalMode) {
        stopTimerJob()
        _uiState.update {
            it.copy(
                evalMode = mode,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    /** 日常功夫泡：选择目标出汤秒数并复位计时器。 */
    fun selectDailyDurationSec(sec: Int) {
        stopTimerJob()
        _uiState.update {
            it.copy(
                dailyTargetSec = sec,
                dailyRemainingSec = sec,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    /** 日常功夫泡：切换下一泡（1~12 泡循环）并复位秒表。 */
    fun advanceDailySteep() {
        stopTimerJob()
        _uiState.update { cur ->
            val nextSteep = if (cur.dailySteepNumber >= 12) 1 else cur.dailySteepNumber + 1
            cur.copy(
                dailySteepNumber = nextSteep,
                dailyRemainingSec = cur.dailyTargetSec,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    /** 切换国标审评形态，实时重算五因子权数并重置倒计时至新方案第 1 泡时长。 */
    fun selectGbEvalProfile(profile: GbEvalProfile) {
        stopTimerJob()
        val protocol = GbStandardsCatalog.brewProtocolFor(profile)
        val firstDuration = protocol.steps.firstOrNull()?.durationSec ?: 120
        _uiState.update { cur ->
            val sanitized = cur.factorSelections.sanitizeForProfile(profile)
            val nextScores = sanitized.computeFactorScores(profile)
            val nextExpanded = if (profile == GbEvalProfile.POWDER && cur.expandedFactor == GbFactorKey.INFUSED_LEAF) {
                GbFactorKey.TASTE
            } else {
                cur.expandedFactor
            }
            cur.copy(
                gbEvalProfile = profile,
                factorSelections = sanitized,
                factorScores = nextScores,
                expandedFactor = nextExpanded,
                currentSteepIndex = 0,
                timerRemainingSec = firstDuration,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    /** 一键套用本茶记忆的「最佳泡法」参数。 */
    fun applyBestBrewParams() {
        val best = _uiState.value.bestBrewSession ?: return
        _uiState.update { applyBestBrewToState(it, best) }
    }

    private fun applyBestBrewToState(cur: TastingEvalUiState, best: TastingSession): TastingEvalUiState {
        return cur.copy(
            vessel = best.vessel,
            leafGramsText = best.leafGrams?.let(::fmtNum) ?: cur.leafGramsText,
            waterTempText = best.waterTempC?.toString() ?: cur.waterTempText,
            volumeMlText = best.volumeMl?.toString() ?: cur.volumeMlText,
            waterType = best.waterType,
            wakingState = best.wakingState,
            steepCurve = best.steepCurve,
            isSteepCurveExpanded = !best.steepCurve.isBlank || cur.isSteepCurveExpanded,
            brewPresetTip = "已套用「最佳泡法」参数",
        )
    }

    private fun applyDeskBrewDraftToState(cur: TastingEvalUiState, draft: DeskBrewEvalDraft): TastingEvalUiState {
        val countTip = if (draft.completedBrewCount > 0) " · 已记录 ${draft.completedBrewCount} 泡出汤" else ""
        return cur.copy(
            vessel = draft.vessel,
            leafGramsText = draft.leafGrams?.let(::fmtNum) ?: cur.leafGramsText,
            waterTempText = draft.waterTempC?.toString() ?: cur.waterTempText,
            volumeMlText = draft.volumeMl?.toString() ?: cur.volumeMlText,
            steepCurve = if (!draft.steepCurve.isBlank) draft.steepCurve else cur.steepCurve,
            isSteepCurveExpanded = !draft.steepCurve.isBlank || cur.isSteepCurveExpanded,
            brewPresetTip = "已带入茶桌本次泡茶参数（${draft.sourceLabel}$countTip）",
        )
    }

    /** 一键套用 GB/T 23776-2018 对应审评形态的标准器具与投茶参数，并复位计时器。 */
    fun applyGbBrewParams() {
        stopTimerJob()
        _uiState.update { cur ->
            val protocol = cur.brewProtocol
            val stepIdx = cur.currentSteepIndex.coerceIn(0, protocol.steps.lastIndex)
            val duration = protocol.steps[stepIdx].durationSec
            cur.copy(
                vessel = protocol.vessel,
                leafGramsText = fmtNum(protocol.grams),
                waterTempText = protocol.waterTempC.toString(),
                volumeMlText = protocol.volumeMl.toString(),
                brewPresetTip = "${protocol.methodName}：${protocol.evalSequenceTip}",
                currentSteepIndex = stepIdx,
                timerRemainingSec = duration,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    fun selectSteepStep(index: Int) {
        stopTimerJob()
        _uiState.update { cur ->
            val steps = cur.brewProtocol.steps
            val safeIdx = index.coerceIn(0, steps.lastIndex)
            cur.copy(
                currentSteepIndex = safeIdx,
                timerRemainingSec = steps[safeIdx].durationSec,
                isTimerRunning = false,
                timerFinished = false,
            )
        }
    }

    fun toggleTimer() {
        val current = _uiState.value
        if (current.isTimerRunning) {
            stopTimerJob()
            _uiState.update { it.copy(isTimerRunning = false) }
            return
        }
        if (current.evalMode == TastingEvalMode.DAILY) {
            val startSec = if (current.dailyRemainingSec <= 0) current.dailyTargetSec else current.dailyRemainingSec
            _uiState.update {
                it.copy(
                    dailyRemainingSec = startSec,
                    isTimerRunning = true,
                    timerFinished = false,
                )
            }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1_000L)
                    var reachedZero = false
                    _uiState.update { st ->
                        if (!st.isTimerRunning) {
                            st
                        } else if (st.dailyRemainingSec <= 1) {
                            reachedZero = true
                            st.copy(
                                dailyRemainingSec = 0,
                                isTimerRunning = false,
                                timerFinished = true,
                                timerFinishedEventId = st.timerFinishedEventId + 1L,
                            )
                        } else {
                            st.copy(dailyRemainingSec = st.dailyRemainingSec - 1)
                        }
                    }
                    if (reachedZero) break
                }
            }
            return
        }

        val startSec = if (current.timerRemainingSec <= 0) {
            val steps = current.brewProtocol.steps
            steps[current.currentSteepIndex.coerceIn(0, steps.lastIndex)].durationSec
        } else {
            current.timerRemainingSec
        }
        _uiState.update {
            it.copy(
                timerRemainingSec = startSec,
                isTimerRunning = true,
                timerFinished = false,
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                var reachedZero = false
                _uiState.update { st ->
                    if (!st.isTimerRunning) {
                        st
                    } else if (st.timerRemainingSec <= 1) {
                        reachedZero = true
                        st.copy(
                            timerRemainingSec = 0,
                            isTimerRunning = false,
                            timerFinished = true,
                            timerFinishedEventId = st.timerFinishedEventId + 1L,
                        )
                    } else {
                        st.copy(timerRemainingSec = st.timerRemainingSec - 1)
                    }
                }
                if (reachedZero) break
            }
        }
    }

    fun resetTimer() {
        stopTimerJob()
        _uiState.update { cur ->
            if (cur.evalMode == TastingEvalMode.DAILY) {
                cur.copy(
                    dailyRemainingSec = cur.dailyTargetSec,
                    isTimerRunning = false,
                    timerFinished = false,
                )
            } else {
                val steps = cur.brewProtocol.steps
                val safeIdx = cur.currentSteepIndex.coerceIn(0, steps.lastIndex)
                cur.copy(
                    timerRemainingSec = steps[safeIdx].durationSec,
                    isTimerRunning = false,
                    timerFinished = false,
                )
            }
        }
    }

    private fun defaultDailySecFor(category: TeaCategory): Int = when (category) {
        TeaCategory.OOLONG, TeaCategory.PUERH, TeaCategory.DARK -> 8
        TeaCategory.WHITE, TeaCategory.BLACK -> 10
        TeaCategory.GREEN, TeaCategory.YELLOW -> 20
    }

    private fun stopTimerJob() {
        timerJob?.cancel()
        timerJob = null
    }

    fun applyCodexBrewParams() {
        val codex = _uiState.value.linkedCodex ?: return
        _uiState.update { applyCodexBrewToState(it, codex) }
    }

    fun toggleSensoryReference() {
        _uiState.update { it.copy(isSensoryRefExpanded = !it.isSensoryRefExpanded) }
    }

    fun selectRefTab(idx: Int) {
        _uiState.update { it.copy(refTabIndex = idx.coerceIn(0, 1)) }
    }

    private fun applyAiBrewToState(cur: TastingEvalUiState, card: TeaAiQuickCard): TastingEvalUiState {
        val vessel = card.vesselHint
        val grams = card.leafGrams ?: vessel.defaultGrams
        val tempC = card.waterTempC ?: vessel.defaultTempC
        val tipBody = card.brewTip.ifBlank {
            listOf(card.dosageText, card.firstSteepText).filter { it.isNotBlank() }.joinToString(" · ")
        }
        return cur.copy(
            vessel = vessel,
            leafGramsText = fmtNum(grams),
            waterTempText = tempC.toString(),
            volumeMlText = vessel.defaultVolumeMl.toString(),
            brewPresetTip = tipBody.takeIf { it.isNotBlank() }?.let { "AI 推荐：$it" },
        )
    }

    private fun applyCodexBrewToState(cur: TastingEvalUiState, codex: CodexTeaEntry): TastingEvalUiState {
        val vessel = codex.brew.vesselHint
        val tempC = codex.brew.tempC ?: vessel.defaultTempC
        val tipParts = listOfNotNull(
            codex.brew.dosage.takeIf { it.isNotBlank() }?.let { "投茶：$it" },
            codex.brew.firstSteepText.takeIf { it.isNotBlank() }?.let { "首泡：$it" },
        ).joinToString(" · ")
        return cur.copy(
            vessel = vessel,
            leafGramsText = fmtNum(vessel.defaultGrams),
            waterTempText = tempC.toString(),
            volumeMlText = vessel.defaultVolumeMl.toString(),
            brewPresetTip = tipParts.ifBlank { null },
        )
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

    fun setWaterType(v: String) = _uiState.update { it.copy(waterType = v) }
    fun selectWaterTypePreset(preset: String) =
        _uiState.update { it.copy(waterType = if (it.waterType == preset) "" else preset) }

    fun setWakingState(v: String) = _uiState.update { it.copy(wakingState = v) }
    fun selectWakingStatePreset(preset: String) =
        _uiState.update { it.copy(wakingState = if (it.wakingState == preset) "" else preset) }

    fun toggleSteepCurveExpanded() = _uiState.update { it.copy(isSteepCurveExpanded = !it.isSteepCurveExpanded) }
    fun updateSteepCurve(transform: (SteepCurveRecord) -> SteepCurveRecord) =
        _uiState.update { it.copy(steepCurve = transform(it.steepCurve)) }

    fun toggleBestBrew() = _uiState.update { it.copy(isBestBrew = !it.isBestBrew) }

    /** 调用 AI 排障调参助手诊断当前泡茶问题。 */
    fun diagnoseBrewTrouble(issueTags: List<String>, extraNote: String) {
        val advisor = aiAdvisorService ?: run {
            _uiState.update { it.copy(brewDiagnosisError = "AI 问茶服务暂不可用") }
            return
        }
        val s = _uiState.value
        if (s.isDiagnosingBrew) return
        val brewSummary = listOfNotNull(
            s.vessel.label,
            s.leafGramsText.takeIf { it.isNotBlank() }?.let { "投茶 ${it}g" },
            s.volumeMlText.takeIf { it.isNotBlank() }?.let { "水量 ${it}ml" },
            s.waterTempText.takeIf { it.isNotBlank() }?.let { "水温 ${it}℃" },
            s.waterType.takeIf { it.isNotBlank() }?.let { "用水 $it" },
            s.wakingState.takeIf { it.isNotBlank() }?.let { "醒茶 $it" },
        ).joinToString(" · ")
        _uiState.update { it.copy(isDiagnosingBrew = true, brewDiagnosisError = null, brewDiagnosisReply = null) }
        viewModelScope.launch {
            advisor.diagnoseBrewIssue(
                tea = loadedTea,
                evalMode = s.evalMode,
                brewParamsSummary = brewSummary,
                issueTags = issueTags,
                extraNote = extraNote,
            ).onSuccess { reply ->
                _uiState.update { it.copy(isDiagnosingBrew = false, brewDiagnosisReply = reply) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isDiagnosingBrew = false,
                        brewDiagnosisError = err.message ?: "排障诊断失败，请重试",
                    )
                }
            }
        }
    }

    fun clearBrewDiagnosis() {
        _uiState.update { it.copy(brewDiagnosisReply = null, brewDiagnosisError = null) }
    }

    /** 展开或收起指定国标审评因子（粉茶叶底 0% 不参与审评）。 */
    fun toggleExpandFactor(factor: GbFactorKey) {
        _uiState.update { cur ->
            if (!GbFactorReviewCatalog.isFactorEvaluated(cur.gbEvalProfile, factor)) {
                return@update cur
            }
            cur.copy(expandedFactor = if (cur.expandedFactor == factor) null else factor)
        }
    }

    /** 推进展开下一项有效国标因子，最后一项之后收起面板。 */
    fun expandNextFactor(current: GbFactorKey) {
        _uiState.update { cur ->
            val activeFactors = GbFactorKey.entries.filter {
                GbFactorReviewCatalog.isFactorEvaluated(cur.gbEvalProfile, it)
            }
            val idx = activeFactors.indexOf(current)
            val next = if (idx >= 0 && idx < activeFactors.lastIndex) activeFactors[idx + 1] else null
            cur.copy(expandedFactor = next)
        }
    }

    /** 点选某国标因子的品质档位（甲/乙/丙/欠佳），重置手工微调并重算因子得分。 */
    fun selectFactorTier(factor: GbFactorKey, tier: GbQualityTier) {
        _uiState.update { cur ->
            if (!GbFactorReviewCatalog.isFactorEvaluated(cur.gbEvalProfile, factor)) return@update cur
            val nextSelections = cur.factorSelections.update(factor) { sel ->
                val updated = sel.copy(tier = tier, manualOffset = 0)
                updated.copy(
                    summary = GbFactorReviewCatalog.formatSelectionSummary(cur.gbEvalProfile, factor, updated),
                )
            }
            cur.copy(
                factorSelections = nextSelections,
                factorScores = nextSelections.computeFactorScores(cur.gbEvalProfile),
            )
        }
    }

    /** 切换某国标因子的正向亮点或缺陷标签（未选档时自动以乙档起步），并实时重算得分。 */
    fun toggleFactorModifierTag(factor: GbFactorKey, tagLabel: String) {
        _uiState.update { cur ->
            if (!GbFactorReviewCatalog.isFactorEvaluated(cur.gbEvalProfile, factor)) return@update cur
            val nextSelections = cur.factorSelections.update(factor) { sel ->
                val baseTier = sel.tier ?: GbQualityTier.GRADE_B
                val nextTags = if (tagLabel in sel.selectedTags) {
                    sel.selectedTags - tagLabel
                } else {
                    sel.selectedTags + tagLabel
                }
                val updated = sel.copy(tier = baseTier, selectedTags = nextTags)
                updated.copy(
                    summary = GbFactorReviewCatalog.formatSelectionSummary(cur.gbEvalProfile, factor, updated),
                )
            }
            cur.copy(
                factorSelections = nextSelections,
                factorScores = nextSelections.computeFactorScores(cur.gbEvalProfile),
            )
        }
    }

    /** 对某国标因子执行 ±1 分微调（钳位在 60..100，未选档时以乙档 84 分起步）。 */
    fun adjustFactorScore(factor: GbFactorKey, delta: Int) {
        if (delta == 0) return
        _uiState.update { cur ->
            if (!GbFactorReviewCatalog.isFactorEvaluated(cur.gbEvalProfile, factor)) return@update cur
            val curSel = cur.factorSelections[factor]
            val baseTier = curSel.tier ?: GbQualityTier.GRADE_B
            val currentScore = GbFactorReviewCatalog.calculateScore(
                cur.gbEvalProfile,
                factor,
                curSel.copy(tier = baseTier),
            )
            val targetScore = (currentScore + delta).coerceIn(60, 100)
            val appliedDelta = targetScore - currentScore
            val nextSelections = cur.factorSelections.update(factor) { sel ->
                val updated = sel.copy(
                    tier = baseTier,
                    manualOffset = sel.manualOffset + appliedDelta,
                )
                updated.copy(
                    summary = GbFactorReviewCatalog.formatSelectionSummary(cur.gbEvalProfile, factor, updated),
                )
            }
            cur.copy(
                factorSelections = nextSelections,
                factorScores = nextSelections.computeFactorScores(cur.gbEvalProfile),
            )
        }
    }

    fun setPersonalScore(score: Int) = _uiState.update { it.copy(personalScore = score.coerceIn(0, 100)) }
    fun setEndurance(level: EnduranceLevel) = _uiState.update { it.copy(endurance = level) }
    fun setAftertaste(level: AftertasteLevel) = _uiState.update { it.copy(aftertaste = level) }
    fun setCaffeineLevel(level: CaffeineLevel) = _uiState.update { it.copy(caffeineLevel = level) }
    fun setRepurchaseIntent(intent: RepurchaseIntent) = _uiState.update { cur ->
        val toggled = if (cur.repurchaseIntent == intent) RepurchaseIntent.UNDECIDED else intent
        cur.copy(repurchaseIntent = toggled)
    }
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
        val added = customFlavorsStore.add(tag) ?: return
        _uiState.update { state ->
            if (added in state.selectedTags) state else state.copy(selectedTags = state.selectedTags + added)
        }
    }

    fun removeCustomFlavorFromPool(tag: String) {
        customFlavorsStore.remove(tag)
        _uiState.update { state ->
            state.copy(selectedTags = state.selectedTags - tag)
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
        stopTimerJob()
        val s = _uiState.value
        val now = OffsetDateTime.now().toString()
        val isGb = s.evalMode == TastingEvalMode.GB_STANDARD
        val resolvedSelections = if (isGb) {
            s.factorSelections.withResolvedSummaries(s.gbEvalProfile)
        } else {
            GbFactorSelectionMap()
        }
        val session = TastingSession(
            sessionId = s.editingSessionId ?: TeaRepository.newSessionId(),
            teaId = teaId,
            tastedAt = existingTastedAt ?: now,
            vessel = s.vessel,
            leafGrams = s.leafGramsText.toDoubleOrNull(),
            waterTempC = s.waterTempText.toIntOrNull(),
            volumeMl = s.volumeMlText.toIntOrNull(),
            factorScores = s.factorScores,
            gbWeightedScore = if (isGb) s.liveGbScore else 0.0,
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
            gbEvalProfile = if (isGb) s.gbEvalProfile else null,
            factorSelections = resolvedSelections,
            evalMode = s.evalMode,
            waterType = s.waterType.trim(),
            wakingState = s.wakingState.trim(),
            steepCurve = s.steepCurve,
            isBestBrew = s.isBestBrew,
        )
        _uiState.update { it.copy(isSaving = true, isTimerRunning = false) }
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
            codexRepository: TeaCodexRepository,
            customFlavorsStore: TeaCustomFlavorsStore,
            teaId: String,
            sessionId: String?,
            initialEvalMode: TastingEvalMode = TastingEvalMode.DAILY,
            applyCodexOnOpen: Boolean = false,
            aiKnowledgeStore: TeaAiKnowledgeStore? = null,
            applyAiPresetOnOpen: Boolean = false,
            applyBestBrewOnOpen: Boolean = false,
            aiAdvisorService: TeaAiAdvisorService? = null,
            deskBrewDraft: DeskBrewEvalDraft? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TastingEvalViewModel(
                    repository = repository,
                    photoEncoder = photoEncoder,
                    codexRepository = codexRepository,
                    customFlavorsStore = customFlavorsStore,
                    teaId = teaId,
                    sessionId = sessionId,
                    initialEvalMode = initialEvalMode,
                    applyCodexOnOpen = applyCodexOnOpen,
                    aiKnowledgeStore = aiKnowledgeStore,
                    applyAiPresetOnOpen = applyAiPresetOnOpen,
                    applyBestBrewOnOpen = applyBestBrewOnOpen,
                    aiAdvisorService = aiAdvisorService,
                    deskBrewDraft = deskBrewDraft,
                ) as T
        }
    }
}
