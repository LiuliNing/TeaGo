package com.teago.domain

import com.teago.data.ai.TeaAiQuickCard
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaBeginnerCatalog
import kotlin.math.roundToInt

/**
 * 泡茶台自动生成的冲泡方案来源标识。
 */
enum class BrewPlanSource(val badge: String) {
    BEST_BREW("★ 最佳泡法"),
    CODEX("图鉴推荐"),
    AI_CARD("AI 速查"),
    CATEGORY_DEFAULT("茶类参考"),
    BEGINNER_PRESET("新手预设"),
}

/**
 * 泡茶流程中的单步（润茶或第 N 泡）。
 *
 * @property index 步骤序号（0 表示润茶；1..N 表示正式第 N 泡）
 * @property label 显示标题（如「润茶」、「第 1 泡」）
 * @property isRinse 是否为温润泡（不计入正式品饮出汤曲线）
 * @property defaultSeconds 建议浸泡秒数
 */
data class BrewStepItem(
    val index: Int,
    val label: String,
    val isRinse: Boolean,
    val defaultSeconds: Int,
)

/**
 * 泡茶台当前装载的完整参考冲泡方案。
 */
data class TeaBrewPlan(
    val teaId: String?,
    val teaName: String,
    val category: TeaCategory?,
    val source: BrewPlanSource,
    val vessel: BrewVessel,
    val leafGrams: Double?,
    val waterTempC: Int?,
    val volumeMl: Int?,
    val waterTempText: String,
    val dosageText: String,
    val rinseSummary: String,
    val tipText: String,
    val steps: List<BrewStepItem>,
)

/**
 * 从泡茶台「记入茶卡」带往评茶页的本次实际泡茶参数草稿。
 */
data class DeskBrewEvalDraft(
    val teaId: String,
    val vessel: BrewVessel,
    val leafGrams: Double?,
    val waterTempC: Int?,
    val volumeMl: Int?,
    val steepCurve: SteepCurveRecord,
    val completedBrewCount: Int,
    val sourceLabel: String,
)

/**
 * 多泡流程组装器：
 * 按「★ 最佳泡法 > 图鉴推荐 > AI 速查 > 所属茶类默认配方」优先级生成润茶 + 第 1~8 泡递增流程，
 * 并负责把茶桌实际记录的各泡秒数整理为评茶页 `SteepCurveRecord`。
 */
object TeaBrewPlanBuilder {

    private const val DEFAULT_PLANNED_STEEPS = 8
    private const val RINSE_DEFAULT_SEC = 5

    fun buildForTea(
        tea: TeaItem,
        bestBrewSession: TastingSession? = null,
        codexEntry: CodexTeaEntry? = null,
        aiQuickCard: TeaAiQuickCard? = null,
        preferredSource: BrewPlanSource? = null,
    ): TeaBrewPlan {
        val recipe = TeaBeginnerCatalog.recipeFor(tea.category)
        val resolvedSource = resolveSource(
            preferredSource = preferredSource,
            bestBrewSession = bestBrewSession,
            codexEntry = codexEntry,
            aiQuickCard = aiQuickCard,
        )

        val needRinse = shouldIncludeRinse(
            defaultNeedRinse = recipe.needRinse,
            bestBrewSession = bestBrewSession,
        )

        val vessel: BrewVessel
        val leafGrams: Double?
        val waterTempC: Int?
        val volumeMl: Int?
        val waterTempText: String
        val dosageText: String
        val rinseSummary: String
        val tipText: String
        val steepSeconds: List<Int>

        when (resolvedSource) {
            BrewPlanSource.BEST_BREW -> {
                val best = bestBrewSession!!
                vessel = best.vessel
                leafGrams = best.leafGrams ?: vessel.defaultGrams
                waterTempC = best.waterTempC ?: defaultTempCFor(tea.category)
                volumeMl = best.volumeMl ?: vessel.defaultVolumeMl
                waterTempText = "${waterTempC}℃"
                dosageText = "${formatNum(leafGrams)}g / ${volumeMl}ml"
                rinseSummary = best.wakingState.takeIf { it.isNotBlank() }
                    ?: if (needRinse) "建议润茶 5s" else "免洗直饮"
                tipText = best.notes.takeIf { it.isNotBlank() } ?: recipe.oneLineKey
                steepSeconds = buildSecondsFromBestBrew(best, tea.category, recipe.firstSteepSec)
            }

            BrewPlanSource.CODEX -> {
                val codex = codexEntry!!
                vessel = codex.brew.vesselHint
                leafGrams = vessel.defaultGrams
                waterTempC = codex.brew.tempC ?: defaultTempCFor(tea.category)
                volumeMl = vessel.defaultVolumeMl
                waterTempText = codex.brew.tempText.ifBlank { "${waterTempC}℃" }
                dosageText = codex.brew.dosage.ifBlank { "${formatNum(leafGrams)}g / ${volumeMl}ml" }
                rinseSummary = if (needRinse) "建议润茶 5s" else "免洗直饮"
                tipText = codex.guide.brew.ifBlank { recipe.oneLineKey }
                val firstSec = parseFirstSteepSec(codex.brew.firstSteepText, recipe.firstSteepSec)
                steepSeconds = buildProgressiveSeconds(firstSec, tea.category)
            }

            BrewPlanSource.AI_CARD -> {
                val card = aiQuickCard!!
                vessel = card.vesselHint
                leafGrams = card.leafGrams ?: vessel.defaultGrams
                waterTempC = card.waterTempC ?: defaultTempCFor(tea.category)
                volumeMl = vessel.defaultVolumeMl
                waterTempText = card.tempText.ifBlank { "${waterTempC}℃" }
                dosageText = card.dosageText.ifBlank { "${formatNum(leafGrams)}g / ${volumeMl}ml" }
                rinseSummary = if (needRinse) "建议润茶 5s" else "免洗直饮"
                tipText = card.brewTip.ifBlank { recipe.oneLineKey }
                val firstSec = parseFirstSteepSec(card.firstSteepText, recipe.firstSteepSec)
                steepSeconds = buildProgressiveSeconds(firstSec, tea.category)
            }

            BrewPlanSource.CATEGORY_DEFAULT, BrewPlanSource.BEGINNER_PRESET -> {
                vessel = BrewVessel.GAIWAN
                leafGrams = defaultGramsFor(tea.category)
                waterTempC = defaultTempCFor(tea.category)
                volumeMl = vessel.defaultVolumeMl
                waterTempText = recipe.waterTempC
                dosageText = recipe.gongfuDosage
                rinseSummary = if (needRinse) "建议润茶 5s" else "免洗直饮"
                tipText = recipe.oneLineKey
                steepSeconds = buildProgressiveSeconds(recipe.firstSteepSec, tea.category)
            }
        }

        val steps = buildStepItems(needRinse = needRinse, steepSeconds = steepSeconds)
        return TeaBrewPlan(
            teaId = tea.teaId,
            teaName = tea.name,
            category = tea.category,
            source = resolvedSource,
            vessel = vessel,
            leafGrams = leafGrams,
            waterTempC = waterTempC,
            volumeMl = volumeMl,
            waterTempText = waterTempText,
            dosageText = dosageText,
            rinseSummary = rinseSummary,
            tipText = tipText,
            steps = steps,
        )
    }

    /** 将新手泡茶指南带入的参数快照转化为统一泡茶台方案。 */
    fun fromBeginnerPreset(
        categoryLabel: String,
        pathLabel: String,
        targetSec: Int,
        waterTempText: String,
        dosageText: String,
        rinseSummary: String,
    ): TeaBrewPlan {
        val category = TeaCategory.entries.firstOrNull { it.label == categoryLabel }
        val needRinse = rinseSummary.contains("润") || rinseSummary.contains("洗")
        val firstSec = targetSec.coerceIn(3, 3600)
        val steepSeconds = buildProgressiveSeconds(firstSec, category ?: TeaCategory.OOLONG)
        return TeaBrewPlan(
            teaId = null,
            teaName = "$categoryLabel · $pathLabel",
            category = category,
            source = BrewPlanSource.BEGINNER_PRESET,
            vessel = if (pathLabel.contains("懒人")) BrewVessel.MUG else BrewVessel.GAIWAN,
            leafGrams = category?.let(::defaultGramsFor),
            waterTempC = category?.let(::defaultTempCFor),
            volumeMl = if (pathLabel.contains("懒人")) BrewVessel.MUG.defaultVolumeMl else BrewVessel.GAIWAN.defaultVolumeMl,
            waterTempText = waterTempText,
            dosageText = dosageText,
            rinseSummary = rinseSummary,
            tipText = "$categoryLabel $pathLabel 新手参数",
            steps = buildStepItems(needRinse = needRinse, steepSeconds = steepSeconds),
        )
    }

    /** 将茶桌实际记录的各泡秒数整理为评茶页可保存的 `SteepCurveRecord`（过滤润茶步骤）。 */
    fun buildSteepCurve(
        steps: List<BrewStepItem>,
        recordedSeconds: Map<Int, Int>,
    ): SteepCurveRecord {
        if (recordedSeconds.isEmpty()) return SteepCurveRecord()

        val recordedBrewPairs = steps
            .filter { !it.isRinse }
            .mapNotNull { step -> recordedSeconds[step.index]?.let { sec -> step.index to sec } }
            .toMutableList()

        // 兜底纳入动态追加的第 9+ 泡
        val knownIndices = steps.mapTo(HashSet()) { it.index }
        recordedSeconds.entries
            .filter { it.key !in knownIndices && it.key > 0 }
            .sortedBy { it.key }
            .forEach { recordedBrewPairs.add(it.key to it.value) }

        if (recordedBrewPairs.isEmpty()) return SteepCurveRecord()

        val early = recordedBrewPairs.filter { it.first in 1..3 }.joinToString(" / ") { "${it.second}s" }
        val mid = recordedBrewPairs.filter { it.first in 4..6 }.joinToString(" / ") { "${it.second}s" }
        val late = recordedBrewPairs.filter { it.first >= 7 }.joinToString(" / ") { "${it.second}s" }

        return SteepCurveRecord(
            earlySeconds = early,
            midSeconds = mid,
            lateSeconds = late,
        )
    }

    private fun resolveSource(
        preferredSource: BrewPlanSource?,
        bestBrewSession: TastingSession?,
        codexEntry: CodexTeaEntry?,
        aiQuickCard: TeaAiQuickCard?,
    ): BrewPlanSource {
        when (preferredSource) {
            BrewPlanSource.BEST_BREW -> if (bestBrewSession != null) return BrewPlanSource.BEST_BREW
            BrewPlanSource.CODEX -> if (codexEntry != null) return BrewPlanSource.CODEX
            BrewPlanSource.AI_CARD -> if (aiQuickCard != null) return BrewPlanSource.AI_CARD
            BrewPlanSource.CATEGORY_DEFAULT -> return BrewPlanSource.CATEGORY_DEFAULT
            BrewPlanSource.BEGINNER_PRESET, null -> Unit
        }
        return when {
            bestBrewSession != null -> BrewPlanSource.BEST_BREW
            codexEntry != null -> BrewPlanSource.CODEX
            aiQuickCard != null -> BrewPlanSource.AI_CARD
            else -> BrewPlanSource.CATEGORY_DEFAULT
        }
    }

    private fun shouldIncludeRinse(
        defaultNeedRinse: Boolean,
        bestBrewSession: TastingSession?,
    ): Boolean {
        val waking = bestBrewSession?.wakingState.orEmpty()
        if (waking.contains("免洗") || waking.contains("不洗")) return false
        if (waking.contains("润") || waking.contains("洗")) return true
        return defaultNeedRinse
    }

    private fun buildStepItems(
        needRinse: Boolean,
        steepSeconds: List<Int>,
    ): List<BrewStepItem> = buildList {
        if (needRinse) {
            add(
                BrewStepItem(
                    index = 0,
                    label = "润茶",
                    isRinse = true,
                    defaultSeconds = RINSE_DEFAULT_SEC,
                ),
            )
        }
        steepSeconds.forEachIndexed { idx, sec ->
            val steepNum = idx + 1
            add(
                BrewStepItem(
                    index = steepNum,
                    label = "第 $steepNum 泡",
                    isRinse = false,
                    defaultSeconds = sec.coerceIn(1, 3600),
                ),
            )
        }
    }

    private fun buildSecondsFromBestBrew(
        best: TastingSession,
        category: TeaCategory,
        fallbackFirstSec: Int,
    ): List<Int> {
        val curve = best.steepCurve
        if (curve.isBlank) {
            return buildProgressiveSeconds(fallbackFirstSec, category)
        }
        val deltas = deltasFor(category)
        val early = fillSegment(curve.earlySeconds, targetSize = 3, baseStart = fallbackFirstSec, deltas = deltas.subList(0, 3))
        val midBase = (early.lastOrNull() ?: fallbackFirstSec) + deltas[3]
        val mid = fillSegment(curve.midSeconds, targetSize = 3, baseStart = midBase, deltas = deltas.subList(3, 6))
        val lateBase = (mid.lastOrNull() ?: midBase) + deltas[6]
        val late = fillSegment(curve.lateSeconds, targetSize = 2, baseStart = lateBase, deltas = deltas.subList(6, 8))
        return (early + mid + late).take(DEFAULT_PLANNED_STEEPS)
    }

    private fun fillSegment(
        rawText: String,
        targetSize: Int,
        baseStart: Int,
        deltas: List<Int>,
    ): List<Int> {
        val parsed = extractSecondsList(rawText)
        if (parsed.isEmpty()) {
            val out = ArrayList<Int>(targetSize)
            var cur = baseStart.coerceIn(1, 3600)
            for (i in 0 until targetSize) {
                if (i > 0) cur = (cur + deltas.getOrElse(i) { 10 }).coerceIn(1, 3600)
                out.add(cur)
            }
            return out
        }
        if (parsed.size >= targetSize) return parsed.take(targetSize)
        val out = parsed.toMutableList()
        while (out.size < targetSize) {
            val stepDelta = deltas.getOrElse(out.size) { 8 }.coerceAtLeast(3)
            out.add((out.last() + stepDelta).coerceIn(1, 3600))
        }
        return out
    }

    internal fun extractSecondsList(rawText: String): List<Int> {
        if (rawText.isBlank()) return emptyList()
        val multiplier = if (rawText.contains("分钟") || rawText.contains("分")) 60 else 1
        return Regex("""\d+""").findAll(rawText)
            .mapNotNull { m -> m.value.toIntOrNull()?.let { (it * multiplier).coerceIn(1, 3600) } }
            .toList()
    }

    internal fun parseFirstSteepSec(rawText: String?, fallbackSec: Int): Int {
        val text = rawText?.trim().orEmpty()
        if (text.isEmpty()) return fallbackSec
        if (text.contains("即冲即出") || text.contains("秒出") || text.contains("快出")) {
            val explicit = Regex("""\d+""").find(text)?.value?.toIntOrNull()
            return explicit?.coerceIn(3, 600) ?: 5
        }
        val nums = Regex("""\d+""").findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return fallbackSec
        val baseVal = if (nums.size >= 2 && (text.contains("-") || text.contains("–") || text.contains("~") || text.contains("至"))) {
            ((nums[0] + nums[1]) / 2.0).roundToInt()
        } else {
            nums[0]
        }
        val seconds = if (text.contains("分钟") || text.contains("分")) baseVal * 60 else baseVal
        return seconds.coerceIn(3, 3600)
    }

    private fun buildProgressiveSeconds(firstSec: Int, category: TeaCategory): List<Int> {
        val deltas = deltasFor(category)
        val out = ArrayList<Int>(DEFAULT_PLANNED_STEEPS)
        var current = firstSec.coerceIn(3, 3600)
        for (i in 0 until DEFAULT_PLANNED_STEEPS) {
            if (i > 0) {
                current = (current + deltas[i]).coerceIn(3, 3600)
            }
            out.add(current)
        }
        return out
    }

    private fun deltasFor(category: TeaCategory): List<Int> = when (category) {
        TeaCategory.GREEN, TeaCategory.YELLOW -> listOf(0, 5, 5, 10, 10, 15, 15, 20)
        TeaCategory.OOLONG, TeaCategory.PUERH, TeaCategory.DARK -> listOf(0, 3, 5, 5, 8, 10, 12, 15)
        TeaCategory.WHITE, TeaCategory.BLACK -> listOf(0, 5, 5, 8, 10, 12, 15, 15)
    }

    private fun defaultTempCFor(category: TeaCategory): Int = when (category) {
        TeaCategory.GREEN -> 85
        TeaCategory.YELLOW -> 88
        TeaCategory.WHITE -> 92
        TeaCategory.BLACK -> 92
        TeaCategory.OOLONG, TeaCategory.DARK, TeaCategory.PUERH -> 100
    }

    private fun defaultGramsFor(category: TeaCategory): Double = when (category) {
        TeaCategory.GREEN, TeaCategory.YELLOW -> 3.5
        TeaCategory.WHITE, TeaCategory.BLACK -> 4.5
        TeaCategory.OOLONG, TeaCategory.DARK, TeaCategory.PUERH -> 7.0
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)
}
