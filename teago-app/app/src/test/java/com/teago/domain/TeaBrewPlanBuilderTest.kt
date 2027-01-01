package com.teago.domain

import com.teago.data.ai.TeaAiQuickCard
import com.teago.data.codex.CodexBrewParams
import com.teago.data.codex.CodexGuideSections
import com.teago.data.codex.CodexSensory
import com.teago.data.codex.CodexTeaEntry
import com.teago.ui.journal.TeaBrewTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaBrewPlanBuilderTest {

    private fun sampleTea(category: TeaCategory = TeaCategory.OOLONG): TeaItem = TeaItem(
        teaId = "tea_1",
        name = "武夷大红袍",
        category = category,
        status = TeaStatus.DRINKING,
        createdAt = "2027-01-01T00:00:00Z",
        updatedAt = "2027-01-01T00:00:00Z",
    )

    private fun sampleCodex(): CodexTeaEntry = CodexTeaEntry(
        id = "codex_dhp",
        name = "大红袍",
        group = "乌龙茶",
        subCategory = "闽北乌龙",
        teaCategory = TeaCategory.OOLONG,
        origin = "福建武夷山",
        intro = "岩骨花香",
        sensory = CodexSensory(),
        brew = CodexBrewParams(
            dosage = "7g / 110ml",
            tempText = "100℃",
            tempC = 100,
            firstSteepText = "5~9秒",
            vesselHint = BrewVessel.GAIWAN,
        ),
        guide = CodexGuideSections(brew = "高冲沸水快出汤"),
    )

    private fun sampleAiCard(): TeaAiQuickCard = TeaAiQuickCard(
        summary = "岩茶代表",
        vesselHint = BrewVessel.ZISHA,
        leafGrams = 8.0,
        dosageText = "8g / 150ml",
        waterTempC = 100,
        tempText = "100℃",
        firstSteepText = "10s",
        brewTip = "沸水快出",
        sensoryHighlights = "岩韵花香",
        updatedAt = "2027-01-01T00:00:00Z",
    )

    private fun sampleBestSession(): TastingSession = TastingSession(
        sessionId = "sess_1",
        teaId = "tea_1",
        tastedAt = "2027-01-01T00:00:00Z",
        vessel = BrewVessel.GAIWAN,
        leafGrams = 7.5,
        waterTempC = 100,
        volumeMl = 110,
        factorScores = GbFactorScores(),
        gbWeightedScore = 0.0,
        personalScore = 92,
        endurance = EnduranceLevel.EIGHT_PLUS,
        aftertaste = AftertasteLevel.STRONG,
        caffeineLevel = CaffeineLevel.MEDIUM,
        repurchaseIntent = RepurchaseIntent.MUST_BUY,
        flavorTags = emptyList(),
        notes = "前段兰香明显",
        dryPhotoRef = null,
        liquorPhotoRef = null,
        leafPhotoRef = null,
        updatedAt = "2027-01-01T00:00:00Z",
        wakingState = "温润泡5s",
        steepCurve = SteepCurveRecord(
            earlySeconds = "6s / 8s / 12s",
            midSeconds = "18s / 25s / 35s",
            lateSeconds = "50s / 70s",
        ),
        isBestBrew = true,
    )

    @Test
    fun `follows priority chain best brew over codex over ai over category default`() {
        val tea = sampleTea()
        val best = sampleBestSession()
        val codex = sampleCodex()
        val ai = sampleAiCard()

        val p1 = TeaBrewPlanBuilder.buildForTea(tea, best, codex, ai)
        assertEquals(BrewPlanSource.BEST_BREW, p1.source)
        assertTrue(p1.steps.first().isRinse)
        assertEquals(6, p1.steps[1].defaultSeconds)
        assertEquals(8, p1.steps[2].defaultSeconds)
        assertEquals(12, p1.steps[3].defaultSeconds)
        assertEquals(70, p1.steps.last().defaultSeconds)

        val p2 = TeaBrewPlanBuilder.buildForTea(tea, null, codex, ai)
        assertEquals(BrewPlanSource.CODEX, p2.source)
        assertEquals(7, p2.steps[1].defaultSeconds)

        val p3 = TeaBrewPlanBuilder.buildForTea(tea, null, null, ai)
        assertEquals(BrewPlanSource.AI_CARD, p3.source)
        assertEquals(BrewVessel.ZISHA, p3.vessel)
        assertEquals(10, p3.steps[1].defaultSeconds)

        val p4 = TeaBrewPlanBuilder.buildForTea(tea, null, null, null)
        assertEquals(BrewPlanSource.CATEGORY_DEFAULT, p4.source)
        assertEquals(9, p4.steps.size) // 润茶 + 1..8泡
    }

    @Test
    fun `green tea omits rinse step and starts with 10s progressive steeps`() {
        val greenTea = sampleTea(TeaCategory.GREEN).copy(name = "西湖龙井")
        val plan = TeaBrewPlanBuilder.buildForTea(greenTea)
        assertEquals(BrewPlanSource.CATEGORY_DEFAULT, plan.source)
        assertFalse(plan.steps.any { it.isRinse })
        assertEquals(8, plan.steps.size)
        assertEquals(10, plan.steps[0].defaultSeconds)
        assertEquals(15, plan.steps[1].defaultSeconds)
        assertEquals(20, plan.steps[2].defaultSeconds)
    }

    @Test
    fun `builds steep curve excluding rinse and supports monotonic timer controller`() {
        var nowMs = 1_000L
        val controller = TeaBrewTimerController(
            clockMs = { nowMs },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        )
        val plan = TeaBrewPlanBuilder.buildForTea(sampleTea())
        controller.loadPlan(plan)

        // 第0步是润茶 5s
        assertTrue(controller.state.value.currentStep!!.isRinse)
        assertEquals(5, controller.state.value.targetSec)

        // 跳到第 1 泡并用时钟推进完成
        controller.selectStep(1)
        assertEquals(8, controller.state.value.targetSec)
        controller.toggleStartPause()
        assertTrue(controller.state.value.isRunning)

        nowMs += 3_000L
        controller.syncRemainingFromClock()
        assertEquals(5, controller.state.value.remainingSec)

        // 运行中 +5s 微调
        controller.adjustSeconds(5)
        assertEquals(10, controller.state.value.remainingSec)

        // 到点触发完成并记录第 1 泡实际耗时
        nowMs += 10_000L
        controller.syncRemainingFromClock()
        assertFalse(controller.state.value.isRunning)
        assertTrue(controller.state.value.isFinished)
        assertEquals(1, controller.state.value.completedBrewCount)

        // 推进下一泡并验证带入评茶草稿
        controller.nextStep()
        assertEquals("第 2 泡", controller.state.value.currentStepLabel)
        val draft = controller.buildEvalDraft()
        assertNotNull(draft)
        assertEquals("13s", draft!!.steepCurve.earlySeconds)
    }
}
