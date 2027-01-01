package com.teago.data.codex

import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory

/**
 * 新手泡茶器皿分级档位。
 */
enum class BeginnerVesselTier(val label: String, val subtitle: String) {
    STARTER("零门槛入门", "手头有 1 件就能立刻喝"),
    GONCFU_CORE("功夫核心 4 件", "泡绝大多数好茶的标准底座"),
    ADVANCED_TOOLS("进阶与茶席工具", "提升体验或特定场景再添置"),
}

/**
 * 器皿在俯视茶席摆台图上的归一化位置（0f..1f）。
 */
data class TableZone(
    val x: Float,
    val y: Float,
    val radius: Float,
    val shortLabel: String,
)

/**
 * 单件泡茶器皿或茶席工具的新手科普条目。
 *
 * @property id 器皿唯一标识（与 3D 网格工厂及矢量图解工厂对齐）
 * @property supports3D 是否支持纯 Compose 3D 旋转体展示
 * @property supportsExplode 是否支持结构爆炸拆解滑块（如盖碗三才、飘逸杯内胆）
 * @property linkedBrewVessel 对应的评茶页器具枚举，用于「?」微触点直达定位
 */
data class BeginnerVesselItem(
    val id: String,
    val name: String,
    val alias: String,
    val tier: BeginnerVesselTier,
    val supports3D: Boolean,
    val supportsExplode: Boolean,
    val explodeHint: String,
    val oneLiner: String,
    val whatItDoes: String,
    val buyAdvice: String,
    val homeAlternative: String,
    val keyTip: String,
    val tableZone: TableZone,
    val linkedBrewVessel: BrewVessel? = null,
)

/**
 * 泡茶实操双路径。
 */
enum class BeginnerBrewPath(val label: String, val subtitle: String) {
    LAZY("日常懒人泡", "马克杯 / 飘逸杯 · 3 步喝上"),
    GONGFU("标准功夫泡", "白瓷盖碗 · 6 步出真味"),
}

/**
 * 7 大茶类新手傻瓜泡茶参数配方。
 */
data class BeginnerCategoryRecipe(
    val category: TeaCategory,
    val waterTempC: String,
    val lazyDosage: String,
    val gongfuDosage: String,
    val needRinse: Boolean,
    val rinseTip: String,
    val firstSteepSec: Int,
    val subsequentDeltaSec: String,
    val pouringStyle: String,
    val oneLineKey: String,
)

/**
 * 动态拼装后的单步泡茶指导卡片模型。
 */
data class BeginnerBrewStep(
    val stepNumber: Int,
    val title: String,
    val actionDesc: String,
    val highlightChip: String,
    val cautionNote: String,
)

/**
 * 无秤/无温度计家用土办法条目。
 */
data class BeginnerHackItem(
    val id: String,
    val badge: String,
    val title: String,
    val method: String,
    val whyUseful: String,
)

/**
 * 新手避坑与茶汤翻车速救条目。
 */
data class BeginnerPitfallItem(
    val id: String,
    val tag: String,
    val symptomOrMyth: String,
    val rootCause: String,
    val quickFix: String,
)

/**
 * TeaGo 新手泡茶离线科普目录：覆盖 12 件器皿工具、7 大茶类双路径流程与防翻车指南。
 * 零数据库依赖、开源基线可直接编译运行。
 */
object TeaBeginnerCatalog {

    val vessels: List<BeginnerVesselItem> = listOf(
        // 1) 零门槛入门（2 件）
        BeginnerVesselItem(
            id = "mug",
            name = "马克杯 / 耐热玻璃杯",
            alias = "日常直泡杯",
            tier = BeginnerVesselTier.STARTER,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "新手零成本起步神器，适合绿茶、红茶日常大杯畅饮",
            whatItDoes = "装入 2–3g 茶叶直接注水，不追求复杂层次时，一根茶滤或直接饮用就能完成日常补水。",
            buyAdvice = "不必单买 · 家里现成带把杯子就能用",
            homeAlternative = "普通办公室马克杯、耐热玻璃水杯（避免用保温杯长时间闷泡绿茶）",
            keyTip = "茶叶泡开后若一直浸在水里会越泡越苦，绿茶以外的茶建议配滤网及时把茶渣拎出。",
            tableZone = TableZone(x = 0.14f, y = 0.34f, radius = 0.075f, shortLabel = "马克杯"),
            linkedBrewVessel = BrewVessel.MUG,
        ),
        BeginnerVesselItem(
            id = "easy_cup",
            name = "飘逸杯 / 快客杯",
            alias = "茶水分离懒人杯",
            tier = BeginnerVesselTier.STARTER,
            supports3D = true,
            supportsExplode = true,
            explodeHint = "拖动滑块拆看「茶水分离内胆与滤水按键」",
            oneLiner = "自带一键滤水内胆，办公室和出差党的茶水分离神器",
            whatItDoes = "泡够秒数后按一下杯盖旁的按钮（或提起内胆），茶汤立刻漏到外杯里，避免泡久发苦发涩。",
            buyAdvice = "强烈推荐 · 50 元内最省心的入门第一件专业器具",
            homeAlternative = "普通大杯 + 挂耳/不锈钢滤网（泡够时间手动把滤网提起沥干）",
            keyTip = "按按钮出汤时要尽量把内胆里的茶水滤干净，留底水会导致下一泡提前变苦。",
            tableZone = TableZone(x = 0.14f, y = 0.74f, radius = 0.075f, shortLabel = "飘逸杯"),
        ),

        // 2) 功夫核心 4 件（4 件）
        BeginnerVesselItem(
            id = "gaiwan",
            name = "白瓷盖碗",
            alias = "三才杯（天盖 · 人碗 · 地托）",
            tier = BeginnerVesselTier.GONCFU_CORE,
            supports3D = true,
            supportsExplode = true,
            explodeHint = "拖动滑块拆看「天盖 · 人碗 · 地托」与防烫捏点",
            oneLiner = "性价比最高的主泡器：不吸味、易清洗，泡所有茶都标准",
            whatItDoes = "110–140ml 左右的带盖小碗，用来放茶叶与热水萃取茶汤，出汤快、散热好，看叶底和闻盖香都最直观。",
            buyAdvice = "必买核心 · 选 110–130ml、碗沿外翻大一点的白瓷款",
            homeAlternative = "飘逸杯或快客杯（练熟盖碗防烫握法之前可先用快客杯过渡）",
            keyTip = "千万别挑「直口」或太薄的便宜盖碗，挑「撇口（碗沿外翻）」且带碗托的款，捏外沿完全不烫手！",
            tableZone = TableZone(x = 0.635f, y = 0.55f, radius = 0.08f, shortLabel = "盖碗"),
            linkedBrewVessel = BrewVessel.GAIWAN,
        ),
        BeginnerVesselItem(
            id = "pitcher",
            name = "公道杯",
            alias = "茶海 / 分茶器",
            tier = BeginnerVesselTier.GONCFU_CORE,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "把盖碗里的茶汤一次性倒出来「刹车停泡」并匀味",
            whatItDoes = "第一、接住主泡器倒出的全部茶汤让萃取立刻停止；第二、让茶汤上下浓淡均匀，分给每个人味道一样（所以叫公道）。",
            buyAdvice = "必买核心 · 买玻璃款即可，方便观察汤色",
            homeAlternative = "一只干净的透明玻璃量杯、大口径奶盅或另一只干净大马克杯",
            keyTip = "容量要略大于盖碗（例如 110ml 盖碗配 180–220ml 公道杯），倒满时不易撒。",
            tableZone = TableZone(x = 0.635f, y = 0.82f, radius = 0.08f, shortLabel = "公道杯"),
        ),
        BeginnerVesselItem(
            id = "tasting_cup",
            name = "品茗杯",
            alias = "功夫小茶杯",
            tier = BeginnerVesselTier.GONCFU_CORE,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "40–60ml 小口浅杯，让茶汤快速降到适口温度并聚香",
            whatItDoes = "盛放公道杯分出的茶汤，小杯壁薄散热快，一口半喝完能清晰感受香气、甜度与回甘。",
            buyAdvice = "必买核心 · 白瓷内壁最显汤色，备 2–4 只即可",
            homeAlternative = "小号玻璃杯、烈酒杯或日常小瓷杯",
            keyTip = "倒茶七分满（俗称「茶七酒八」），留三成杯沿不烫嘴也不易洒。",
            tableZone = TableZone(x = 0.86f, y = 0.82f, radius = 0.075f, shortLabel = "品茗杯"),
        ),
        BeginnerVesselItem(
            id = "strainer",
            name = "茶滤",
            alias = "茶漏 / 滤网",
            tier = BeginnerVesselTier.GONCFU_CORE,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "架在公道杯口，把碎茶渣和茶毫干净挡在杯外",
            whatItDoes = "盖碗留缝出汤难免跑出碎末，架上细目不锈钢茶滤能让茶汤澄澈透亮、喝着不糊嘴。",
            buyAdvice = "必买核心 · 十几元买 80–100 目纯不锈钢双层滤网",
            homeAlternative = "厨房极细面粉/豆浆过滤网（先用开水烫净无味即可）",
            keyTip = "每次泡完用清水反冲干净，避免选带木框或胶边难洗死角的款式。",
            tableZone = TableZone(x = 0.41f, y = 0.82f, radius = 0.075f, shortLabel = "茶滤"),
        ),

        // 3) 进阶与茶席工具（6 件）
        BeginnerVesselItem(
            id = "zisha",
            name = "紫砂壶",
            alias = "陶壶（西施 / 石瓢等）",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "聚温性强、能柔化粗涩，适合熟普、黑茶和重焙岩茶",
            whatItDoes = "紫砂微孔保温好且轻微吸附杂味，能让老茶、重发酵茶喝起来更醇厚绵柔。",
            buyAdvice = "可后买 · 新手先用白瓷盖碗认清茶的本味，再考虑紫砂",
            homeAlternative = "白瓷盖碗（泡所有茶都不会串味，且更容易观察茶底）",
            keyTip = "紫砂会吸味，跨香型混泡容易串味（比如刚泡熟普又去泡清香乌龙）；入门慎买低价化工艳色壶。",
            tableZone = TableZone(x = 0.635f, y = 0.26f, radius = 0.08f, shortLabel = "紫砂壶"),
            linkedBrewVessel = BrewVessel.ZISHA,
        ),
        BeginnerVesselItem(
            id = "kettle",
            name = "煮水壶 / 随手泡",
            alias = "手冲鹅颈壶 / 电陶壶",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = true,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "提供可控温度的稳定水流，细嘴比大嘴更好控制注水",
            whatItDoes = "烧水并控制水温（可调温底座很加分），细长嘴能柔和贴壁注水，避免把嫩茶叶冲翻烫熟。",
            buyAdvice = "推荐添置 · 带调温显示的电热水壶能直接省掉温度计",
            homeAlternative = "家用电水壶烧开后，先倒进公道杯晃几秒再倒茶，约降 8–10°C",
            keyTip = "壶嘴细而不断水最关键；若家用普通大嘴烧水壶，倒水时水柱一定要放慢放低。",
            tableZone = TableZone(x = 0.41f, y = 0.26f, radius = 0.08f, shortLabel = "煮水壶"),
        ),
        BeginnerVesselItem(
            id = "tea_tray",
            name = "茶盘 / 干泡壶承与茶巾",
            alias = "干泡台 / 湿泡茶海",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = false,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "接住溅水与烫杯余水，保持桌面清爽不狼狈",
            whatItDoes = "干泡法只需一块小壶承垫在盖碗下 + 一块吸水茶巾擦台面；传统茶盘带蓄水/排水，适合淋壶湿泡。",
            buyAdvice = "推荐简配 · 新手买一块「干泡壶承 + 茶巾」比买大茶盘省空间且好打理",
            homeAlternative = "小陶瓷浅碟（当壶承）+ 干净纯棉无味小方巾（当茶巾）",
            keyTip = "极简干泡更干净卫生，不用天天刷洗茶盘排水管里的茶垢。",
            tableZone = TableZone(x = 0.635f, y = 0.405f, radius = 0.12f, shortLabel = "壶承茶盘"),
        ),
        BeginnerVesselItem(
            id = "tea_scoop",
            name = "茶荷与茶则",
            alias = "赏茶器 / 拨茶勺",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = false,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "干净取茶称重、倒进窄口盖碗不洒叶",
            whatItDoes = "茶荷用来盛放干茶观察条索并方便滑入碗中，茶则/茶匙用来把茶叶拨进盖碗，避免手汗手味污染茶叶罐。",
            buyAdvice = "可后买 · 买 0.1g 精度迷你电子秤比茶则更实用",
            homeAlternative = "干净干燥的白瓷小碟子（当茶荷）+ 洁净塑料/不锈钢小勺",
            keyTip = "如果直接用手抓茶叶伸进茶罐，手上的水分和护手霜味道极易让整罐茶受潮串味。",
            tableZone = TableZone(x = 0.86f, y = 0.26f, radius = 0.075f, shortLabel = "茶荷茶则"),
        ),
        BeginnerVesselItem(
            id = "tea_tongs",
            name = "茶夹",
            alias = "竹木茶镊",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = false,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "烫洗小杯子、夹出滚烫茶渣时优雅防烫",
            whatItDoes = "用开水烫洗品茗杯时拿茶夹转圈倒水不烫手；泡完后也可以用来夹出盖碗里的温热叶底。",
            buyAdvice = "可后买 · 单独喝茶用公道杯倒水洗杯即可，待客时再配",
            homeAlternative = "一双专门用于茶桌的干净筷子或食品夹",
            keyTip = "木竹茶夹每次用完擦干晾透，防止发霉起黑斑。",
            tableZone = TableZone(x = 0.86f, y = 0.55f, radius = 0.075f, shortLabel = "茶夹"),
        ),
        BeginnerVesselItem(
            id = "tea_needle",
            name = "茶针 / 茶刀与建水",
            alias = "撬茶器 · 废水缸",
            tier = BeginnerVesselTier.ADVANCED_TOOLS,
            supports3D = false,
            supportsExplode = false,
            explodeHint = "",
            oneLiner = "撬开紧压茶饼、顺便承接温杯水与茶渣的小缸",
            whatItDoes = "茶针/茶刀用于从侧面一层层撬散普洱、白茶或黑茶紧压茶饼；建水是桌角专门倒温杯废水和弃渣的深碗。",
            buyAdvice = "看喝什么茶 · 喝茶饼必买茶针；干泡桌面用建水接废水",
            homeAlternative = "建水可用家里的大碗/闲置陶碗代替；撬硬饼不要用水果尖刀硬捅以防伤手",
            keyTip = "撬茶饼口诀：从茶饼侧面「平着」插入分层剥离，千万别从正面往下猛戳（容易戳穿手心且碎成末）。",
            tableZone = TableZone(x = 0.41f, y = 0.55f, radius = 0.075f, shortLabel = "茶针/建水"),
        ),
    )

    val recipes: List<BeginnerCategoryRecipe> = listOf(
        BeginnerCategoryRecipe(
            category = TeaCategory.GREEN,
            waterTempC = "80–85°C",
            lazyDosage = "2–3g（300ml 杯）",
            gongfuDosage = "3–4g（110ml 盖碗）",
            needRinse = false,
            rinseTip = "千万别洗茶！绿茶最鲜的氨基酸在头一泡就会溶出，倒掉太可惜。",
            firstSteepSec = 10,
            subsequentDeltaSec = "第2泡 12s，每泡 +5s",
            pouringStyle = "低斟沿杯壁缓缓注水，勿直冲嫩芽防烫熟",
            oneLineKey = "低温、少茶、不洗茶、不加盖久闷",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.WHITE,
            waterTempC = "新白茶 85–90°C · 老白茶 95–100°C",
            lazyDosage = "3g（300ml 杯）",
            gongfuDosage = "4–5g（110ml 盖碗）",
            needRinse = false,
            rinseTip = "散茶白毫银针/白牡丹免洗；压成紧压老白茶饼时，可快速 5s 温润泡唤醒叶片。",
            firstSteepSec = 15,
            subsequentDeltaSec = "第2泡 15s，每泡 +5–10s",
            pouringStyle = "轻绕杯壁注水，让满披白毫的嫩芽慢慢沉水",
            oneLineKey = "新茶重鲜低点温，老茶重甜煮着香",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.YELLOW,
            waterTempC = "85–90°C",
            lazyDosage = "2.5–3g（300ml 杯）",
            gongfuDosage = "3.5–4g（110ml 盖碗）",
            needRinse = false,
            rinseTip = "免洗茶，直接喝第一泡就能尝到清甜鲜爽的嫩栗香。",
            firstSteepSec = 12,
            subsequentDeltaSec = "第2泡 15s，每泡 +5s",
            pouringStyle = "沿碗壁轻缓注水，避免高温长时间盖严闷苦",
            oneLineKey = "思路接近绿茶但水温可略高 3–5°C，柔和不闷",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.OOLONG,
            waterTempC = "95–100°C 沸水",
            lazyDosage = "3–4g（飘逸杯更佳）",
            gongfuDosage = "6–7g（110ml 盖碗）",
            needRinse = true,
            rinseTip = "建议 5 秒快洗（温润泡）倒掉：球状铁观音/岩茶条索紧结，烫一遍能把叶片和香气先叫醒。",
            firstSteepSec = 8,
            subsequentDeltaSec = "前三泡快出（8–10s），第四泡起每泡 +5s",
            pouringStyle = "高冲注水激荡茶叶翻滚，把高香逼出来",
            oneLineKey = "高水温、高投茶、快出汤（秒数别拖）",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.BLACK,
            waterTempC = "90–95°C",
            lazyDosage = "2.5–3g（300ml 杯）",
            gongfuDosage = "4–5g（110ml 盖碗）",
            needRinse = false,
            rinseTip = "工夫红茶（祁门、正山小种、滇红）工艺洁净且细嫩，一般免洗；若茶叶碎且有浮毛可极快掠过。",
            firstSteepSec = 8,
            subsequentDeltaSec = "第2泡 10s，每泡 +5s",
            pouringStyle = "细水沿碗边温柔旋注，直冲沸水容易把金芽红茶泡酸涩",
            oneLineKey = "略降一点温、出汤干脆，甜润如蜂蜜",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.DARK,
            waterTempC = "100°C 沸水",
            lazyDosage = "3–4g（飘逸杯更佳）",
            gongfuDosage = "6–7g（110ml 盖碗/紫砂壶）",
            needRinse = true,
            rinseTip = "必须 5–8 秒润茶 1–2 次：黑茶（茯砖、六堡、安化黑茶）多为紧压成熟原料，沸水洗醒才出陈韵。",
            firstSteepSec = 10,
            subsequentDeltaSec = "前三泡 10–12s，后续每泡 +5–10s",
            pouringStyle = "沸水高冲直注，让紧结茶块吃透热量",
            oneLineKey = "必须沸水、必须润茶，越老越耐泡",
        ),
        BeginnerCategoryRecipe(
            category = TeaCategory.PUERH,
            waterTempC = "100°C 沸水（新嫩生普可 95°C）",
            lazyDosage = "3–4g（飘逸杯或闷泡壶）",
            gongfuDosage = "6–7g（110ml 盖碗）",
            needRinse = true,
            rinseTip = "紧压茶饼必须 5–8 秒沸水润茶 1 次；熟普若有仓储堆味可快速润茶 2 次，生普润 1 次即可。",
            firstSteepSec = 8,
            subsequentDeltaSec = "生普前几泡快出防涩（8s）；熟普可略坐杯（10–15s）出红浓米汤感",
            pouringStyle = "生普沿壁稳注少翻搅防涩；熟普沸水定点高冲显醇厚",
            oneLineKey = "生普怕泡久发涩要快出，熟普怕水温不够不浓",
        ),
    )

    val hacks: List<BeginnerHackItem> = listOf(
        BeginnerHackItem(
            id = "hack_dosage",
            badge = "无秤投茶",
            title = "没有电子秤怎么量茶叶？看盖碗底面积",
            method = "绿/白/红茶条索蓬松：铺满盖碗底部约 1/3 到 1/2 高度（约 3–5g）；球形铁观音/大颗粒乌龙：铺平盖碗底一两层（约 6–7g）；茶饼：掰出约 1 枚一元硬币大小、厚度 5mm 左右的茶块（约 6g）。",
            whyUseful = "新手 80% 觉得茶太淡或苦得像中药，源头都在抓一把没数；先看碗底体积再微调最稳。",
        ),
        BeginnerHackItem(
            id = "hack_temp",
            badge = "无温控降水温",
            title = "家里水壶只能烧到 100°C 怎么办？公道杯倒水降温",
            method = "开水先倒进空公道杯（或大杯），在室温下静置约 20–30 秒或来回倒一次，水温大约会降 8–10°C（变成约 90°C）；再倒一次变成约 82–85°C，刚好适合泡绿茶和嫩白茶。",
            whyUseful = "比干等水壶凉下来快得多，还能顺便温热公道杯。",
        ),
        BeginnerHackItem(
            id = "hack_bubbles",
            badge = "听声看水泡",
            title = "没有温度计怎么肉眼判断水温？",
            method = "锅底冒起针尖大小「蟹眼」细泡约 80°C（适绿茶）；气泡变大如鱼眼连成串往上冒约 90°C（适黄/新白/红茶）；水面翻滚大沸约 98–100°C（适乌龙/黑茶/普洱）。",
            whyUseful = "玻璃壶或敞口壶一眼看清，关火时机一学就会。",
        ),
    )

    val pitfalls: List<BeginnerPitfallItem> = listOf(
        BeginnerPitfallItem(
            id = "pit_bitter",
            tag = "味道翻车 · 苦涩",
            symptomOrMyth = "第一口喝下去又苦又涩、舌头麻麻的",
            rootCause = "多半是「泡太久没及时出汤」或「绿/红茶用了刚烧开的滚水直冲」，把单宁/酯型儿茶素猛逼出来了。",
            quickFix = "下一泡立刻把浸泡秒数减半（比如 15s 改 7s），绿茶/红茶换凉一点的 85–90°C 水；若用马克杯泡，赶紧挑出一半茶叶。",
        ),
        BeginnerPitfallItem(
            id = "pit_watery",
            tag = "味道翻车 · 太淡",
            symptomOrMyth = "喝着像温白开水，水味和茶味是分开的",
            rootCause = "常见于乌龙/普洱/黑茶用了 80°C 温水泡不开，或者盖碗只放了十几根茶叶、出汤又太急。",
            quickFix = "乌龙/黑茶/普洱必须用滚沸 100°C 开水；适当加 1–2g 茶叶或下一泡多闷 5–10 秒。",
        ),
        BeginnerPitfallItem(
            id = "pit_stewed_green",
            tag = "操作踩坑 · 闷熟",
            symptomOrMyth = "泡绿茶喜欢把盖碗/杯盖死死盖严实，结果茶汤发黄像煮熟的菜叶",
            rootCause = "嫩绿茶富含叶绿素与热敏芳香物，高温密闭闷泡会烫熟叶片、丧失鲜爽豆香/栗香。",
            quickFix = "用大敞口杯或盖碗泡绿茶时，注完水可以「敞着盖」或者把盖子斜架留一条缝散热。",
        ),
        BeginnerPitfallItem(
            id = "pit_rinse",
            tag = "观念误区 · 洗茶",
            symptomOrMyth = "以为所有茶第一泡都是脏的或有农残，必须倒掉",
            rootCause = "几秒热水洗不掉脂溶性农残，反而把绿茶、新白茶、红茶最鲜甜的氨基酸给白白倒进了废水缸。",
            quickFix = "记住口诀：绿/黄/新白/红茶免洗直接喝；紧压饼茶、老茶、重焙火乌龙才需要 5s「温润泡」醒茶。",
        ),
        BeginnerPitfallItem(
            id = "pit_no_pitcher",
            tag = "器具踩坑 · 缺公道杯",
            symptomOrMyth = "泡好之后把盖碗里的茶汤分两次直接倒进小品茗杯，第一杯淡、第二杯苦",
            rootCause = "倒第一杯时剩下的茶叶还在盖碗余热里继续萃取，等倒第二杯已经过度浸泡。",
            quickFix = "无论一人喝还是多人喝，盖碗泡完务必一次性全倒进「公道杯（或任何一只干净大杯）」彻底停泡。",
        ),
        BeginnerPitfallItem(
            id = "pit_empty_stomach",
            tag = "体感与器皿 · 胃与壶",
            symptomOrMyth = "早上空腹猛喝浓绿茶胃不舒服；买了一把紫砂壶啥茶都往里塞",
            rootCause = "空腹饮用高茶多酚的新绿茶/生普容易刺激胃黏膜；紫砂微孔会吸附重香型味道导致串味。",
            quickFix = "胃弱建议饭后半小时喝，或改喝温和的熟普、老白茶、红茶；新手先用白瓷盖碗认茶，确定专宠某款茶后再配专壶。",
        ),
    )

    fun findVesselById(id: String?): BeginnerVesselItem =
        vessels.firstOrNull { it.id == id } ?: vessels.first { it.id == "gaiwan" }

    fun findVesselIdForBrewVessel(vessel: BrewVessel): String = when (vessel) {
        BrewVessel.GAIWAN -> "gaiwan"
        BrewVessel.ZISHA -> "zisha"
        BrewVessel.MUG -> "mug"
        BrewVessel.EVAL_CUP -> "gaiwan"
    }

    fun recipeFor(category: TeaCategory): BeginnerCategoryRecipe =
        recipes.firstOrNull { it.category == category } ?: recipes.first()

    /**
     * 根据实操路径与所选茶类，生成带实时参数提示的步骤列表。
     */
    fun buildStepsFor(path: BeginnerBrewPath, category: TeaCategory): List<BeginnerBrewStep> {
        val recipe = recipeFor(category)
        return when (path) {
            BeginnerBrewPath.LAZY -> listOf(
                BeginnerBrewStep(
                    stepNumber = 1,
                    title = "备杯投茶",
                    actionDesc = "把杯子用热水涮一下倒掉（去异味），放进干茶。使用飘逸杯时把茶叶放进带滤网的内胆里。",
                    highlightChip = "推荐投茶 ${recipe.lazyDosage}",
                    cautionNote = "别抓太多！大杯底铺薄薄一层就够喝一上午。",
                ),
                BeginnerBrewStep(
                    stepNumber = 2,
                    title = "控温注水",
                    actionDesc = "按茶类把水凉到合适温度再倒入，让茶叶自然浸润舒展。${recipe.pouringStyle}。",
                    highlightChip = "推荐水温 ${recipe.waterTempC}",
                    cautionNote = if (recipe.needRinse) {
                        "如果是紧压茶饼或颗粒乌龙，可以先倒一点点热水涮 5 秒倒掉再正式泡。"
                    } else {
                        recipe.rinseTip
                    },
                ),
                BeginnerBrewStep(
                    stepNumber = 3,
                    title = "茶水分离别泡死",
                    actionDesc = "飘逸杯等到茶汤变亮有香气（或按下计时）就按键沥干到外杯；用普通大杯泡绿茶以外的茶，喝完三分之二记得加温水续杯。",
                    highlightChip = "口诀：${recipe.oneLineKey}",
                    cautionNote = "不要盖死保温杯闷一下午，容易闷出熟汤味和涩感。",
                ),
            )

            BeginnerBrewPath.GONGFU -> listOf(
                BeginnerBrewStep(
                    stepNumber = 1,
                    title = "温杯洁具",
                    actionDesc = "用热水依次烫一下盖碗、公道杯和品茗杯后倒进建水，既能清洁又能让杯身预热留住茶香。",
                    highlightChip = "准备：盖碗 + 公道杯 + 茶滤 + 小杯",
                    cautionNote = "烫杯水倒掉就行，不必用手擦干内壁。",
                ),
                BeginnerBrewStep(
                    stepNumber = 2,
                    title = "投茶闻干香",
                    actionDesc = "用茶荷或小勺把茶叶拨进温热的盖碗，顺便端起盖碗盖上晃两下，闻一闻热烘出来的干茶甜香。",
                    highlightChip = "推荐投茶 ${recipe.gongfuDosage}",
                    cautionNote = "手潮时别直接抓茶罐里的干茶。",
                ),
                BeginnerBrewStep(
                    stepNumber = 3,
                    title = if (recipe.needRinse) "温润泡醒茶（5 秒倒掉）" else "免洗茶，直接进下一泡",
                    actionDesc = if (recipe.needRinse) {
                        "注入刚好没过茶叶的热水，约 5 秒迅速倒进公道杯再倒进建水（或用来淋烫小茶杯）。${recipe.rinseTip}"
                    } else {
                        "${recipe.rinseTip} 所以直接跳到第 4 步开始第一泡冲泡，端起第一杯直接喝！"
                    },
                    highlightChip = if (recipe.needRinse) "需润茶 · 5s 快倒" else "免洗茶 · 保留头道鲜甜",
                    cautionNote = if (recipe.needRinse) "润茶不是越久越好，超过 10 秒精华就浪费了。" else "绿茶、新白茶、红茶千万别把第一泡倒掉。",
                ),
                BeginnerBrewStep(
                    stepNumber = 4,
                    title = "注水开始计时",
                    actionDesc = "${recipe.pouringStyle}。加盖（绿/黄茶可虚掩留小缝），立即点击计时开始。",
                    highlightChip = "水温 ${recipe.waterTempC} · 首泡 ${recipe.firstSteepSec}s",
                    cautionNote = "水温太高或直冲嫩芽是日常发苦的首要原因。",
                ),
                BeginnerBrewStep(
                    stepNumber = 5,
                    title = "防烫出汤进公道杯",
                    actionDesc = "碗盖往后错开约 2mm 月牙缝，食指压住盖钮、拇指与中指捏住最凉的外翻碗沿，稳稳把茶汤全部倒进架了茶滤的公道杯。",
                    highlightChip = "沥干最后一滴 · 停止萃取",
                    cautionNote = "碗里留底水会让下一泡提前发苦发涩；倒完把碗盖稍微掀开透气，别把叶底闷熟。",
                ),
                BeginnerBrewStep(
                    stepNumber = 6,
                    title = "分杯品饮与逐泡加时",
                    actionDesc = "从公道杯把浓淡均匀的茶汤倒入品茗杯七分满，先闻杯香再小口啜饮感受回甘；后续每一泡按耐泡度微微延长时间。",
                    highlightChip = recipe.subsequentDeltaSec,
                    cautionNote = "感觉这一泡变苦就下泡减几秒，感觉变淡就下泡多闷几秒，自己喝舒服就是标准。",
                ),
            )
        }
    }
}
