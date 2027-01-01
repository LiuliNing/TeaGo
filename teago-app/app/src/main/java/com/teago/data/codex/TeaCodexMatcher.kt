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

    /**
     * 通用关键词模糊检索图鉴词条：
     * 包含搜索字的所有词条均纳入结果（不截断），并按
     * 「完全匹配 > 前缀匹配 > 连续包含 > 全部字符按序/无序命中 > 产地/子类匹配 > 部分字符命中」优先级排序。
     */
    fun searchEntries(query: String, entries: List<CodexTeaEntry>): List<CodexTeaEntry> {
        val raw = query.trim().lowercase()
        if (raw.isEmpty() || entries.isEmpty()) return entries

        val compact = raw.replace(Regex("""\s+"""), "")
        val tokens = raw.split(Regex("""[\s,，、/]+""")).filter { it.isNotBlank() }
        val chars = compact.toList().distinct()
        if (chars.isEmpty()) return entries

        val scored = ArrayList<ScoredCodexEntry>()
        entries.forEachIndexed { originalIndex, entry ->
            val score = scoreSearchEntry(
                entry = entry,
                compact = compact,
                tokens = tokens,
                chars = chars,
            )
            if (score > 0) {
                scored.add(ScoredCodexEntry(entry = entry, score = score, originalIndex = originalIndex))
            }
        }

        return scored
            .sortedWith(
                compareByDescending<ScoredCodexEntry> { it.score }
                    .thenBy { it.entry.name.length }
                    .thenBy { it.originalIndex },
            )
            .map { it.entry }
    }

    private fun scoreSearchEntry(
        entry: CodexTeaEntry,
        compact: String,
        tokens: List<String>,
        chars: List<Char>,
    ): Int {
        val name = entry.name.trim().lowercase()
        val sub = entry.subCategory.trim().lowercase()
        val origin = entry.origin.trim().lowercase()
        val group = entry.group.trim().lowercase()
        val metaAll = "$name $sub $origin $group"

        val baseScore = when {
            name == compact -> 1000
            name.startsWith(compact) -> 850
            name.contains(compact) -> 700
            tokens.size > 1 && tokens.all { it in name } -> 620
            isSubsequence(compact, name) -> 540
            chars.all { it in name } -> 480
            sub.contains(compact) || origin.contains(compact) || group.contains(compact) -> 380
            chars.all { it in metaAll } -> 310
            else -> {
                val nameHits = chars.count { it in name }
                val nameSpecificHits = chars.count { it != '茶' && it in name }
                if (nameHits > 0) {
                    if (nameSpecificHits == 0 && chars.size > 1) {
                        25
                    } else {
                        120 + nameSpecificHits * 45 + (nameHits * 60 / chars.size)
                    }
                } else {
                    val metaHits = chars.count { it in sub || it in origin || it in group }
                    val metaSpecificHits = chars.count { it != '茶' && (it in sub || it in origin || it in group) }
                    if (metaHits > 0) {
                        if (metaSpecificHits == 0 && chars.size > 1) {
                            10
                        } else {
                            30 + metaSpecificHits * 25 + (metaHits * 20 / chars.size)
                        }
                    } else {
                        0
                    }
                }
            }
        }
        if (baseScore <= 0) return 0
        val subBonus = if (sub.contains(compact) || origin.contains(compact)) 15 else 0
        return baseScore + subBonus
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return true
        var i = 0
        for (ch in haystack) {
            if (ch == needle[i]) {
                i++
                if (i == needle.length) return true
            }
        }
        return false
    }

    private data class ScoredCodexEntry(
        val entry: CodexTeaEntry,
        val score: Int,
        val originalIndex: Int,
    )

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
