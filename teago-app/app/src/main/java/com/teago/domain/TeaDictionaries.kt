package com.teago.domain

/** 执行标准速选项。 */
data class StandardPreset(
    val code: String,
    val label: String,
    val category: TeaCategory,
)

/** 风味轮分类分组（基于 GB/T 14487-2017 与 T/CTSS 58-2022）。 */
data class FlavorGroup(
    val title: String,
    val tags: List<String>,
)

/** 茶类离线百科简卡。 */
data class CategoryCodexEntry(
    val category: TeaCategory,
    val processSummary: String,
    val representatives: String,
    val brewTip: String,
)

/**
 * TeaGo 内置国家标准、地理标志执行标准与感官风味词库。
 */
object TeaDictionaries {

    val gradePresets = listOf("特级", "一级", "二级")

    val standardPresets: List<StandardPreset> = listOf(
        StandardPreset("GB/T 18745", "GB/T 18745 岩茶", TeaCategory.OOLONG),
        StandardPreset("GB/T 19598", "GB/T 19598 铁观音", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.6", "GB/T 30357.6 单丛", TeaCategory.OOLONG),
        StandardPreset("GB/T 18650", "GB/T 18650 龙井", TeaCategory.GREEN),
        StandardPreset("GB/T 14456.1", "GB/T 14456.1 绿茶", TeaCategory.GREEN),
        StandardPreset("GB/T 22291", "GB/T 22291 白茶", TeaCategory.WHITE),
        StandardPreset("GB/T 32719.4", "GB/T 32719.4 黄茶", TeaCategory.YELLOW),
        StandardPreset("GB/T 13738.2", "GB/T 13738.2 工夫红茶", TeaCategory.BLACK),
        StandardPreset("GB/T 22111", "GB/T 22111 普洱", TeaCategory.DARK),
        StandardPreset("GB/T 9833.1", "GB/T 9833.1 紧压茶", TeaCategory.DARK),
    )

    val flavorGroups: List<FlavorGroup> = listOf(
        FlavorGroup("花香", listOf("兰花香", "栀子花", "桂花香", "蜜兰香", "茉莉香", "玫瑰香")),
        FlavorGroup("果香", listOf("蜜桃香", "柑橘香", "熟果香", "枣香", "葡萄香")),
        FlavorGroup("甜香", listOf("毫香", "蜜香", "焦糖甜", "蔗糖甜", "乳香")),
        FlavorGroup("焙火/陈", listOf("焙火香", "炭焙香", "木质香", "陈香", "药香", "粽叶香", "松烟香")),
        FlavorGroup("清鲜/豆", listOf("嫩栗香", "豆香", "清香", "鲜爽", "竹叶香", "海苔香")),
        FlavorGroup("质感", listOf("醇厚", "甘醇", "顺滑", "回甘生津", "喉韵", "岩韵", "枞味", "饱满")),
        FlavorGroup("弊病", listOf("青涩", "苦涩", "闷味", "高火", "水味", "粗老", "陈杂味")),
    )

    val categoryCodexEntries: List<CategoryCodexEntry> = listOf(
        CategoryCodexEntry(
            category = TeaCategory.GREEN,
            processSummary = "杀青（不发酵）：高温钝化酶活性，保持绿叶清汤。",
            representatives = "西湖龙井、黄山毛峰、洞庭碧螺春、安吉白茶",
            brewTip = "80~85℃ 玻璃杯或瓷盖碗轻柔冲泡，忌长时间闷泡。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.WHITE,
            processSummary = "萎凋与干燥（微发酵）：不炒不揉，保留毫香与天然甜醇。",
            representatives = "福鼎白毫银针、白牡丹、老寿眉",
            brewTip = "嫩芽 85~90℃，老白茶寿眉可 100℃ 沸水冲泡或焖煮。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.YELLOW,
            processSummary = "杀青后闷黄（轻发酵）：湿热作用形成黄汤黄叶与醇甜香。",
            representatives = "君山银针、蒙顶黄芽、霍山黄芽",
            brewTip = "85~90℃ 冲泡，侧重品其鲜甜爽口与清润感。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.OOLONG,
            processSummary = "做青（半发酵）：摇青走水与烘焙塑就高扬花果香与岩韵。",
            representatives = "武夷岩茶、安溪铁观音、凤凰单丛、台湾乌龙",
            brewTip = "95~100℃ 沸水高冲，盖碗 110ml 投茶 6~8g 快出水。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.BLACK,
            processSummary = "萎凋、揉捻、发酵（全发酵）：茶多酚氧化呈红汤红叶与蜜甜香。",
            representatives = "祁门红茶、凤庆滇红、正山小种、金骏眉",
            brewTip = "细嫩芽茶 88~92℃，条形工夫红茶 95℃ 快冲防出酸涩。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.DARK,
            processSummary = "渥堆（后发酵）：微生物参与转化，越陈越香、汤色红浓。",
            representatives = "云南普洱熟茶、安化千两茶、广西六堡茶",
            brewTip = "100℃ 沸水润茶醒茶 1 次，盖碗或紫砂壶闷泡更显醇滑。",
        ),
    )

    /** 按选中茶类把最匹配的标准排在前面。 */
    fun orderedStandardsFor(category: TeaCategory): List<StandardPreset> =
        standardPresets.sortedByDescending { it.category == category }
}
