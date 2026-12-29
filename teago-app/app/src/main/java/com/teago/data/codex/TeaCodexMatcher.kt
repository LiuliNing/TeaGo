package com.teago.data.codex

import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem

/**
 * 纯本地无网络图鉴匹配引擎：
 * 根据茶品名称、茶类与产地，从《中国茶图鉴》词条库计算语义相关度并给出最高置信度绑定建议。
 */
object TeaCodexMatcher {

    private val NOISE_WORDS = listOf(
        "普洱茶", "紧压茶", "生茶", "熟茶", "乌龙茶", "岩茶", "红茶", "绿茶", "白茶", "黑茶", "黄茶",
        "古树", "老树", "老枞", "正岩", "特级", "一级", "二级", "三级", "礼盒", "散茶", "茶饼", "小饼",
        "功夫茶", "工夫茶", "（", "）", "(", ")", " ", "·",
    )

    private val KEY_VARIETIES = listOf(
        "昔归", "班章", "冰岛", "易武", "布朗", "南糯", "景迈", "大红袍", "水仙", "肉桂", "铁观音",
        "单丛", "鸭屎香", "龙井", "碧螺春", "毛峰", "瓜片", "白毫银针", "白牡丹", "寿眉", "贡眉",
        "君山银针", "霍山黄芽", "滇红", "正山小种", "金骏眉", "祁门", "福砖", "千两", "六堡", "茉莉",
    )

    /** 若茶卡已绑定则直接返回绑定词条；否则返回最佳自动匹配词条（置信分 >= 40）。 */
    fun resolveForTea(tea: TeaItem, entries: List<CodexTeaEntry>): CodexTeaEntry? {
        if (tea.codexEntryId.isNotBlank()) {
            entries.firstOrNull { it.id == tea.codexEntryId }?.let { return it }
        }
        return matchBest(tea.name, tea.category, tea.origin, entries)?.entry
    }

    fun matchBest(
        teaName: String,
        category: TeaCategory,
        origin: String,
        entries: List<CodexTeaEntry>,
    ): CodexMatch? = suggestTop(teaName, category, origin, entries, limit = 1).firstOrNull()

    fun suggestTop(
        teaName: String,
        category: TeaCategory,
        origin: String,
        entries: List<CodexTeaEntry>,
        limit: Int = 5,
    ): List<CodexMatch> {
        val rawName = teaName.trim()
        if (rawName.length < 2 || entries.isEmpty()) return emptyList()

        val strippedName = stripNoise(rawName)
        val rawOrigin = origin.trim()
        val results = ArrayList<CodexMatch>()

        for (entry in entries) {
            val eName = entry.name.trim()
            val eCore = stripNoise(eName)
            var score = 0
            val reasons = ArrayList<String>()

            when {
                rawName == eName -> {
                    score += 100
                    reasons.add("同名匹配")
                }
                rawName.contains(eName) && eName.length >= 2 -> {
                    score += 78
                    reasons.add("茶名含「$eName」")
                }
                eName.contains(rawName) && rawName.length >= 2 -> {
                    score += 70
                    reasons.add("与「$eName」匹配")
                }
                strippedName.isNotEmpty() && eCore.isNotEmpty() &&
                    (strippedName == eCore || strippedName.contains(eCore) || eCore.contains(strippedName)) -> {
                    score += 62
                    reasons.add("核心品种匹配")
                }
            }

            for (kw in KEY_VARIETIES) {
                if (rawName.contains(kw) && (eName.contains(kw) || entry.subCategory.contains(kw))) {
                    score += 36
                    if (reasons.isEmpty()) reasons.add("关键词「$kw」")
                    break
                }
            }

            if (score == 0) {
                val overlap = longestCommonCharCount(strippedName.ifEmpty { rawName }, eCore.ifEmpty { eName })
                if (overlap >= 2) {
                    score += overlap * 12
                    reasons.add("名称相近")
                }
            }

            if (score <= 0) continue

            if (entry.teaCategory == category) {
                score += 18
            } else if (entry.teaCategory != null) {
                score -= 12
            }

            if (rawOrigin.isNotBlank() && entry.origin.isNotBlank()) {
                val originCity = rawOrigin.replace("省", "").replace("市", "").take(2)
                if (originCity.length >= 2 && entry.origin.contains(originCity)) {
                    score += 14
                    reasons.add("产区相符")
                }
            }

            if (score >= 40) {
                results.add(
                    CodexMatch(
                        entry = entry,
                        score = score,
                        reason = reasons.firstOrNull() ?: "品种相近",
                    ),
                )
            }
        }

        return results.sortedByDescending { it.score }.take(limit)
    }

    private fun stripNoise(text: String): String {
        var res = text
        for (noise in NOISE_WORDS) {
            res = res.replace(noise, "")
        }
        return res.trim()
    }

    private fun longestCommonCharCount(a: String, b: String): Int {
        if (a.isEmpty() || b.isEmpty()) return 0
        val bSet = b.toSet()
        return a.toSet().count { it in bSet }
    }
}
