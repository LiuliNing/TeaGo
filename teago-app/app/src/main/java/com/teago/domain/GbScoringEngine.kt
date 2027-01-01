package com.teago.domain

import kotlin.math.roundToInt

/**
 * GB/T 23776-2018 表 4 茶叶品质审评因子评分系数（全 11 类茶审评形态）。
 *
 * 约束：
 * - 各形态五项因子权数之和严格等于 100%；
 * - 粉茶叶底不参与审评（权重 0%）；
 * - 严格保留 1 位小数，不得与个人喜爱分混算。
 */
enum class GbEvalProfile(
    val label: String,
    val shapePct: Int,
    val liquorColorPct: Int,
    val aromaPct: Int,
    val tastePct: Int,
    val infusedLeafPct: Int,
) {
    GREEN("绿茶", 25, 10, 25, 30, 10),
    BLACK_CONGOU("工夫/小种红茶", 25, 10, 25, 30, 10),
    BLACK_BROKEN("红碎茶", 20, 10, 30, 30, 10),
    OOLONG("乌龙茶", 20, 5, 30, 35, 10),
    DARK_LOOSE("黑茶(散茶)", 20, 15, 25, 30, 10),
    COMPRESSED("紧压茶", 20, 10, 30, 35, 5),
    WHITE("白茶", 25, 10, 25, 30, 10),
    YELLOW("黄茶", 25, 10, 25, 30, 10),
    SCENTED("花茶", 20, 5, 35, 30, 10),
    TEABAG("袋泡茶", 10, 20, 30, 30, 10),
    POWDER("粉茶", 10, 20, 35, 35, 0);

    companion object {
        fun fromCode(code: String?): GbEvalProfile? =
            if (code.isNullOrBlank()) null else entries.firstOrNull { it.name == code }

        /** 获取各茶叶主分类对应的默认国标审评形态（紧压普洱将由 inferProfile 进一步识别为紧压茶）。 */
        fun defaultFor(category: TeaCategory): GbEvalProfile = when (category) {
            TeaCategory.GREEN -> GREEN
            TeaCategory.WHITE -> WHITE
            TeaCategory.YELLOW -> YELLOW
            TeaCategory.OOLONG -> OOLONG
            TeaCategory.BLACK -> BLACK_CONGOU
            TeaCategory.DARK -> DARK_LOOSE
            TeaCategory.PUERH -> DARK_LOOSE
        }
    }
}

/**
 * 国标 GB/T 23776-2018《茶叶感官审评方法》五项因子加权计分引擎。
 *
 * 约束：
 * - 严格按 GB/T 23776-2018 表 4 执行 11 类茶权数配比（含乌龙茶 20/5/30/35/10、黑茶散茶 20/15/25/30/10、紧压茶 20/10/30/35/5、花茶 20/5/35/30/10 等）；
 * - 严格保留 1 位小数，不得与个人喜爱分混算。
 */
object GbScoringEngine {

    /** 获取指定国标审评形态的五项因子权数分配。 */
    fun weightsFor(profile: GbEvalProfile): GbCategoryWeights = GbCategoryWeights(
        shapePct = profile.shapePct,
        liquorColorPct = profile.liquorColorPct,
        aromaPct = profile.aromaPct,
        tastePct = profile.tastePct,
        infusedLeafPct = profile.infusedLeafPct,
    )

    /** 获取指定基本茶类的默认五项因子权数分配。 */
    fun weightsFor(category: TeaCategory): GbCategoryWeights =
        weightsFor(GbEvalProfile.defaultFor(category))

    /** 按国标审评形态权数计算加权总分（四舍五入保留 1 位小数）。 */
    fun calculateWeightedScore(profile: GbEvalProfile, scores: GbFactorScores): Double {
        val w = weightsFor(profile)
        val raw = (
            scores.shape.coerceIn(0, 100) * w.shapePct +
                scores.liquorColor.coerceIn(0, 100) * w.liquorColorPct +
                scores.aroma.coerceIn(0, 100) * w.aromaPct +
                scores.taste.coerceIn(0, 100) * w.tastePct +
                scores.infusedLeaf.coerceIn(0, 100) * w.infusedLeafPct
            ) / 100.0
        return (raw * 10.0).roundToInt() / 10.0
    }

    /** 按基本茶类默认权数计算国标加权总分（四舍五入保留 1 位小数）。 */
    fun calculateWeightedScore(category: TeaCategory, scores: GbFactorScores): Double =
        calculateWeightedScore(GbEvalProfile.defaultFor(category), scores)

    /** 根据茶品分类、名称及图鉴归属智能推断最贴合的国标审评形态。 */
    fun inferProfile(
        category: TeaCategory,
        teaName: String,
        codexGroup: String = "",
        codexSubCategory: String = "",
    ): GbEvalProfile {
        val combined = "$teaName $codexGroup $codexSubCategory"
        return when {
            combined.contains("袋泡") || combined.contains("茶包") -> GbEvalProfile.TEABAG
            combined.contains("抹茶") || combined.contains("茶粉") || combined.contains("粉茶") -> GbEvalProfile.POWDER
            codexGroup == "花茶" || listOf("花茶", "茉莉", "桂花", "白兰", "珠兰", "玫瑰").any { combined.contains(it) } ->
                GbEvalProfile.SCENTED
            listOf("紧压", "饼", "砖", "沱", "千两", "茯砖", "青砖", "龙珠", "青柑", "陈皮普洱", "茶化石", "碎银子")
                .any { combined.contains(it) } -> GbEvalProfile.COMPRESSED
            listOf("红碎", "碎茶", "CTC").any { combined.contains(it, ignoreCase = true) } ->
                GbEvalProfile.BLACK_BROKEN
            else -> GbEvalProfile.defaultFor(category)
        }
    }

    /** 根据 GB/T 23776-2018 附录 B 百分制分档返回对应级别标签（甲/乙/丙/欠佳）。 */
    fun gradeTierFor(score: Int): String = when {
        score >= 90 -> "甲"
        score >= 80 -> "乙"
        score >= 70 -> "丙"
        else -> "欠佳"
    }
}
