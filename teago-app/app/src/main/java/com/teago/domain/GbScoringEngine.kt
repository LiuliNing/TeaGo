package com.teago.domain

import kotlin.math.roundToInt

/**
 * 国标 GB/T 23776-2018《茶叶感官审评方法》五项因子加权计分引擎。
 *
 * 约束：
 * - 乌龙茶权重：外形 20% / 汤色 10% / 香气 30% / 滋味 30% / 叶底 10%；
 * - 绿/白/黄/红/黑茶权重：外形 25% / 汤色 10% / 香气 25% / 滋味 30% / 叶底 10%；
 * - 严格保留 1 位小数，不得与个人喜爱分混算。
 */
object GbScoringEngine {

    private val defaultWeights = GbCategoryWeights(
        shapePct = 25,
        liquorColorPct = 10,
        aromaPct = 25,
        tastePct = 30,
        infusedLeafPct = 10,
    )

    private val oolongWeights = GbCategoryWeights(
        shapePct = 20,
        liquorColorPct = 10,
        aromaPct = 30,
        tastePct = 30,
        infusedLeafPct = 10,
    )

    /** 获取指定茶类的五项因子权数分配。 */
    fun weightsFor(category: TeaCategory): GbCategoryWeights =
        if (category == TeaCategory.OOLONG) oolongWeights else defaultWeights

    /** 按茶类权数计算国标加权总分（四舍五入保留 1 位小数）。 */
    fun calculateWeightedScore(category: TeaCategory, scores: GbFactorScores): Double {
        val w = weightsFor(category)
        val raw = (
            scores.shape.coerceIn(0, 100) * w.shapePct +
                scores.liquorColor.coerceIn(0, 100) * w.liquorColorPct +
                scores.aroma.coerceIn(0, 100) * w.aromaPct +
                scores.taste.coerceIn(0, 100) * w.tastePct +
                scores.infusedLeaf.coerceIn(0, 100) * w.infusedLeafPct
            ) / 100.0
        return (raw * 10.0).roundToInt() / 10.0
    }
}
