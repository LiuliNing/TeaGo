package com.teago.domain

/** 执行标准速选项。 */
data class StandardPreset(
    val code: String,
    val label: String,
    val category: TeaCategory,
)

/**
 * 8 大茶叶感官风味家族枚举（基于 GB/T 14487-2017 与 T/CTSS 58-2022），
 * 内置「宣纸青瓷」低饱和东方柔色色板，用于全应用风味标签、风味轮与弊病警示着色。
 */
enum class FlavorFamily(
    val title: String,
    val shortTitle: String,
    val accentArgb: Long,
    val tintArgb: Long,
    val textArgb: Long,
) {
    FLORAL("花香", "花香", 0xFFC86B85L, 0xFFFAEDF1L, 0xFF8F3E56L),
    FRUITY("果香", "果香", 0xFFD97B38L, 0xFFFCF1E8L, 0xFF9A4D18L),
    SWEET("甜香乳香", "甜香", 0xFFC49228L, 0xFFFAF4E2L, 0xFF855D0BL),
    FRESH("清鲜植草", "清鲜", 0xFF4F8A5BL, 0xFFEBF5EDL, 0xFF2E6139L),
    ROASTED("焙火木质", "焙木", 0xFF8C5B3CL, 0xFFF4ECE7L, 0xFF5E3A23L),
    AGED("陈韵菌药", "陈药", 0xFF7D5A7EL, 0xFFF2ECF3L, 0xFF553856L),
    TEXTURE("汤感韵味", "汤感", 0xFF2F664EL, 0xFFE6F1ECL, 0xFF134E37L),
    DEFECT("常见弊病", "弊病", 0xFFB8423AL, 0xFFFBECEBL, 0xFF8B251FL),
}

/** 风味轮分类分组。 */
data class FlavorGroup(
    val family: FlavorFamily,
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
 * TeaGo 内置国家标准、地理标志执行标准与 8 大家族 128+ 感官风味词库。
 */
object TeaDictionaries {

    val gradePresets = listOf("特级", "一级", "二级")

    /** 常用季别与工艺特征快选词（用于茶卡建档与检索）。 */
    val craftFeaturePresets = listOf(
        "明前", "雨前", "春茶", "秋茶", "轻火", "中火", "足火", "生茶", "熟茶", "散茶", "饼茶",
    )

    /** 常用购入渠道与来源快选词。 */
    val purchaseChannelPresets = listOf(
        "线上官旗", "淘宝茶店", "线下茶城", "茶友派样", "伴手礼",
    )

    /** 常用冲泡用水快选词。 */
    val waterTypePresets = listOf("山泉水", "纯净水", "过滤水", "农夫山泉", "怡宝")

    /** 常用醒茶 / 润茶状态快选词。 */
    val wakingStatePresets = listOf("温润泡1次", "已醒茶", "免洗茶", "撬饼醒茶")

    /** 评茶 AI 排障常见症状快选词。 */
    val brewTroubleTags = listOf("偏苦涩", "出水味淡薄", "有闷熟味", "香气不扬", "锁喉燥感", "汤感偏薄")

    val standardPresets: List<StandardPreset> = listOf(
        StandardPreset("GB/T 18745", "GB/T 18745 岩茶", TeaCategory.OOLONG),
        StandardPreset("GB/T 19598", "GB/T 19598 安溪铁观音", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.2", "GB/T 30357.2 铁观音", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.3", "GB/T 30357.3 黄金桂", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.4", "GB/T 30357.4 水仙", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.5", "GB/T 30357.5 肉桂", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.6", "GB/T 30357.6 单丛", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.7", "GB/T 30357.7 佛手", TeaCategory.OOLONG),
        StandardPreset("GB/T 30357.9", "GB/T 30357.9 白芽奇兰", TeaCategory.OOLONG),
        StandardPreset("GB/T 18650", "GB/T 18650 龙井", TeaCategory.GREEN),
        StandardPreset("GB/T 18957", "GB/T 18957 碧螺春", TeaCategory.GREEN),
        StandardPreset("GB/T 19460", "GB/T 19460 黄山毛峰", TeaCategory.GREEN),
        StandardPreset("GB/T 22737", "GB/T 22737 信阳毛尖", TeaCategory.GREEN),
        StandardPreset("GB/T 20354", "GB/T 20354 安吉白茶", TeaCategory.GREEN),
        StandardPreset("GB/T 14456.1", "GB/T 14456.1 绿茶", TeaCategory.GREEN),
        StandardPreset("GB/T 22292", "GB/T 22292 茉莉花茶", TeaCategory.GREEN),
        StandardPreset("GB/T 34778", "GB/T 34778 抹茶", TeaCategory.GREEN),
        StandardPreset("GB/T 22291", "GB/T 22291 白茶", TeaCategory.WHITE),
        StandardPreset("GB/T 21726", "GB/T 21726 黄茶", TeaCategory.YELLOW),
        StandardPreset("GB/T 13738.2", "GB/T 13738.2 工夫红茶", TeaCategory.BLACK),
        StandardPreset("GB/T 13738.3", "GB/T 13738.3 小种红茶", TeaCategory.BLACK),
        StandardPreset("GB/T 13738.1", "GB/T 13738.1 红碎茶", TeaCategory.BLACK),
        StandardPreset("GB/T 22111", "GB/T 22111 普洱", TeaCategory.PUERH),
        StandardPreset("GB/T 32719.4", "GB/T 32719.4 六堡茶", TeaCategory.DARK),
        StandardPreset("GB/T 32719.5", "GB/T 32719.5 茯茶", TeaCategory.DARK),
        StandardPreset("GB/T 9833.1", "GB/T 9833.1 紧压茶", TeaCategory.DARK),
        StandardPreset("GB/T 24690", "GB/T 24690 袋泡茶", TeaCategory.BLACK),
    )

    val flavorGroups: List<FlavorGroup> = listOf(
        FlavorGroup(
            family = FlavorFamily.FLORAL,
            title = FlavorFamily.FLORAL.title,
            tags = listOf(
                "兰花香", "栀子花", "桂花香", "蜜兰香", "茉莉香", "玫瑰香", "玉兰香", "杏花香",
                "水仙花", "山野花香", "荷花香", "芝兰香", "野菊香", "金银花", "夜来香", "洋甘菊",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.FRUITY,
            title = FlavorFamily.FRUITY.title,
            tags = listOf(
                "蜜桃香", "柑橘香", "熟果香", "枣香", "干桂圆", "荔枝香", "青苹果", "梅子香",
                "杏干香", "葡萄香", "百香果", "柚子皮", "芒果香", "陈皮香", "果蜜香", "浆果香",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.SWEET,
            title = FlavorFamily.SWEET.title,
            tags = listOf(
                "毫香", "蜜香", "冰糖甜", "焦糖甜", "蔗糖甜", "麦芽糖", "奶油乳香",
                "米汤香", "红薯甜", "烤红薯", "糖炒栗子", "花蜜甜", "奶香", "糕点甜香",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.FRESH,
            title = FlavorFamily.FRESH.title,
            tags = listOf(
                "嫩栗香", "熟栗香", "豆香", "炒豆香", "清香", "青草香", "竹叶香", "海苔香",
                "芦苇叶", "松针香", "薄荷清凉", "粽叶香", "荷叶香", "鲜爽", "嫩香",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.ROASTED,
            title = FlavorFamily.ROASTED.title,
            tags = listOf(
                "焙火香", "炭焙香", "轻火香", "中足火", "锅巴香", "坚果香", "木质香", "老枞木味",
                "松烟香", "矿物质感", "炒米香", "香料辛香", "肉桂辛香", "沉木香", "焙烤坚果",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.AGED,
            title = FlavorFamily.AGED.title,
            tags = listOf(
                "陈香", "药香", "樟香", "参香", "槟榔香", "糯米香", "枣木陈香",
                "菌花香", "金花香", "仓香", "梅子陈韵", "沉香", "陈木香", "陈皮陈韵",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.TEXTURE,
            title = FlavorFamily.TEXTURE.title,
            tags = listOf(
                "醇厚", "甘醇", "浓强", "清甜", "顺滑", "绵柔", "稠厚米汤感", "饱满", "水路细腻", "回甘生津",
                "喉韵深长", "岩韵", "山场气韵", "茶气足", "冰糖韵", "挂杯持久", "清凉感", "骨感劲道", "甜润", "鲜醇",
            ),
        ),
        FlavorGroup(
            family = FlavorFamily.DEFECT,
            title = FlavorFamily.DEFECT.title,
            tags = listOf(
                "青涩", "青草腥", "苦涩不化", "锁喉", "燥感", "高火焦味", "闷味", "水味", "淡薄",
                "粗老", "陈杂味", "堆味", "仓霉味", "酸馊", "烟焦味", "日晒味", "杂异味", "涩口",
            ),
        ),
    )

    private val tagFamilyIndex: Map<String, FlavorFamily> = buildMap {
        for (group in flavorGroups) {
            for (tag in group.tags) {
                put(tag, group.family)
            }
        }
    }

    /** 全部标准风味词（共 128 个）。 */
    val allFlavorTags: List<String> = flavorGroups.flatMap { it.tags }

    /** 查询指定风味词所属的色彩风味家族；自定义词未收录时返回 null。 */
    fun familyForTag(tag: String): FlavorFamily? = tagFamilyIndex[tag.trim()]

    /** 按六大基本茶类智能置顶最常用的 14 个高频风味词（含香气、汤感与典型弊病）。 */
    fun recommendedFlavorsFor(category: TeaCategory): List<String> = when (category) {
        TeaCategory.GREEN -> listOf(
            "嫩栗香", "豆香", "清香", "鲜爽", "兰花香", "海苔香", "竹叶香",
            "甘醇", "清甜", "回甘生津", "嫩香", "水路细腻", "青涩", "苦涩不化",
        )
        TeaCategory.WHITE -> listOf(
            "毫香", "花蜜甜", "清甜", "药香", "陈香", "枣香", "粽叶香",
            "顺滑", "绵柔", "稠厚米汤感", "回甘生津", "清凉感", "闷味", "水味",
        )
        TeaCategory.YELLOW -> listOf(
            "嫩香", "锅巴香", "甜润", "玉米甜", "清香", "熟栗香", "鲜醇",
            "甘醇", "绵柔", "清甜", "顺滑", "回甘生津", "闷味", "粗老",
        ).map { if (it == "玉米甜") "糕点甜香" else it }
        TeaCategory.OOLONG -> listOf(
            "兰花香", "桂花香", "蜜桃香", "栀子花", "蜜兰香", "肉桂辛香", "焙火香",
            "老枞木味", "岩韵", "醇厚", "回甘生津", "喉韵深长", "挂杯持久", "高火焦味",
        )
        TeaCategory.BLACK -> listOf(
            "蜜香", "焦糖甜", "烤红薯", "干桂圆", "花蜜甜", "荔枝香", "松烟香",
            "玫瑰香", "醇厚", "甜润", "顺滑", "饱满", "挂杯持久", "酸馊",
        )
        TeaCategory.DARK -> listOf(
            "陈香", "枣香", "木质香", "药香", "樟香", "糯米香", "菌花香",
            "槟榔香", "醇厚", "顺滑", "稠厚米汤感", "茶气足", "堆味", "仓霉味",
        )
        TeaCategory.PUERH -> listOf(
            "蜜香", "兰花香", "陈香", "枣香", "樟香", "糯米香", "木质香",
            "冰糖甜", "山场气韵", "茶气足", "回甘生津", "稠厚米汤感", "堆味", "仓霉味",
        )
    }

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
            representatives = "安化黑茶、千两茶、茯砖茶、广西六堡茶",
            brewTip = "100℃ 沸水润茶醒茶 1 次，盖碗或紫砂壶闷泡更显醇滑。",
        ),
        CategoryCodexEntry(
            category = TeaCategory.PUERH,
            processSummary = "云南大叶种晒青毛茶为原料，分自然陈化生茶与渥堆发酵熟茶（GB/T 22111）。",
            representatives = "老班章、冰岛、易武、昔归（生茶）及 7572 等熟茶",
            brewTip = "95~100℃ 沸水温润泡 1 次；生茶前段快出防苦涩，熟茶可适度闷泡显甜稠。",
        ),
    )

    /** 按选中茶类把最匹配的标准排在前面。 */
    fun orderedStandardsFor(category: TeaCategory): List<StandardPreset> =
        standardPresets.sortedByDescending { it.category == category }
}
