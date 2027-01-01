package com.teago.domain

/** 单泡国标审评计时与中途操作提示步骤。 */
data class GbSteepStep(
    val title: String,
    val durationSec: Int,
    val midAlertSec: Int? = null,
    val midHint: String? = null,
    val focusTip: String,
    val isPrimaryEval: Boolean = false,
)

/** GB/T 23776-2018 §5.3.2 各类茶审评冲泡参数与泡次方案。 */
data class GbBrewProtocol(
    val profile: GbEvalProfile,
    val methodName: String,
    val vessel: BrewVessel,
    val grams: Double,
    val waterTempC: Int,
    val volumeMl: Int,
    val evalSequenceTip: String,
    val steps: List<GbSteepStep>,
)

/** GB/T 23776-2018 附录 B 单因子甲/乙/丙分档品质评语基准。 */
data class GbFactorTierCriterion(
    val factorName: String,
    val weightPct: Int,
    val gradeA: String,
    val gradeB: String,
    val gradeC: String,
)

/** GB/T 23776-2018 附录 B 对应审评形态的完整五因子基准表。 */
data class GbAppendixBRubric(
    val profile: GbEvalProfile,
    val criteria: List<GbFactorTierCriterion>,
)

/** GB/T 30766-2014 茶叶分类标准节点。 */
data class GbCategoryTreeNode(
    val title: String,
    val groupType: String,
    val processCore: String,
    val subTypes: List<String>,
)

/** GB/T 30375-2026《茶叶贮存》分茶类温湿度规范。 */
data class GbStorageRule(
    val teaType: String,
    val tempLimit: String,
    val humidityLimit: String,
    val tip: String,
)

/** 国家茶叶产品与地理标志标准结构化速查卡（28 份核心实标整理）。 */
data class GbProductStandardSpec(
    val code: String,
    val shortName: String,
    val title: String,
    val category: TeaCategory?,
    val categoryBadge: String,
    val scopeAndTypes: String,
    val topGradeSensory: String,
    val standardGradeSensory: String,
    val keyMetrics: String,
    val keywords: List<String>,
    val isGeneralRule: Boolean = false,
)

/**
 * 茶叶国家标准离线知识库目录：
 * 依据 GB/T 23776-2018（审评方法与附录 B）、GB/T 30766-2014（茶叶分类）、
 * GB/T 30375-2026（茶叶贮存）及 28 份核心茶叶产品/地理标志国标整理，供评茶实操与茶谱国标速查使用。
 */
object GbStandardsCatalog {

    /** 国标通用感官审评流程顺序提示。 */
    const val EVAL_FLOW_BANNER = "外形(干茶) → 冲泡 → 汤色 → 香气(热75℃/温45℃/冷三嗅) → 滋味(50℃) → 叶底"

    const val STORAGE_STANDARD_CODE = "GB/T 30375-2026"
    const val STORAGE_STANDARD_NOTE = "相对湿度统一 < 70%，库房需配备温湿度监测，货垛防潮离地、距墙 ≥ 50cm，严防串味与污染（2027-05-01 替代 2013 版）。"

    /** 柱形审评杯与盖碗审评计时方案（GB/T 23776-2018 §5.3.2）。 */
    fun brewProtocolFor(profile: GbEvalProfile): GbBrewProtocol = when (profile) {
        GbEvalProfile.GREEN -> GbBrewProtocol(
            profile = profile,
            methodName = "绿茶·柱形杯审评法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比加盖泡 4min，依次按汤色 → 香气 → 滋味 → 叶底审评",
            steps = listOf(
                GbSteepStep("标准 4min", 240, focusTip = "出汤评汤色，热/温/冷嗅杯中香，50℃尝滋味，白色叶底盘看叶底", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.BLACK_CONGOU -> GbBrewProtocol(
            profile = profile,
            methodName = "工夫/小种红茶·柱形杯法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比加盖泡 5min，关注金圈、红艳汤色与甜醇鲜爽度",
            steps = listOf(
                GbSteepStep("标准 5min", 300, focusTip = "评汤色红亮度，热温冷三嗅糖香/花果香，50℃尝滋味", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.BLACK_BROKEN -> GbBrewProtocol(
            profile = profile,
            methodName = "红碎茶·柱形杯审评法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比加盖泡 5min，侧重香气鲜爽度与滋味浓强度",
            steps = listOf(
                GbSteepStep("标准 5min", 300, focusTip = "滤出茶汤，依次评汤色、香气（高爽鲜纯）与浓强滋味", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.OOLONG -> GbBrewProtocol(
            profile = profile,
            methodName = "乌龙茶·盖碗三泡法",
            vessel = BrewVessel.GAIWAN,
            grams = 5.0,
            waterTempC = 100,
            volumeMl = 110,
            evalSequenceTip = "110ml 盖碗 5g 沸水三泡法，以第 2 泡为主评，综合第 1、3 泡统筹评判（柱形杯法：条形5min/颗粒6min）",
            steps = listOf(
                GbSteepStep("第1泡 2:00", 120, midAlertSec = 60, midHint = "1min 到：揭盖热嗅盖香", focusTip = "1min 嗅盖香，2min 沥汤评汤色与滋味"),
                GbSteepStep("第2泡·主评 3:00", 180, midAlertSec = 90, midHint = "1~2min：揭盖嗅杯盖香", focusTip = "第 2 泡为主评泡：统筹评判汤色、品种香与醇厚滋味", isPrimaryEval = true),
                GbSteepStep("第3泡 5:00", 300, midAlertSec = 150, midHint = "2~3min：嗅盖香", focusTip = "5min 出汤评耐泡度与回味，倒白瓷盘看做青叶底"),
            ),
        )
        GbEvalProfile.DARK_LOOSE -> GbBrewProtocol(
            profile = profile,
            methodName = "黑茶(散茶)·柱形杯两泡法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比两次冲泡：汤色以第 1 泡为主，香气、滋味以第 2 泡为主",
            steps = listOf(
                GbSteepStep("第1泡 2:00", 120, focusTip = "第 1 泡主评汤色，嗅杯中叶底香，初尝滋味"),
                GbSteepStep("第2泡·主评 5:00", 300, focusTip = "第 2 泡主评香气纯度、醇厚滋味及叶底嫩匀度", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.COMPRESSED -> GbBrewProtocol(
            profile = profile,
            methodName = "紧压茶·柱形杯两泡法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "按紧压程度首泡 2~5min、次泡 5~8min，结果以第 2 泡为主、结合第 1 泡评判",
            steps = listOf(
                GbSteepStep("第1泡 3:00", 180, focusTip = "浸润舒展（视紧压度 2~5min），评汤色与杯底热香"),
                GbSteepStep("第2泡·主评 6:00", 360, focusTip = "第 2 泡为主（5~8min），重点评内质香气、醇和滋味与叶底", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.WHITE -> GbBrewProtocol(
            profile = profile,
            methodName = "白茶·柱形杯审评法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比加盖泡 5min，重点审评毫香显露度与清甜毫味",
            steps = listOf(
                GbSteepStep("标准 5min", 300, focusTip = "评杏黄/浅杏汤色、毫香与清鲜醇爽滋味，观软嫩叶底", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.YELLOW -> GbBrewProtocol(
            profile = profile,
            methodName = "黄茶·柱形杯审评法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "1:50 茶水比加盖泡 5min，注意嫩黄明亮汤色与甜香鲜爽感",
            steps = listOf(
                GbSteepStep("标准 5min", 300, focusTip = "评嫩黄汤色、嫩香/栗香/锅巴香及甘爽滋味", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.SCENTED -> GbBrewProtocol(
            profile = profile,
            methodName = "花茶·两泡法(150ml 审评杯)",
            vessel = BrewVessel.EVAL_CUP,
            grams = 3.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "捡除干花等夹杂物后 3g/150ml 两泡：首泡评鲜灵纯度，次泡评浓度持久度",
            steps = listOf(
                GbSteepStep("第1泡 3:00", 180, focusTip = "第 1 泡 3min：评汤色、花香鲜灵度与纯度、初尝滋味"),
                GbSteepStep("第2泡 5:00", 300, focusTip = "第 2 泡 5min：评花香浓度与持久性、浓醇滋味与叶底", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.TEABAG -> GbBrewProtocol(
            profile = profile,
            methodName = "袋泡茶·柱形杯法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 2.0,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "整袋入 150ml 沸水加盖 3min，开盖上下提动两次（间隔 1min）至 5min 沥汤",
            steps = listOf(
                GbSteepStep("标准 5min", 300, midAlertSec = 120, midHint = "3min 到：开盖上下提动袋茶两次（间隔1min）再合盖", focusTip = "5min 沥汤评汤色、香气、滋味，并检查滤袋完整性", isPrimaryEval = true),
            ),
        )
        GbEvalProfile.POWDER -> GbBrewProtocol(
            profile = profile,
            methodName = "粉茶·碗泡搅拌法",
            vessel = BrewVessel.EVAL_CUP,
            grams = 0.6,
            waterTempC = 100,
            volumeMl = 150,
            evalSequenceTip = "0.6g 茶粉置 240ml 评茶碗，注 150ml 沸水定时 3min 并茶筅搅拌，不评叶底",
            steps = listOf(
                GbSteepStep("标准 3min", 180, focusTip = "茶筅搅拌后依次审评汤色、香气与细腻滋味（叶底权重 0%）", isPrimaryEval = true),
            ),
        )
    }

    /** GB/T 23776-2018 附录 B（表 B.1 ~ B.11）分档品质评语基准。 */
    val appendixBRubrics: List<GbAppendixBRubric> = listOf(
        GbAppendixBRubric(
            GbEvalProfile.GREEN,
            listOf(
                GbFactorTierCriterion("外形", 25, "单芽至一芽二叶初展，造型有特色，嫩绿/翠绿油润、匀整净度好", "较嫩，造型较有特色，墨绿/黄绿较油润、尚匀整", "嫩度稍低，造型不明显，暗褐/陈灰、较匀整"),
                GbFactorTierCriterion("汤色", 10, "嫩绿明亮或绿明亮", "尚绿明亮或黄绿明亮", "深黄或黄绿欠亮或浑浊"),
                GbFactorTierCriterion("香气", 25, "高爽有栗香或有嫩香或带花香", "清香，尚高爽，火工香", "尚纯，熟闷，老火"),
                GbFactorTierCriterion("滋味", 30, "甘鲜或鲜醇，醇厚鲜爽，浓醇鲜爽", "清爽，浓尚醇，尚醇厚", "尚醇，浓涩，青涩"),
                GbFactorTierCriterion("叶底", 10, "嫩匀多芽，较嫩绿明亮，匀齐", "嫩匀有芽，绿明亮，尚匀齐", "尚嫩，黄绿，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.BLACK_CONGOU,
            listOf(
                GbFactorTierCriterion("外形", 25, "细紧或紧结壮结，露锋苗，乌黑油润或棕褐显金毫，匀整净度好", "较细紧较乌润，匀整净度较好", "紧实尚乌润，尚匀整净度尚好"),
                GbFactorTierCriterion("汤色", 10, "橙红明亮或红明亮", "尚红亮", "尚红欠亮"),
                GbFactorTierCriterion("香气", 25, "嫩香，嫩甜香，花果香", "高，有甜香", "纯正"),
                GbFactorTierCriterion("滋味", 30, "鲜醇或甘醇或醇厚鲜爽", "醇厚", "尚醇"),
                GbFactorTierCriterion("叶底", 10, "细嫩多芽或有芽，红明亮", "嫩软略有芽，红尚亮", "尚嫩多筋，尚红亮"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.BLACK_BROKEN,
            listOf(
                GbFactorTierCriterion("外形", 20, "嫩度好，锋苗显露，颗粒匀整净度好，鲜活油润", "嫩度较好有锋苗，尚鲜活油润", "嫩度稍低带细茎，色欠鲜活"),
                GbFactorTierCriterion("汤色", 10, "依品类不同，清澈明亮", "较明亮", "欠明亮或有浑浊"),
                GbFactorTierCriterion("香气", 30, "高爽或高鲜、纯正、有嫩茶香", "较高爽、较高鲜", "尚纯，熟、老火或青气"),
                GbFactorTierCriterion("滋味", 30, "醇厚鲜爽，浓醇鲜爽", "浓厚或浓烈，尚醇厚鲜爽", "尚醇，浓涩，青涩"),
                GbFactorTierCriterion("叶底", 10, "嫩匀多芽尖，明亮匀齐", "嫩尚匀，尚明亮匀齐", "尚嫩尚亮，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.OOLONG,
            listOf(
                GbFactorTierCriterion("外形", 20, "重实紧结，品种/地域特征明显，色泽油润，匀整净度好", "较重实较壮结，有品种/地域特征，较匀整", "尚紧实壮实，带黄片或黄头，色欠润欠匀整"),
                GbFactorTierCriterion("汤色", 5, "蜜黄加深至橙红，要求清澈明亮", "色度依工艺而定，较明亮", "多沉淀，欠亮"),
                GbFactorTierCriterion("香气", 30, "品种/地域特征明显，花香/花果香浓郁，优雅纯正", "特征尚明显，有花香/花果香但浓郁纯正度稍差", "花果香不明显，略带粗气或老火香"),
                GbFactorTierCriterion("滋味", 35, "浓厚甘醇或醇厚滑爽", "浓醇较爽，尚醇厚滑爽", "浓尚醇，略有粗糙感"),
                GbFactorTierCriterion("叶底", 10, "叶质肥厚软亮，做青好", "叶质较软亮，做青较好", "稍硬，青暗，做青一般"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.DARK_LOOSE,
            listOf(
                GbFactorTierCriterion("外形", 20, "肥硕或壮结、或显毫，油润匀整净度好", "尚壮结或较紧结，有毫，尚匀润", "壮实或紧实或粗实，尚匀净"),
                GbFactorTierCriterion("汤色", 15, "依后发酵程度红浓、橙红、橙黄，明亮", "红浓/橙红/橙黄，尚明亮", "红浓暗或深黄或黄绿欠亮/浑浊"),
                GbFactorTierCriterion("香气", 25, "香气纯正、无杂气味，香高爽", "香气较高尚纯正，无杂气味", "尚纯"),
                GbFactorTierCriterion("滋味", 30, "醇厚，回味甘爽", "较醇厚", "尚醇"),
                GbFactorTierCriterion("叶底", 10, "嫩匀多芽，明亮匀齐", "尚嫩匀略有芽，尚匀齐", "尚柔软尚明，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.COMPRESSED,
            listOf(
                GbFactorTierCriterion("外形", 20, "形状完全符合规格，松紧度适中表面平整", "符合规格，松紧适中尚平整", "基本符合规格，松紧较适合"),
                GbFactorTierCriterion("汤色", 10, "依茶类不同，明亮", "尚明亮", "欠亮或浑浊"),
                GbFactorTierCriterion("香气", 30, "香气纯正、高爽，无杂异气味", "尚纯正，无杂异气味", "尚纯，有烟气、微粗等"),
                GbFactorTierCriterion("滋味", 35, "醇厚，有回味", "醇和", "尚醇和"),
                GbFactorTierCriterion("叶底", 5, "黄褐或黑褐，匀齐", "黄褐或黑褐，尚匀齐", "黄褐或黑褐，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.WHITE,
            listOf(
                GbFactorTierCriterion("外形", 25, "单芽至一芽二叶初展，芽毫肥壮，白毫显露匀整洁净", "芽较瘦小但有特色，银绿鲜活白毫显", "嫩度较低，暗褐或红褐，较匀整"),
                GbFactorTierCriterion("汤色", 10, "杏黄、嫩黄明亮，浅白明亮", "尚绿黄明亮或黄绿明亮", "深黄或泛红或浑浊"),
                GbFactorTierCriterion("香气", 25, "嫩香或清香，毫香显", "清香，尚有毫香", "尚纯，或有醇气或有青气"),
                GbFactorTierCriterion("滋味", 30, "毫味明显，甘和鲜爽或甘鲜", "醇厚较鲜爽", "尚醇，浓稍涩，青涩"),
                GbFactorTierCriterion("叶底", 10, "全芽或一芽一二叶，软嫩灰绿明亮、匀齐", "尚软嫩匀，尚灰绿明亮", "尚嫩，黄绿有红叶，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.YELLOW,
            listOf(
                GbFactorTierCriterion("外形", 25, "细嫩，单芽至一芽二叶初展，嫩黄或金黄油润匀整", "较细嫩，褐黄或绿带黄较油润尚匀整", "嫩度稍低，暗褐或深黄欠匀整"),
                GbFactorTierCriterion("汤色", 10, "嫩黄明亮", "尚黄明亮或黄明亮", "深黄或绿黄欠亮或浑浊"),
                GbFactorTierCriterion("香气", 25, "嫩香或嫩栗香，有甜香", "高爽，较高爽", "尚纯，熟闷，老火"),
                GbFactorTierCriterion("滋味", 30, "醇厚甘爽，醇爽", "浓厚或尚醇厚，较爽", "尚醇或浓涩"),
                GbFactorTierCriterion("叶底", 10, "细嫩多芽或嫩厚多芽，嫩黄明亮匀齐", "嫩匀有芽，黄明亮尚匀齐", "尚嫩，黄尚明，欠匀齐"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.SCENTED,
            listOf(
                GbFactorTierCriterion("外形", 20, "细紧或壮结，多毫或锋苗显，尚嫩绿或嫩黄油润", "较细紧较紧结，有毫尚匀整", "紧实或壮实，黄绿或黄褐较匀整"),
                GbFactorTierCriterion("汤色", 5, "嫩黄明亮或尚嫩绿明亮", "黄明亮或黄绿明亮", "深黄或黄绿欠亮或浑浊"),
                GbFactorTierCriterion("香气", 35, "鲜灵、浓郁、纯正、持久", "较鲜灵、较浓郁、较纯正尚持久", "尚浓郁、尚鲜、较纯正"),
                GbFactorTierCriterion("滋味", 30, "甘醇或醇厚，鲜爽，花香明显", "浓厚或较醇厚", "熟，浓涩，青涩"),
                GbFactorTierCriterion("叶底", 10, "细嫩多芽或嫩厚多芽，黄绿明亮", "嫩匀有芽，黄明亮", "尚嫩，黄明"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.TEABAG,
            listOf(
                GbFactorTierCriterion("外形", 10, "滤纸质量优，包装规范，完全符合标准要求", "滤纸较优，包装规范完整", "滤纸质量较差，包装有欠缺"),
                GbFactorTierCriterion("汤色", 20, "色泽依茶类不同，清澈明亮", "较明亮", "欠明亮或有浑浊"),
                GbFactorTierCriterion("香气", 30, "高鲜、纯正、有嫩茶香", "高爽或较高鲜", "尚纯，熟、老火或青气"),
                GbFactorTierCriterion("滋味", 30, "鲜醇、甘鲜、醇厚鲜爽", "清爽、浓厚、尚醇厚", "尚醇或浓涩或青涩"),
                GbFactorTierCriterion("叶底", 10, "滤纸薄而均匀，过滤性好，无破损", "滤纸厚薄较均匀，无破损", "掉线或有破损"),
            ),
        ),
        GbAppendixBRubric(
            GbEvalProfile.POWDER,
            listOf(
                GbFactorTierCriterion("外形", 10, "嫩度好，细、匀、净，色鲜活", "嫩度较好，细匀净，色较鲜活", "嫩度稍低，细较匀净，色尚鲜活"),
                GbFactorTierCriterion("汤色", 20, "色泽依茶类不同，色彩鲜艳", "色彩尚鲜艳", "色彩较差"),
                GbFactorTierCriterion("香气", 35, "嫩香、嫩栗香，清高，花香", "清香，尚高，栗香", "尚纯，熟，老火，青气"),
                GbFactorTierCriterion("滋味", 35, "鲜醇爽口，醇厚甘爽，口感细腻", "浓厚，尚醇厚，口感较细腻", "尚醇，浓涩，青涩，有粗糙感"),
            ),
        ),
    )

    fun rubricFor(profile: GbEvalProfile): GbAppendixBRubric =
        appendixBRubrics.first { it.profile == profile }

    /** GB/T 30766-2014《茶叶分类》六大基本茶类 + 再加工茶完整树。 */
    val gbCategoryTree: List<GbCategoryTreeNode> = listOf(
        GbCategoryTreeNode("绿茶", "六大基本茶类", "杀青（钝化酶活性）→ 揉捻 → 干燥", listOf("炒青绿茶", "烘青绿茶", "晒青绿茶", "蒸青绿茶")),
        GbCategoryTreeNode("白茶", "六大基本茶类", "萎凋 → 干燥（微发酵，不炒不揉）", listOf("芽型（白毫银针）", "芽叶型（白牡丹）", "多叶型（贡眉/寿眉）")),
        GbCategoryTreeNode("黄茶", "六大基本茶类", "杀青 → 揉捻 → 闷黄 → 干燥（湿热黄变）", listOf("芽型", "芽叶型", "多叶型")),
        GbCategoryTreeNode("乌龙茶", "六大基本茶类", "萎凋 → 做青（绿叶红边）→ 杀青 → 揉捻 → 干燥", listOf("闽南乌龙（圆结/卷曲）", "闽北乌龙（条形）", "广东乌龙（条形）", "台湾乌龙（颗粒）", "其他乌龙")),
        GbCategoryTreeNode("红茶", "六大基本茶类", "萎凋 → 揉捻（切）→ 发酵（酶促氧化）→ 干燥", listOf("红碎茶（颗粒/碎片）", "工夫红茶（条形）", "小种红茶（熏松烟条形）")),
        GbCategoryTreeNode("黑茶", "六大基本茶类", "杀青 → 揉捻 → 渥堆（后发酵）→ 干燥", listOf("湖南黑茶", "四川黑茶", "湖北黑茶", "广西黑茶", "云南黑茶", "其他黑茶")),
        GbCategoryTreeNode("再加工茶", "再加工茶（§4.7）", "以成品茶叶为原料，经二次特定工艺加工", listOf("花茶（天然香花窨制）", "紧压茶（汽蒸压制成型）", "袋泡茶（过滤材料封装）", "粉茶（研磨细粉）")),
    )

    /** GB/T 30375-2026《茶叶贮存》分茶类温湿度规范。 */
    val storageRules: List<GbStorageRule> = listOf(
        GbStorageRule("特种绿茶", "< 10℃", "< 70%", "龙井、碧螺春、黄山毛峰等宜低温密封避光防串味"),
        GbStorageRule("大宗绿茶", "< 25℃", "< 70%", "避光密封、防吸湿返潮"),
        GbStorageRule("红茶", "< 25℃", "< 70%", "正山小种、祁红、滇红等避光干燥存放"),
        GbStorageRule("乌龙茶", "< 25℃", "< 70%", "清香型乌龙宜 < 10℃ 冷藏保鲜；浓香/陈香常温干燥"),
        GbStorageRule("黄茶", "< 25℃", "< 70%", "芽型、芽叶型黄茶宜 < 10℃ 低温贮存"),
        GbStorageRule("白茶", "< 30℃", "< 70%", "白毫银针、白牡丹、寿眉等适于干燥通风长期陈化"),
        GbStorageRule("黑茶", "< 30℃", "< 70%", "六堡茶、安化黑茶、茯砖等干仓防潮，离地距墙 ≥50cm"),
        GbStorageRule("紧压茶", "< 30℃", "< 70%", "普洱饼/砖/沱、白茶饼等避光通风、防异味吸附"),
        GbStorageRule("花茶", "< 25℃", "< 70%", "茉莉花茶等密封保香防吸湿"),
    )

    /** 28 份茶叶产品及地理标志国家标准速查库（具体品种/地标在前，通用基本要求在后以保证匹配优先级）。 */
    val productStandards: List<GbProductStandardSpec> = listOf(
        GbProductStandardSpec(
            code = "GB/T 18650-2008",
            shortName = "龙井茶",
            title = "地理标志产品 龙井茶",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "保护范围：杭州西湖、钱塘、越州三产区；品种：龙井群体/龙井43等；分特级~五级共 6 级",
            topGradeSensory = "特级：扁平光润、挺直尖削、嫩绿鲜润；清香持久；鲜醇甘爽；汤嫩绿明亮清澈；叶底细嫩成朵",
            standardGradeSensory = "一级~五级：尚扁平挺直，绿润至深绿；清香至纯正；鲜醇爽口至尚醇",
            keyMetrics = "特~二级水分≤6.5%、灰分≤6.5%；水浸出物≥36.0%、粉末碎茶≤1.0%",
            keywords = listOf("龙井", "西湖龙井", "大佛龙井", "钱塘龙井", "越州龙井"),
        ),
        GbProductStandardSpec(
            code = "GB/T 18957-2008",
            shortName = "碧螺春",
            title = "地理标志产品 洞庭（山）碧螺春茶",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "苏州市吴中区太湖东山、西山；分特级一等、特级二等、一级、二级、三级共 5 级",
            topGradeSensory = "特级：条索纤细、卷曲成螺，银绿隐翠、满身披毫；馥郁花果鲜香；鲜爽甘甜；汤清澈碧绿",
            standardGradeSensory = "一级~三级：尚纤细卷曲至尚紧卷，披毫，清鲜爽口",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥34.0%，粗纤维≤11.0%",
            keywords = listOf("碧螺春", "洞庭碧螺春"),
        ),
        GbProductStandardSpec(
            code = "GB/T 19460-2008",
            shortName = "黄山毛峰",
            title = "地理标志产品 黄山毛峰茶",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "黄山市徽州区/黄山区/歙县等产区；分特级（一~三等）、一~三级（注：2026版将于2027-10-01替代）",
            topGradeSensory = "特级：形似雀舌、白毫显露、色呈象牙黄绿润；清香高长；鲜醇甘厚回甘；汤清澈杏黄/嫩绿",
            standardGradeSensory = "一级~三级：尚匀整显毫，清香纯正，鲜爽至尚醇",
            keyMetrics = "特/一级水分≤7.0%（二/三级≤7.5%），总灰分≤6.5%，水浸出物特级≥38.0%/一级≥36.0%/二三级≥34.0%",
            keywords = listOf("黄山毛峰"),
        ),
        GbProductStandardSpec(
            code = "GB/T 22737-2008",
            shortName = "信阳毛尖",
            title = "地理标志产品 信阳毛尖茶",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "信阳市浉河/平桥/罗山/光山等产区；分特级（特优/特一/特二）、一级、二级、三级",
            topGradeSensory = "特级：细圆光直、多白毫、色翠绿润；熟板栗香高爽；鲜醇回甘；汤嫩绿清澈明亮",
            standardGradeSensory = "一级~三级：尚细紧圆直，清香，醇爽至尚醇",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥35.0%，粗纤维≤11.0%",
            keywords = listOf("信阳毛尖", "毛尖"),
        ),
        GbProductStandardSpec(
            code = "GB/T 20354-2006",
            shortName = "安吉白茶",
            title = "地理标志产品 安吉白茶（高氨基酸绿茶）",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "浙江省安吉县白叶1号茶树品种；以绿茶工艺制作；分特级、一级、二级",
            topGradeSensory = "特级：形如凤羽、玉白显脉、鲜润匀整；清鲜高爽持久；鲜爽甘醇无苦涩；汤清澈鹅黄明亮；叶底玉白显绿脉",
            standardGradeSensory = "一级~二级：尚成凤羽形，浅绿间白脉，清香鲜爽",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥38.0%，粗纤维≤10.5%，富含高游离氨基酸（≥6.0%）",
            keywords = listOf("安吉白茶"),
        ),
        GbProductStandardSpec(
            code = "GB/T 22291-2017",
            shortName = "白茶",
            title = "白茶（银针/白牡丹/贡眉/寿眉）",
            category = TeaCategory.WHITE,
            categoryBadge = "白茶",
            scopeAndTypes = "白毫银针（单芽，特/一级）、白牡丹（一芽一二叶，特~三级）、贡眉（群体种，特~三级）、寿眉（一/二级）",
            topGradeSensory = "银针特级：芽针肥壮茸毛厚，银灰白有光泽，清纯毫香显露，清鲜醇爽毫味足；牡丹特级：灰绿润、清甜醇爽",
            standardGradeSensory = "贡眉/寿眉：叶态卷或尚紧卷，灰绿或墨绿，清甜醇爽至醇厚浓纯，汤橙黄至深黄",
            keyMetrics = "水分≤8.5%，总灰分≤6.5%，粉末≤1.0%（牡丹/贡眉/寿眉），水浸出物≥30%；GB/T 30375 可长期保存",
            keywords = listOf("白茶", "白毫银针", "白牡丹", "贡眉", "寿眉"),
        ),
        GbProductStandardSpec(
            code = "GB/T 21726-2018",
            shortName = "黄茶",
            title = "黄茶（芽型/芽叶型/多叶型/紧压型）",
            category = TeaCategory.YELLOW,
            categoryBadge = "黄茶",
            scopeAndTypes = "按原料工艺分 4 类：芽型（单芽/一芽一叶初展）、芽叶型、多叶型（一芽多叶/对夹叶）、紧压型",
            topGradeSensory = "芽型：针形或雀舌形，嫩黄，清鲜，鲜醇回甘，杏黄明亮；芽叶型：清高醇厚回甘，黄明亮",
            standardGradeSensory = "多叶型：卷略松、黄褐，纯正有锅巴香，醇和、深黄明亮；紧压型：规整紧实、褐黄、醇正醇和",
            keyMetrics = "芽/芽叶型水分≤6.5%、多叶型≤7.0%、紧压型≤9.0%；水浸出物≥32.0%",
            keywords = listOf("黄茶", "君山银针", "蒙顶黄芽", "霍山黄芽", "霍山黄大茶", "平阳黄汤", "远安鹿苑"),
        ),
        GbProductStandardSpec(
            code = "GB/T 13738.3-2012",
            shortName = "小种红茶",
            title = "红茶 第3部分：小种红茶",
            category = TeaCategory.BLACK,
            categoryBadge = "红茶",
            scopeAndTypes = "正山小种（武夷山桐木及保护区，特~三级）与烟小种（保护区外经松烟熏制，特~四级）",
            topGradeSensory = "正山小种特级：壮实紧结乌黑油润，纯正高长似桂圆干香或松烟香，醇厚回甘显高山韵与桂圆汤味，叶底古铜色",
            standardGradeSensory = "烟小种特级：紧细乌黑润，松烟香浓长，醇和尚爽，红明亮，嫩匀红尚亮",
            keyMetrics = "水分≤7.0%，总灰分≤7.0%，粉末特~一级≤1.0%；水浸出物正山小种特一级≥34%、二三级≥32%",
            keywords = listOf("小种", "正山小种", "烟小种", "金骏眉", "银骏眉", "铜骏眉"),
        ),
        GbProductStandardSpec(
            code = "GB/T 13738.2-2017",
            shortName = "工夫红茶",
            title = "红茶 第2部分：工夫红茶",
            category = TeaCategory.BLACK,
            categoryBadge = "红茶",
            scopeAndTypes = "传统条形工夫红茶（涵祁门工夫[另见地标 DB34/T 1086]、滇红工夫、闽红工夫、宜红、川红等）",
            topGradeSensory = "条索紧结纤细或重实显金毫，乌润有光；甜香/花果香或祁门香高长；汤红艳明亮带金圈；滋味鲜醇甘厚",
            standardGradeSensory = "一~三级：尚紧结乌润，甜香纯正，汤红亮，滋味醇厚回甘，叶底红匀柔软",
            keyMetrics = "水分≤7.0%（优质品≤6.5%），总灰分 4.0~6.5%，水浸出物≥32.0%（优质≥34~38%）",
            keywords = listOf("工夫红茶", "功夫红茶", "祁门", "滇红", "坦洋", "白琳", "宜红", "宁红", "川红", "英红"),
        ),
        GbProductStandardSpec(
            code = "GB/T 13738.1-2017",
            shortName = "红碎茶",
            title = "红茶 第1部分：红碎茶",
            category = TeaCategory.BLACK,
            categoryBadge = "红茶",
            scopeAndTypes = "经萎凋、揉切（CTC/转子机）、发酵、干燥制成的颗粒（BOP/PF/PD/D）或片末红茶",
            topGradeSensory = "颗粒紧结匀齐重实、色泽乌润；甜香纯正高长；汤色红亮鲜艳；滋味浓、强、鲜（适清饮或调饮）",
            standardGradeSensory = "各筛号颗粒均须净度良好、无杂碎粗梗，叶底红亮细嫩匀齐",
            keyMetrics = "水分≤7.0%，总灰分 4.0~6.5%，水浸出物≥32.0%，按 BOP/PF/PD/D 规定筛分规格",
            keywords = listOf("红碎茶", "CTC", "碎茶"),
        ),
        GbProductStandardSpec(
            code = "GB/T 22111-2008",
            shortName = "普洱茶",
            title = "地理标志产品 普洱茶",
            category = TeaCategory.PUERH,
            categoryBadge = "普洱茶",
            scopeAndTypes = "云南 11 州市 639 乡镇大叶种晒青茶原料；分普洱茶(生茶)与普洱茶(熟茶)，散茶分特级至十级共 11 级",
            topGradeSensory = "熟散茶特级：紧细红褐润显毫，陈香浓郁，浓醇甘爽，红艳明亮；生茶紧压：墨绿，清纯浓厚，肥厚黄绿",
            standardGradeSensory = "晒青茶特级：肥嫩紧结芽毫显，清香浓郁，浓醇回甘，黄绿清净；熟紧压：红褐陈香醇厚回甘",
            keyMetrics = "晒青水分≤10%、生紧压≤13%(计重10%)、熟散≤12%、熟紧压≤12.5%；茶多酚生茶≥28%、熟茶≤15%",
            keywords = listOf("普洱", "班章", "冰岛", "易武", "昔归", "布朗", "景迈", "熟茶", "生茶", "7542", "7581", "8592"),
        ),
        GbProductStandardSpec(
            code = "GB/T 32719.4-2016",
            shortName = "六堡茶",
            title = "黑茶 第4部分：六堡茶",
            category = TeaCategory.DARK,
            categoryBadge = "黑茶",
            scopeAndTypes = "分散茶与紧压茶两类，各设特级、一级至六级共 7 个等级",
            topGradeSensory = "散茶紧结黑褐，紧压端正松紧适度；显陈香或独特槟榔香/松烟香；汤红浓明净琥珀亮；滋味醇厚滑润甜爽",
            standardGradeSensory = "叶底红褐或黑褐匀亮；二~六级陈香纯正，汤红浓，醇和爽口",
            keyMetrics = "散茶水分≤12.0%/总灰分≤8.0%；紧压茶水分≤14.0%（计重12%）/总灰分≤8.5%；水浸出物≥30.0%",
            keywords = listOf("六堡", "六堡茶"),
        ),
        GbProductStandardSpec(
            code = "GB/T 32719.5-2018",
            shortName = "茯茶",
            title = "黑茶 第5部分：茯茶",
            category = TeaCategory.DARK,
            categoryBadge = "黑茶",
            scopeAndTypes = "以黑毛茶为原料经发花工艺制成的紧压茶（如湖南安化茯砖、陕西泾阳茯茶），分特制级、普通级等",
            topGradeSensory = "砖面平整花纹清晰，色泽黑褐或褐绿，内含「金花」（冠突散囊菌）茂盛黄亮；菌花香纯正；汤橙红或红亮；滋味醇厚",
            standardGradeSensory = "叶底黑褐或褐红尚匀，无杂异气味与霉变劣变",
            keyMetrics = "考核水分、总灰分、水浸出物及冠突散囊菌发花特征要求",
            keywords = listOf("茯茶", "茯砖", "泾阳茯茶", "金花"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.2-2013",
            shortName = "铁观音(分部)",
            title = "乌龙茶 第2部分：铁观音",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "铁观音品种分清香型（文火烘干，特~三级）与浓香型（烘焙，特~四级）",
            topGradeSensory = "清香型特级：紧结重实、翠绿润砂绿明显，清高持久、清醇鲜爽音韵明显，金黄带绿；浓香型特级：乌油润、浓郁醇厚回甘、叶底红边明",
            standardGradeSensory = "一级~三级：绿油润至乌绿或黑褐，音韵较显至平和，汤金黄带绿至橙黄",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("清香型铁观音", "浓香型铁观音"),
        ),
        GbProductStandardSpec(
            code = "GB/T 19598-2025",
            shortName = "安溪铁观音",
            title = "地理标志产品质量要求 安溪铁观音",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "2025-09-01 现行有效（替代2006版）；扩展为清香型、浓香型与新增陈香型三大类",
            topGradeSensory = "清香型翠润清高兰花香鲜活；浓香型乌润醇厚熟果花香；陈香型沉润、汤深橙黄或深红褐、显陈香木质/药香、圆滑回甘",
            standardGradeSensory = "均具典型兰花香与安溪铁观音「音韵」（观音韵）核心特征",
            keyMetrics = "首次引入理化指标：规范水分、水浸出物及茶氨酸、儿茶素、茶黄素等特征成分区间",
            keywords = listOf("铁观音", "安溪铁观音"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.3-2015",
            shortName = "黄金桂",
            title = "乌龙茶 第3部分：黄金桂",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "黄旦品种茶树叶、驻芽、嫩梢制成，分特级与一级",
            topGradeSensory = "特级：紧结匀整洁净、黄绿有光泽；花香清高持久；清醇鲜爽、品种特征显；汤金黄明亮；叶底软亮有余香",
            standardGradeSensory = "一级：紧实尚匀整，尚黄绿，花香尚清高持久，醇、品种特征显，汤清黄，尚软亮匀整",
            keyMetrics = "水分≤7.5%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("黄金桂", "黄旦"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.4-2015",
            shortName = "水仙",
            title = "乌龙茶 第4部分：水仙",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "水仙品种分条形水仙（特~三级）与紧压形水仙（四方形等，特~三级）",
            topGradeSensory = "条形特级：壮结乌油润，浓郁或清长，鲜醇浓爽或醇厚甘爽，橙黄明亮，叶底肥厚软亮；紧压特级：平整乌褐绿油润，清高花香显",
            standardGradeSensory = "一级~三级：较壮结至粗壮，清香至纯和，橙黄清澈至深橙红",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，条形碎茶≤16%/粉末≤1.3%",
            keywords = listOf("水仙", "武夷水仙", "漳平水仙", "老丛水仙"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.5-2015",
            shortName = "肉桂",
            title = "乌龙茶 第5部分：肉桂",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "肉桂茶树品种制成，设特级、一级、二级共 3 级",
            topGradeSensory = "特级：肥壮紧结重实油润；香气浓郁持久，似有乳香或蜜桃香或桂皮香；醇厚鲜爽；汤金黄清澈明亮；叶底肥厚软亮红边明显",
            standardGradeSensory = "一级：乌润，清高幽长，醇厚，橙黄较深；二级：尚乌润略带褐红，清香醇和，深黄泛红",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("肉桂", "武夷肉桂"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.6-2017",
            shortName = "单丛",
            title = "乌龙茶 第6部分：单丛",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "单丛品系茶树制成，分条形单丛（特~三级）与颗粒形单丛（特~三级）",
            topGradeSensory = "条形特级：紧结重实褐润，花蜜香清高悠长，甜醇回甘、高山韵显，汤金黄明亮，叶底肥厚软亮匀整",
            standardGradeSensory = "颗粒特级：结实卷曲褐润，花蜜香悠长，甜醇回甘高山韵显；一~三级蜜香纯正浓醇",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("单丛", "凤凰单丛", "鸭屎香", "蜜兰香", "宋种", "岭头单丛", "通天香"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.7-2017",
            shortName = "佛手",
            title = "乌龙茶 第7部分：佛手",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "佛手品种分清香型（特~二级）、浓香型（特~四级）、陈香型（贮存5年以上，特~三级）",
            topGradeSensory = "清香特级：圆结重实乌绿润，清高持久品种香明，醇厚甘爽，浅金黄清澈，叶片不规则红点明；浓香显熟果香/火功香；陈香陈韵浓郁",
            standardGradeSensory = "浓香型一~四级：卷曲似海蛎干至粗松，熟果香火功香足，汤橙红至红褐；陈香型汤深金黄至褐红",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("佛手", "永春佛手", "武夷佛手"),
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.9-2020",
            shortName = "白芽奇兰",
            title = "乌龙茶 第9部分：白芽奇兰",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "白芽奇兰品种分颗粒形与条形，各设清香型与浓香型（均分特~三级）",
            topGradeSensory = "清香特级：砂绿/乌绿油润，清雅幽长品种香显，鲜醇甘爽，汤金黄清澈明亮；浓香特级：乌褐油润，浓郁持久，醇厚甘爽",
            standardGradeSensory = "一~三级：清高持久至纯正（清香）或浓纯较持久（浓香），汤金黄至深橙黄/橙红",
            keyMetrics = "水分≤7.0%，总灰分≤6.5%，水浸出物≥32%，碎茶≤16%，粉末≤1.3%",
            keywords = listOf("白芽奇兰", "奇兰", "武夷奇兰"),
        ),
        GbProductStandardSpec(
            code = "GB/T 18745-2026",
            shortName = "武夷岩茶",
            title = "地理标志产品质量要求 武夷岩茶",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "2026-03 发布（2027-04-01 替代2006版）；涵大红袍、名丛等正岩/半岩茶，并正式纳入陈年岩茶规范",
            topGradeSensory = "条索紧结乌润或砂绿润；香气清高或浓长幽远、显「岩韵」（岩骨花香）；汤橙黄/金黄清澈；叶底软亮绿叶红镶边",
            standardGradeSensory = "按各名丛/品种特征体现地域岩韵，滋味醇厚爽口、回甘持久",
            keyMetrics = "干茶水分≤7.0%；新版首次设定理化硬门槛：茶多酚含量≥12.0%（干态）",
            keywords = listOf("岩茶", "武夷岩茶", "大红袍", "奇丹", "雀舌", "北斗", "半天妖", "铁罗汉", "水金龟", "白鸡冠"),
        ),
        GbProductStandardSpec(
            code = "GB/T 22292-2017",
            shortName = "茉莉花茶",
            title = "茉莉花茶（再加工花茶）",
            category = TeaCategory.GREEN,
            categoryBadge = "花茶·再加工",
            scopeAndTypes = "以绿茶坯经茉莉鲜花窨制（含白兰花打底）；分特种类（六窨一提/大白毫/毛尖/银毫等）及特级~五级",
            topGradeSensory = "特级/特种：条索紧结匀整显毫；茉莉花香鲜灵浓郁持久；汤黄绿/黄亮清澈；滋味鲜爽醇厚；叶底嫩匀柔软",
            standardGradeSensory = "一级~五级：依每50kg茶坯配花量与感官评定，花香纯正至尚纯",
            keyMetrics = "水分≤8.5%，总灰分≤6.5~7.0%，水浸出物≥32.0~34.0%，粉末≤1.0%，残留茉莉花干≤1.0~1.5%",
            keywords = listOf("茉莉", "茉莉花茶", "花茶", "香片"),
        ),
        GbProductStandardSpec(
            code = "GB/T 34778-2017",
            shortName = "抹茶",
            title = "抹茶（覆盖碾磨粉茶）",
            category = TeaCategory.GREEN,
            categoryBadge = "粉茶·再加工",
            scopeAndTypes = "采用覆盖栽培茶树鲜叶蒸汽杀青干燥后，经石磨/超微粉碎制成的微粉绿茶",
            topGradeSensory = "色泽翠绿或嫩绿鲜艳；具独特覆盖海苔香/鲜香；汤色翠绿浓稠；滋味鲜爽细腻无粗糙感",
            standardGradeSensory = "无非茶类物质，不含异味与着色剂",
            keyMetrics = "严格考核水分、总灰分、颗粒细度（D90/D95）及氨基酸等特征指标",
            keywords = listOf("抹茶", "粉茶"),
        ),
        GbProductStandardSpec(
            code = "GB/T 24690-2018",
            shortName = "袋泡茶",
            title = "袋泡茶（再加工封装茶）",
            category = null,
            categoryBadge = "再加工·通用",
            scopeAndTypes = "以纯茶叶（含窨花茶）为原料用食品级滤纸封装的袋泡茶（不适用于加植物原料或香精的代用茶）",
            topGradeSensory = "外形匀整、滤袋清洁无破损、封口牢固；冲泡后汤色、香气、滋味、叶底符合基茶固有品质",
            standardGradeSensory = "无霉变、无异味、无掉线漏末",
            keyMetrics = "主要考核水分、总灰分、水浸出物及滤袋包装与食品安全国家标准",
            keywords = listOf("袋泡", "袋泡茶", "茶包"),
        ),
        GbProductStandardSpec(
            code = "GB/T 14456.1-2017",
            shortName = "绿茶·通则",
            title = "绿茶 第1部分：基本要求",
            category = TeaCategory.GREEN,
            categoryBadge = "绿茶",
            scopeAndTypes = "适用炒青、烘青、蒸青、晒青四大类绿茶通用基础要求（2018-02-01 实施，替代2008版）",
            topGradeSensory = "符合各具体绿茶品名、规格、等级感官特征，汤绿叶绿、清香鲜爽",
            standardGradeSensory = "品质正常，无异味、无异嗅、无劣变；不得含有非茶类夹杂物，不着色，无添加剂",
            keyMetrics = "常规水分≤7.0%（部分工艺≤9.0%），水浸出物≥34.0%；审评按 GB/T 23776",
            keywords = listOf("绿茶"),
            isGeneralRule = true,
        ),
        GbProductStandardSpec(
            code = "GB/T 30357.1-2013",
            shortName = "乌龙茶·通则",
            title = "乌龙茶 第1部分：基本要求",
            category = TeaCategory.OOLONG,
            categoryBadge = "乌龙茶",
            scopeAndTypes = "规定乌龙茶通用感官、理化、卫生与包装基础要求，为铁观音/黄金桂/水仙/肉桂/单丛/佛手等分部前置标准",
            topGradeSensory = "符合对应品种萎凋、做青、杀青、揉捻（包揉）、烘干工序，具有特定品种与地域香韵特征",
            standardGradeSensory = "品质正常，无异味、无异臭、无劣变；不得含有非茶类物质、不着色、无任何添加剂",
            keyMetrics = "感官审评统一按 GB/T 23776，术语按 GB/T 14487，贮存按 GB/T 30375",
            keywords = listOf("乌龙茶"),
            isGeneralRule = true,
        ),
        GbProductStandardSpec(
            code = "GB/T 32719.1-2016",
            shortName = "黑茶·通则",
            title = "黑茶 第1部分：基本要求",
            category = TeaCategory.DARK,
            categoryBadge = "黑茶",
            scopeAndTypes = "黑茶系列标准纲领性总则，适用于黑毛茶及后续各细分紧压/散黑茶产品（2017-01-01 实施）",
            topGradeSensory = "具有黑茶应有色泽、陈醇香气、红浓/橙红汤色及醇厚滋味，无非茶类夹杂物",
            standardGradeSensory = "品质正常，无劣变、无霉变、无异味",
            keyMetrics = "规范水分、总灰分、水浸出物等通用检验规则，具体限值见对应产品分部标准",
            keywords = listOf("黑茶", "藏茶", "青砖", "千两", "安茶"),
            isGeneralRule = true,
        ),
    )

    /** 全部收录的国家标准总数（28 份产品国标 + GB/T 30766 + GB/T 23776 + GB/T 14487 + GB/T 30375）。 */
    val totalStandardCount: Int
        get() = productStandards.size + 4

    /** 根据茶品标准号、茶名或图鉴名匹配最相关的产品国家标准参考（具体品种优先于通则）。 */
    fun findMatchingProductStandard(
        standardCode: String,
        teaName: String,
        codexName: String = "",
    ): GbProductStandardSpec? {
        val cleanCode = standardCode.trim().uppercase()
        if (cleanCode.isNotEmpty()) {
            productStandards.firstOrNull { spec ->
                val baseCode = spec.code.substringBefore("-").uppercase()
                cleanCode.contains(baseCode)
            }?.let { return it }
        }
        val combined = "$teaName $codexName"
        if (combined.isBlank()) return null
        return productStandards
            .filter { !it.isGeneralRule }
            .firstOrNull { spec -> spec.keywords.any { kw -> combined.contains(kw) } }
            ?: productStandards
                .filter { it.isGeneralRule }
                .firstOrNull { spec -> spec.keywords.any { kw -> combined.contains(kw) } }
    }
}
