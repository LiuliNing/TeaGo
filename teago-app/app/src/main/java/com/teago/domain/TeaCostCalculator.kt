package com.teago.domain

/**
 * 茶叶购入成本换算工具：安全计算元/克与单泡成本（默认按 5g/泡 估算）。
 */
object TeaCostCalculator {
    const val DEFAULT_BREW_GRAMS = 5.0

    fun calculate(
        purchasePrice: Double?,
        netWeightG: Double?,
        gramsPerBrew: Double = DEFAULT_BREW_GRAMS,
    ): TeaCostSummary? {
        if (purchasePrice == null || netWeightG == null) return null
        if (!purchasePrice.isFinite() || !netWeightG.isFinite()) return null
        if (purchasePrice < 0.0 || netWeightG <= 0.0 || gramsPerBrew <= 0.0) return null
        val perGram = purchasePrice / netWeightG
        val perBrew = perGram * gramsPerBrew
        return TeaCostSummary(pricePerGram = perGram, pricePerBrew = perBrew)
    }
}
