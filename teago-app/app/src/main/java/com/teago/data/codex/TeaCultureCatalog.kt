package com.teago.data.codex

/**
 * 茶圈迷思核查判定结论枚举。
 */
enum class TeaMythVerdict(
    val label: String,
    val accentHex: Long,
    val tintHex: Long,
) {
    TRUE("属实", 0xFF2F664E, 0xFFE6F1EC),
    PARTIAL("半真", 0xFFB87A28, 0xFFFBF2E1),
    MYTH("误解/神话", 0xFFB84336, 0xFFFBE9E7),
}

/**
 * 单条流行茶学说法核查条目。
 */
data class TeaMythItem(
    val id: String,
    val index: Int,
    val claim: String,
    val verdict: TeaMythVerdict,
    val summary: String,
    val reasoning: String,
    val betterWay: String,
    val topic: String,
)

/**
 * 六大茶类氧化光谱节点模型（以多酚氧化酶失活时机与微生物介入为唯一分类轴）。
 */
data class TeaOxidationNode(
    val id: String,
    val name: String,
    val colorHex: Long,
    val oxidationRange: String,
    val subtitle: String,
    val processChain: List<String>,
    val pivotIndex: Int,
    val liquorDesc: String,
    val chemistryNote: String,
    val keyInsight: String,
    val examples: String,
    val shelfLife: String,
)

/**
 * 酚氨比（茶多酚 / 游离氨基酸）交互标尺区间模型。
 */
data class PhenolAminoBand(
    val minRatio: Float,
    val maxRatio: Float,
    val title: String,
    val tasteProfile: String,
    val suitedTeas: String,
    val examples: String,
    val whyScience: String,
)

/**
 * 内置茶学深读、氧化光谱、酚氨比标尺与 16 条祛魅核查知识库。
 * 参考开源项目 `AetheriaCosmi/tea-culture` 整理，零数据库依赖，离线可用。
 */
object TeaCultureCatalog {

    const val ATTRIBUTION_NOTE = "茶学深读与祛魅核查参考开源读本 AetheriaCosmi/tea-culture 整理"

    val oxidationNodes: List<TeaOxidationNode> = listOf(
        TeaOxidationNode(
            id = "green",
            name = "绿茶",
            colorHex = 0xFF3B7A57,
            oxidationRange = "≈ 0%",
            subtitle = "不氧化 · 杀青在最前",
            processChain = listOf("鲜叶", "摊放", "杀青", "揉捻", "干燥"),
            pivotIndex = 2,
            liquorDesc = "嫩绿、黄绿，清澈",
            chemistryNote = "儿茶素几乎原样保留，EGCG 含量六类最高；叶绿素基本未降解。",
            keyInsight = "高温（180–260℃ 锅温或蒸汽）在数十秒内使多酚氧化酶变性失活，此后变化不再依赖酶促反应。",
            examples = "西湖龙井 · 碧螺春 · 太平猴魁 · 恩施玉露（蒸青）",
            shelfLife = "最短，半年后香气衰减明显，宜密封冷藏",
        ),
        TeaOxidationNode(
            id = "white",
            name = "白茶",
            colorHex = 0xFF6A7B76,
            oxidationRange = "约 5–15%",
            subtitle = "轻氧化 · 不杀青不揉捻",
            processChain = listOf("鲜叶", "长时萎凋", "干燥"),
            pivotIndex = 1,
            liquorDesc = "浅杏黄，新茶近无色",
            chemistryNote = "酶在低温失水条件下缓慢工作，氧化不均且程度低，黄酮类含量偏高。",
            keyInsight = "工序最少却最依赖温湿度与摊晾控制，是「以环境代替揉捻」的技术。",
            examples = "白毫银针 · 白牡丹 · 贡眉 · 寿眉",
            shelfLife = "干燥避光下可长期存放，风味渐转枣香、药香",
        ),
        TeaOxidationNode(
            id = "yellow",
            name = "黄茶",
            colorHex = 0xFFB5892A,
            oxidationRange = "约 10–20%",
            subtitle = "微氧化 · 杀青后闷黄",
            processChain = listOf("鲜叶", "杀青", "闷黄", "揉捻", "干燥"),
            pivotIndex = 2,
            liquorDesc = "杏黄、嫩黄明亮",
            chemistryNote = "酶已在杀青时失活，闷黄靠湿热作用下的非酶促氧化与叶绿素降解。",
            keyInsight = "闷黄需要数小时至数日，削去绿茶青涩感、形成甜香与栗香。",
            examples = "君山银针 · 蒙顶黄芽 · 霍山黄芽",
            shelfLife = "较短，近似绿茶，芽型黄茶宜低温避光",
        ),
        TeaOxidationNode(
            id = "oolong",
            name = "乌龙茶",
            colorHex = 0xFFB85D2A,
            oxidationRange = "约 15–70%",
            subtitle = "部分氧化 · 做青后杀青",
            processChain = listOf("鲜叶", "萎凋", "做青(摇青)", "杀青", "揉捻", "焙火"),
            pivotIndex = 2,
            liquorDesc = "蜜黄至橙红，跨度极大",
            chemistryNote = "叶缘破损氧化而叶心仍绿（「绿叶红镶边」），大量生成花果类芳香物质。",
            keyInsight = "唯一在同一片叶子内部制造氧化梯度的工艺，摇青与静置反复交替后再以杀青定格。",
            examples = "武夷岩茶 · 安溪铁观音 · 凤凰单丛 · 冻顶乌龙 · 东方美人",
            shelfLife = "清香型宜冷藏鲜饮；足火岩茶褪火 3 个月至 1 年更佳",
        ),
        TeaOxidationNode(
            id = "black",
            name = "红茶",
            colorHex = 0xFF9E342D,
            oxidationRange = "约 80–95%",
            subtitle = "充分酶促氧化 · 全程不杀青",
            processChain = listOf("鲜叶", "萎凋", "揉捻", "发酵(酶促氧化)", "干燥"),
            pivotIndex = 3,
            liquorDesc = "橙红至深红，优质者带「金圈」",
            chemistryNote = "儿茶素聚合为茶黄素（鲜爽亮度）与茶红素（醇厚汤色），过度则成茶褐素。",
            keyInsight = "所谓红茶「发酵」全程无需微生物参与，而是茶叶自身多酚氧化酶主导的充分氧化。",
            examples = "正山小种 · 祁门工夫 · 滇红 · 大吉岭 · 阿萨姆",
            shelfLife = "较稳定，避光密封可存放 1–3 年",
        ),
        TeaOxidationNode(
            id = "dark",
            name = "黑茶",
            colorHex = 0xFF5C4338,
            oxidationRange = "微生物发酵维度",
            subtitle = "杀青后再渥堆 · 另一条坐标轴",
            processChain = listOf("鲜叶", "杀青", "揉捻", "渥堆(微生物)", "干燥/压制"),
            pivotIndex = 3,
            liquorDesc = "红浓透亮至深褐",
            chemistryNote = "黑曲霉、酵母等微生物在温湿堆体中代谢，生成茶褐素与丰富微生物次生产物。",
            keyInsight = "六大茶类中唯一真正依赖微生物发酵的品类：杀青先杀死了氧化酶，再请微生物接手转化。",
            examples = "普洱熟茶 · 安化黑茶 · 六堡茶 · 茯砖（冠突散囊菌发花）",
            shelfLife = "洁净干仓、防潮避异味可长期陈化",
        ),
    )

    val phenolAminoBands: List<PhenolAminoBand> = listOf(
        PhenolAminoBand(
            minRatio = 0f,
            maxRatio = 6f,
            title = "极低酚氨比（< 6.0）",
            tasteProfile = "极鲜甜、几乎无涩感，回甘绵长，近乎「汤有肉感」。",
            suitedTeas = "高等级嫩芽绿茶 · 覆下遮阴抹茶 · 安吉白茶",
            examples = "玉露（遮阴二十日）、安吉白茶（低温白化期）",
            whyScience = "氨基酸（茶氨酸为主）占压倒优势，苦涩多酚极少，最忌沸水闷泡。",
        ),
        PhenolAminoBand(
            minRatio = 6f,
            maxRatio = 10f,
            title = "低至中酚氨比（6.0 – 10.0）",
            tasteProfile = "鲜爽为骨、微涩为衣，收口清冽回甜。",
            suitedTeas = "名优早春绿茶 · 芽型黄茶 · 嫩采白茶",
            examples = "明前西湖龙井、洞庭碧螺春、黄山毛峰、白毫银针",
            whyScience = "典型江南春茶区间：氨基酸储备足而多酚恰当撑起茶汤骨架。",
        ),
        PhenolAminoBand(
            minRatio = 10f,
            maxRatio = 14f,
            title = "均衡酚氨比（10.0 – 14.0）",
            tasteProfile = "醇和平衡，兼有茶汤厚度与清甜感，冲泡容错率高。",
            suitedTeas = "中档绿茶 · 清香型乌龙 · 白牡丹/寿眉",
            examples = "安溪清香铁观音、福鼎白牡丹、夏秋优质绿茶",
            whyScience = "氮代谢与碳代谢势均力敌，适合适度做青或微萎凋释放花香。",
        ),
        PhenolAminoBand(
            minRatio = 14f,
            maxRatio = 19f,
            title = "较高酚氨比（14.0 – 19.0）",
            tasteProfile = "浓强有劲、收敛感显，涩后生津回甘落差大。",
            suitedTeas = "焙火乌龙 · 工夫红茶 · 晒青毛茶",
            examples = "武夷岩茶（中足火）、坦洋工夫、云南晒青生普",
            whyScience = "多酚明显占优，直接做绿茶易苦涩，但经做青、氧化或焙火后可转化为丰富醇厚感。",
        ),
        PhenolAminoBand(
            minRatio = 19f,
            maxRatio = 99f,
            title = "高酚氨比（> 19.0）",
            tasteProfile = "生饮强涩浓烈；充分氧化或发酵后汤色红浓、滋味厚重。",
            suitedTeas = "大叶种红茶 · 普洱熟茶 · 拼配红碎茶",
            examples = "滇红金针、勐海大叶种、阿萨姆 CTC",
            whyScience = "热带强光及大叶种特性使多酚积累极高，是形成茶黄素与茶红素的绝佳原料底盘。",
        ),
    )

    fun bandForRatio(ratio: Float): PhenolAminoBand =
        phenolAminoBands.firstOrNull { ratio <= it.maxRatio } ?: phenolAminoBands.last()

    val myths: List<TeaMythItem> = listOf(
        TeaMythItem(
            id = "myth_01",
            index = 1,
            claim = "红茶是「全发酵茶」",
            verdict = TeaMythVerdict.MYTH,
            summary = "红茶核心变化是自身酶促氧化，而不是微生物发酵。",
            reasoning = "英文 fermentation 曾被泛指红茶揉捻后变红发热的过程，译回中文固化成「发酵」。实际上红茶全程没有微生物参与，靠茶叶自身多酚氧化酶把儿茶素氧化聚合为茶黄素与茶红素；六大茶类中只有黑茶（渥堆）是真正的微生物发酵。",
            betterWay = "红茶是氧化程度最高的茶类（约 80%–95%），不是微生物发酵茶。",
            topic = "氧化与分类",
        ),
        TeaMythItem(
            id = "myth_02",
            index = 2,
            claim = "茶道源于中国，日本只是学过去的",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "技术源头来自宋代点茶，但「侘茶」美学体系由日本本土发展成形。",
            reasoning = "日本抹茶道的碾茶、茶筅击拂确为南宋点茶直系后裔；但侘茶的茶室空间、躏口礼仪与侘寂美学由村田珠光至千利休建立。明代中国废团茶改散泡后点茶失传，现代中文常用「茶道」一词反而在近现代受日本茶道与台湾茶艺回流影响。",
            betterWay = "日本保存并演化了中国明代放弃的点茶技术路径，并为其建立起独立的精神体系。",
            topic = "茶史与文化",
        ),
        TeaMythItem(
            id = "myth_03",
            index = 3,
            claim = "喝茶传承五千年，陆羽喝的和我们一样",
            verdict = TeaMythVerdict.MYTH,
            summary = "今天通行的沸水冲泡散茶只有约六百多年，历史上喝法已断裂替换三次。",
            reasoning = "「神农尝百草得荼」属托古传说。陆羽《茶经》记载的唐代饮法是饼茶炙烤碾末、釜中加盐煮沸、酌分沫饽；宋代改为茶筅击拂白色泡沫的点茶；直到明洪武二十四年（1391年）罢造龙团改贡芽茶，壶杯泡散茶的现代喝法才正式成型。",
            betterWay = "茶树被利用了很久，但饮法经历了「唐煮 → 宋点 → 明泡」三次大断裂，现代人喝的是第三代。",
            topic = "茶史与文化",
        ),
        TeaMythItem(
            id = "myth_04",
            index = 4,
            claim = "白茶「一年茶，三年药，七年宝」",
            verdict = TeaMythVerdict.MYTH,
            summary = "清代前无此古训；陈放确会改变风味，但阶梯式药效缺乏临床依据。",
            reasoning = "这句话是在 2010 年前后福鼎白茶市场化过程中流行起来的营销话语。适当仓储下白茶黄酮与香气成分确会由清鲜向枣香、药香演变，但是否更好喝取决于个人口味与仓储是否洁净干燥；「三年成药、七年成宝」并非药理学结论。",
            betterWay = "白茶适合干仓陈化并改变风味，但是否值得高价存陈取决于仓储品质与适口度。",
            topic = "陈化与仓储",
        ),
        TeaMythItem(
            id = "myth_05",
            index = 5,
            claim = "古树茶一定比台地茶好",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "老树生态环境与根系深度可能影响内含物，但树龄在交易中几乎无法被非破坏性检测。",
            reasoning = "决定茶汤品质的核心排序是：树种（大叶/中小叶）→ 采摘季节与嫩度 → 工艺水准 → 地块小气候 → 树龄与山头标签。「古树」没有可执行量化定义，当无法验证的口述标签被赋予数倍溢价时，市场激励极易失真。",
            betterWay = "关注具体品种、工艺完成度与杯中实际适口度，不必盲从无法验证的「树龄」叙事。",
            topic = "风土与选购",
        ),
        TeaMythItem(
            id = "myth_06",
            index = 6,
            claim = "「洗茶」能洗掉农残和脏东西",
            verdict = TeaMythVerdict.MYTH,
            summary = "常见农残多为脂溶性，几秒热水洗不掉；倒掉头泡反而损失最鲜的氨基酸。",
            reasoning = "游离氨基酸与咖啡碱是茶叶中溶出最快的物质，绿茶、新白茶、红茶直接倒掉第一泡等于浪费最鲜爽的一层。真正需要「润茶」的只有紧压茶、老茶与重焙火茶——目的是醒茶、让紧结叶片舒展提温，而不是去农残。",
            betterWay = "绿/白/红茶无需洗茶；紧压茶与老茶第一泡叫「润茶（醒茶）」，目的在舒展叶片。",
            topic = "冲泡科学",
        ),
        TeaMythItem(
            id = "myth_07",
            index = 7,
            claim = "隔夜茶有毒、致癌",
            verdict = TeaMythVerdict.MYTH,
            summary = "亚硝酸盐远低于安全限值，真正风险是室温放置导致的微生物滋生变质。",
            reasoning = "实测表明隔夜茶汤的亚硝酸盐含量远低于日常腌制菜或部分蔬菜，不足以构成致癌剂量风险。但茶汤含有糖分与氨基酸，夏季室温暴露一整夜易滋生细菌导致腹泻或走味；低温密封冷藏的茶汤则安全得多。",
            betterWay = "隔夜茶变质是微生物问题而非亚硝酸盐问题，室温久置建议倒掉、冷藏可短期保存。",
            topic = "饮茶健康",
        ),
        TeaMythItem(
            id = "myth_08",
            index = 8,
            claim = "喝浓茶能解酒",
            verdict = TeaMythVerdict.MYTH,
            summary = "不仅不能加速酒精代谢，还会因咖啡碱兴奋造成「清醒的醉汉」假象并加重脱水。",
            reasoning = "酒精代谢全靠肝脏乙醇脱氢酶与乙醛脱氢酶，茶叶成分无法加速这两步。浓茶中的咖啡碱刺激中枢让人主观感觉清醒、但血液酒精浓度毫未降低，同时利尿作用叠加酒精脱水更容易引起不适与心率升高。",
            betterWay = "任何饮品都无法解酒，饮酒后宜补充温水或淡电解质水并充分休息。",
            topic = "饮茶健康",
        ),
        TeaMythItem(
            id = "myth_09",
            index = 9,
            claim = "绿茶抗癌，EGCG 有神效",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "体外细胞实验剂量远高于日常饮茶摄入，把茶叶当药物宣传并不成立。",
            reasoning = "儿茶素 EGCG 在试管与动物实验中确有抗氧化等活性，但口服生物利用度低，人体正常喝茶很难达到实验有效血药浓度；相反，高剂量绿茶提取物保健品已有个别肝损伤报告。日常适量饮茶有益健康，但不是防癌药。",
            betterWay = "把饮茶当作舒适健康的日常习惯即可，不可替代任何医学预防或治疗手段。",
            topic = "饮茶健康",
        ),
        TeaMythItem(
            id = "myth_10",
            index = 10,
            claim = "茶的咖啡因比咖啡少",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "按杯中实测通常更少（投茶量与萃取方式差异），但按干重算茶叶咖啡碱反而更高。",
            reasoning = "茶叶干重含咖啡碱约 2%–4%，高于咖啡豆的 1%–2%。但一杯茶仅投 3–5g 叶而一杯咖啡常用 15–20g 粉，且茶中特有的茶氨酸能柔和抑制咖啡碱引起的焦躁与心悸。不过对咖啡因敏感者，高水温久泡的嫩芽绿茶依然可能影响睡眠。",
            betterWay = "单杯茶咖啡因通常低于咖啡源于投料比，但茶叶干重并不低，敏感人群睡前宜避浓茶。",
            topic = "化学成分",
        ),
        TeaMythItem(
            id = "myth_11",
            index = 11,
            claim = "「明前茶」是最好的茶",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "仅适用于江南产区早春绿茶的「鲜嫩」指标，并不覆盖乌龙、红茶或黑茶。",
            reasoning = "清明前低温慢长让江南绿茶氨基酸积累高、酚氨比低，口感极鲜爽且产量稀缺。但各地物候不同，且乌龙茶需要成熟度较高的开面叶才能做青摇出花香，明前嫩芽反而香气单薄、耐泡度低；红茶和黑茶同样不以清明划优劣。",
            betterWay = "明前代表江南绿茶的稀缺与鲜嫩度，追求醇厚耐泡或花果香时明前并非唯一标准。",
            topic = "风土与选购",
        ),
        TeaMythItem(
            id = "myth_12",
            index = 12,
            claim = "紫砂壶越贵越好，且一壶不能事二茶",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "双气孔保温与吸附风味是真实的，但「透气呼吸」常被夸大，价格主要反映工艺而非泡茶效果。",
            reasoning = "烧结良好的紫砂确实有一定微孔保温性与轻微吸附性，跨香型混泡（如重焙岩茶换清香乌龙）易产生串味，分开用壶或彻底清洗晾干即可缓解。真正值得警惕的是化工调色劣质泥料；若论不吸味、客观审评与好清洗，白瓷盖碗更胜一筹。",
            betterWay = "紫砂好在保温与把玩手感，买壶重泥料安全与做工，日常功能性冲泡盖碗即可胜任。",
            topic = "茶器选配",
        ),
        TeaMythItem(
            id = "myth_13",
            index = 13,
            claim = "市面上的大红袍都不是母树上摘的",
            verdict = TeaMythVerdict.TRUE,
            summary = "完全属实：武夷山九龙窠六株母树自 2006 年起已全面停采保护。",
            reasoning = "自 2006 年当地政府宣布禁采并保护母树后，目前市面上合法流通的「大红袍」主要有两类：母树无性繁殖后代制成的「纯种大红袍（奇丹、北斗等）」，以及用肉桂、水仙等多种武夷名丛按配方拼配而成的「商品大红袍」，均属正规岩茶工艺。",
            betterWay = "「大红袍」如今代表岩茶品类或经典拼配工艺，选茶关键看山场、工艺与烘焙火候。",
            topic = "风土与选购",
        ),
        TeaMythItem(
            id = "myth_14",
            index = 14,
            claim = "茶叶越新鲜越好",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "只适用于绿茶、黄茶、清香乌龙等保鲜茶类；老白茶、黑茶、足火岩茶与生普则讲究适当陈化或褪火。",
            reasoning = "绿茶高香物质易氧化衰减，宜低温密封在半年至一年内鲜饮；而足火岩茶新出炉火气燥，通常需放置 3–12 个月褪火；白茶、黑茶与普洱在洁净、避光、干燥、无异味的仓库下才能良性转化。前提是「好仓」，受潮发霉的老茶只是坏茶。",
            betterWay = "保鲜型茶重「鲜」，陈化型茶重「仓」；仓储一旦受潮串味，年份越久越糟。",
            topic = "陈化与仓储",
        ),
        TeaMythItem(
            id = "myth_15",
            index = 15,
            claim = "喝茶影响补铁，空腹喝茶伤胃",
            verdict = TeaMythVerdict.PARTIAL,
            summary = "茶多酚确会抑制植物性非血红素铁吸收；「伤胃」则与个人胃黏膜敏感度及茶汤浓度高度相关。",
            reasoning = "茶多酚会与植物食物中的非血红素铁络合降低吸收率，缺铁性贫血或素食人群建议将饮茶挪到餐后 1 小时或两餐之间（对红肉血红素铁影响较小）。咖啡碱与多酚空腹时易刺激胃酸分泌，胃食管反流或胃溃疡患者应避免空腹饮浓茶或高多酚新绿茶。",
            betterWay = "缺铁人群错开正餐时段饮茶；胃弱人群避免空腹喝浓绿茶或新生普，可改饮温和熟茶或老白茶。",
            topic = "饮茶健康",
        ),
        TeaMythItem(
            id = "myth_16",
            index = 16,
            claim = "所有真正的茶都来自同一种植物",
            verdict = TeaMythVerdict.TRUE,
            summary = "完全属实：六大茶类全部源自山茶科植物 Camellia sinensis。",
            reasoning = "无论是绿茶、白茶、黄茶、乌龙茶、红茶还是黑茶，植物学上均属于 Camellia sinensis（主要分中小叶种 var. sinensis 与大叶种 var. assamica 两个变种），差异全在加工路径。而菊花茶、大麦茶、苦荞茶、南非路易波士等均属「代用茶/花草茶」。",
            betterWay = "「一种植物，六条工艺路径，千种风味」是理解中国茶与世界茶体系的基石。",
            topic = "植物学基础",
        ),
    )

    val deepScienceArticles: List<CodexArticle> = listOf(
        CodexArticle(
            id = "tc_deep_leaf_chemistry",
            section = "茶学深读",
            subSection = "一叶化学",
            title = "一片茶叶里的四组分子与「酚氨比」密码",
            summary = "茶叶风味由茶多酚、茶氨酸、咖啡碱与芳香物质共同塑造；其中「酚氨比」几乎决定了叶子最适合做成哪种茶。",
            paragraphs = listOf(
                "新鲜茶叶约 75% 是水分，干物质里真正决定茶汤风味的核心是四组分子：占干重 18%–36% 的茶多酚（带来苦涩收敛感，也是唯一会被自身氧化酶作用的成分）、占 1%–2% 的游离氨基酸（以茶氨酸为主，贡献鲜爽甜润与回甘）、占 2%–4% 的咖啡碱（苦味与提神醒脑），以及仅占万分之几却决定香型的 700 余种芳香物质。",
                "「酚氨比 = 茶多酚 ÷ 游离氨基酸」是最具解释力的茶学单指标。比值低时鲜甜占优，极适合不经氧化的绿茶（如明前龙井或遮阴玉露）；比值高时多酚过量，直接制绿茶会苦涩难入口，但充分氧化后却能聚合成红茶所需的茶黄素与茶红素。",
                "这解释了为何「高山云雾出好绿茶」与「春茶贵于夏茶」：海拔升高与早春低温加上山间漫射蓝紫光，会同时压低碳代谢（多酚下降）并保留冬春储备的氮代谢（氨基酸升高），把酚氨比拉低；而做浓强红茶或普洱，反而需要光照充足的大叶种高多酚原料。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_six_oxidation",
            section = "茶学深读",
            subSection = "氧化分类",
            title = "六大茶类的唯一分类轴：杀青时机与酶促氧化",
            summary = "六大茶类的本质分界不在颜色或产地，而在多酚氧化酶在流程哪一步被高温灭活，以及灭活后是否有微生物接手。",
            paragraphs = listOf(
                "鲜叶采下后，机械损伤与失水让多酚氧化酶接触茶多酚并启动氧化聚合。高温「杀青」（80℃ 以上）能瞬间令氧化酶永久失活。因此杀青放在最前得到绿茶；杀青后再经湿热闷黄得到黄茶；全程不杀青仅缓慢萎凋得到白茶；摇青损伤叶缘形成「绿叶红镶边」后再杀青，得到部分氧化的乌龙茶。",
                "红茶全程不杀青且经揉捻充分破碎细胞，氧化程度高达 80%–95%。中文常称其「全发酵」，实为英文 fermentation 的百年译误——红茶并无微生物参与，本质仍是茶叶自身的酶促氧化。",
                "唯有黑茶站在另一条坐标轴上：它在前半程先用杀青杀死了自身氧化酶，随后在温湿渥堆中引入黑曲霉、酵母等微生物群落完成真正的微生物发酵。至于普洱生茶，新制工艺属晒青绿茶，但经长期压饼陈化后风味转化显著，国标将其单列为地理标志/特种茶系。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_three_ruptures",
            section = "茶学深读",
            subSection = "茶史断裂",
            title = "中国茶史的三次断裂：唐煮、宋点、明泡",
            summary = "茶被利用了上千年，但「怎么喝」被彻底替换过三次：今天流行的沸水冲泡散茶只有约六百三十年历史。",
            paragraphs = listOf(
                "早期的茶曾长期作为药食同源的羹汤，直到约公元 780 年陆羽著《茶经》，将饼茶炙烤、碾末、罗筛并加盐煮沸分酌「沫饽」，正式把喝茶确立为独立审美实践，这是第一次确立饮茶范式。",
                "宋代（960–1279）转向「点茶」：茶末入黑釉建盏注沸水，以茶筅高速击拂出稳定持久的白沫用于斗茶，北苑龙团凤饼极致奢华；这套技艺经荣西等僧侣传入日本并演化成抹茶道。",
                "真正的现代转折在明洪武二十四年（1391年）：朱元璋下诏罢造龙团改贡芽茶。团饼体系瓦解后，碾、罗、筅、盏退出主流，散茶沸水冲泡催生了茶壶、紫砂与盖碗，白、黄、青、红、黑五大散茶品类才在其后四百年陆续成熟。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_terroir_altitude",
            section = "茶学深读",
            subSection = "风土山头",
            title = "风土四变量与茶品质量排序：看懂海拔与「山头」",
            summary = "影响风土的不是神秘纬度线，而是积温、降水、光质与酸性土壤；比「山头标签」更硬的是树种与工艺。",
            paragraphs = listOf(
                "茶树真正依赖四个可测量条件：年均温 13–18℃、年降水 1000mm 以上、pH 4.5–5.5 的酸性红黄壤（茶树是典型铝富集植物），以及喜漫射光、忌强直射光。东亚北纬三十度附近恰好交汇了这些条件，但肯尼亚（赤道）、斯里兰卡（7°N）同样能产出巨量好茶。",
                "海拔之所以重要，是因为它每升高 100 米气温降约 0.6℃、云雾增多提高漫射光比例并拉大昼夜温差——三条路径共同降低酚氨比。但海拔超过 1500–2000 米后气温过低反而抑制作物积累，「越高越好」并不成立。",
                "客观评估一款茶的品质影响强度，依次为：① 树种（大小叶/群体种）→ ② 采摘季节与嫩度 → ③ 制茶工艺与当日天候 → ④ 具体坡向与微气候 → ⑤ 行政或商业意义的「山头名」。同一座名山内不同地块与师傅工艺差异往往大于两座山之间的平均差异。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_brewing_physics",
            section = "茶学深读",
            subSection = "冲泡物理",
            title = "泡茶的物理学：物质溶出次序与工夫/西式两套逻辑",
            summary = "温度、时间、茶水比与水质四变量共同控制萃取曲线；泡久变苦不是茶坏了，而是酯型儿茶素追上来了。",
            paragraphs = listOf(
                "茶叶可溶物入水有明确的时间差：游离氨基酸（鲜甜）与咖啡碱（爽苦）溶出最快；简单儿茶素居次；带强涩收敛感的酯型儿茶素（如 EGCG）溶出较慢；多糖与果胶（稠滑甜度）最慢。绿茶用 80℃ 上下低温或工夫茶用几秒快出汤，本质都是拉大「先鲜后涩」的时间窗口、只采收萃取曲线前段。",
                "潮汕工夫茶（约 1:15–1:22 高投茶、快出汤多泡）追求逐泡展现香气与汤感变化曲线；西式冲泡（约 1:50–1:70、3–5 分钟一次定型）追求稳定可复现，两者逻辑相反、各有适用对象。",
                "99% 的茶汤是水：经验上 TDS 50–100 ppm 的微软水（适量矿物质增强汤体丰满度，纯去离子水反显寡薄）、中性偏微酸（避免碱性水让汤色快速暗黄）、除尽余氯最利发香。紫砂保温强但易吸附串味，日常客观测评与高香茶首推中性不吸味的白瓷盖碗。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_world_journey",
            section = "茶学深读",
            subSection = "世界茶路",
            title = "白银、植物间谍与全球版图：一片叶子的世界史",
            summary = "一种温和上瘾的树叶曾撬动跨大西洋贸易、波士顿倾茶、鸦片白银逆差与全球种植园重写。",
            paragraphs = listOf(
                "茶、糖与咖啡一样具备三大改变世界史的属性：轻度成瘾性、不能在消费本土大规模种植、且耐长途海运。十七世纪荷兰船队把茶带入欧洲后，葡萄牙公主凯瑟琳嫁入英国王室掀起宫廷饮茶风潮，随后糖与茶伴随大西洋种植园走入英国工人日常。",
                "十八世纪后期，英国合法进口中国茶叶导致白银单向流向中国，英属东印度公司转而以孟加拉鸦片平衡逆差并最终触发战争。1848 年苏格兰植物学家 Robert Fortune 伪装深入武夷与徽州茶区，借沃德箱将数万茶苗茶种及制茶技工秘密带往印度阿萨姆与大吉岭，不仅打破了中国茶叶垄断，也亲眼证实绿茶与红茶来自同一种植物。",
                "此后的阿萨姆、锡兰红茶以及 1930 年代发明的 CTC 红碎茶工艺将茶彻底工业化；与此同时，经陆路万里茶道进入俄国、受英国商业推广融入摩洛哥薄荷绿茶与土耳其红茶体系，最终让茶成为全球文化版图的一部分。",
            ),
        ),
        CodexArticle(
            id = "tc_deep_canon_classics",
            section = "茶学深读",
            subSection = "茶典选读",
            title = "从《茶经》到《续茶经》：历代茶书导读",
            summary = "每部茶典都记录着自己时代的饮茶制度——读懂唐宋明清的器物与规矩，就不会把古法混为一谈。",
            paragraphs = listOf(
                "唐代陆羽《茶经》（约 780 年）三卷十篇，把煮饼茶提升为「精行俭德」的文化体系；张又新《煎茶水记》首次确立「水不是茶的背景，而是茶的一部分」的择水观。",
                "北宋蔡襄《茶录》（约 1051 年）定调「茶色贵白」，直接催生了黑釉建盏；宋徽宗赵佶《大观茶论》（1107 年）以二十篇详录七汤点茶与北苑贡茶体系，成为点茶时代的巅峰说明书。",
                "明代许次纾《茶疏》（1597 年）已进入壶杯散茶冲泡时代，所论水温、投茶与时机几乎贴近现代茶桌；清代陆廷灿《续茶经》补录散茶与各省名品；日本荣西《吃茶养生记》与《南方录》则见证了宋代点茶如何在东亚另一端演进成侘茶传统。",
            ),
        ),
    )
}
