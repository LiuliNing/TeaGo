package com.teago.domain

/**
 * 茶叶主分类枚举：含 GB/T 30766-2014 六大基本茶类及独立地理标志茶类「普洱茶」（GB/T 22111）。
 */
enum class TeaCategory(val label: String, val shortLabel: String) {
    GREEN("绿茶", "绿茶"),
    WHITE("白茶", "白茶"),
    YELLOW("黄茶", "黄茶"),
    OOLONG("乌龙茶", "乌龙"),
    BLACK("红茶", "红茶"),
    DARK("黑茶", "黑茶"),
    PUERH("普洱茶", "普洱");

    companion object {
        fun fromCode(code: String?): TeaCategory =
            entries.firstOrNull { it.name == code } ?: GREEN
    }
}

/**
 * 茶柜生命周期状态枚举（v1.1 精简为 4 档纯物理状态，避雷收敛至主观口碑 `RepurchaseIntent.AVOID`）。
 */
enum class TeaStatus(val label: String) {
    WISHLIST("种草"),
    DRINKING("在喝"),
    AGING("存茶"),
    FINISHED("已喝完");

    companion object {
        fun fromCode(code: String?): TeaStatus = when (code) {
            "AVOID" -> FINISHED
            else -> entries.firstOrNull { it.name == code } ?: DRINKING
        }
    }
}

/**
 * 冲泡器具类型。
 */
enum class BrewVessel(
    val label: String,
    val defaultGrams: Double,
    val defaultTempC: Int,
    val defaultVolumeMl: Int,
) {
    EVAL_CUP("审评杯", 3.0, 100, 150),
    GAIWAN("盖碗", 7.0, 100, 110),
    ZISHA("紫砂壶", 8.0, 100, 160),
    MUG("大杯", 3.0, 90, 300);

    companion object {
        fun fromCode(code: String?): BrewVessel =
            entries.firstOrNull { it.name == code } ?: GAIWAN
    }
}

/** 耐泡度枚举。 */
enum class EnduranceLevel(val label: String) {
    THREE_PLUS("3泡+"),
    FIVE_PLUS("5泡+"),
    EIGHT_PLUS("8泡+"),
    TEN_PLUS("10泡+");

    companion object {
        fun fromCode(code: String?): EnduranceLevel =
            entries.firstOrNull { it.name == code } ?: FIVE_PLUS
    }
}

/** 回甘生津强度枚举。 */
enum class AftertasteLevel(val label: String) {
    NONE("无"),
    WEAK("弱"),
    MEDIUM("中"),
    STRONG("强");

    companion object {
        fun fromCode(code: String?): AftertasteLevel =
            entries.firstOrNull { it.name == code } ?: MEDIUM
    }
}

/** 咖啡因体感刺激度枚举。 */
enum class CaffeineLevel(val label: String) {
    LOW("低"),
    MEDIUM("中"),
    HIGH("高");

    companion object {
        fun fromCode(code: String?): CaffeineLevel =
            entries.firstOrNull { it.name == code } ?: LOW
    }
}

/** 主观口碑等级枚举（与国标加权分严格解耦：必囤 / 口粮 / 无感 / 避坑 / 未标）。 */
enum class RepurchaseIntent(val label: String, val badgeLabel: String) {
    MUST_BUY("必囤", "必囤"),
    DAILY("口粮", "口粮"),
    NEUTRAL("无感", "无感"),
    AVOID("避坑", "避坑"),
    UNDECIDED("未标", "未标");

    companion object {
        fun fromCode(code: String?): RepurchaseIntent =
            entries.firstOrNull { it.name == code } ?: UNDECIDED
    }
}

/** 评茶记录模式：日常品饮（轻记，不污染国标分）或国标审评（GB/T 23776-2018 五因子）。 */
enum class TastingEvalMode(val label: String) {
    DAILY("日常品饮"),
    GB_STANDARD("国标审评");

    companion object {
        fun fromCode(code: String?): TastingEvalMode =
            entries.firstOrNull { it.name == code } ?: GB_STANDARD
    }
}

/** 功夫茶前中后段出汤节奏与风味演变记录。 */
data class SteepCurveRecord(
    val earlySeconds: String = "",
    val earlyNotes: String = "",
    val midSeconds: String = "",
    val midNotes: String = "",
    val lateSeconds: String = "",
    val lateNotes: String = "",
) {
    val isBlank: Boolean
        get() = listOf(earlySeconds, earlyNotes, midSeconds, midNotes, lateSeconds, lateNotes)
            .all { it.isBlank() }

    fun summaryText(): String = buildList {
        if (earlySeconds.isNotBlank() || earlyNotes.isNotBlank()) {
            add("前段 ${listOf(earlySeconds, earlyNotes).filter { it.isNotBlank() }.joinToString(" · ")}")
        }
        if (midSeconds.isNotBlank() || midNotes.isNotBlank()) {
            add("中段 ${listOf(midSeconds, midNotes).filter { it.isNotBlank() }.joinToString(" · ")}")
        }
        if (lateSeconds.isNotBlank() || lateNotes.isNotBlank()) {
            add("尾水 ${listOf(lateSeconds, lateNotes).filter { it.isNotBlank() }.joinToString(" · ")}")
        }
    }.joinToString(" ｜ ")

    fun encodeJson(): String {
        if (isBlank) return ""
        return org.json.JSONObject()
            .put("earlySeconds", earlySeconds)
            .put("earlyNotes", earlyNotes)
            .put("midSeconds", midSeconds)
            .put("midNotes", midNotes)
            .put("lateSeconds", lateSeconds)
            .put("lateNotes", lateNotes)
            .toString()
    }

    companion object {
        fun decodeJson(raw: String?): SteepCurveRecord {
            if (raw.isNullOrBlank()) return SteepCurveRecord()
            return runCatching {
                val obj = org.json.JSONObject(raw)
                SteepCurveRecord(
                    earlySeconds = obj.optString("earlySeconds"),
                    earlyNotes = obj.optString("earlyNotes"),
                    midSeconds = obj.optString("midSeconds"),
                    midNotes = obj.optString("midNotes"),
                    lateSeconds = obj.optString("lateSeconds"),
                    lateNotes = obj.optString("lateNotes"),
                )
            }.getOrDefault(SteepCurveRecord())
        }
    }
}

/** 国标 GB/T 23776-2018 五项感官审评因子得分（60~100）。 */
data class GbFactorScores(
    val shape: Int = 85,
    val liquorColor: Int = 85,
    val aroma: Int = 85,
    val taste: Int = 85,
    val infusedLeaf: Int = 85,
)

/** 对应茶类的五项因子权数（总和为 100%）。 */
data class GbCategoryWeights(
    val shapePct: Int,
    val liquorColorPct: Int,
    val aromaPct: Int,
    val tastePct: Int,
    val infusedLeafPct: Int,
)

/** 茶叶单克成本与单泡成本估算结果。 */
data class TeaCostSummary(
    val pricePerGram: Double,
    val pricePerBrew: Double,
) {
    /** 折算 500g（一斤）参考价。 */
    val pricePerJin: Double
        get() = pricePerGram * 500.0
}

/** 茶品主卡领域模型，主键 teaId 跨端不可变。 */
data class TeaItem(
    val teaId: String,
    val name: String,
    val category: TeaCategory,
    val status: TeaStatus,
    val brand: String = "",
    val origin: String = "",
    val harvestYear: Int? = null,
    val standardCode: String = "",
    val grade: String = "",
    val purchasePrice: Double? = null,
    val netWeightG: Double? = null,
    val remainingWeightG: Double? = null,
    val coverDryRef: String? = null,
    val coverLiquorRef: String? = null,
    val coverLeafRef: String? = null,
    val packagingPhotoRefs: List<String> = emptyList(),
    val ingredients: String = "",
    val productionLicense: String = "",
    val manufacturer: String = "",
    val manufacturerAddress: String = "",
    val rawMaterialDate: String = "",
    val productionDate: String = "",
    val shelfLife: String = "",
    val storageCondition: String = "",
    val codexEntryId: String = "",
    val codexEntryName: String = "",
    val purchaseChannel: String = "",
    val craftFeatures: String = "",
    val latestGbScore: Double? = null,
    val latestPersonalScore: Int? = null,
    val repurchaseIntent: RepurchaseIntent = RepurchaseIntent.UNDECIDED,
    val flavorTags: List<String> = emptyList(),
    val createdAt: String,
    val updatedAt: String,
    val isDeleted: Boolean = false,
) {
    /** 是否包含任意一项包装详细标签字段。 */
    val hasPackagingDetails: Boolean
        get() = listOf(
            ingredients,
            productionLicense,
            manufacturer,
            manufacturerAddress,
            rawMaterialDate,
            productionDate,
            shelfLife,
            storageCondition,
        ).any { it.isNotBlank() }
}

/** 单次品饮评测记录领域模型（支持一茶多评）。 */
data class TastingSession(
    val sessionId: String,
    val teaId: String,
    val tastedAt: String,
    val vessel: BrewVessel,
    val leafGrams: Double?,
    val waterTempC: Int?,
    val volumeMl: Int?,
    val factorScores: GbFactorScores,
    val gbWeightedScore: Double,
    val personalScore: Int,
    val endurance: EnduranceLevel,
    val aftertaste: AftertasteLevel,
    val caffeineLevel: CaffeineLevel,
    val repurchaseIntent: RepurchaseIntent,
    val flavorTags: List<String>,
    val notes: String,
    val dryPhotoRef: String?,
    val liquorPhotoRef: String?,
    val leafPhotoRef: String?,
    val updatedAt: String,
    val gbEvalProfile: GbEvalProfile? = null,
    val factorSelections: GbFactorSelectionMap = GbFactorSelectionMap(),
    val evalMode: TastingEvalMode = TastingEvalMode.GB_STANDARD,
    val waterType: String = "",
    val wakingState: String = "",
    val steepCurve: SteepCurveRecord = SteepCurveRecord(),
    val isBestBrew: Boolean = false,
)
