package com.teago.ui.journal

import android.os.SystemClock
import com.teago.domain.BrewStepItem
import com.teago.domain.DeskBrewEvalDraft
import com.teago.domain.TeaBrewPlan
import com.teago.domain.TeaBrewPlanBuilder
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 泡茶台全局计时器状态（托管于 AppContainer，跨底栏 Tab 与详情页切换不重置）。
 */
data class TeaBrewTimerState(
    val activePlan: TeaBrewPlan? = null,
    val currentStepIndex: Int = 0,
    val freeSteepNumber: Int = 1,
    val targetSec: Int = 8,
    val remainingSec: Int = 8,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val recordedStepSeconds: Map<Int, Int> = emptyMap(),
    val finishedEventId: Long = 0L,
    val finishedMessage: String? = null,
) {
    /** 当前步骤对象（仅当存在多泡方案时非空）。 */
    val currentStep: BrewStepItem?
        get() = activePlan?.steps?.getOrNull(currentStepIndex)

    /** 当前正在泡的标题（如「润茶」、「第 1 泡」）。 */
    val currentStepLabel: String
        get() = currentStep?.label ?: "第 $freeSteepNumber 泡"

    /** 是否已到达预设的最后一步之后（需要自动追加第 N+1 泡）。 */
    val nextStepPreviewLabel: String
        get() {
            val plan = activePlan ?: return "第 ${if (freeSteepNumber >= 12) 1 else freeSteepNumber + 1} 泡"
            val next = plan.steps.getOrNull(currentStepIndex + 1)
            if (next != null) return "${next.label} (${next.defaultSeconds}s)"
            val nextSteepNum = (plan.steps.lastOrNull()?.index ?: 8) + 1
            val nextSec = (targetSec + 10).coerceAtMost(3600)
            return "第 $nextSteepNum 泡 (${nextSec}s)"
        }

    /** 已记录的正式品饮泡数（不含润茶）。 */
    val completedBrewCount: Int
        get() = recordedStepSeconds.keys.count { it > 0 }
}

/**
 * 应用级泡茶台计时控制器：
 * 使用单调时钟 `SystemClock.elapsedRealtime()` 计算倒计时截止时间，
 * 既避免切出茶桌或切换 Tab 导致协程取消重置，也彻底避免锁屏休眠引起的倒计时漂移。
 */
class TeaBrewTimerController(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {

    private val _state = MutableStateFlow(TeaBrewTimerState())
    val state: StateFlow<TeaBrewTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var endElapsedRealtimeMs: Long = 0L

    /** 装载某款茶（或新手预设）的自动冲泡方案并准备开泡。 */
    fun loadPlan(plan: TeaBrewPlan) {
        stopTicker()
        val firstStep = plan.steps.firstOrNull()
        val initSec = (firstStep?.defaultSeconds ?: 8).coerceIn(1, 3600)
        _state.value = TeaBrewTimerState(
            activePlan = plan,
            currentStepIndex = 0,
            freeSteepNumber = 1,
            targetSec = initSec,
            remainingSec = initSec,
            isRunning = false,
            isFinished = false,
            recordedStepSeconds = emptyMap(),
            finishedEventId = _state.value.finishedEventId,
            finishedMessage = null,
        )
    }

    /** 清空当前关联的泡茶方案，回到自由秒表模式。 */
    fun clearPlan() {
        stopTicker()
        _state.update {
            TeaBrewTimerState(
                targetSec = 8,
                remainingSec = 8,
                finishedEventId = it.finishedEventId,
            )
        }
    }

    /** 切换到方案中的指定步骤（润茶或第 N 泡）。 */
    fun selectStep(index: Int) {
        val plan = _state.value.activePlan ?: return
        val safeIdx = index.coerceIn(0, plan.steps.lastIndex)
        val step = plan.steps[safeIdx]
        stopTicker()
        _state.update {
            it.copy(
                currentStepIndex = safeIdx,
                targetSec = step.defaultSeconds,
                remainingSec = step.defaultSeconds,
                isRunning = false,
                isFinished = false,
                finishedMessage = null,
            )
        }
    }

    /** 推进到下一泡：有方案时切至下一步并自动填入建议秒数（超出第 8 泡自动追加）；自由模式泡数加一。 */
    fun nextStep() {
        stopTicker()
        _state.update { cur ->
            val plan = cur.activePlan
            if (plan == null) {
                val nextFree = if (cur.freeSteepNumber >= 12) 1 else cur.freeSteepNumber + 1
                return@update cur.copy(
                    freeSteepNumber = nextFree,
                    remainingSec = cur.targetSec,
                    isRunning = false,
                    isFinished = false,
                    finishedMessage = null,
                )
            }
            val nextIdx = cur.currentStepIndex + 1
            if (nextIdx < plan.steps.size) {
                val nextStep = plan.steps[nextIdx]
                cur.copy(
                    currentStepIndex = nextIdx,
                    targetSec = nextStep.defaultSeconds,
                    remainingSec = nextStep.defaultSeconds,
                    isRunning = false,
                    isFinished = false,
                    finishedMessage = null,
                )
            } else {
                val lastSteepNum = plan.steps.lastOrNull()?.index ?: 8
                val appendedStep = BrewStepItem(
                    index = lastSteepNum + 1,
                    label = "第 ${lastSteepNum + 1} 泡",
                    isRinse = false,
                    defaultSeconds = (cur.targetSec + 10).coerceIn(1, 3600),
                )
                val updatedPlan = plan.copy(steps = plan.steps + appendedStep)
                cur.copy(
                    activePlan = updatedPlan,
                    currentStepIndex = updatedPlan.steps.lastIndex,
                    targetSec = appendedStep.defaultSeconds,
                    remainingSec = appendedStep.defaultSeconds,
                    isRunning = false,
                    isFinished = false,
                    finishedMessage = null,
                )
            }
        }
    }

    /** 设置自定义或预设目标秒数（1..3600 秒），停止并复位当前倒计时。 */
    fun setTargetSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(1, 3600)
        stopTicker()
        _state.update {
            it.copy(
                targetSec = clamped,
                remainingSec = clamped,
                isRunning = false,
                isFinished = false,
                finishedMessage = null,
            )
        }
    }

    /** 快速微调秒数（例如 -5s / +5s）：若正在计时，则直接顺延或缩短剩余时间不中断运行。 */
    fun adjustSeconds(deltaSec: Int) {
        val cur = _state.value
        if (cur.isRunning) {
            val nextRemaining = (cur.remainingSec + deltaSec).coerceIn(1, 3600)
            val nextTarget = (cur.targetSec + deltaSec).coerceIn(1, 3600)
            endElapsedRealtimeMs = clockMs() + nextRemaining * 1000L
            _state.update {
                it.copy(
                    targetSec = nextTarget,
                    remainingSec = nextRemaining,
                    isFinished = false,
                )
            }
        } else {
            val nextTarget = (cur.targetSec + deltaSec).coerceIn(1, 3600)
            _state.update {
                it.copy(
                    targetSec = nextTarget,
                    remainingSec = nextTarget,
                    isFinished = false,
                    finishedMessage = null,
                )
            }
        }
    }

    /** 开始、暂停或继续当前倒计时。 */
    fun toggleStartPause() {
        val cur = _state.value
        if (cur.isRunning) {
            syncRemainingFromClock()
            stopTicker()
            _state.update { it.copy(isRunning = false) }
            return
        }
        val startSec = if (cur.remainingSec <= 0 || cur.isFinished) cur.targetSec else cur.remainingSec
        endElapsedRealtimeMs = clockMs() + startSec * 1000L
        _state.update {
            it.copy(
                remainingSec = startSec,
                isRunning = true,
                isFinished = false,
                finishedMessage = null,
            )
        }
        startTicker()
    }

    /** 重置当前泡为目标秒数。 */
    fun resetCurrent() {
        stopTicker()
        _state.update {
            it.copy(
                remainingSec = it.targetSec,
                isRunning = false,
                isFinished = false,
                finishedMessage = null,
            )
        }
    }

    /** 收起到点出汤提醒条。 */
    fun dismissFinishedBanner() {
        _state.update { it.copy(finishedMessage = null) }
    }

    /** 构造用于带入评茶页的本次泡茶实录草稿（需已绑定具体茶卡）。 */
    fun buildEvalDraft(): DeskBrewEvalDraft? {
        val cur = _state.value
        val plan = cur.activePlan ?: return null
        val teaId = plan.teaId ?: return null
        val curve = TeaBrewPlanBuilder.buildSteepCurve(plan.steps, cur.recordedStepSeconds)
        return DeskBrewEvalDraft(
            teaId = teaId,
            vessel = plan.vessel,
            leafGrams = plan.leafGrams,
            waterTempC = plan.waterTempC,
            volumeMl = plan.volumeMl,
            steepCurve = curve,
            completedBrewCount = cur.completedBrewCount,
            sourceLabel = plan.source.badge,
        )
    }

    /** 供测试或界面恢复同步单调时钟进度。 */
    internal fun syncRemainingFromClock() {
        val cur = _state.value
        if (!cur.isRunning) return
        val diffMs = endElapsedRealtimeMs - clockMs()
        if (diffMs <= 0L) {
            onTimerCompleted()
        } else {
            val nextRem = ceil(diffMs / 1000.0).toInt().coerceAtLeast(1)
            if (nextRem != cur.remainingSec) {
                _state.update { it.copy(remainingSec = nextRem) }
            }
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (true) {
                delay(200L)
                val cur = _state.value
                if (!cur.isRunning) break
                val diffMs = endElapsedRealtimeMs - clockMs()
                if (diffMs <= 0L) {
                    onTimerCompleted()
                    break
                } else {
                    val nextRem = ceil(diffMs / 1000.0).toInt().coerceAtLeast(1)
                    if (nextRem != cur.remainingSec) {
                        _state.update { it.copy(remainingSec = nextRem) }
                    }
                }
            }
        }
    }

    private fun onTimerCompleted() {
        stopTicker()
        _state.update { cur ->
            val stepKey = cur.currentStep?.index ?: cur.freeSteepNumber
            val updatedRecords = if (cur.activePlan != null) {
                cur.recordedStepSeconds + (stepKey to cur.targetSec)
            } else {
                cur.recordedStepSeconds
            }
            val teaPrefix = cur.activePlan?.teaName?.takeIf { it.isNotBlank() }?.let { "「$it」" }.orEmpty()
            val msg = "${teaPrefix}${cur.currentStepLabel}时间到（${cur.targetSec}s），请出汤"
            cur.copy(
                remainingSec = 0,
                isRunning = false,
                isFinished = true,
                recordedStepSeconds = updatedRecords,
                finishedEventId = cur.finishedEventId + 1L,
                finishedMessage = msg,
            )
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
