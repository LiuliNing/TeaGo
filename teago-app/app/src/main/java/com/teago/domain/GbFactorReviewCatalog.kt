package com.teago.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * 国标 GB/T 23776-2018 五项感官审评因子键名枚举。
 */
enum class GbFactorKey(val label: String, val jsonKey: String) {
    SHAPE("外形", "shape"),
    LIQUOR_COLOR("汤色", "liquorColor"),
    AROMA("香气", "aroma"),
    TASTE("滋味", "taste"),
    INFUSED_LEAF("叶底", "infusedLeaf");

    fun weightFor(profile: GbEvalProfile): Int = when (this) {
        SHAPE -> profile.shapePct
        LIQUOR_COLOR -> profile.liquorColorPct
        AROMA -> profile.aromaPct
        TASTE -> profile.tastePct
        INFUSED_LEAF -> profile.infusedLeafPct
    }
}

/**
 * GB/T 23776-2018 附录 B 品质分档基线。
 */
enum class GbQualityTier(
    val label: String,
    val baseScore: Int,
    val rangeLabel: String,
) {
    GRADE_A("甲", 92, "90~99"),
    GRADE_B("乙", 84, "80~89"),
    GRADE_C("丙", 74, "70~79"),
    BELOW("欠佳", 64, "60~69");

    companion object {
        fun fromCode(code: String?): GbQualityTier? =
            if (code.isNullOrBlank()) null else entries.firstOrNull { it.name == code }

        /** 根据历史或手工百分制得分反推对应档位（用于老评测平滑回显）。 */
        fun fromScore(score: Int): GbQualityTier = when {
            score >= 90 -> GRADE_A
            score >= 80 -> GRADE_B
            score >= 70 -> GRADE_C
            else -> BELOW
        }
    }
}

/** 国标审评因子特征加分项 / 缺陷扣分项标签。 */
data class GbFactorModifierTag(
    val label: String,
    val delta: Int,
    val isPositive: Boolean,
)

/** 单因子品质分档选项（对应当前茶审评形态下的附录 B 评语）。 */
data class GbFactorTierOption(
    val tier: GbQualityTier,
    val headline: String,
    val detail: String,
)

/** 某茶类审评形态下单个因子的完整评审选项定义。 */
data class GbFactorReviewSpec(
    val factor: GbFactorKey,
    val tiers: List<GbFactorTierOption>,
    val positiveTags: List<GbFactorModifierTag>,
    val defectTags: List<GbFactorModifierTag>,
)

/** 单个国标因子的用户点选状态与微调偏移量。 */
data class GbFactorSelection(
    val tier: GbQualityTier? = null,
    val selectedTags: List<String> = emptyList(),
    val manualOffset: Int = 0,
    val summary: String = "",
) {
    val isRated: Boolean
        get() = tier != null
}

/** 五个国标审评因子的完整点选记录容器（支持 JSON 序列化与 11 类形态切换清洗）。 */
data class GbFactorSelectionMap(
    val shape: GbFactorSelection = GbFactorSelection(),
    val liquorColor: GbFactorSelection = GbFactorSelection(),
    val aroma: GbFactorSelection = GbFactorSelection(),
    val taste: GbFactorSelection = GbFactorSelection(),
    val infusedLeaf: GbFactorSelection = GbFactorSelection(),
) {
    operator fun get(factor: GbFactorKey): GbFactorSelection = when (factor) {
        GbFactorKey.SHAPE -> shape
        GbFactorKey.LIQUOR_COLOR -> liquorColor
        GbFactorKey.AROMA -> aroma
        GbFactorKey.TASTE -> taste
        GbFactorKey.INFUSED_LEAF -> infusedLeaf
    }

    fun update(
        factor: GbFactorKey,
        transform: (GbFactorSelection) -> GbFactorSelection,
    ): GbFactorSelectionMap = when (factor) {
        GbFactorKey.SHAPE -> copy(shape = transform(shape))
        GbFactorKey.LIQUOR_COLOR -> copy(liquorColor = transform(liquorColor))
        GbFactorKey.AROMA -> copy(aroma = transform(aroma))
        GbFactorKey.TASTE -> copy(taste = transform(taste))
        GbFactorKey.INFUSED_LEAF -> copy(infusedLeaf = transform(infusedLeaf))
    }

    val hasAnySelection: Boolean
        get() = GbFactorKey.entries.any { get(it).isRated || get(it).summary.isNotBlank() }

    /** 统计当前审评形态下已完成点选的因子数（粉茶跳过叶底）。 */
    fun ratedCount(profile: GbEvalProfile): Int =
        GbFactorKey.entries.count { key ->
            GbFactorReviewCatalog.isFactorEvaluated(profile, key) && get(key).isRated
        }

    /** 当前审评形态参与计分的总因子数（粉茶为 4，其余为 5）。 */
    fun evaluatedFactorCount(profile: GbEvalProfile): Int =
        GbFactorKey.entries.count { GbFactorReviewCatalog.isFactorEvaluated(profile, it) }

    /** 按指定审评形态实时计算五项因子得分（未点选因子按 84 分乙档兜底）。 */
    fun computeFactorScores(profile: GbEvalProfile): GbFactorScores = GbFactorScores(
        shape = GbFactorReviewCatalog.calculateScore(profile, GbFactorKey.SHAPE, shape),
        liquorColor = GbFactorReviewCatalog.calculateScore(profile, GbFactorKey.LIQUOR_COLOR, liquorColor),
        aroma = GbFactorReviewCatalog.calculateScore(profile, GbFactorKey.AROMA, aroma),
        taste = GbFactorReviewCatalog.calculateScore(profile, GbFactorKey.TASTE, taste),
        infusedLeaf = GbFactorReviewCatalog.calculateScore(profile, GbFactorKey.INFUSED_LEAF, infusedLeaf),
    )

    /** 写入所有已选因子的可读评语摘要，供保存入库与跨端同步直接展示。 */
    fun withResolvedSummaries(profile: GbEvalProfile): GbFactorSelectionMap {
        fun resolveOne(key: GbFactorKey, sel: GbFactorSelection): GbFactorSelection {
            if (!GbFactorReviewCatalog.isFactorEvaluated(profile, key) || sel.tier == null) {
                return sel.copy(summary = "")
            }
            return sel.copy(
                summary = GbFactorReviewCatalog.formatSelectionSummary(profile, key, sel),
            )
        }
        return GbFactorSelectionMap(
            shape = resolveOne(GbFactorKey.SHAPE, shape),
            liquorColor = resolveOne(GbFactorKey.LIQUOR_COLOR, liquorColor),
            aroma = resolveOne(GbFactorKey.AROMA, aroma),
            taste = resolveOne(GbFactorKey.TASTE, taste),
            infusedLeaf = resolveOne(GbFactorKey.INFUSED_LEAF, infusedLeaf),
        )
    }

    /** 切换国标审评形态时保留已选档位，并剔除不适用于新形态的专属特征标签。 */
    fun sanitizeForProfile(newProfile: GbEvalProfile): GbFactorSelectionMap {
        fun sanitizeOne(key: GbFactorKey, sel: GbFactorSelection): GbFactorSelection {
            if (!GbFactorReviewCatalog.isFactorEvaluated(newProfile, key)) {
                return GbFactorSelection()
            }
            val spec = GbFactorReviewCatalog.specFor(newProfile, key)
            val validLabels = (spec.positiveTags + spec.defectTags).mapTo(HashSet()) { it.label }
            val filteredTags = sel.selectedTags.filter { it in validLabels }
            val updated = sel.copy(selectedTags = filteredTags)
            return if (updated.tier != null) {
                updated.copy(summary = GbFactorReviewCatalog.formatSelectionSummary(newProfile, key, updated))
            } else {
                updated.copy(summary = "")
            }
        }
        return GbFactorSelectionMap(
            shape = sanitizeOne(GbFactorKey.SHAPE, shape),
            liquorColor = sanitizeOne(GbFactorKey.LIQUOR_COLOR, liquorColor),
            aroma = sanitizeOne(GbFactorKey.AROMA, aroma),
            taste = sanitizeOne(GbFactorKey.TASTE, taste),
            infusedLeaf = sanitizeOne(GbFactorKey.INFUSED_LEAF, infusedLeaf),
        )
    }

    /** 解析某因子的可读摘要（优先用实时格式化，兼容纯 JSON 回退）。 */
    fun resolveSummary(profile: GbEvalProfile?, factor: GbFactorKey): String {
        val sel = get(factor)
        if (profile != null && sel.tier != null) {
            return GbFactorReviewCatalog.formatSelectionSummary(profile, factor, sel)
        }
        return sel.summary
    }

    /** 序列化为紧凑 JSON（仅包含有效已选因子；全部未选时返回空串）。 */
    fun encodeJson(): String {
        if (!hasAnySelection) return ""
        val root = JSONObject()
        for (key in GbFactorKey.entries) {
            val sel = get(key)
            if (sel.tier == null && sel.summary.isBlank()) continue
            val obj = JSONObject()
            sel.tier?.let { obj.put("tier", it.name) }
            obj.put("tags", JSONArray(sel.selectedTags))
            if (sel.manualOffset != 0) obj.put("offset", sel.manualOffset)
            if (sel.summary.isNotBlank()) obj.put("summary", sel.summary)
            root.put(key.jsonKey, obj)
        }
        return if (root.length() == 0) "" else root.toString()
    }

    companion object {
        fun decodeJson(raw: String?): GbFactorSelectionMap {
            if (raw.isNullOrBlank()) return GbFactorSelectionMap()
            return runCatching {
                val root = JSONObject(raw)
                fun readOne(key: GbFactorKey): GbFactorSelection {
                    val obj = root.optJSONObject(key.jsonKey) ?: return GbFactorSelection()
                    val tier = GbQualityTier.fromCode(obj.optString("tier"))
                    val tagsArr = obj.optJSONArray("tags")
                    val tags = if (tagsArr == null) {
                        emptyList()
                    } else {
                        buildList(tagsArr.length()) {
                            for (i in 0 until tagsArr.length()) {
                                val s = tagsArr.optString(i).trim()
                                if (s.isNotEmpty()) add(s)
                            }
                        }
                    }
                    val offset = obj.optInt("offset", 0)
                    val summary = obj.optString("summary").trim()
                    return GbFactorSelection(
                        tier = tier,
                        selectedTags = tags,
                        manualOffset = offset,
                        summary = summary,
                    )
                }
                GbFactorSelectionMap(
                    shape = readOne(GbFactorKey.SHAPE),
                    liquorColor = readOne(GbFactorKey.LIQUOR_COLOR),
                    aroma = readOne(GbFactorKey.AROMA),
                    taste = readOne(GbFactorKey.TASTE),
                    infusedLeaf = readOne(GbFactorKey.INFUSED_LEAF),
                )
            }.getOrDefault(GbFactorSelectionMap())
        }

        /** 为未存储选择项的历史老评测反推档位与偏移量，确保编辑打开时原始分数零漂移。 */
        fun fromLegacyScores(scores: GbFactorScores, profile: GbEvalProfile): GbFactorSelectionMap {
            fun fromScore(key: GbFactorKey, score: Int): GbFactorSelection {
                if (!GbFactorReviewCatalog.isFactorEvaluated(profile, key)) return GbFactorSelection()
                val clamped = score.coerceIn(60, 100)
                val tier = GbQualityTier.fromScore(clamped)
                return GbFactorSelection(
                    tier = tier,
                    selectedTags = emptyList(),
                    manualOffset = clamped - tier.baseScore,
                )
            }
            return GbFactorSelectionMap(
                shape = fromScore(GbFactorKey.SHAPE, scores.shape),
                liquorColor = fromScore(GbFactorKey.LIQUOR_COLOR, scores.liquorColor),
                aroma = fromScore(GbFactorKey.AROMA, scores.aroma),
                taste = fromScore(GbFactorKey.TASTE, scores.taste),
                infusedLeaf = fromScore(GbFactorKey.INFUSED_LEAF, scores.infusedLeaf),
            )
        }
    }
}

/**
 * GB/T 23776-2018 附录 B 全 11 类国标审评形态评审选项词库与自动计分器：
 * - 支持「4 档品质基线（甲 92 / 乙 84 / 丙 74 / 欠佳 64）+ 正向亮点加分 / 缺陷扣分 + 微调偏移量」；
 * - 因子得分严格钳位在 60..100，未点选因子默认按 84 分兜底；
 * - 粉茶（`POWDER`）叶底权重 0%，不参与点选审评。
 */
object GbFactorReviewCatalog {

    const val DEFAULT_FALLBACK_SCORE = 84

    fun isFactorEvaluated(profile: GbEvalProfile, factor: GbFactorKey): Boolean =
        !(profile == GbEvalProfile.POWDER && factor == GbFactorKey.INFUSED_LEAF)

    fun specFor(profile: GbEvalProfile, factor: GbFactorKey): GbFactorReviewSpec =
        specsByProfile[profile]?.get(factor) ?: fallbackSpecFor(factor)

    fun calculateScore(
        profile: GbEvalProfile,
        factor: GbFactorKey,
        selection: GbFactorSelection,
    ): Int {
        if (!isFactorEvaluated(profile, factor)) return DEFAULT_FALLBACK_SCORE
        val tier = selection.tier ?: return DEFAULT_FALLBACK_SCORE
        val spec = specFor(profile, factor)
        val deltaMap = (spec.positiveTags + spec.defectTags).associate { it.label to it.delta }
        val tagDelta = selection.selectedTags.sumOf { deltaMap[it] ?: 0 }
        return (tier.baseScore + tagDelta + selection.manualOffset).coerceIn(60, 100)
    }

    fun formatSelectionSummary(
        profile: GbEvalProfile,
        factor: GbFactorKey,
        selection: GbFactorSelection,
    ): String {
        val tier = selection.tier ?: return ""
        val spec = specFor(profile, factor)
        val headline = spec.tiers.firstOrNull { it.tier == tier }?.headline.orEmpty()
        val tagsPart = selection.selectedTags
            .takeIf { it.isNotEmpty() }
            ?.joinToString("、")
            ?.let { "（$it）" }
            .orEmpty()
        return if (headline.isNotBlank()) {
            "${tier.label} · $headline$tagsPart"
        } else {
            "${tier.label}档$tagsPart"
        }
    }

    private fun pos(label: String, delta: Int) = GbFactorModifierTag(label, delta, isPositive = true)
    private fun neg(label: String, delta: Int) = GbFactorModifierTag(label, delta, isPositive = false)

    private fun t(tier: GbQualityTier, headline: String, detail: String) =
        GbFactorTierOption(tier, headline, detail)

    private fun spec(
        factor: GbFactorKey,
        a: Pair<String, String>,
        b: Pair<String, String>,
        c: Pair<String, String>,
        d: Pair<String, String>,
        positives: List<GbFactorModifierTag>,
        defects: List<GbFactorModifierTag>,
    ) = factor to GbFactorReviewSpec(
        factor = factor,
        tiers = listOf(
            t(GbQualityTier.GRADE_A, a.first, a.second),
            t(GbQualityTier.GRADE_B, b.first, b.second),
            t(GbQualityTier.GRADE_C, c.first, c.second),
            t(GbQualityTier.BELOW, d.first, d.second),
        ),
        positiveTags = positives,
        defectTags = defects,
    )

    private fun fallbackSpecFor(factor: GbFactorKey): GbFactorReviewSpec = GbFactorReviewSpec(
        factor = factor,
        tiers = listOf(
            t(GbQualityTier.GRADE_A, "符合甲档标准", "表现优异，特征突出"),
            t(GbQualityTier.GRADE_B, "符合乙档标准", "整体尚佳，无明显瑕疵"),
            t(GbQualityTier.GRADE_C, "符合丙档标准", "品质一般，存在一定不足"),
            t(GbQualityTier.BELOW, "明显缺陷欠佳", "特征偏差或存在异杂缺陷"),
        ),
        positiveTags = emptyList(),
        defectTags = emptyList(),
    )

    private val specsByProfile: Map<GbEvalProfile, Map<GbFactorKey, GbFactorReviewSpec>> = mapOf(
        GbEvalProfile.GREEN to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "嫩绿匀整·造型鲜明" to "单芽至一芽二叶初展，造型特色鲜明，嫩绿/翠绿油润、匀整净度好",
                "较嫩尚匀·墨绿油润" to "嫩度较好，造型较有特色，墨绿或黄绿较油润、尚匀整",
                "嫩度稍低·色泽偏暗" to "造型不明显，略粗或带梗片，暗褐/陈灰、欠匀净",
                "粗老松散·杂物明显" to "老叶梗片多，色泽枯暗花杂，碎末超标",
                listOf(pos("白毫显露", 3), pos("芽叶肥壮", 3), pos("净度极佳", 2)),
                listOf(neg("碎末偏多", -3), neg("带老梗黄片", -3), neg("色泽枯暗", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "嫩绿清澈明亮" to "嫩绿或翠绿清澈明亮，通透无悬浮",
                "尚绿或黄绿明亮" to "绿中微黄或黄绿尚明亮，较清澈",
                "深黄或黄绿欠亮" to "汤色偏深黄或黄绿欠亮，略显混浊",
                "暗浊发红或沉淀" to "汤色褐暗、浑浊不清或泛红",
                listOf(pos("清澈通透", 3), pos("带毫浑亮", 2), pos("绿亮鲜活", 2)),
                listOf(neg("略显浑浊", -3), neg("黄暗欠亮", -3), neg("泛红暗沉", -4)),
            ),
            spec(
                GbFactorKey.AROMA,
                "高爽鲜嫩·栗/花香显" to "高爽有嫩香、栗香或清幽花香，纯正持久",
                "清香尚高·轻微火工" to "清香尚高爽，或微带火工香，尚纯正",
                "尚纯略带熟闷/老火" to "香气偏淡或带熟闷、老火气、轻微青气",
                "陈气闷杂或异味" to "高火焦糊、陈味、霉味或吸附异味",
                listOf(pos("兰花/毫香鲜灵", 3), pos("板栗香浓郁", 3), pos("杯底留香持久", 2)),
                listOf(neg("青草气未褪", -3), neg("老火闷气", -3), neg("杂异气味", -5)),
            ),
            spec(
                GbFactorKey.TASTE,
                "甘鲜醇爽·回甘明显" to "甘鲜或鲜醇，醇厚鲜爽、饱满顺滑",
                "清爽尚醇·略有涩感" to "清爽尚醇厚，入口顺畅但鲜度与厚度稍逊",
                "尚醇但偏涩或青涩" to "滋味偏淡薄，或浓涩、青涩感较明显",
                "粗涩寡淡或杂苦" to "苦涩难化、水味重或带焦糊杂味",
                listOf(pos("鲜甜回甘快", 3), pos("汤感稠厚顺滑", 3), pos("生津持久", 2)),
                listOf(neg("涩感明显", -3), neg("略偏青苦", -3), neg("水味寡淡", -4)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "嫩匀多芽·嫩绿明亮" to "芽叶肥嫩成朵，多芽头，嫩绿明亮且匀齐",
                "嫩匀有芽·绿亮尚齐" to "尚柔软有芽，绿亮尚匀齐，偶有单片",
                "尚嫩偏黄·欠匀齐" to "黄绿或暗绿，欠匀齐，略显硬薄",
                "暗褐粗硬·花杂破损" to "红梗红叶多、枯暗粗硬或烂叶碎杂",
                listOf(pos("朵朵成花", 3), pos("肥厚弹性好", 2), pos("色泽鲜亮", 2)),
                listOf(neg("红变/烫熟叶", -3), neg("硬薄欠匀", -3), neg("夹杂老梗", -4)),
            ),
        ),
        GbEvalProfile.BLACK_CONGOU to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "紧结显毫·乌润匀净" to "细紧或紧结壮结，露锋苗，乌黑油润或棕褐显金毫，匀整净度好",
                "较细紧·较乌润尚匀" to "条索较紧实乌润，锋苗尚可，匀整净度较好",
                "紧实尚乌·匀净一般" to "条索偏松粗或略短碎，尚乌润，含少量梗朴",
                "松泡枯暗·碎杂多" to "条索松泡枯褐，色泽花杂，梗碎偏多",
                listOf(pos("金毫满披", 3), pos("锋苗秀挺", 3), pos("乌油发亮", 2)),
                listOf(neg("碎茶偏多", -3), neg("色泽枯褐", -3), neg("夹杂茶梗", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "红艳明亮·金圈显" to "橙红或红艳明亮，透亮如琥珀，杯缘金圈明显",
                "红尚明亮·较通透" to "汤色红尚亮，明亮度与浓艳度略逊",
                "尚红欠亮·偏暗橙" to "汤色偏暗红或橙黄欠亮，略浑浊",
                "褐暗浑浊·冷后混" to "红暗浑浊无光，呈酱油色或明显冷后浑",
                listOf(pos("金圈闪烁", 3), pos("红艳通透", 3)),
                listOf(neg("略显暗浑", -3), neg("浅淡欠艳", -3), neg("褐浊失亮", -4)),
            ),
            spec(
                GbFactorKey.AROMA,
                "鲜甜高扬·花果/蜜香" to "嫩香、嫩甜香、蜜香或馥郁花果香（小种具纯正松烟桂圆香）",
                "香气高·甜香纯正" to "香气较高且纯正，带甜香或焦糖香",
                "尚纯·香气偏平" to "纯正但鲜度与高扬度一般，略带粗老气",
                "发酵不当或杂异气" to "青草气、酸馊气、闷浊或焦糊杂味",
                listOf(pos("花果蜜香馥郁", 3), pos("松烟桂圆纯正", 3), pos("热温冷皆香", 2)),
                listOf(neg("略带酸闷", -3), neg("微带青气", -3), neg("高火焦味", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "鲜醇甘厚·醇滑爽口" to "鲜醇甘厚或醇厚鲜爽，入口绵滑甜润无杂",
                "醇厚顺滑·鲜度略逊" to "滋味醇厚尚顺滑，甜感尚可但鲜爽度稍弱",
                "尚醇偏平·略涩" to "滋味尚醇或偏淡薄，回味略涩",
                "酸涩寡淡或粗硬" to "浓涩不化、发酸、水味明显或有杂味",
                listOf(pos("薯蜜甜润", 3), pos("醇滑无涩", 3), pos("回甘生津强", 2)),
                listOf(neg("略显酸味", -3), neg("收敛微涩", -3), neg("淡薄水味", -4)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "细嫩多芽·红匀明亮" to "细嫩多芽或肥软有芽，红艳明亮且均匀",
                "嫩软有芽·红尚亮" to "叶质较柔软略有芽，红尚亮、偶有暗边",
                "尚嫩多筋·红欠亮" to "略硬带筋梗，红暗或乌条较多、欠匀齐",
                "花杂乌暗·粗老破烂" to "花青斑驳、暗黑僵硬或碎烂严重",
                listOf(pos("古铜红亮", 3), pos("肥软弹性佳", 2)),
                listOf(neg("夹杂花青", -3), neg("偏暗发乌", -3), neg("硬梗破烂", -4)),
            ),
        ),
        GbEvalProfile.BLACK_BROKEN to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "颗粒匀紧·鲜活油润" to "嫩度好，锋苗显露，颗粒匀整净度好，鲜活油润",
                "颗粒尚匀·较鲜活" to "嫩度较好，颗粒尚匀整，色尚鲜活油润",
                "嫩度稍低·带细茎" to "颗粒大小欠匀，带细茎或片末，色欠鲜活",
                "粗松暗杂·片末多" to "粗松枯暗，细梗片末多，净度差",
                listOf(pos("金毫点缀", 3), pos("颗粒重实", 2)),
                listOf(neg("细茎偏多", -3), neg("大小不匀", -3), neg("色泽枯暗", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "红艳清澈·金圈显著" to "清澈红艳明亮，金圈明显，浓郁不浊",
                "红浓较亮" to "红浓较明亮，浓度尚足",
                "欠亮或略混浊" to "汤色偏暗或略浑浊，缺乏鲜亮感",
                "暗褐浑浊沉淀" to "暗褐发黑或严重浑浊无光泽",
                listOf(pos("浓艳亮丽", 3), pos("金圈挂壁", 2)),
                listOf(neg("明亮度不足", -3), neg("偏暗发乌", -4)),
            ),
            spec(
                GbFactorKey.AROMA,
                "高鲜纯正·嫩甜香" to "高爽或高鲜、纯正、带有鲜明嫩茶花果香",
                "较高爽·较高鲜" to "香气较高爽鲜纯，刺激感明快",
                "尚纯·带熟或老火" to "尚纯正但鲜度不足，略带熟气、老火或青气",
                "沉闷粗杂异味" to "陈闷、酸浊或焦糊杂味",
                listOf(pos("鲜灵扑鼻", 3), pos("甜香融汤", 2)),
                listOf(neg("略带青气", -3), neg("老火闷气", -3), neg("陈杂异味", -5)),
            ),
            spec(
                GbFactorKey.TASTE,
                "浓醇鲜爽·收敛协调" to "醇厚鲜爽或浓醇鲜爽，强而不粗、鲜浓有劲",
                "浓厚尚醇·鲜爽尚可" to "浓厚或浓烈，尚醇厚鲜爽，调饮基底稳",
                "尚醇偏涩或青涩" to "浓涩感偏重或带有青涩感，醇滑度一般",
                "苦涩粗刺或淡薄" to "粗涩刮舌、发酸或平淡无力",
                listOf(pos("浓强鲜爽", 3), pos("回味甜润", 2)),
                listOf(neg("涩感偏重", -3), neg("略带青涩", -3), neg("寡淡无力", -4)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "嫩匀红亮·芽尖多" to "嫩匀多芽尖，红艳明亮且匀齐",
                "嫩尚匀·尚明亮" to "嫩度尚可，色泽尚红亮，较匀齐",
                "尚嫩尚亮·欠匀齐" to "欠匀齐，略夹杂暗片或粗粒",
                "暗褐花杂" to "乌暗发黑、花杂不匀",
                listOf(pos("红亮鲜活", 3), pos("均匀肥软", 2)),
                listOf(neg("花杂偏暗", -3), neg("粗梗碎杂", -4)),
            ),
        ),
        GbEvalProfile.OOLONG to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "重实紧结·品种特征显" to "重实紧结（条形壮结/半球匀紧），品种与地域特征明显，色泽油润，匀整净度好",
                "较重实·特征尚明" to "较重实较壮结，有品种或地域特征，色尚润较匀整",
                "尚紧实·带黄片欠匀" to "尚紧实壮实，带黄片、黄头或茶梗，色欠润欠匀整",
                "松泡粗杂·枯暗碎多" to "粗松轻飘，碎末茶梗多，色泽枯暗",
                listOf(pos("砂绿/青褐油润", 3), pos("蜻蜓头/紧结重实", 3), pos("净度极高", 2)),
                listOf(neg("黄片茶梗偏多", -3), neg("松散轻飘", -3), neg("色泽枯暗", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "金黄至橙红·清澈明亮" to "依焙火与品种呈蜜黄、金黄至橙红，清澈油亮",
                "色度相符·较明亮" to "汤色符合工艺要求，较明亮无明显浊感",
                "欠亮或略显浑浊" to "汤色偏暗淡或茶毫沉淀较多、欠亮",
                "褐暗混浊" to "深暗浑浊、毫无透亮感",
                listOf(pos("油润金亮", 3), pos("清澈透底", 2)),
                listOf(neg("略显浑浊", -3), neg("偏暗欠亮", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "品种花果香·浓郁优雅" to "品种及地域特征明显，兰花/栀子/果香浓郁，优雅纯正且落水生香",
                "特征尚明·花香尚纯" to "特征尚明显，有花香或焙火香，但浓郁度或纯正度稍逊",
                "香偏弱·略粗或老火" to "花果香不明显，略带粗青气或老火焦气",
                "高火焦糊或闷杂" to "焦火味、青臭味、返青闷气或异杂味",
                listOf(pos("兰花/果香高扬", 3), pos("岩韵/山场气显", 3), pos("冷杯留香持久", 2)),
                listOf(neg("微有火燥气", -3), neg("青气未消", -3), neg("返青闷杂", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "浓厚甘醇·顺滑有韵" to "浓厚甘醇或醇厚滑爽，水路细腻，岩韵/观音韵或蜜韵显著",
                "浓醇较爽·顺滑尚可" to "浓醇较爽口，尚醇厚滑爽，回味尚佳",
                "浓尚醇·略带粗糙" to "滋味尚醇或偏薄，略带粗糙感、微涩或火燥",
                "苦涩粗硬或寡淡" to "锁喉燥苦、青涩刺舌或水薄无味",
                listOf(pos("汤感稠厚活滑", 3), pos("回甘生津快", 3), pos("喉韵清凉明显", 3)),
                listOf(neg("微涩或锁喉", -3), neg("火燥略苦", -3), neg("水薄韵浅", -4)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "肥厚软亮·做青极佳" to "叶质肥厚软亮，绿叶红镶边或柔软匀亮，做青发酵精准",
                "较软亮·做青较好" to "叶质较软亮，做青尚好，匀度中等",
                "稍硬暗·做青一般" to "叶质偏硬薄或乌暗，红边不匀，做青一般",
                "僵硬花黑·焦边烂叶" to "焦红死黑、硬脆碎烂或严重走水不均",
                listOf(pos("绿叶红边明显", 3), pos("软亮肥厚有弹性", 3)),
                listOf(neg("青暗偏硬", -3), neg("红边不匀", -3), neg("焦边碎烂", -4)),
            ),
        ),
        GbEvalProfile.DARK_LOOSE to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "肥硕壮结·油润匀净" to "肥硕或壮结、或显毫，乌润/褐润且匀整净度好",
                "尚壮结·尚匀润" to "尚壮结或较紧结，带毫或尚匀润",
                "粗实或紧实·尚匀净" to "较粗实或带梗叶，色尚润、净度一般",
                "松散枯暗·杂物多" to "粗老松散、枯灰花杂、梗末杂物多",
                listOf(pos("金毫/棕毫显", 3), pos("油润有光泽", 2), pos("净度佳", 2)),
                listOf(neg("老梗偏多", -3), neg("色泽枯灰", -3), neg("夹杂碎片", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "红浓/橙红·透亮有光" to "依后发酵程度呈红浓、橙红或橙黄，清澈明亮",
                "红浓/橙黄·尚明亮" to "色度达标，尚明亮无显著浑浊",
                "红暗或深黄欠亮" to "红浓偏暗、或黄绿欠亮、微有浑浊",
                "黑浊泥汤或沉渣多" to "浑浊发黑、呈泥汤状或悬浮沉淀严重",
                listOf(pos("红浓透亮", 3), pos("油润琥珀光", 2)),
                listOf(neg("略显浑浊", -3), neg("偏暗失亮", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "纯正高爽·陈/菌/松香显" to "香气纯正高爽无杂气，陈香、菌花香、药香或松烟香纯正",
                "较高尚纯·无杂味" to "香气较高且尚纯正，无明显渥堆杂味",
                "尚纯·略带堆味/粗气" to "香气尚纯，但略带微弱渥堆气或粗老气",
                "霉味酸腐或焦杂" to "刺鼻霉味、酸馊、土腥或异杂味",
                listOf(pos("陈香纯正浓郁", 3), pos("菌花香高扬", 3), pos("槟榔/药香显", 2)),
                listOf(neg("尚有轻堆味", -3), neg("略带粗青气", -3), neg("霉酸异味", -5)),
            ),
            spec(
                GbFactorKey.TASTE,
                "醇厚绵滑·回味甘爽" to "醇厚饱满、滑润甘甜，回味甘爽无燥感",
                "较醇厚·顺滑尚佳" to "滋味较醇厚顺口，无明显粗糙感",
                "尚醇偏平·略涩" to "滋味尚醇，微有涩味或厚度偏薄",
                "苦涩燥口或霉酸水薄" to "酸刺、苦涩难化、锁喉或寡淡如水",
                listOf(pos("汤感米汤般稠滑", 3), pos("陈甜回甘明显", 3), pos("生津润喉", 2)),
                listOf(neg("略带苦涩", -3), neg("厚度偏薄", -3), neg("燥口杂味", -5)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "嫩匀多芽·明亮匀齐" to "嫩匀多芽，黑褐或棕褐柔亮，匀齐有弹性",
                "尚嫩匀·略有芽" to "尚嫩匀略有芽，色泽尚亮较匀齐",
                "尚柔软·欠匀齐" to "尚柔软尚明，粗老或欠匀齐",
                "硬脆乌黑·泥烂糊叶" to "炭化硬脆、泥烂成团或严重花杂",
                listOf(pos("柔软有弹性", 3), pos("色泽匀亮", 2)),
                listOf(neg("偏硬夹梗", -3), neg("局部碳化/糊叶", -4)),
            ),
        ),
        GbEvalProfile.COMPRESSED to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "端正紧实·松紧适度" to "饼/砖/沱造型完全符合规格，表面平整，松紧适中、条索清晰",
                "符合规格·尚平整" to "造型符合规格，松紧适中尚平整，撒面较匀",
                "基本合规·略松或偏紧" to "边缘微松掉边或压制过紧，条索略碎",
                "变形起层·受潮霉变" to "严重变形散碎、起层掉渣或出现受潮白霉/异斑",
                listOf(pos("金花茂盛/银毫显", 3), pos("条索清晰油润", 3), pos("压制匀整", 2)),
                listOf(neg("掉边碎茶多", -3), neg("压制过紧难撬", -2), neg("受潮异斑", -5)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "红浓/金黄透亮" to "依茶类（生/熟/白/黑紧压）呈相应明亮汤色，清澈有油光",
                "尚明亮·较清澈" to "汤色尚明亮，基本符合该品类表现",
                "欠亮或微浊" to "汤色偏暗欠亮或有明显茶毫碎屑浑浊",
                "浑浊暗沉" to "汤色乌暗浑浊无光",
                listOf(pos("通透有油环", 3), pos("明艳纯正", 2)),
                listOf(neg("碎末略浊", -3), neg("暗沉失亮", -4)),
            ),
            spec(
                GbFactorKey.AROMA,
                "纯正高爽·陈/蜜香显" to "香气纯正高爽无杂异气味，蜜香、木香、陈香或菌香透杯",
                "尚纯正·无杂异味" to "香气尚纯正，无明显水味、堆味或异味",
                "尚纯·微烟/粗/轻堆味" to "尚纯，略带烟气、微粗气、青气或轻微堆味",
                "霉闷酸馊或杂味" to "仓味、霉味、酸气或异味明显",
                listOf(pos("陈香/山野花蜜香显", 3), pos("挂杯留香持久", 2)),
                listOf(neg("轻仓味/堆味", -3), neg("微带烟青气", -3), neg("霉酸异味", -5)),
            ),
            spec(
                GbFactorKey.TASTE,
                "醇厚饱满·有回味" to "醇厚饱满，入口顺滑甜润，回甘生津与持久度俱佳",
                "醇和顺口" to "滋味醇和协调，甜感与厚度适中",
                "尚醇和·微涩/偏薄" to "尚醇和，前段略涩或中后段水感略显",
                "苦涩难化或酸水杂味" to "强苦涩不化、水薄空洞或有霉杂味",
                listOf(pos("回甘生津猛", 3), pos("汤感醇滑粘稠", 3), pos("山野气韵足", 2)),
                listOf(neg("涩感停留久", -3), neg("中后段掉水快", -3), neg("杂苦酸闷", -5)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "色匀肥软·完整度高" to "黄褐、黑褐或黄绿油亮，叶片较完整柔软、匀齐",
                "尚匀齐·完整度可" to "色泽尚匀齐，有一定完整度与柔软度",
                "欠匀齐·略碎硬" to "欠匀齐，含较多碎叶、粗梗或略显硬挺",
                "炭黑泥烂或霉杂" to "硬黑死板、炭化或糊烂发粘",
                listOf(pos("条片完整有弹性", 3), pos("油润鲜活", 2)),
                listOf(neg("碎叶偏多", -3), neg("偏硬夹梗", -3)),
            ),
        ),
        GbEvalProfile.WHITE to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "芽毫肥壮·银绿鲜活" to "单芽至一芽一二叶，芽毫肥壮显露，匀整洁净、灰绿或银白鲜活",
                "尚嫩匀·白毫显" to "芽较瘦小或带叶，银绿鲜活、白毫尚显、较匀整",
                "嫩度较低·偏暗褐" to "叶片偏大或老梗略多，暗褐或红褐、净度一般",
                "枯暗碎杂·色变差" to "色泽枯黑、碎杂梗多或疑似受潮变质",
                listOf(pos("满披白毫", 3), pos("芽头肥壮", 3), pos("红绿白三色鲜明", 2)),
                listOf(neg("梗叶偏粗", -3), neg("碎末较多", -3), neg("暗沉失鲜", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "杏黄/浅杏·清澈明亮" to "杏黄、嫩黄或浅白明亮（老白茶橙黄/橙红透亮）",
                "尚黄绿或浅橙明亮" to "黄绿明亮或橙黄尚亮，清澈度尚好",
                "深黄泛红或欠亮" to "汤色偏深暗或略混浊欠亮",
                "褐暗浑浊" to "暗沉浑浊，失却通透感",
                listOf(pos("毫浑透亮", 3), pos("杏黄油亮", 2)),
                listOf(neg("略显浑浊", -3), neg("偏暗泛红", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "毫香清鲜·花/药香显" to "嫩香、清香、毫香显著（老白茶现甜枣香、药香或陈香）",
                "清香尚纯·微毫香" to "清香纯正，带有一定毫香或甜香",
                "尚纯·微青或微闷" to "香气偏弱，略带青气、日晒味或微醇闷气",
                "酸闷霉味或杂味" to "发酸、霉气或杂异味明显",
                listOf(pos("毫香馥郁", 3), pos("枣香/药香纯正", 3), pos("花蜜香清雅", 2)),
                listOf(neg("青气略显", -3), neg("日晒闷味", -3), neg("酸霉异味", -5)),
            ),
            spec(
                GbFactorKey.TASTE,
                "毫味清甜·甘和鲜爽" to "毫味明显，清甜甘和鲜爽，入口柔滑（老茶绵稠甜醇）",
                "醇厚较鲜爽·清甜" to "滋味醇厚较鲜爽，甜润感尚佳",
                "尚醇偏淡·略带涩" to "尚醇但毫味浅，略带微涩或青涩感",
                "青涩寡淡或酸闷" to "青草涩明显、水味重或发酸杂味",
                listOf(pos("冰糖甜韵显", 3), pos("毫汤浓稠顺滑", 3), pos("清凉回甘", 2)),
                listOf(neg("略带青涩", -3), neg("水薄欠甜", -3), neg("闷杂失鲜", -4)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "肥嫩灰绿·软亮匀齐" to "全芽或一芽一二叶，软嫩灰绿明亮、叶脉透亮匀齐",
                "尚软嫩·尚灰绿亮" to "尚软嫩匀称，灰绿或黄绿尚亮",
                "尚嫩带红叶·欠匀" to "黄绿夹杂红张或硬叶，匀齐度一般",
                "红暗硬碎·闷杂" to "暗褐僵硬、烂叶或严重不匀",
                listOf(pos("全芽肥软", 3), pos("柔韧明亮", 2)),
                listOf(neg("红叶偏多", -3), neg("硬薄欠软", -3)),
            ),
        ),
        GbEvalProfile.YELLOW to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "细嫩金黄·油润匀整" to "细嫩（单芽至一芽二叶初展），嫩黄或金黄油润、匀整净度好",
                "较细嫩·黄绿尚匀" to "较细嫩，褐黄或绿带黄尚油润、尚匀整",
                "嫩度稍低·暗褐欠匀" to "嫩度偏低，暗褐或深黄、净度一般",
                "粗老枯暗·杂乱" to "粗松枯暗，黄绿不均、碎梗多",
                listOf(pos("芽毫显露", 3), pos("金黄油润", 3)),
                listOf(neg("绿重黄浅", -2), neg("枯暗欠匀", -4)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "嫩黄明亮·杏黄透彻" to "嫩黄或杏黄清澈明亮，色泽鲜活",
                "尚黄明亮" to "尚黄明亮或微带绿黄，清澈度较好",
                "深黄或绿黄欠亮" to "汤色偏深暗或绿黄欠亮、微浊",
                "暗浊发红" to "深暗浑浊或偏红暗",
                listOf(pos("清澈金亮", 3), pos("嫩黄通透", 2)),
                listOf(neg("偏暗欠亮", -3), neg("微显浑浊", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "嫩香栗香·甜香高爽" to "嫩香、嫩栗香或特有清甜锅巴香，纯正高雅",
                "较高爽·微甜香" to "香气较高爽尚纯，带微弱栗香或甜香",
                "尚纯·熟闷或老火" to "香气尚纯，闷黄过度带熟闷或老火气",
                "焦闷酸杂" to "闷馊酸味、焦糊或异杂味",
                listOf(pos("鲜嫩栗甜香", 3), pos("锅巴甜香显", 3)),
                listOf(neg("闷黄微酸/熟闷", -3), neg("偏青不甜", -3), neg("老火焦气", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "醇厚甘爽·甜润柔和" to "醇厚甘爽或醇爽甘滑，鲜甜不苦涩",
                "浓厚尚醇·较爽口" to "尚醇厚较爽口，甜润感适中",
                "尚醇偏涩" to "尚醇，略有浓涩感或水感偏薄",
                "粗涩酸闷" to "苦涩难化、带酸闷杂味",
                listOf(pos("甘醇如鸡汤", 3), pos("回甜迅速", 2)),
                listOf(neg("微有涩感", -3), neg("寡淡不鲜", -3)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "细嫩多芽·嫩黄明亮" to "细嫩多芽或嫩厚多芽，嫩黄明亮且匀齐成朵",
                "嫩匀有芽·黄亮尚齐" to "嫩匀有芽，黄明亮尚匀齐",
                "尚嫩·黄尚明欠匀" to "叶色黄绿或深黄欠亮，匀齐度一般",
                "枯暗硬碎" to "暗褐僵硬、青杂或烂叶",
                listOf(pos("朵芽肥厚", 3), pos("鲜亮嫩黄", 2)),
                listOf(neg("黄绿花杂", -3), neg("偏硬欠嫩", -3)),
            ),
        ),
        GbEvalProfile.SCENTED to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "细紧显毫·嫩绿/黄润" to "茶坯细紧或壮结，多毫或锋苗显，尚嫩绿或嫩黄油润（花干已剔净）",
                "较细紧·有毫尚匀" to "较细紧较紧结，有毫尚匀整",
                "紧实偏粗·净度一般" to "紧实或壮实，黄绿或黄褐较匀整，偶见碎花蒂",
                "粗松暗褐·碎末多" to "粗松枯暗，碎末茶梗多",
                listOf(pos("银毫满披", 3), pos("茶坯匀紧净度高", 2)),
                listOf(neg("碎末/花蒂未净", -3), neg("色泽枯暗", -3)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "嫩黄/嫩绿·清澈明亮" to "嫩黄明亮或尚嫩绿明亮，透亮干净",
                "黄亮或黄绿尚明" to "黄明亮或黄绿明亮，尚清澈",
                "深黄欠亮或微浊" to "深黄或黄绿欠亮，略显浑浊",
                "暗红浑浊" to "暗红浑浊无光泽",
                listOf(pos("金黄透亮", 3)),
                listOf(neg("偏暗微浊", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "花香鲜灵·浓郁持久" to "花香鲜灵、浓郁、纯正、持久，与茶坯香高度融合（冰糖甜香感）",
                "较鲜灵·较浓郁持久" to "花香较鲜灵、较浓郁、较纯正尚持久",
                "尚浓尚鲜·透茶坯粗气" to "花香尚可但鲜灵度不足，或略透水味、青气、火气",
                "闷花香/香精/杂异味" to "失鲜闷熟、香精刺鼻感或花茶分离",
                listOf(pos("鲜灵冰糖香", 3), pos("茶花一体入水", 3), pos("三泡犹存花韵", 2)),
                listOf(neg("花香略闷", -3), neg("留香不够持久", -3), neg("茶坯杂气透出", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "甘醇鲜爽·花香融汤" to "甘醇或醇厚鲜爽，入口即有花香融于茶汤，甘甜协调",
                "浓厚或较醇厚" to "浓厚或较醇厚，尚鲜爽顺口",
                "尚醇·略熟或微涩" to "熟闷、浓涩或带轻微青涩感",
                "苦涩粗刺或寡淡" to "苦涩杂味或茶味空洞仅有浮香",
                listOf(pos("汤含花香甜润", 3), pos("鲜醇回甘", 2)),
                listOf(neg("微有涩感", -3), neg("花香浮面不入汤", -3)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "细嫩多芽·黄绿明亮" to "细嫩多芽或嫩厚多芽，黄绿明亮匀整",
                "嫩匀有芽·黄亮" to "嫩匀有芽，黄明亮较匀齐",
                "尚嫩·黄明欠匀" to "尚嫩黄明，偶见偏老或红张",
                "暗褐碎杂" to "暗褐硬碎、夹杂异物",
                listOf(pos("柔软鲜亮", 3)),
                listOf(neg("夹杂偏老叶", -3)),
            ),
        ),
        GbEvalProfile.TEABAG to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "滤袋精细·茶碎匀净" to "滤纸细腻无异味，吊线封装规范，袋内茶粒匀净色鲜活",
                "滤纸较优·封装完整" to "滤纸较优，封装完整规范，茶碎尚匀净",
                "滤纸稍粗·茶碎欠匀" to "滤纸稍粗或茶碎带细梗粉尘，外观一般",
                "滤袋破损·粉尘漏渣" to "封口不牢、滤纸有异味或明显漏末掉线",
                listOf(pos("三角立体滤袋", 2), pos("内料颗料均匀", 2)),
                listOf(neg("粉尘偏多", -3), neg("滤袋有异味", -5)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "出汤快亮·色泽纯正" to "色泽依茶类不同清澈明亮，出汤迅速均匀",
                "较明亮·色度尚正" to "汤色较明亮，色泽尚正",
                "欠亮或微混" to "欠明亮或微有茶末浑浊",
                "暗浊沉淀多" to "暗沉浑浊、底部茶末沉淀多",
                listOf(pos("清澈通透", 3)),
                listOf(neg("略显浑浊", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "高鲜纯正·无纸味" to "高鲜纯正、有嫩茶或品类特征香，无任何滤纸异味",
                "较高爽·尚纯正" to "高爽或较高鲜，无明显纸浆气",
                "尚纯·带熟或微纸气" to "香气尚纯，略带熟气、老火或轻微滤纸气",
                "纸味重或陈闷异味" to "滤纸杂味明显、陈闷或受潮味",
                listOf(pos("香气纯正高扬", 3)),
                listOf(neg("微带纸浆气", -3), neg("陈闷不鲜", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "鲜醇甘爽·浓厚协调" to "鲜醇、甘鲜或醇厚鲜爽，滋味饱满无纸涩",
                "清爽浓厚·尚醇" to "清爽、浓厚或尚醇厚，顺口易饮",
                "尚醇偏涩或青涩" to "尚醇或浓涩、青涩感偏明显",
                "苦涩粗刺或水薄" to "苦涩刺喉、纸味重或水薄",
                listOf(pos("甜润顺滑", 3)),
                listOf(neg("略带苦涩", -3), neg("水薄欠醇", -3)),
            ),
            spec(
                GbFactorKey.INFUSED_LEAF,
                "滤纸匀薄·过滤极佳" to "滤纸薄而均匀，湿强良好、过滤性佳且无破损，内料展开好",
                "厚薄尚匀·无破损" to "滤纸厚薄较均匀，无破损掉线",
                "略破或滤水性一般" to "过滤稍慢或轻微脱线开边",
                "破损漏渣" to "滤袋破裂漏叶漏渣",
                listOf(pos("湿后完整柔韧", 2)),
                listOf(neg("轻微开线", -3)),
            ),
        ),
        GbEvalProfile.POWDER to mapOf(
            spec(
                GbFactorKey.SHAPE,
                "极细匀净·色鲜活" to "粉质细腻如面（高目数），匀净无颗粒结块，色泽嫩绿/鲜活",
                "细匀净·色尚鲜" to "粉质较细腻，较匀净，色泽尚鲜活",
                "略粗欠匀·色偏暗" to "细度稍低或微结小粒，色泽尚可",
                "粗粒结块·枯黄暗" to "颗粒感明显、结块受潮或色泽枯黄暗褐",
                listOf(pos("翠绿鲜润如玉", 3), pos("粉质极细无结", 3)),
                listOf(neg("轻微结块", -3), neg("色泽偏暗", -3)),
            ),
            spec(
                GbFactorKey.LIQUOR_COLOR,
                "鲜艳均匀·泡沫细腻" to "茶汤色泽鲜艳纯正，点茶泡沫绵密持久、均匀不分层",
                "色彩尚鲜·较均匀" to "色泽尚鲜艳，混悬较均匀",
                "色彩暗淡·易沉淀" to "色泽偏暗黄或暗绿，静置易沉底",
                "暗褐分层·粗颗粒" to "褐暗发灰、粗颗粒明显沉底",
                listOf(pos("泡沫绵密挂壁", 3), pos("翠亮鲜艳", 2)),
                listOf(neg("沉淀较快", -3), neg("色偏黄暗", -3)),
            ),
            spec(
                GbFactorKey.AROMA,
                "海苔/嫩栗香·清高" to "嫩香、覆下海苔香、嫩栗香或清高花香，纯正鲜爽",
                "清香尚高·栗香可" to "清香尚高，无明显青草与闷热感",
                "尚纯·熟闷或老火" to "尚纯，略带熟闷、老火或青气",
                "陈闷腥杂或氧化味" to "陈旧氧化味、受潮闷气或杂味",
                listOf(pos("覆下鲜海苔香", 3), pos("清甜无青气", 2)),
                listOf(neg("微青气/海腥感", -3), neg("陈味显露", -4)),
            ),
            spec(
                GbFactorKey.TASTE,
                "鲜醇爽口·细腻如乳" to "鲜醇爽口、甘爽饱满，口感丝滑细腻无颗粒磨舌感",
                "浓厚尚醇·较细腻" to "浓厚、尚醇厚，口感较细腻，微带正常茶涩",
                "尚醇偏涩·微粗糙" to "尚醇但浓涩或青涩明显，粉感略粗糙",
                "苦涩粗糙·杂味重" to "苦涩难咽、颗粒粗糙刮喉或有陈杂味",
                listOf(pos("鲜甜无苦涩", 3), pos("乳滑细腻感强", 3)),
                listOf(neg("粉感略糙", -3), neg("苦涩明显", -3)),
            ),
        ),
    )
}
