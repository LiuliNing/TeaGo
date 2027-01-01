package com.teago.domain

/**
 * 新用户内置示例茶库（方案 C 引导 + 七大茶类每类各 1 款标杆示范）。
 *
 * 工程隔离约束：
 * - 示例茶主键统一以 [SAMPLE_TEA_ID_PREFIX] 开头，评测主键统一以 [SAMPLE_SESSION_ID_PREFIX] 开头；
 * - 局域网同步至 Obsidian 时自动跳过示例茶，茶账本在存在自建茶卡时自动排除示例茶；
 * - 支持按预设包或按茶类单独导入，并支持一键无损清空而不影响用户自建茶卡。
 */
object TeaSampleCatalog {

    const val SAMPLE_TEA_ID_PREFIX = "tea_sample_"
    const val SAMPLE_SESSION_ID_PREFIX = "sess_sample_"

    /** 判断茶卡主键是否为内置示例茶。 */
    fun isSampleTeaId(teaId: String): Boolean = teaId.startsWith(SAMPLE_TEA_ID_PREFIX)

    /** 预设示例茶体验包枚举。 */
    enum class TeaSamplePack(
        val title: String,
        val subtitle: String,
        val badge: String,
    ) {
        PUERH_SHOWCASE(
            title = "普洱专场体验",
            subtitle = "易武古树生普（存茶 · 含国标+一茶多评）· 勐海熟饼口粮 · 老班章试喝样",
            badge = "3 款 · 推荐",
        ),
        ALL_CATEGORIES(
            title = "七大茶类全体验",
            subtitle = "绿·白·黄·乌龙·红·黑·普洱每类各 1 款，一次体验全品类茶柜与泡法",
            badge = "7 款 · 全品类",
        ),
    }

    /** 单个示例茶及其附带品饮记录组合。 */
    data class SampleTeaBundle(
        val tea: TeaItem,
        val sessions: List<TastingSession>,
    )

    private data class SampleMediaRefs(
        val pkgRef: String,
        val dryRef: String,
        val liquorRef: String,
        val leafRef: String,
    )

    private fun sampleMediaRefs(key: String): SampleMediaRefs = SampleMediaRefs(
        pkgRef = "asset:sample_media/${key}_pkg.jpg",
        dryRef = "asset:sample_media/${key}_dry.jpg",
        liquorRef = "asset:sample_media/${key}_liquor.jpg",
        leafRef = "asset:sample_media/${key}_leaf.jpg",
    )

    private val greenLongjing: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}green_longjing"
        val media = sampleMediaRefs("green_longjing")
        val created = "2026-04-02T09:30:00Z"
        val session = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}green_longjing_1",
            teaId = teaId,
            tastedAt = "2026-04-03T10:15:00Z",
            vessel = BrewVessel.MUG,
            leafGrams = 3.0,
            waterTempC = 85,
            volumeMl = 250,
            factorScores = GbFactorScores(shape = 88, liquorColor = 87, aroma = 89, taste = 88, infusedLeaf = 86),
            gbWeightedScore = 0.0,
            personalScore = 88,
            endurance = EnduranceLevel.THREE_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.DAILY,
            flavorTags = listOf("嫩栗香", "豆香", "鲜爽", "清甜"),
            notes = "明前初采鲜爽度高，85℃ 中投法不闷杯，豆香与嫩栗香清扬不苦涩。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-04-03T10:30:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "免洗茶",
            steepCurve = SteepCurveRecord(
                earlySeconds = "上投/中投 45s",
                earlyNotes = "鲜爽甘醇，豆香明显",
                midSeconds = "续水两次",
                midNotes = "清甜稳定，鲜度延续",
                lateSeconds = "尾水",
                lateNotes = "余甘清爽",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "西湖龙井（明前群体种）",
                category = TeaCategory.GREEN,
                status = TeaStatus.DRINKING,
                brand = "西湖茶农直采",
                origin = "浙江杭州西湖产区",
                harvestYear = 2026,
                standardCode = "GB/T 18650",
                grade = "特级",
                purchasePrice = 280.0,
                netWeightG = 100.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_longjing",
                codexEntryName = "西湖龙井",
                purchaseChannel = "线下茶友",
                craftFeatures = "明前 · 群体种 · 辉锅扁形",
                latestGbScore = null,
                latestPersonalScore = 88,
                repurchaseIntent = RepurchaseIntent.DAILY,
                flavorTags = session.flavorTags,
                createdAt = created,
                updatedAt = session.updatedAt,
            ),
            sessions = listOf(session),
        )
    }

    private val whiteBaimudan: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}white_baimudan"
        val media = sampleMediaRefs("white_baimudan")
        val created = "2026-05-10T14:00:00Z"
        val gbProfile = GbEvalProfile.WHITE
        val gbScores = GbFactorScores(shape = 90, liquorColor = 88, aroma = 91, taste = 90, infusedLeaf = 88)
        val gbWeighted = GbScoringEngine.calculateWeightedScore(gbProfile, gbScores)
        val gbSession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}white_baimudan_gb",
            teaId = teaId,
            tastedAt = "2026-05-11T15:00:00Z",
            vessel = BrewVessel.EVAL_CUP,
            leafGrams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 90,
            endurance = EnduranceLevel.EIGHT_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("毫香", "花蜜甜", "清甜"),
            notes = "芽叶连枝毫心肥壮，杏黄清亮，花蜜甜润。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-05-11T15:20:00Z",
            gbEvalProfile = gbProfile,
            factorSelections = buildFactorSelections(
                scores = gbScores,
                shapeSummary = "芽叶连枝 · 灰绿覆白毫",
                liquorSummary = "杏黄清澈 · 透亮无浮沫",
                aromaSummary = "毫香显著 · 隐约花蜜香",
                tasteSummary = "清甜饱满 · 稠滑有回甘",
                leafSummary = "叶张完整 · 软亮匀整",
            ),
            evalMode = TastingEvalMode.GB_STANDARD,
            isBestBrew = false,
        )
        val dailySession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}white_baimudan_daily",
            teaId = teaId,
            tastedAt = "2026-11-18T16:10:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 5.0,
            waterTempC = 95,
            volumeMl = 110,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 92,
            endurance = EnduranceLevel.EIGHT_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("毫香", "花蜜甜", "清甜", "顺滑"),
            notes = "95℃ 盖碗低冲前快后慢，第 3~5 泡花蜜甜香与米汤感达到顶峰，适合继续存仓。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-11-18T16:30:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "温润泡1次",
            steepCurve = SteepCurveRecord(
                earlySeconds = "8s / 8s / 10s",
                earlyNotes = "毫香清甜，汤感细滑",
                midSeconds = "12s / 15s / 20s",
                midNotes = "花蜜甜浓，生津持久",
                lateSeconds = "30s / 45s",
                lateNotes = "药甜隐现，耐泡度高",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "福鼎白牡丹（头春老树饼）",
                category = TeaCategory.WHITE,
                status = TeaStatus.AGING,
                brand = "太姥老字号",
                origin = "福建福鼎太姥山",
                harvestYear = 2023,
                standardCode = "GB/T 22291",
                grade = "特级",
                purchasePrice = 360.0,
                netWeightG = 300.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_baimudan",
                codexEntryName = "白牡丹",
                purchaseChannel = "线上官旗",
                craftFeatures = "头春 · 日晒萎凋 · 300g 紧压饼",
                latestGbScore = gbWeighted,
                latestPersonalScore = 92,
                repurchaseIntent = RepurchaseIntent.MUST_BUY,
                flavorTags = dailySession.flavorTags,
                createdAt = created,
                updatedAt = dailySession.updatedAt,
            ),
            sessions = listOf(dailySession, gbSession),
        )
    }

    private val yellowJunshan: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}yellow_junshan"
        val media = sampleMediaRefs("yellow_junshan")
        val created = "2026-04-16T10:00:00Z"
        val session = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}yellow_junshan_1",
            teaId = teaId,
            tastedAt = "2026-04-17T14:20:00Z",
            vessel = BrewVessel.MUG,
            leafGrams = 3.0,
            waterTempC = 90,
            volumeMl = 220,
            factorScores = GbFactorScores(shape = 89, liquorColor = 88, aroma = 86, taste = 86, infusedLeaf = 85),
            gbWeightedScore = 0.0,
            personalScore = 84,
            endurance = EnduranceLevel.THREE_PLUS,
            aftertaste = AftertasteLevel.WEAK,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.NEUTRAL,
            flavorTags = listOf("嫩香", "糕点甜香", "清甜", "绵柔"),
            notes = "玻璃杯冲泡观赏三起三落极具仪式感，汤感甘醇绵柔，偏清淡挂，偶尔换口不错。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-04-17T14:40:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "过滤水",
            wakingState = "免洗茶",
            steepCurve = SteepCurveRecord(
                earlySeconds = "60s",
                earlyNotes = "嫩甜柔和，微带甜玉米感",
                midSeconds = "续水 1 次",
                midNotes = "清甜稳定，无涩感",
                lateSeconds = "尾水",
                lateNotes = "甘润偏淡",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "君山银针（特级黄芽）",
                category = TeaCategory.YELLOW,
                status = TeaStatus.DRINKING,
                brand = "君山茶场",
                origin = "湖南岳阳君山岛",
                harvestYear = 2026,
                standardCode = "GB/T 21726",
                grade = "特级",
                purchasePrice = 260.0,
                netWeightG = 50.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_junshan_yinzhen",
                codexEntryName = "君山银针",
                purchaseChannel = "伴手礼",
                craftFeatures = "春茶 · 单芽 · 七十二小时闷黄",
                latestGbScore = null,
                latestPersonalScore = 84,
                repurchaseIntent = RepurchaseIntent.NEUTRAL,
                flavorTags = session.flavorTags,
                createdAt = created,
                updatedAt = session.updatedAt,
            ),
            sessions = listOf(session),
        )
    }

    private val oolongShuixian: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}oolong_shuixian"
        val media = sampleMediaRefs("oolong_shuixian")
        val created = "2026-08-20T11:00:00Z"
        val gbProfile = GbEvalProfile.OOLONG
        val gbScores = GbFactorScores(shape = 89, liquorColor = 90, aroma = 91, taste = 92, infusedLeaf = 89)
        val gbWeighted = GbScoringEngine.calculateWeightedScore(gbProfile, gbScores)
        val gbSession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}oolong_shuixian_gb",
            teaId = teaId,
            tastedAt = "2026-08-21T15:00:00Z",
            vessel = BrewVessel.EVAL_CUP,
            leafGrams = 5.0,
            waterTempC = 100,
            volumeMl = 110,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 91,
            endurance = EnduranceLevel.EIGHT_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.MEDIUM,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("老枞木味", "粽叶香", "岩韵", "喉韵深长"),
            notes = "木质青苔枞味显，汤色橙黄清亮，入口醇厚顺滑且喉韵深长。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-08-21T15:30:00Z",
            gbEvalProfile = gbProfile,
            factorSelections = buildFactorSelections(
                scores = gbScores,
                shapeSummary = "条索紧结壮实 · 乌褐润",
                liquorSummary = "橙黄清澈 · 透亮有油润感",
                aromaSummary = "老枞木味与粽叶幽香浓郁持久",
                tasteSummary = "醇厚甘滑 · 岩韵与喉韵俱佳",
                leafSummary = "软亮肥厚 · 绿腹红镶边明显",
            ),
            evalMode = TastingEvalMode.GB_STANDARD,
            isBestBrew = false,
        )
        val dailySession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}oolong_shuixian_daily",
            teaId = teaId,
            tastedAt = "2026-10-05T19:40:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 8.0,
            waterTempC = 100,
            volumeMl = 110,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 93,
            endurance = EnduranceLevel.TEN_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.MEDIUM,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("老枞木味", "粽叶香", "兰花香", "岩韵", "喉韵深长"),
            notes = "沸水高冲快出，前 3 泡兰底枞韵齐发，中段木质甘甜极稳，9 泡仍有余韵。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-10-05T20:10:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "已醒茶",
            steepCurve = SteepCurveRecord(
                earlySeconds = "5s / 5s / 7s",
                earlyNotes = "枞味幽兰，水路细腻",
                midSeconds = "10s / 15s / 22s",
                midNotes = "粽叶木香突出，喉底生津",
                lateSeconds = "35s / 50s / 70s",
                lateNotes = "甘甜清润，不显水味",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "武夷正岩老枞水仙",
                category = TeaCategory.OOLONG,
                status = TeaStatus.DRINKING,
                brand = "武夷岩茶作坊",
                origin = "福建武夷山正岩产区",
                harvestYear = 2025,
                standardCode = "GB/T 18745",
                grade = "特级",
                purchasePrice = 480.0,
                netWeightG = 100.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_wuyi_shuixian",
                codexEntryName = "武夷水仙",
                purchaseChannel = "线下茶城",
                craftFeatures = "春茶 · 中足火炭焙 · 正岩老枞",
                latestGbScore = gbWeighted,
                latestPersonalScore = 93,
                repurchaseIntent = RepurchaseIntent.MUST_BUY,
                flavorTags = dailySession.flavorTags,
                createdAt = created,
                updatedAt = dailySession.updatedAt,
            ),
            sessions = listOf(dailySession, gbSession),
        )
    }

    private val blackDianhong: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}black_dianhong"
        val media = sampleMediaRefs("black_dianhong")
        val created = "2026-06-08T09:00:00Z"
        val session = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}black_dianhong_1",
            teaId = teaId,
            tastedAt = "2026-06-09T15:30:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 5.0,
            waterTempC = 92,
            volumeMl = 110,
            factorScores = GbFactorScores(shape = 87, liquorColor = 88, aroma = 88, taste = 87, infusedLeaf = 86),
            gbWeightedScore = 0.0,
            personalScore = 88,
            endurance = EnduranceLevel.FIVE_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.MEDIUM,
            repurchaseIntent = RepurchaseIntent.DAILY,
            flavorTags = listOf("烤红薯", "花蜜甜", "顺滑", "甜润"),
            notes = "92℃ 沿杯壁柔水注入避免出酸，蜜薯甜香浓郁，高性价比日常口粮红茶。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-06-09T15:50:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "纯净水",
            wakingState = "免洗茶",
            steepCurve = SteepCurveRecord(
                earlySeconds = "6s / 8s / 10s",
                earlyNotes = "焦糖蜜薯香扑鼻，甜润柔和",
                midSeconds = "15s / 22s",
                midNotes = "汤感甜顺无涩，尾段花果感",
                lateSeconds = "35s / 50s",
                lateNotes = "保持甜水感，收尾干净",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "凤庆古树滇红功夫茶",
                category = TeaCategory.BLACK,
                status = TeaStatus.DRINKING,
                brand = "凤庆古茶社",
                origin = "云南临沧凤庆",
                harvestYear = 2026,
                standardCode = "GB/T 13738.2",
                grade = "一级",
                purchasePrice = 168.0,
                netWeightG = 150.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_dianhong",
                codexEntryName = "滇红功夫茶",
                purchaseChannel = "淘宝茶店",
                craftFeatures = "春茶 · 大叶种功夫红茶 · 金毫显露",
                latestGbScore = null,
                latestPersonalScore = 88,
                repurchaseIntent = RepurchaseIntent.DAILY,
                flavorTags = session.flavorTags,
                createdAt = created,
                updatedAt = session.updatedAt,
            ),
            sessions = listOf(session),
        )
    }

    private val darkFuzhuan: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}dark_fuzhuan"
        val media = sampleMediaRefs("dark_fuzhuan")
        val created = "2026-07-01T14:00:00Z"
        val gbProfile = GbEvalProfile.COMPRESSED
        val gbScores = GbFactorScores(shape = 86, liquorColor = 88, aroma = 89, taste = 88, infusedLeaf = 85)
        val gbWeighted = GbScoringEngine.calculateWeightedScore(gbProfile, gbScores)
        val session = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}dark_fuzhuan_gb",
            teaId = teaId,
            tastedAt = "2026-07-02T20:00:00Z",
            vessel = BrewVessel.ZISHA,
            leafGrams = 7.0,
            waterTempC = 100,
            volumeMl = 160,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 87,
            endurance = EnduranceLevel.TEN_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.DAILY,
            flavorTags = listOf("菌花香", "陈香", "醇厚", "顺滑"),
            notes = "金花茂盛均匀，紫砂壶沸水润茶 1 次后出汤橙红明亮，菌花香正且暖胃耐泡。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-07-02T20:30:00Z",
            gbEvalProfile = gbProfile,
            factorSelections = buildFactorSelections(
                scores = gbScores,
                shapeSummary = "砖面平整 · 内部金花茂盛",
                liquorSummary = "橙红透亮 · 干净无浑浊",
                aromaSummary = "菌花香纯正 · 伴随柔和陈香",
                tasteSummary = "醇和甜滑 · 越泡越甘",
                leafSummary = "黑褐尚匀 · 梗叶柔韧",
            ),
            evalMode = TastingEvalMode.GB_STANDARD,
            waterType = "山泉水",
            wakingState = "温润泡1次",
            steepCurve = SteepCurveRecord(
                earlySeconds = "10s / 10s / 12s",
                earlyNotes = "菌花香清正，茶汤甘滑",
                midSeconds = "18s / 25s / 35s",
                midNotes = "醇厚甜润，喉底舒适",
                lateSeconds = "50s / 80s",
                lateNotes = "甘甜绵长，适合焖泡",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "安化手筑金花茯砖",
                category = TeaCategory.DARK,
                status = TeaStatus.AGING,
                brand = "安化老厂",
                origin = "湖南益阳安化",
                harvestYear = 2021,
                standardCode = "GB/T 32719.5",
                grade = "一级",
                purchasePrice = 240.0,
                netWeightG = 400.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                purchaseChannel = "线下茶城",
                craftFeatures = "手筑紧压 · 发花工艺 · 干仓陈化",
                latestGbScore = gbWeighted,
                latestPersonalScore = 87,
                repurchaseIntent = RepurchaseIntent.DAILY,
                flavorTags = session.flavorTags,
                createdAt = created,
                updatedAt = session.updatedAt,
            ),
            sessions = listOf(session),
        )
    }

    private val puerhYiwu: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}puerh_yiwu"
        val media = sampleMediaRefs("puerh_yiwu")
        val created = "2025-11-12T10:00:00Z"
        val gbProfile = GbEvalProfile.COMPRESSED
        val gbScores = GbFactorScores(shape = 90, liquorColor = 90, aroma = 91, taste = 93, infusedLeaf = 89)
        val gbWeighted = GbScoringEngine.calculateWeightedScore(gbProfile, gbScores)

        // 历史国标审评（新茶入仓评估）
        val gbSession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}puerh_yiwu_gb",
            teaId = teaId,
            tastedAt = "2025-11-15T14:30:00Z",
            vessel = BrewVessel.EVAL_CUP,
            leafGrams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 91,
            endurance = EnduranceLevel.TEN_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.MEDIUM,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("蜜香", "兰花香", "冰糖甜", "水路细腻"),
            notes = "入仓基准审评：条索肥壮银毫显，汤感柔甜厚实，苦涩极低且后段冰糖韵显著。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2025-11-15T15:00:00Z",
            gbEvalProfile = gbProfile,
            factorSelections = buildFactorSelections(
                scores = gbScores,
                shapeSummary = "饼面端正松紧适中 · 条索肥壮显毫",
                liquorSummary = "金黄透亮 · 油润有光圈",
                aromaSummary = "蜜兰花香高扬 · 挂杯持久",
                tasteSummary = "水路细腻饱满 · 回甘生津迅猛",
                leafSummary = "黄绿肥厚柔韧 · 活性足",
            ),
            evalMode = TastingEvalMode.GB_STANDARD,
            isBestBrew = false,
        )

        // 最新日常复评（标为最佳泡法，演示一茶多评与功夫泡参数带入茶桌）
        val dailySession = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}puerh_yiwu_daily",
            teaId = teaId,
            tastedAt = "2026-12-20T16:00:00Z",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 7.5,
            waterTempC = 98,
            volumeMl = 110,
            factorScores = gbScores,
            gbWeightedScore = gbWeighted,
            personalScore = 94,
            endurance = EnduranceLevel.TEN_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.MEDIUM,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("蜜兰香", "冰糖甜", "水路细腻", "回甘生津", "山场气韵"),
            notes = "干仓转化 4 年后复评：涩感已退净，98℃ 高注低斟，前中段香溶入水、尾水甜如冰糖。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-12-20T16:40:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "撬饼醒茶 14 天 · 温润泡1次",
            steepCurve = SteepCurveRecord(
                earlySeconds = "6s / 6s / 8s",
                earlyNotes = "蜜兰花香扬，汤柔水细",
                midSeconds = "10s / 14s / 18s",
                midNotes = "饱满稠滑，喉底清凉生津",
                lateSeconds = "28s / 40s / 60s",
                lateNotes = "冰糖甜持久，十余泡不掉水",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "易武麻黑古树生普（357g 饼）",
                category = TeaCategory.PUERH,
                status = TeaStatus.AGING,
                brand = "易武手工初制所",
                origin = "云南西双版纳勐腊易武",
                harvestYear = 2022,
                standardCode = "GB/T 22111",
                grade = "特级",
                purchasePrice = 980.0,
                netWeightG = 357.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                purchaseChannel = "产区直收",
                craftFeatures = "头春古树 · 石磨压饼 · 昆明干仓",
                latestGbScore = gbWeighted,
                latestPersonalScore = 94,
                repurchaseIntent = RepurchaseIntent.MUST_BUY,
                flavorTags = dailySession.flavorTags,
                createdAt = created,
                updatedAt = dailySession.updatedAt,
            ),
            sessions = listOf(dailySession, gbSession),
        )
    }

    private val puerhMenghai: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}puerh_menghai"
        val media = sampleMediaRefs("puerh_menghai")
        val created = "2026-03-14T11:00:00Z"
        val session = TastingSession(
            sessionId = "${SAMPLE_SESSION_ID_PREFIX}puerh_menghai_1",
            teaId = teaId,
            tastedAt = "2026-12-10T20:30:00Z",
            vessel = BrewVessel.ZISHA,
            leafGrams = 8.0,
            waterTempC = 100,
            volumeMl = 160,
            factorScores = GbFactorScores(shape = 86, liquorColor = 89, aroma = 87, taste = 88, infusedLeaf = 86),
            gbWeightedScore = 0.0,
            personalScore = 88,
            endurance = EnduranceLevel.TEN_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.DAILY,
            flavorTags = listOf("陈香", "糯米香", "枣香", "稠厚米汤感", "顺滑"),
            notes = "4 年干仓退净堆味，紫砂壶沸水润茶 1 次即出汤，红浓剔透，糯滑甘甜，饭后刮油解腻极佳。",
            dryPhotoRef = media.dryRef,
            liquorPhotoRef = media.liquorRef,
            leafPhotoRef = media.leafRef,
            updatedAt = "2026-12-10T21:00:00Z",
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "撬饼醒茶 · 温润泡1次",
            steepCurve = SteepCurveRecord(
                earlySeconds = "8s / 8s / 10s",
                earlyNotes = "汤色红浓透亮，糯香甜滑",
                midSeconds = "15s / 20s / 28s",
                midNotes = "米汤稠厚度佳，枣香明显",
                lateSeconds = "45s / 70s",
                lateNotes = "甘润温和，越喝越甜",
            ),
            isBestBrew = true,
        )
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "勐海发酵熟饼（7572 风格）",
                category = TeaCategory.PUERH,
                status = TeaStatus.DRINKING,
                brand = "勐海茶厂风味",
                origin = "云南西双版纳勐海",
                harvestYear = 2020,
                standardCode = "GB/T 22111",
                grade = "一级",
                purchasePrice = 198.0,
                netWeightG = 357.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_puer_shucha",
                codexEntryName = "云南普洱熟茶（勐海味）",
                purchaseChannel = "线下茶城",
                craftFeatures = "熟茶 · 适度渥堆 · 4 年干仓退堆",
                latestGbScore = null,
                latestPersonalScore = 88,
                repurchaseIntent = RepurchaseIntent.DAILY,
                flavorTags = session.flavorTags,
                createdAt = created,
                updatedAt = session.updatedAt,
            ),
            sessions = listOf(session),
        )
    }

    private val puerhBanzhang: SampleTeaBundle by lazy {
        val teaId = "${SAMPLE_TEA_ID_PREFIX}puerh_banzhang"
        val media = sampleMediaRefs("puerh_banzhang")
        SampleTeaBundle(
            tea = TeaItem(
                teaId = teaId,
                name = "老班章古树春茶试喝样",
                category = TeaCategory.PUERH,
                status = TeaStatus.WISHLIST,
                brand = "布朗山茶庄",
                origin = "云南西双版纳勐海布朗山",
                harvestYear = 2026,
                standardCode = "GB/T 22111",
                grade = "特级",
                purchasePrice = 96.0,
                netWeightG = 8.0,
                coverDryRef = media.dryRef,
                coverLiquorRef = media.liquorRef,
                coverLeafRef = media.leafRef,
                packagingPhotoRefs = listOf(media.pkgRef),
                codexEntryId = "codex_builtin_banzhang",
                codexEntryName = "班章茶",
                purchaseChannel = "茶友派样",
                craftFeatures = "头春单泡样 · 生茶 · 待开泡评测",
                latestGbScore = null,
                latestPersonalScore = null,
                repurchaseIntent = RepurchaseIntent.UNDECIDED,
                flavorTags = emptyList(),
                createdAt = "2026-12-28T09:00:00Z",
                updatedAt = "2026-12-28T09:00:00Z",
            ),
            sessions = emptyList(),
        )
    }

    /** 七大茶类每类各 1 款标杆示例茶（严格按 [TeaCategory.entries] 顺序排列）。 */
    fun allCategoryRepresentativeBundles(): List<SampleTeaBundle> = listOf(
        greenLongjing,
        whiteBaimudan,
        yellowJunshan,
        oolongShuixian,
        blackDianhong,
        darkFuzhuan,
        puerhYiwu,
    )

    /** 获取指定茶类对应的单款标杆示例茶。 */
    fun bundleForCategory(category: TeaCategory): SampleTeaBundle = when (category) {
        TeaCategory.GREEN -> greenLongjing
        TeaCategory.WHITE -> whiteBaimudan
        TeaCategory.YELLOW -> yellowJunshan
        TeaCategory.OOLONG -> oolongShuixian
        TeaCategory.BLACK -> blackDianhong
        TeaCategory.DARK -> darkFuzhuan
        TeaCategory.PUERH -> puerhYiwu
    }

    /** 按茶类集合挑选示例茶（按 [TeaCategory.entries] 固定顺序去重返回）。 */
    fun bundlesForCategories(categories: Collection<TeaCategory>): List<SampleTeaBundle> {
        val selected = categories.toSet()
        return TeaCategory.entries
            .filter { it in selected }
            .map(::bundleForCategory)
    }

    /** 获取指定体验包的完整示例茶列表。 */
    fun bundlesForPack(pack: TeaSamplePack): List<SampleTeaBundle> = when (pack) {
        TeaSamplePack.PUERH_SHOWCASE -> listOf(puerhYiwu, puerhMenghai, puerhBanzhang)
        TeaSamplePack.ALL_CATEGORIES -> allCategoryRepresentativeBundles()
    }

    private fun buildFactorSelections(
        scores: GbFactorScores,
        shapeSummary: String,
        liquorSummary: String,
        aromaSummary: String,
        tasteSummary: String,
        leafSummary: String,
    ): GbFactorSelectionMap = GbFactorSelectionMap(
        shape = GbFactorSelection(tier = GbQualityTier.fromScore(scores.shape), summary = shapeSummary),
        liquorColor = GbFactorSelection(tier = GbQualityTier.fromScore(scores.liquorColor), summary = liquorSummary),
        aroma = GbFactorSelection(tier = GbQualityTier.fromScore(scores.aroma), summary = aromaSummary),
        taste = GbFactorSelection(tier = GbQualityTier.fromScore(scores.taste), summary = tasteSummary),
        infusedLeaf = GbFactorSelection(tier = GbQualityTier.fromScore(scores.infusedLeaf), summary = leafSummary),
    )
}

/** 快捷判断当前茶卡是否为内置示例茶。 */
val TeaItem.isSample: Boolean
    get() = TeaSampleCatalog.isSampleTeaId(teaId)
