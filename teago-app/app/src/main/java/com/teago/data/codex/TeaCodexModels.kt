package com.teago.data.codex

import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory

/** 图鉴六维标准感官特征。 */
data class CodexSensory(
    val shape: String = "",
    val color: String = "",
    val liquorColor: String = "",
    val aroma: String = "",
    val taste: String = "",
    val infusedLeaf: String = "",
) {
    val hasAny: Boolean
        get() = listOf(shape, color, liquorColor, aroma, taste, infusedLeaf).any { it.isNotBlank() }
}

/** 图鉴三联推荐冲泡参数。 */
data class CodexBrewParams(
    val dosage: String = "",
    val tempText: String = "",
    val tempC: Int? = null,
    val firstSteepText: String = "",
    val vesselHint: BrewVessel = BrewVessel.GAIWAN,
)

/** 识茶 / 泡茶 / 品茶三段指南。 */
data class CodexGuideSections(
    val identify: String = "",
    val brew: String = "",
    val taste: String = "",
)

/** 单款《中国茶图鉴》名茶词条。 */
data class CodexTeaEntry(
    val id: String,
    val name: String,
    val group: String,
    val subCategory: String,
    val teaCategory: TeaCategory?,
    val origin: String,
    val intro: String,
    val sensory: CodexSensory,
    val brew: CodexBrewParams,
    val guide: CodexGuideSections,
    val loreTitle: String = "",
    val loreText: String = "",
    val imageAsset: String = "",
) {
    /** 将本地 asset 路径转为 `TeaImageLightboxDialog` 可识别的 `asset:` 引用。 */
    val imageRef: String?
        get() = imageAsset.takeIf { it.isNotBlank() }?.let { "asset:$it" }
}

/** 茶学基本知识与泡茶技法文章。 */
data class CodexArticle(
    val id: String,
    val section: String,
    val subSection: String,
    val title: String,
    val summary: String,
    val paragraphs: List<String>,
)

/** 图鉴完整数据集载荷。 */
data class CodexDatabasePayload(
    val edition: String,
    val sourceBook: String,
    val teas: List<CodexTeaEntry>,
    val guides: List<CodexArticle>,
)

/** 模糊匹配候选结果。 */
data class CodexMatch(
    val entry: CodexTeaEntry,
    val score: Int,
    val reason: String,
)
