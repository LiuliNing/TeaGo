package com.teago.data.codex

import android.content.Context
import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory
import org.json.JSONArray
import org.json.JSONObject

/**
 * 《中国茶图鉴》离线知识库仓库：
 * 优先读取本机方案 B 构建出的 `assets/codex_local.json`（完整图文版），
 * 缺失时无缝回退仓库自带精简客观库 `assets/codex_builtin.json`。
 *
 * 在解析阶段会自动依据 Obsidian 目录结构与 GB/T 30766-2014 补齐缺失的二级子类与世界名茶茶类映射。
 */
class TeaCodexRepository(private val context: Context) {

    val payload: CodexDatabasePayload by lazy { loadFromAssets() }

    val allTeas: List<CodexTeaEntry>
        get() = payload.teas

    val allGuides: List<CodexArticle>
        get() = payload.guides

    val isLocalFullEdition: Boolean
        get() = payload.edition == "local_full"

    val groups: List<String> by lazy {
        allTeas.map { it.group }.distinct()
    }

    /** 统计每个大类下的名茶数量。 */
    val groupCounts: Map<String, Int> by lazy {
        allTeas.groupingBy { it.group }.eachCount()
    }

    /** Obsidian 01-02 茶的分类专题（按原目录顺序）。 */
    val classificationGuides: List<CodexArticle> by lazy {
        allGuides.filter { it.subSection == "茶的分类" }
    }

    /** 按 Obsidian 目录结构整理出的茶学分类筛选项（含《茶学深读》）。 */
    val guideFilterCategories: List<String> by lazy {
        val preferredOrder = listOf(
            "茶学深读",
            "茶的分类",
            "茶史",
            "茶类概述",
            "茶叶选购",
            "茶叶储存",
            "宜茶之水",
            "茶器选配",
            "泡茶技法",
            "品茶文化",
            "茶之辅",
        )
        val present = allGuides.map { it.guideCategoryKey() }.distinct()
        preferredOrder.filter { it in present } + present.filter { it !in preferredOrder }
    }

    fun findById(id: String?): CodexTeaEntry? {
        if (id.isNullOrBlank()) return null
        return allTeas.firstOrNull { it.id == id }
    }

    /** 获取指定大类下按出现顺序去重的二级子类列表。 */
    fun subCategoriesForGroup(group: String): List<String> =
        allTeas.asSequence()
            .filter { it.group == group }
            .map { it.subCategory }
            .filter { it.isNotBlank() && it != group }
            .distinct()
            .toList()

    /** 获取指定大类对应的《茶类概述》指导文章（自动处理「乌龙茶」与「青茶（乌龙茶）」名称差异）。 */
    fun overviewGuidesForGroup(group: String): List<CodexArticle> {
        val normalized = normalizeGroupForGuide(group)
        return allGuides.filter { art ->
            art.section == "茶类概述" && normalizeGroupForGuide(art.subSection) == normalized
        }
    }

    fun searchTeas(
        query: String,
        group: String? = null,
        subCategory: String? = null,
    ): List<CodexTeaEntry> {
        val q = query.trim().lowercase()
        return allTeas.filter { entry ->
            val matchGroup = group == null || entry.group == group
            val matchSub = subCategory == null || entry.subCategory == subCategory
            val matchQuery = q.isEmpty() ||
                entry.name.lowercase().contains(q) ||
                entry.subCategory.lowercase().contains(q) ||
                entry.origin.lowercase().contains(q) ||
                entry.group.lowercase().contains(q)
            matchGroup && matchSub && matchQuery
        }
    }

    fun searchGuides(query: String, category: String? = null): List<CodexArticle> {
        val q = query.trim().lowercase()
        return allGuides.filter { art ->
            val matchCategory = category == null || art.guideCategoryKey() == category
            val matchQuery = q.isEmpty() ||
                art.title.lowercase().contains(q) ||
                art.summary.lowercase().contains(q) ||
                art.subSection.lowercase().contains(q) ||
                art.section.lowercase().contains(q)
            matchCategory && matchQuery
        }
    }

    private fun loadFromAssets(): CodexDatabasePayload {
        val jsonText = runCatching {
            context.assets.open(LOCAL_FILE).bufferedReader().use { it.readText() }
        }.getOrElse {
            runCatching {
                context.assets.open(BUILTIN_FILE).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        val basePayload = if (jsonText.isBlank()) {
            CodexDatabasePayload("empty", "TeaGo", emptyList(), emptyList())
        } else {
            parsePayloadJson(jsonText)
        }
        val existingIds = basePayload.guides.mapTo(HashSet()) { it.id }
        val mergedGuides = basePayload.guides + TeaCultureCatalog.deepScienceArticles.filter { it.id !in existingIds }
        return basePayload.copy(guides = mergedGuides)
    }

    companion object {
        private const val LOCAL_FILE = "codex_local.json"
        private const val BUILTIN_FILE = "codex_builtin.json"

        fun guideCategoryKeyOf(article: CodexArticle): String = when (article.section) {
            "茶类概述" -> "茶类概述"
            "茶学深读" -> "茶学深读"
            else -> article.subSection.ifBlank { article.section }
        }

        private fun CodexArticle.guideCategoryKey(): String = guideCategoryKeyOf(this)

        private fun normalizeGroupForGuide(label: String): String =
            if (label.contains("乌龙") || label.contains("青茶")) "乌龙茶" else label.trim()

        /** 纯 JVM 可测试的图鉴 JSON 解析器，并自动补齐 OB 二级分类体系。 */
        fun parsePayloadJson(raw: String): CodexDatabasePayload {
            val root = JSONObject(raw)
            val edition = root.optString("edition", "builtin")
            val sourceBook = root.optString("sourceBook", "中国茶图鉴")

            val teasArr = root.optJSONArray("teas") ?: JSONArray()
            val lastSectionSubByGroup = HashMap<String, String>()
            val teas = buildList(teasArr.length()) {
                for (i in 0 until teasArr.length()) {
                    val o = teasArr.optJSONObject(i) ?: continue
                    val s = o.optJSONObject("sensory") ?: JSONObject()
                    val b = o.optJSONObject("brew") ?: JSONObject()
                    val g = o.optJSONObject("guide") ?: JSONObject()
                    val catRaw = o.optString("teaCategory").trim()
                    var cat = if (catRaw.isNotEmpty()) TeaCategory.entries.firstOrNull { it.name == catRaw } else null

                    val name = o.optString("name")
                    val group = o.optString("group")
                    val rawSub = o.optString("subCategory")
                    val intro = o.optString("intro")
                    val origin = o.optString("origin")
                    val guideBrew = g.optString("brew")

                    // 原书章节锚点顺序继承（乌龙四大产区、普洱生熟、世界名茶）
                    val inheritedSub = if (rawSub.isNotBlank() && rawSub != group) {
                        lastSectionSubByGroup[group] = rawSub
                        rawSub
                    } else {
                        lastSectionSubByGroup[group]
                    }

                    val resolvedSub = resolveSubCategory(
                        group = group,
                        rawSub = rawSub,
                        inheritedSub = inheritedSub,
                        name = name,
                        origin = origin,
                        intro = intro,
                        guideIdentify = g.optString("identify"),
                        guideBrew = guideBrew,
                    )

                    if (group == "普洱茶" || resolvedSub.contains("普洱")) {
                        cat = TeaCategory.PUERH
                    } else if (group == "世界名茶" && name.contains("玄米")) {
                        cat = TeaCategory.GREEN
                    } else if (cat == null && group == "世界名茶") {
                        cat = when (resolvedSub) {
                            "日本绿茶" -> TeaCategory.GREEN
                            "外国红茶" -> TeaCategory.BLACK
                            else -> null
                        }
                    }

                    add(
                        CodexTeaEntry(
                            id = o.optString("id"),
                            name = name,
                            group = group,
                            subCategory = resolvedSub,
                            teaCategory = cat,
                            origin = origin,
                            intro = intro,
                            sensory = CodexSensory(
                                shape = s.optString("shape"),
                                color = s.optString("color"),
                                liquorColor = s.optString("liquorColor"),
                                aroma = s.optString("aroma"),
                                taste = s.optString("taste"),
                                infusedLeaf = s.optString("infusedLeaf"),
                            ),
                            brew = CodexBrewParams(
                                dosage = b.optString("dosage"),
                                tempText = b.optString("tempText"),
                                tempC = if (b.isNull("tempC") || !b.has("tempC")) null else b.optInt("tempC"),
                                firstSteepText = b.optString("firstSteepText"),
                                vesselHint = BrewVessel.fromCode(b.optString("vesselHint")),
                            ),
                            guide = CodexGuideSections(
                                identify = g.optString("identify"),
                                brew = guideBrew,
                                taste = g.optString("taste"),
                            ),
                            loreTitle = o.optString("loreTitle"),
                            loreText = o.optString("loreText"),
                            imageAsset = o.optString("imageAsset"),
                        ),
                    )
                }
            }

            val guidesArr = root.optJSONArray("guides") ?: JSONArray()
            val guides = buildList(guidesArr.length()) {
                for (i in 0 until guidesArr.length()) {
                    val o = guidesArr.optJSONObject(i) ?: continue
                    val pArr = o.optJSONArray("paragraphs") ?: JSONArray()
                    val paras = buildList(pArr.length()) {
                        for (j in 0 until pArr.length()) {
                            val p = pArr.optString(j).trim()
                            if (p.isNotEmpty()) add(p)
                        }
                    }
                    add(
                        CodexArticle(
                            id = o.optString("id"),
                            section = o.optString("section"),
                            subSection = o.optString("subSection"),
                            title = o.optString("title"),
                            summary = o.optString("summary"),
                            paragraphs = paras,
                        ),
                    )
                }
            }

            return CodexDatabasePayload(edition, sourceBook, teas, guides)
        }

        private fun resolveSubCategory(
            group: String,
            rawSub: String,
            inheritedSub: String?,
            name: String,
            origin: String,
            intro: String,
            guideIdentify: String,
            guideBrew: String,
        ): String {
            if (group == "世界名茶" && name.contains("玄米")) {
                return "日本绿茶"
            }
            if (!inheritedSub.isNullOrBlank()) {
                return inheritedSub
            }
            val text = "$name $intro $guideIdentify $guideBrew"
            return when (group) {
                "绿茶" -> when {
                    text.contains("蒸青") || text.contains("蒸酶") || name.contains("玉露") -> "蒸青绿茶"
                    text.contains("晒青") -> "晒青绿茶"
                    text.contains("烘青") || listOf("毛峰", "瓜片", "猴魁", "雀舌", "雪芽", "竹叶青", "小兰花", "翠兰").any { name.contains(it) } -> "烘青绿茶"
                    else -> "炒青绿茶"
                }
                "白茶" -> when {
                    name.contains("银针") -> "芽型·银针"
                    name.contains("白牡丹") -> "芽叶型·白牡丹"
                    name.contains("饼") || name.contains("老白茶") || name.contains("荒野") -> "紧压与老白茶"
                    else -> "多叶型·贡眉寿眉"
                }
                "黄茶" -> when {
                    name.contains("银针") || name.contains("黄芽") -> "芽型黄茶"
                    name.contains("大茶") -> "多叶型黄茶"
                    else -> "芽叶型黄茶"
                }
                "红茶" -> when {
                    name.contains("小种") || name.contains("骏眉") -> "小种红茶"
                    name.contains("工夫") || name.contains("祁门") || name.contains("滇红") || name.contains("红梅") || name.contains("红玉") || name.contains("英红") -> "工夫红茶"
                    else -> "其他红茶"
                }
                "黑茶" -> when {
                    origin.contains("湖南") || name.contains("湖南") || name.contains("千两") || name.contains("茯砖") -> "湖南黑茶"
                    origin.contains("广西") || name.contains("六堡") -> "广西黑茶"
                    origin.contains("湖北") || name.contains("青砖") -> "湖北黑茶"
                    origin.contains("四川") || name.contains("藏茶") -> "四川黑茶"
                    origin.contains("安徽") || name.contains("安茶") || name.contains("古黟") -> "安徽黑茶"
                    origin.contains("广东") || name.contains("广云") -> "广东黑茶"
                    else -> "其他黑茶"
                }
                "花茶" -> when {
                    name.contains("茉莉") -> "茉莉花茶"
                    name.contains("桂花") -> "桂花茶"
                    else -> "其他花茶"
                }
                else -> rawSub.ifBlank { group }
            }
        }
    }
}
