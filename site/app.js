(() => {
  const REPO = "LiuliNing/TeaGo";

  /* =========================================================
     1. Interactive Phone Simulator State (Latest UI v1.0.2+)
     ========================================================= */
  const DEMO_TEAS = [
    {
      id: "t1",
      nameZh: "武夷正岩老枞水仙",
      nameEn: "Wuyi Old-Bush Shuixian",
      catZh: "乌龙",
      catEn: "Oolong",
      catColor: "#B85D2A",
      catBg: "#FAECE4",
      statusZh: "在喝",
      statusEn: "Drinking",
      metaZh: "武夷山 · 2025 · GB/T 18745 · ¥1.65/g",
      metaEn: "Wuyi · 2025 · GB/T 18745 · ¥1.65/g",
      score: "91.4",
      pref: 0, // 0: like, 1: neutral, 2: dislike
      tagsZh: "兰花香 枞味",
      tagsEn: "Orchid Moss",
    },
    {
      id: "t2",
      nameZh: "明前西湖龙井·群体种",
      nameEn: "Pre-Qingming West Lake Longjing",
      catZh: "绿茶",
      catEn: "Green",
      catColor: "#3B7A57",
      catBg: "#E8F4ED",
      statusZh: "在喝",
      statusEn: "Drinking",
      metaZh: "杭州西湖 · 2026 · GB/T 18650 · ¥3.20/g",
      metaEn: "Hangzhou · 2026 · GB/T 18650 · ¥3.20/g",
      score: "92.8",
      pref: 0,
      tagsZh: "豆香 鲜醇",
      tagsEn: "Chestnut Fresh",
    },
    {
      id: "t3",
      nameZh: "勐海 7542 普洱生饼",
      nameEn: "Menghai 7542 Raw Pu-erh",
      catZh: "黑茶",
      catEn: "Dark",
      catColor: "#5C4338",
      catBg: "#F1EBE8",
      statusZh: "存茶",
      statusEn: "Aging",
      metaZh: "云南勐海 · 2022 · GB/T 22111 · 357g",
      metaEn: "Menghai · 2022 · GB/T 22111 · 357g",
      score: "88.6",
      pref: 1,
      tagsZh: "蜜香 回甘",
      tagsEn: "Honey Sweet",
    },
  ];

  const GB_PROFILES = {
    OOLONG: {
      labelZh: "乌龙茶 (20/5/30/35/10)",
      labelEn: "Oolong (20/5/30/35/10)",
      weights: { shape: 20, liquor: 5, aroma: 30, taste: 35, leaf: 10 },
      factors: [
        { key: "shape", nameZh: "外形", nameEn: "Shape", w: 20, pos: [{ l: "砂绿油润", d: 3 }, { l: "紧结重实", d: 3 }], neg: [{ l: "黄片偏多", d: -3 }] },
        { key: "aroma", nameZh: "香气", nameEn: "Aroma", w: 30, pos: [{ l: "兰花/果香高扬", d: 3 }, { l: "岩韵显", d: 3 }], neg: [{ l: "微火燥", d: -3 }, { l: "青气", d: -3 }] },
        { key: "taste", nameZh: "滋味", nameEn: "Taste", w: 35, pos: [{ l: "汤感稠滑", d: 3 }, { l: "回甘生津快", d: 3 }], neg: [{ l: "微涩锁喉", d: -3 }] },
      ],
    },
    GREEN: {
      labelZh: "绿茶 (25/10/25/30/10)",
      labelEn: "Green (25/10/25/30/10)",
      weights: { shape: 25, liquor: 10, aroma: 25, taste: 30, leaf: 10 },
      factors: [
        { key: "shape", nameZh: "外形", nameEn: "Shape", w: 25, pos: [{ l: "白毫显露", d: 3 }, { l: "芽叶肥壮", d: 3 }], neg: [{ l: "碎末偏多", d: -3 }] },
        { key: "aroma", nameZh: "香气", nameEn: "Aroma", w: 25, pos: [{ l: "板栗香浓", d: 3 }, { l: "嫩香鲜灵", d: 3 }], neg: [{ l: "青草气", d: -3 }] },
        { key: "taste", nameZh: "滋味", nameEn: "Taste", w: 30, pos: [{ l: "鲜甜回甘", d: 3 }, { l: "生津持久", d: 2 }], neg: [{ l: "略偏青苦", d: -3 }] },
      ],
    },
  };

  const WHEEL_FAMILIES = [
    { id: "floral", nameZh: "花香", nameEn: "Floral", color: "#E891A2", text: "#9D3B50", tagsZh: ["兰花香", "栀子香", "桂花香", "玫瑰香"], tagsEn: ["Orchid", "Gardenia", "Osmanthus", "Rose"] },
    { id: "fruity", nameZh: "果香", nameEn: "Fruity", color: "#E69B56", text: "#9D5A1C", tagsZh: ["蜜桃香", "柑橘皮", "荔枝甜", "枣香"], tagsEn: ["Peach", "Citrus", "Lychee", "Jujube"] },
    { id: "sweet", nameZh: "甜香", nameEn: "Sweet", color: "#D4A646", text: "#8C6516", tagsZh: ["焦糖甜", "蜂蜜韵", "冰糖甜", "蔗糖香"], tagsEn: ["Caramel", "Honey", "Rock Sugar", "Cane"] },
    { id: "fresh", nameZh: "清鲜", nameEn: "Fresh", color: "#6BB384", text: "#2F664E", tagsZh: ["清冽鲜", "嫩栗香", "豆香", "竹叶青"], tagsEn: ["Crisp Umami", "Chestnut", "Bean", "Bamboo"] },
    { id: "wood", nameZh: "木质", nameEn: "Woody", color: "#9E6E4F", text: "#6A442D", tagsZh: ["老枞苔藓", "松烟香", "雪松木", "药香"], tagsEn: ["Mossy Wood", "Pine Smoke", "Cedar", "Herbal"] },
    { id: "roast", nameZh: "焙火", nameEn: "Roasted", color: "#C76A47", text: "#8E3F22", tagsZh: ["炭火香", "米糕香", "炒米香", "暖烘香"], tagsEn: ["Charcoal", "Toasted Rice", "Warm Roast", "Biscuit"] },
    { id: "aged", nameZh: "陈韵", nameEn: "Aged", color: "#7D6254", text: "#4F3B31", tagsZh: ["净仓陈香", "荷叶香", "糯米香", "参香"], tagsEn: ["Clean Aged", "Lotus Leaf", "Sticky Rice", "Ginseng"] },
    { id: "mouth", nameZh: "体感", nameEn: "Texture", color: "#5D8EA6", text: "#2D596E", tagsZh: ["清凉喉韵", "稠滑米汤", "生津快", "茶气足"], tagsEn: ["Cooling Throat", "Silky Broth", "Juicy Finish", "Cha Qi"] },
  ];

  const AI_SAMPLES = {
    oolong: {
      nameZh: "凤凰单丛 · 鸭屎香",
      nameEn: "Phoenix Dancong · Yashixiang",
      srcZh: "干茶外形 · 把握度高",
      srcEn: "Dry Leaf · High Confidence",
      brewZh: "盖碗 · 约7g · 98~100℃ · 即冲快出",
      brewEn: "Gaiwan · ~7g · 98–100℃ · Flash steep",
      codexZh: "已匹配本地茶谱：鸭屎香（银花香）· 广东乌龙",
      codexEn: "Matched Codex: Yashixiang · Guangdong Oolong",
      qa: {
        q1Zh: "前几泡怎么泡不苦涩？",
        a1Zh: "建议 110ml 盖碗投茶 6–7g，沿杯壁低斟注沸水，前三泡 3–5 秒快出汤，避免高温久闷。",
        q1En: "How to brew without bitterness?",
        a1En: "Use 6–7g in a 110ml gaiwan at 98–100°C; flash-steep the first 3 infusions in 3–5 seconds.",
      },
    },
    puerh: {
      nameZh: "勐海 7542 普洱生茶饼",
      nameEn: "Menghai 7542 Raw Pu-erh Cake",
      srcZh: "茶饼棉纸 · 提取 12 项规格",
      srcEn: "Wrapper OCR · 12 Fields Extracted",
      brewZh: "盖碗 · 约8g · 100℃ · 润茶后 5秒出",
      brewEn: "Gaiwan · ~8g · 100°C · Rinse + 5s",
      codexZh: "已匹配本地茶谱：勐海拼配生普 · 云南大叶种",
      codexEn: "Matched Codex: Menghai Raw Pu-erh · Yunnan",
      qa: {
        q1Zh: "这款生普适合马上喝还是存放？",
        a1Zh: "当年新茶花蜜香扬但微涩，适合即饮尝鲜；放入避光通风、无异味的干仓陈化 3–5 年后汤感会更醇厚。",
        q1En: "Drink now or age?",
        a1En: "Vibrant floral-honey aroma when young; 3–5 years of clean dry storage softens astringency into thicker sweetness.",
      },
    },
  };

  /* =========================================================
     2. Tea Science Lab Data (inspired by tea-culture)
     ========================================================= */
  const OXIDATION_DATA = [
    {
      id: "green", color: "#3B7A57", nameZh: "绿茶", nameEn: "Green", oxZh: "≈ 0% · 杀青在最前", oxEn: "≈ 0% · Fixation First",
      subZh: "高温瞬间灭活多酚氧化酶，保留最多鲜味氨基酸与儿茶素。", subEn: "High heat denatures polyphenol oxidase immediately, preserving amino acids & catechins.",
      chainZh: ["鲜叶", "摊放", "杀青", "揉捻", "干燥"], chainEn: ["Fresh Leaf", "Withering", "Fixation", "Rolling", "Drying"], pivot: 2,
      insightZh: "关键：180–260℃ 锅温或蒸汽几十秒定格氧化；此后不再依赖酶促变化。", insightEn: "Key: 180–260°C pan/steam stops enzymatic oxidation within seconds.",
      metaZh: "代表：西湖龙井 · 碧螺春 · 玉露 ｜ 宜冷藏 6 个月内鲜饮", metaEn: "Examples: Longjing, Biluochun, Gyokuro · Best chilled within 6 months",
    },
    {
      id: "white", color: "#6A7B76", nameZh: "白茶", nameEn: "White", oxZh: "约 5–15% · 轻氧化", oxEn: "5–15% · Light Oxidation",
      subZh: "不杀青、不揉捻，靠温湿度控制缓慢萎凋，黄酮含量高。", subEn: "No fixation or rolling—gentle long withering lets enzymes work slowly.",
      chainZh: ["鲜叶", "长时萎凋", "干燥"], chainEn: ["Fresh Leaf", "Long Withering", "Drying"], pivot: 1,
      insightZh: "关键：工序最少却最考究摊晾温湿度，以时间换取清甜毫香。", insightEn: "Key: Minimal processing relying strictly on airflow, temperature, and humidity.",
      metaZh: "代表：白毫银针 · 白牡丹 · 寿眉 ｜ 干仓可陈化转枣药香", metaEn: "Examples: Silver Needle, White Peony, Shoumei · Ages cleanly when dry",
    },
    {
      id: "yellow", color: "#B5892A", nameZh: "黄茶", nameEn: "Yellow", oxZh: "约 10–20% · 闷黄", oxEn: "10–20% · Smothering",
      subZh: "杀青后再湿热闷黄，靠非酶促氧化消解青涩转为甜香。", subEn: "After fixation, warm-humid smothering drives non-enzymatic mellowing.",
      chainZh: ["鲜叶", "杀青", "闷黄", "揉捻", "干燥"], chainEn: ["Fresh Leaf", "Fixation", "Yellowing", "Rolling", "Drying"], pivot: 2,
      insightZh: "关键：酶已灭活，闷黄数小时至数日赋予栗香与温润甘甜。", insightEn: "Key: Enzymes are already inactive; moist heat softens astringency into sweet warmth.",
      metaZh: "代表：君山银针 · 蒙顶黄芽 · 霍山黄芽", metaEn: "Examples: Junshan Silver Needle, Mengding Huangya",
    },
    {
      id: "oolong", color: "#B85D2A", nameZh: "乌龙茶", nameEn: "Oolong", oxZh: "约 15–70% · 部分氧化", oxEn: "15–70% · Partial Oxidation",
      subZh: "摇青破损叶缘形成「绿叶红镶边」，随后杀青定格花果香。", subEn: "Bruising leaf edges creates an oxidation gradient before fixation locks in florals.",
      chainZh: ["鲜叶", "萎凋", "做青(摇青)", "杀青", "揉捻", "焙火"], chainEn: ["Fresh Leaf", "Withering", "Bruising", "Fixation", "Rolling", "Roasting"], pivot: 2,
      insightZh: "关键：唯一在同一片叶子内部制造氧化梯度的工艺，激发百种芳香物质。", insightEn: "Key: The only craft building an oxidation gradient within a single leaf.",
      metaZh: "代表：武夷岩茶 · 铁观音 · 凤凰单丛 · 东方美人", metaEn: "Examples: Wuyi Rock Tea, Tieguanyin, Dancong, Oriental Beauty",
    },
    {
      id: "black", color: "#9E342D", nameZh: "红茶", nameEn: "Black", oxZh: "约 80–95% · 酶促氧化", oxEn: "80–95% · Full Oxidation",
      subZh: "全程不杀青，揉捻破碎细胞让多酚充分氧化成茶黄素与茶红素。", subEn: "No fixation; rolling ruptures cells for full enzymatic oxidation—no microbes involved.",
      chainZh: ["鲜叶", "萎凋", "揉捻", "发酵(酶促氧化)", "干燥"], chainEn: ["Fresh Leaf", "Withering", "Rolling", "Oxidation", "Drying"], pivot: 3,
      insightZh: "关键：中文称「发酵」实为英文译误，全程靠茶叶自身氧化酶而非微生物。", insightEn: "Key: Called 'fermentation' in translation, it is purely enzymatic oxidation.",
      metaZh: "代表：正山小种 · 祁门工夫 · 滇红 · 大吉岭", metaEn: "Examples: Lapsang Souchong, Keemun, Dianhong, Darjeeling",
    },
    {
      id: "dark", color: "#5C4338", nameZh: "黑茶", nameEn: "Dark", oxZh: "微生物发酵维度", oxEn: "Microbial Fermentation",
      subZh: "杀青先杀死氧化酶，再通过温湿渥堆引入黑曲霉等微生物转化。", subEn: "Fixation kills leaf enzymes first; external microbes drive post-fermentation.",
      chainZh: ["鲜叶", "杀青", "揉捻", "渥堆(微生物)", "干燥/压制"], chainEn: ["Fresh Leaf", "Fixation", "Rolling", "Piling (Microbes)", "Pressing"], pivot: 3,
      insightZh: "关键：六大茶类中唯一真正的微生物发酵茶，不在同一条氧化度坐标上。", insightEn: "Key: The only true microbially fermented category among the six teas.",
      metaZh: "代表：普洱熟茶 · 安化茯砖 · 广西六堡茶", metaEn: "Examples: Ripe Pu-erh, Fu Brick, Liu Bao",
    },
  ];

  const RATIO_BANDS = [
    { max: 6, titleZh: "极低酚氨比 (< 6.0)", titleEn: "Ultra-Low Ratio (< 6.0)", tasteZh: "极鲜甜、近乎无涩，汤如高汤般绵润。", tasteEn: "Intense umami sweetness with virtually zero astringency.", fitZh: "适制：覆下抹茶（玉露）、安吉白茶", fitEn: "Ideal for: Shaded Gyokuro/Matcha, Anji White Tea", whyZh: "茶氨酸占绝对优势，苦涩多酚极少，忌高温久闷。", whyEn: "L-theanine dominates over polyphenols; avoid boiling water." },
    { max: 10, titleZh: "低至中酚氨比 (6.0–10.0)", titleEn: "Low–Mid Ratio (6.0–10.0)", tasteZh: "鲜爽为骨、微涩为衣，收口清冽回甜。", tasteEn: "Crisp freshness backed by gentle structure and clean finish.", fitZh: "适制：明前龙井、碧螺春、芽型白茶/黄茶", fitEn: "Ideal for: Early-spring Longjing, Biluochun, Silver Needle", whyZh: "典型江南早春区间，氨基储备足且骨感平衡。", whyEn: "Classic spring harvest balance between umami and body." },
    { max: 14, titleZh: "均衡酚氨比 (10.0–14.0)", titleEn: "Balanced Ratio (10.0–14.0)", tasteZh: "醇和平衡、兼有厚度与清甜，冲泡容错率高。", tasteEn: "Round, balanced, forgiving across brewing styles.", fitZh: "适制：清香乌龙、白牡丹、夏秋优质绿茶", fitEn: "Ideal for: Light Oolong, White Peony, mid-season greens", whyZh: "氮代谢与碳代谢势均力敌，适合萎凋做青生香。", whyEn: "Balanced carbon-nitrogen metabolism supports floral crafting." },
    { max: 19, titleZh: "较高酚氨比 (14.0–19.0)", titleEn: "High Ratio (14.0–19.0)", tasteZh: "浓强有劲、收敛感显，涩后生津落差大。", tasteEn: "Bold structure with strong briskness and rebounding sweetness.", fitZh: "适制：焙火岩茶、工夫红茶、云南晒青", fitEn: "Ideal for: Roasted Rock Oolong, Congou Black, Raw Pu-erh", whyZh: "多酚丰沛，做青或酶促氧化后可转化为浓醇茶红素。", whyEn: "Abundant polyphenols convert into rich thearubigins upon oxidation." },
    { max: 99, titleZh: "高酚氨比 (> 19.0)", titleEn: "Very High Ratio (> 19.0)", tasteZh: "生饮强涩浓烈；充分氧化或发酵后汤红浓厚重。", tasteEn: "Intensely brisk raw; deep, malty, and full-bodied once oxidized.", fitZh: "适制：云南大叶种红茶（滇红）、熟普", fitEn: "Ideal for: Yunnan Assamica Black (Dianhong), Ripe Pu-erh", whyZh: "大叶种高多酚底盘正是浓强红茶与陈化熟茶的绝佳原料。", whyEn: "High catechin density fuels bold black and fermented dark teas." },
  ];

  const MYTHS_DATA = [
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "红茶是「全发酵茶」", claimEn: "Black tea is 'fully fermented'", sumZh: "红茶靠自身多酚氧化酶促氧化，全程无微生物参与；六类中只有黑茶（渥堆）是微生物发酵。", sumEn: "Black tea relies on endogenous enzymatic oxidation without microbes; only Dark tea (pile-fermentation) is true fermentation.", betterZh: "更准确：红茶是氧化度最高（80–95%）的酶促氧化茶。", betterEn: "More accurate: Highest enzymatic oxidation (80–95%), not microbial fermentation." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "「洗茶」能洗掉农残和脏东西", claimEn: "A quick rinse washes away pesticides", sumZh: "常见农残多为脂溶性，几秒热水冲不掉；倒掉头泡反而损失溶出最快的鲜味氨基酸。", sumEn: "Common pesticides are fat-soluble and unaffected by a 3-second rinse, which mainly discards umami amino acids.", betterZh: "更准确：绿/白/红茶无需洗；紧压茶与老茶第一泡是「润茶醒茶」。", betterEn: "More accurate: Skip rinsing for green/white/black; compressed & aged teas rinse to awaken leaves." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "白茶「一年茶，三年药，七年宝」", claimEn: "White tea turns into medicine in 3 years", sumZh: "清代前无此古训，系 2010 年前后营销话语；干仓陈放会改变香气风味，但无临床阶梯药效依据。", sumEn: "A modern marketing slogan from ~2010. Dry storage shifts flavor toward jujube/herbal notes, but offers no clinical drug effect.", betterZh: "更准确：陈放改变风味，价值取决于干仓品质与适口度。", betterEn: "More accurate: Aging changes aroma; value depends on clean dry storage and taste." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "隔夜茶有毒、致癌", claimEn: "Overnight tea is toxic & carcinogenic", sumZh: "亚硝酸盐远低于腌菜与安全限值；真正风险是夏季室温放置一夜导致的微生物滋生变质。", sumEn: "Nitrite levels remain far below food limits. The real risk at room temp is bacterial spoilage, not nitrites.", betterZh: "更准确：室温久置防变质建议倒掉，密封冷藏则安全。", betterEn: "More accurate: Spoilage is microbial—discard if left warm, safe when chilled." },
    { v: "half", labelZh: "半真", labelEn: "Partial", claimZh: "「明前茶」一定是最好的茶", claimEn: "Pre-Qingming tea is always the best", sumZh: "仅适用于江南早春绿茶的鲜嫩指标；乌龙需开面叶做青，红茶黑茶更不以清明论优劣。", sumEn: "Only an indicator of delicate umami for Jiangnan green teas; oolong requires mature leaves to build floral aroma.", betterZh: "更准确：明前代表早春绿茶的鲜爽稀缺，并非全茶类通则。", betterEn: "More accurate: Applies to spring green tea freshness, not all tea categories." },
    { v: "half", labelZh: "半真", labelEn: "Partial", claimZh: "紫砂壶越贵越好，且一壶不事二茶", claimEn: "Yixing pots must serve only one tea", sumZh: "双气孔保温与轻微吸附风味是真的，但「透气呼吸」常被夸大；功能性客观审评盖碗更优。", sumEn: "Heat retention and aroma adsorption are real, though 'breathing' is exaggerated; porcelain gaiwan wins for neutral tasting.", betterZh: "更准确：紫砂重泥料安全与工艺，跨香型分壶泡更不易串味。", betterEn: "More accurate: Prioritize clay safety & craft; separate pots mainly prevent aroma crossover." },
  ];

  /* =========================================================
     3. Bilingual Static I18N Dictionary
     ========================================================= */
  const I18N = {
    zh: {
      page_title: "TeaGo — 宣纸青瓷离线评茶、茶谱百科与 AI 识茶手账",
      nav_stage: "交互体验",
      nav_science: "茶学实验室",
      nav_download: "下载安装",
      hero_eyebrow: "宣纸青瓷 · 国标 GB/T 23776-2018 · AI 识茶 · 离线茶谱",
      hero_title: "搜茶、评茶、记茶、<br />装进口袋里的茶学百科",
      hero_lead: "在茶桌前拍下茶叶或茶汤，用 AI 一秒识茶问茶、按 11 类国标手风琴点选打分、在 128 词风味轮里留住每一泡香气，把《中国茶图鉴》、32 份国标与 16 条茶学祛魅随身带着走。",
      hero_cta_download: "下载 Android APK",
      hero_cta_try: "把玩下方新版 UI 交互屏 ↓",
      tea_green: "绿茶", tea_white: "白茶", tea_yellow: "黄茶", tea_oolong: "乌龙茶", tea_black: "红茶", tea_dark: "黑茶",
      deck_tea_name: "武夷正岩老枞水仙",
      deck_tea_meta: "乌龙茶 · GB/T 18745 · ¥1.65/g",
      deck_score: "国标 91.4",
      deck_rubric_line: "外形 甲92 · 香气 甲+3 (96) · 滋味 甲92 · 8泡+ · 回甘强",
      deck_wheel_title: "128 词双态风味轮 · AI 联动",
      tag_orchid: "兰花香", tag_moss: "木质枞韵", tag_ai: "✦ AI 识茶直达",
      stage_kicker: "Interactive Product Tour",
      stage_title: "所见即所得：点一点右侧最新 UI 手机屏",
      stage_sub: "左侧滑动浏览 5 大核心体验，右侧吸顶手机屏可直接搜茶、点选国标档位、旋转风味轮、查茶谱与对话 AI。",
      c1_title: "搜茶与四宫格茶柜：一目了然管好手边每一泡",
      c1_desc: "固定 2×2 四宫格拼图（包/干/汤/底）与状态/茶类双层过滤；支持按茶名、品牌、产区、国标或风味词极速搜索，三色喜爱标与克价/斤价实时呈现。",
      c1_t1: "四宫格拼图", c1_t2: "关键词秒搜", c1_t3: "三色喜爱标",
      c2_title: "11 类国标手风琴评茶：不用拖滑块，点选即得精准分",
      c2_desc: "依据 GB/T 23776-2018 表 4 与附录 B，为绿/红/乌龙/紧压/白/黄/花/粉茶等 11 种审评形态定制 4 档基线与亮点/缺陷标签，支持 ±1 微调与耐泡（含 3泡+）、回甘（含 无）速记。",
      c2_t1: "手风琴 4 档点选", c2_t2: "±1 微调", c2_t3: "泡次倒计时",
      c3_title: "128 词 8 扇区交互风味轮：喝到的味道都有词可循",
      c3_desc: "依据 GB/T 14487 整理 8 大风味色彩家族 128 词，支持按茶类自动置顶常用词；在交互式 8 扇区轮盘中点选词条，双击即可按顿号自动写入品饮短评。",
      c3_t1: "8 大色系风味轮", c3_t2: "双击填短评",
      c4_title: "4 段茶谱百科：名茶图鉴 × 茶学深读 × 16 条祛魅 × 32 份国标",
      c4_desc: "茶卡自动关联《中国茶图鉴》并一键套用冲泡水温与投茶比；内置「氧化光谱仪」「酚氨比标尺」科学工具与 16 条茶圈流行说法核查。",
      c4_t1: "图鉴自动匹配", c4_t2: "16 条祛魅核查", c4_t3: "32 份国标",
      c5_title: "桌面长按识茶 & AI 茶学联动：拍一拍就懂怎么泡",
      c5_desc: "桌面长按直达「拍照录入」与「快速识茶」：识别包装文字自动填 16 项档案，或随手拍干茶/茶汤给出冲泡方案、联动本地茶谱、多轮追问并一键收入茶柜。",
      c5_t1: "桌面长按直达", c5_t2: "多轮 AI 问茶", c5_t3: "阅后即焚",
      pnav_cab: "茶柜", pnav_taste: "评茶", pnav_wheel: "风味轮", pnav_codex: "茶谱", pnav_ai: "AI识茶",
      sci_kicker: "Tea Science Lab",
      sci_title: "一叶知茶 · 互动茶学馆（App 茶谱内置同款）",
      sci_sub: "把「氧化光谱仪」「酚氨比标尺」与「茶圈迷思核查」直接搬进网站先玩一遍，完整 16 条祛魅与 7 篇深读已内置在 TeaGo App 茶谱中。",
      ox_title: "六大茶类氧化光谱仪",
      ratio_title: "酚氨比交互标尺",
      ratio_desc: "茶多酚（苦涩）÷ 游离氨基酸（鲜甜）：拖动滑块看茶叶化学底盘如何决定适制茶类。",
      sci_attr: '茶学深读与祛魅核查参考开源读本 <a href="https://github.com/AetheriaCosmi/tea-culture" target="_blank" rel="noopener noreferrer" style="text-decoration:underline;color:var(--primary)">AetheriaCosmi/tea-culture</a> 整理 · 完整 16 条核查与 32 份国标见 App「茶谱」',
      sci_cta: "下载 App 看完整 16 条 →",
      dl_kicker: "Get TeaGo",
      dl_title: "下载最新版本，开始你的掌上茶室",
      dl_sub: "直连 GitHub Releases 获取正式签名 APK，离线可用、零广告、零云端绑定。",
      dl_card_title: "Android 客户端（正式签名包）",
      dl_card_sub: "Android 10+ (API 29+) · 覆盖安装完整保留本地茶柜与评测记录",
      dl_meta_ver: "最新版本", dl_meta_size: "安装包大小", dl_meta_date: "发布日期",
      dl_btn_apk: "直接下载最新 APK", dl_btn_notes: "更新日志与 SHA-256",
      ob_badge: "可选进阶扩展",
      ob_title: "想把茶记长期沉淀到电脑？",
      ob_desc: "如果你是 Obsidian 用户，可按需搭配零后端桌面端插件 teago-ob-plugin：同一 Wi-Fi 下扫码即可把茶叶笔记与 WebP 照片同步至本地库，分区所有权绝不覆盖你的手写随笔与双链。",
      ob_link: "了解 Obsidian 同步插件 ↗",
      footer_ack: "茶学读本致谢",
    },
    en: {
      page_title: "TeaGo — Warm Paper & Celadon Tea Journal, Codex & AI Companion",
      nav_stage: "Interactive UI",
      nav_science: "Tea Lab",
      nav_download: "Download",
      hero_eyebrow: "Warm Paper & Celadon · GB/T 23776-2018 · AI Vision · Tea Codex",
      hero_title: "Search, Taste, Log,<br />A Pocket Encyclopedia of Tea",
      hero_lead: "Snap dry leaves or packaging at the tea table to get instant AI brew advice, tap through 11 national-standard rubrics, pick notes on a 128-term flavor wheel, and explore 32 standards plus 16 myth-busting guides offline.",
      hero_cta_download: "Download Android APK",
      hero_cta_try: "Try the Live UI Phone Stage ↓",
      tea_green: "Green", tea_white: "White", tea_yellow: "Yellow", tea_oolong: "Oolong", tea_black: "Black", tea_dark: "Dark",
      deck_tea_name: "Wuyi Old-Bush Shuixian",
      deck_tea_meta: "Oolong · GB/T 18745 · ¥1.65/g",
      deck_score: "GB 91.4",
      deck_rubric_line: "Shape A·92 · Aroma A+3 (96) · Taste A·92 · 8+ steeps",
      deck_wheel_title: "128-Term Flavor Wheel · AI Linked",
      tag_orchid: "Orchid", tag_moss: "Woody Moss", tag_ai: "✦ AI Quick ID",
      stage_kicker: "Interactive Product Tour",
      stage_title: "Hands-On Preview: Tap the Live Phone Screen",
      stage_sub: "Scroll or click a chapter on the left to inspect each latest UI screen—and try searching, scoring, spinning the wheel, or asking AI right inside the phone.",
      c1_title: "Search & Quad-Collage Cabinet: Every Tea at a Glance",
      c1_desc: "Fixed 2×2 quad-photo tiles (Packaging/Dry/Liquor/Leaf), dual status & category filters, instant keyword search across names, origins, standards, or flavors, and customizable 3-tier preference pills.",
      c1_t1: "Quad Collage", c1_t2: "Instant Search", c1_t3: "3-Tier Palette",
      c2_title: "11-Profile GB/T 23776 Accordion Scoring: Tap to Score",
      c2_desc: "Tailored 4-tier rubrics plus positive/defect modifier tags across all 11 official tea categories, complete with ±1 fine-tuning, steep timers, and expanded 3+ steeps / None aftertaste options.",
      c2_t1: "4-Tier Accordion", c2_t2: "±1 Fine-Tune", c2_t3: "Steep Timer",
      c3_title: "128-Term 8-Sector Flavor Wheel: Capture Every Nuance",
      c3_desc: "8 color-coded descriptor families curated from GB/T 14487. Tap a sector to explore notes and double-tap any descriptor to append it directly to your tasting comment.",
      c3_t1: "8 Color Families", c3_t2: "Double-Tap Fill",
      c4_title: "4-Tab Tea Codex: Varieties × Deep Science × 16 Myths × 32 Standards",
      c4_desc: "Auto-match tea cards to Codex brewing parameters, experiment with the Oxidation Spectrum & Phenol-Amino Ratio Lab, and fact-check 16 popular tea myths offline.",
      c4_t1: "Auto Matching", c4_t2: "16 Myth Checks", c4_t3: "32 Standards",
      c5_title: "Launcher Shortcuts & AI Tea Companion: Snap & Brew",
      c5_desc: "Long-press the launcher icon for Capture & Log (16-field OCR) or ephemeral Quick Identify (leaves/liquor/tins) with Codex linkage, multi-turn Q&A, and one-tap cabinet save.",
      c5_t1: "App Shortcuts", c5_t2: "Multi-Turn Q&A", c5_t3: "Ephemeral",
      pnav_cab: "Cabinet", pnav_taste: "Tasting", pnav_wheel: "Wheel", pnav_codex: "Codex", pnav_ai: "AI ID",
      sci_kicker: "Tea Science Lab",
      sci_title: "Interactive Tea Science Lab (Built Into the App Codex)",
      sci_sub: "Play with the Oxidation Spectrum, Phenol-to-Amino-Acid Slider, and Myth-Busting cards right here—the full 16 checks and 7 deep-read essays ship offline inside TeaGo.",
      ox_title: "Six-Tea Oxidation Spectrum",
      ratio_title: "Phenol / Amino Acid Ratio Slider",
      ratio_desc: "Polyphenols (briskness) ÷ Amino Acids (umami): slide to see how leaf chemistry dictates processing.",
      sci_attr: 'Science & myth-check insights adapted from open-source <a href="https://github.com/AetheriaCosmi/tea-culture" target="_blank" rel="noopener noreferrer" style="text-decoration:underline;color:var(--primary)">AetheriaCosmi/tea-culture</a> · Full 16 checks & 32 standards inside the app.',
      sci_cta: "Get Full 16 Checks in App →",
      dl_kicker: "Get TeaGo",
      dl_title: "Download the Latest Release",
      dl_sub: "Signed APK straight from GitHub Releases—offline-first, zero ads, zero cloud lock-in.",
      dl_card_title: "Android Client (Signed Release APK)",
      dl_card_sub: "Android 10+ (API 29+) · Upgrade in place to keep all local teas & tastings",
      dl_meta_ver: "Latest Version", dl_meta_size: "APK Size", dl_meta_date: "Released",
      dl_btn_apk: "Download Latest APK", dl_btn_notes: "Changelog & SHA-256",
      ob_badge: "Optional Power Add-On",
      ob_title: "Want long-term Markdown backup on desktop?",
      ob_desc: "Obsidian users can optionally pair teago-ob-plugin over local Wi-Fi QR sync—zoned ownership updates only TEAGO:AUTO blocks while keeping your essays and [[wikilinks]] untouched.",
      ob_link: "Explore Obsidian Plugin ↗",
      footer_ack: "Tea Science Credit",
    },
  };

  /* =========================================================
     4. State & DOM References
     ========================================================= */
  let lang = localStorage.getItem("teago_lang") || ((navigator.language || "").toLowerCase().startsWith("zh") ? "zh" : "en");
  let theme = localStorage.getItem("teago_theme") || (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
  let activeScreen = "cabinet";

  // Phone internal interactive states
  let cabQuery = "";
  let cabCatFilter = "ALL";
  let gbProfileKey = "OOLONG";
  let gbOpenFactor = "aroma";
  const gbState = {
    shape: { tier: "A", base: 92, mods: [], offset: 0 },
    aroma: { tier: "A", base: 92, mods: ["兰花/果香高扬"], offset: 1 },
    taste: { tier: "A", base: 92, mods: ["回甘生津快"], offset: 0 },
  };
  let activeWheelId = "floral";
  let selectedFlavors = ["兰花香", "焦糖甜"];
  let phoneNotes = "兰花香、焦糖甜";
  let codexPhoneTab = "myths";
  let aiSampleKey = "oolong";
  let aiAsked = false;
  let aiSavedToast = "";

  // Science lab state
  let activeOxId = "oolong";

  const phoneBody = document.getElementById("phone-app-body");
  const phoneNavBtns = Array.from(document.querySelectorAll("#phone-bottom-nav .pnav-btn"));
  const chapterCards = Array.from(document.querySelectorAll("#chapter-list .chapter-card"));

  /* =========================================================
     5. Render Interactive Phone Screens
     ========================================================= */
  function computeFactorScore(fSpec, stateObj) {
    const modSum = stateObj.mods.reduce((acc, label) => {
      const m = [...fSpec.pos, ...fSpec.neg].find((x) => x.l === label);
      return acc + (m ? m.d : 0);
    }, 0);
    return Math.max(60, Math.min(100, stateObj.base + modSum + stateObj.offset));
  }

  function computeTotalGb() {
    const prof = GB_PROFILES[gbProfileKey];
    const s = computeFactorScore(prof.factors[0], gbState.shape);
    const a = computeFactorScore(prof.factors[1], gbState.aroma);
    const t = computeFactorScore(prof.factors[2], gbState.taste);
    const l = 88;
    const f = 88;
    const w = prof.weights;
    return ((s * w.shape + l * w.liquor + a * w.aroma + t * w.taste + f * w.leaf) / 100).toFixed(1);
  }

  function renderPhoneScreen() {
    if (!phoneBody) return;
    const isZh = lang === "zh";

    if (activeScreen === "cabinet") {
      const filtered = DEMO_TEAS.filter((t) => {
        const q = cabQuery.trim().toLowerCase();
        const matchCat = cabCatFilter === "ALL" || t.catZh === cabCatFilter;
        const matchQ = !q || [t.nameZh, t.nameEn, t.metaZh, t.tagsZh, t.catZh].some((s) => s.toLowerCase().includes(q));
        return matchCat && matchQ;
      });
      const prefLabels = isZh ? ["❤ 喜欢", "○ 随缘", "✕ 避雷"] : ["❤ Like", "○ Neutral", "✕ Avoid"];
      phoneBody.innerHTML = `
        <div class="app-topbar">
          <span class="app-title">TeaGo <small class="mono" style="font-size:0.72rem;color:var(--text-muted)">${filtered.length}</small></span>
          <span class="mini-chip">${isZh ? "四宫格茶柜" : "Quad Cabinet"}</span>
        </div>
        <input class="app-search" id="sim-cab-search" type="text" value="${cabQuery.replace(/"/g, "&quot;")}" placeholder="${isZh ? "搜茶名、产区、国标或风味词…" : "Search name, origin, standard…"}" />
        <div class="app-pill-row">
          ${["ALL", "乌龙", "绿茶", "黑茶"].map((c) => `
            <button type="button" class="app-pill ${cabCatFilter === c ? "active" : ""}" data-cab-cat="${c}">
              ${c === "ALL" ? (isZh ? "全部" : "All") : (isZh ? c : c === "乌龙" ? "Oolong" : c === "绿茶" ? "Green" : "Dark")}
            </button>
          `).join("")}
        </div>
        ${filtered.map((t) => `
          <div class="tea-mini-card">
            <div class="quad-grid">
              <div class="quad-cell" style="background:var(--primary-tint);color:var(--primary)">${isZh ? "包" : "Pk"}</div>
              <div class="quad-cell" style="background:#EAE2D2;color:#5C4338">${isZh ? "干" : "Dr"}</div>
              <div class="quad-cell" style="background:#FAF0DA;color:#B5892A">${isZh ? "汤" : "Lq"}</div>
              <div class="quad-cell" style="background:#E8F4ED;color:#3B7A57">${isZh ? "底" : "Lf"}</div>
            </div>
            <div class="tea-mini-info">
              <div class="tea-mini-title">${isZh ? t.nameZh : t.nameEn}</div>
              <div class="tea-mini-sub">${isZh ? t.metaZh : t.metaEn}</div>
              <div class="tea-mini-badges">
                <span class="gb-badge mono">${isZh ? "国标" : "GB"} ${t.score}</span>
                <span class="flavor-pill" style="background:${t.catBg};color:${t.catColor};border:none">${isZh ? t.catZh : t.catEn}</span>
                <button type="button" class="pref-btn" data-pref-id="${t.id}">${prefLabels[t.pref]}</button>
              </div>
            </div>
          </div>
        `).join("") || `<div style="padding:22px;text-align:center;font-size:0.8rem;color:var(--text-muted)">${isZh ? "没有匹配的茶卡" : "No matching teas"}</div>`}
      `;
      const inputEl = document.getElementById("sim-cab-search");
      inputEl?.addEventListener("input", (e) => {
        cabQuery = e.target.value;
        const pos = e.target.selectionStart;
        renderPhoneScreen();
        const nextIn = document.getElementById("sim-cab-search");
        if (nextIn) {
          nextIn.focus();
          nextIn.setSelectionRange(pos, pos);
        }
      });
      phoneBody.querySelectorAll("[data-cab-cat]").forEach((b) =>
        b.addEventListener("click", () => {
          cabCatFilter = b.dataset.cabCat;
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-pref-id]").forEach((b) =>
        b.addEventListener("click", () => {
          const item = DEMO_TEAS.find((x) => x.id === b.dataset.prefId);
          if (item) item.pref = (item.pref + 1) % 3;
          renderPhoneScreen();
        })
      );
      return;
    }

    if (activeScreen === "tasting") {
      const prof = GB_PROFILES[gbProfileKey];
      const tiers = [
        { code: "A", base: 92, zh: "甲档 · 特征突出纯正", en: "Grade A · Distinct & Pure" },
        { code: "B", base: 84, zh: "乙档 · 尚正尚纯协调", en: "Grade B · Clean & Balanced" },
        { code: "C", base: 74, zh: "丙档 · 尚可略粗或平", en: "Grade C · Fair / Mild Flaws" },
        { code: "D", base: 64, zh: "欠佳 · 杂异或闷焦", en: "Below · Off-notes / Harsh" },
      ];
      phoneBody.innerHTML = `
        <div class="app-topbar">
          <span class="app-title">${isZh ? "国标选项审评" : "GB Tap-to-Score"}</span>
          <span class="gb-badge mono">${isZh ? "总分" : "GB"} ${computeTotalGb()}</span>
        </div>
        <div class="app-pill-row">
          ${Object.keys(GB_PROFILES).map((k) => `
            <button type="button" class="app-pill ${gbProfileKey === k ? "active" : ""}" data-gb-prof="${k}">
              ${isZh ? GB_PROFILES[k].labelZh : GB_PROFILES[k].labelEn}
            </button>
          `).join("")}
        </div>
        ${prof.factors.map((f) => {
          const st = gbState[f.key];
          const sc = computeFactorScore(f, st);
          const isOpen = gbOpenFactor === f.key;
          return `
            <div class="acc-item ${isOpen ? "open" : ""}">
              <button type="button" class="acc-head" data-acc-key="${f.key}">
                <span>${isZh ? f.nameZh : f.nameEn} ×${f.w}% · ${st.tier}${isZh ? "档" : ""}</span>
                <span class="mono" style="color:var(--primary)">${sc} ${isOpen ? "▲" : "▼"}</span>
              </button>
              ${isOpen ? `
                <div class="acc-body">
                  ${tiers.map((tr) => `
                    <button type="button" class="tier-btn ${st.tier === tr.code ? "active" : ""}" data-tier="${tr.code}" data-fk="${f.key}">
                      <span>${isZh ? tr.zh : tr.en}</span>
                      <span class="mono">${tr.base}</span>
                    </button>
                  `).join("")}
                  <div class="app-pill-row">
                    ${f.pos.map((m) => `
                      <button type="button" class="mod-btn pos ${st.mods.includes(m.l) ? "active" : ""}" data-mod="${m.l}" data-fk="${f.key}">${m.l} +${m.d}</button>
                    `).join("")}
                    ${f.neg.map((m) => `
                      <button type="button" class="mod-btn neg ${st.mods.includes(m.l) ? "active" : ""}" data-mod="${m.l}" data-fk="${f.key}">${m.l} ${m.d}</button>
                    `).join("")}
                  </div>
                  <div class="step-row">
                    <span style="color:var(--text-muted)">${isZh ? "±1 微调" : "Fine-tune"}</span>
                    <div style="display:flex;align-items:center;gap:6px">
                      <button type="button" class="step-circle" data-step="-1" data-fk="${f.key}">−</button>
                      <strong class="mono" style="color:var(--primary)">${sc}</strong>
                      <button type="button" class="step-circle" data-step="1" data-fk="${f.key}">+</button>
                    </div>
                  </div>
                </div>
              ` : ""}
            </div>
          `;
        }).join("")}
        <div class="notes-box" style="display:flex;justify-content:space-between">
          <span>${isZh ? "耐泡：3泡+ / 5泡+ / 8泡+ / 10泡+" : "Steeps: 3+ / 5+ / 8+ / 10+"}</span>
          <span>${isZh ? "回甘：无/弱/中/强" : "Aftertaste: None–Strong"}</span>
        </div>
      `;
      phoneBody.querySelectorAll("[data-gb-prof]").forEach((b) =>
        b.addEventListener("click", () => {
          gbProfileKey = b.dataset.gbProf;
          gbState.shape.mods = [];
          gbState.aroma.mods = [];
          gbState.taste.mods = [];
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-acc-key]").forEach((b) =>
        b.addEventListener("click", () => {
          gbOpenFactor = gbOpenFactor === b.dataset.accKey ? "" : b.dataset.accKey;
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-tier]").forEach((b) =>
        b.addEventListener("click", () => {
          const st = gbState[b.dataset.fk];
          st.tier = b.dataset.tier;
          st.base = { A: 92, B: 84, C: 74, D: 64 }[b.dataset.tier];
          st.offset = 0;
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-mod]").forEach((b) =>
        b.addEventListener("click", () => {
          const st = gbState[b.dataset.fk];
          const lbl = b.dataset.mod;
          st.mods = st.mods.includes(lbl) ? st.mods.filter((x) => x !== lbl) : [...st.mods, lbl];
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-step]").forEach((b) =>
        b.addEventListener("click", () => {
          const st = gbState[b.dataset.fk];
          st.offset += Number(b.dataset.step);
          renderPhoneScreen();
        })
      );
      return;
    }

    if (activeScreen === "wheel") {
      const fam = WHEEL_FAMILIES.find((w) => w.id === activeWheelId) || WHEEL_FAMILIES[0];
      const tags = isZh ? fam.tagsZh : fam.tagsEn;
      const cx = 100;
      const cy = 100;
      const r = 82;
      const sectorPaths = WHEEL_FAMILIES.map((w, i) => {
        const a0 = ((i * 45 - 90) * Math.PI) / 180;
        const a1 = (((i + 1) * 45 - 90) * Math.PI) / 180;
        const x0 = (cx + r * Math.cos(a0)).toFixed(1);
        const y0 = (cy + r * Math.sin(a0)).toFixed(1);
        const x1 = (cx + r * Math.cos(a1)).toFixed(1);
        const y1 = (cy + r * Math.sin(a1)).toFixed(1);
        const isAct = w.id === activeWheelId;
        return `<path class="wheel-sector ${isAct ? "active" : ""}" data-wheel-id="${w.id}" d="M${cx} ${cy} L${x0} ${y0} A${r} ${r} 0 0 1 ${x1} ${y1} Z" fill="${w.color}" fill-opacity="${isAct ? "0.96" : "0.68"}" stroke="var(--bg)" stroke-width="2" />`;
      }).join("");

      phoneBody.innerHTML = `
        <div class="app-topbar">
          <span class="app-title">${isZh ? "8 扇区交互风味轮" : "8-Sector Flavor Wheel"}</span>
          <span class="mini-chip mono">${selectedFlavors.length} ${isZh ? "已选" : "picked"}</span>
        </div>
        <div class="wheel-wrap">
          <svg class="wheel-svg" viewBox="0 0 200 200">
            ${sectorPaths}
            <circle cx="100" cy="100" r="28" fill="var(--card-solid)" stroke="var(--glass-border)" />
            <text x="100" y="104" text-anchor="middle" font-size="12" font-weight="700" fill="${fam.text}">${isZh ? fam.nameZh : fam.nameEn}</text>
          </svg>
          <div class="app-pill-row" style="justify-content:center">
            ${tags.map((tag) => {
              const sel = selectedFlavors.includes(tag);
              return `<button type="button" class="app-pill ${sel ? "active" : ""}" data-wheel-tag="${tag}">${tag}</button>`;
            }).join("")}
          </div>
          <div class="notes-box">
            <div style="font-weight:700;color:var(--primary);margin-bottom:3px">${isZh ? "品饮短评（点上方词条快速选入）" : "Tasting Note (click tags to add)"}</div>
            <div>${phoneNotes || (isZh ? "暂无已选风味" : "No notes yet")}</div>
          </div>
        </div>
      `;
      phoneBody.querySelectorAll("[data-wheel-id]").forEach((p) =>
        p.addEventListener("click", () => {
          activeWheelId = p.dataset.wheelId;
          renderPhoneScreen();
        })
      );
      phoneBody.querySelectorAll("[data-wheel-tag]").forEach((b) =>
        b.addEventListener("click", () => {
          const tg = b.dataset.wheelTag;
          selectedFlavors = selectedFlavors.includes(tg) ? selectedFlavors.filter((x) => x !== tg) : [...selectedFlavors, tg];
          phoneNotes = selectedFlavors.join("、");
          renderPhoneScreen();
        })
      );
      return;
    }

    if (activeScreen === "codex") {
      phoneBody.innerHTML = `
        <div class="app-topbar">
          <span class="app-title">${isZh ? "茶谱 · 4 段百科" : "4-Tab Tea Codex"}</span>
          <span class="gb-badge mono">${isZh ? "16 祛魅 · 32 国标" : "16 Myths · 32 GB"}</span>
        </div>
        <div class="app-pill-row">
          <button type="button" class="app-pill ${codexPhoneTab === "myths" ? "active" : ""}" data-ctab="myths">${isZh ? "茶学祛魅 (16)" : "Myth Checks"}</button>
          <button type="button" class="app-pill ${codexPhoneTab === "gb" ? "active" : ""}" data-ctab="gb">${isZh ? "国标速查 (32)" : "GB Standards"}</button>
        </div>
        ${codexPhoneTab === "myths" ? MYTHS_DATA.slice(0, 3).map((m) => `
          <div class="acc-item open" style="padding:9px 11px">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px">
              <span class="verdict-pill ${m.v}">${isZh ? m.labelZh : m.labelEn}</span>
              <span class="mono" style="font-size:0.68rem;color:var(--text-muted)">tea-culture</span>
            </div>
            <div style="font-weight:700;font-size:0.8rem;margin-bottom:3px">${isZh ? m.claimZh : m.claimEn}</div>
            <div style="font-size:0.72rem;color:var(--text-secondary)">${isZh ? m.sumZh : m.sumEn}</div>
          </div>
        `).join("") : `
          <div class="acc-item open" style="padding:10px">
            <div style="font-weight:700;font-size:0.82rem;color:var(--primary)">GB/T 18745-2026 · 武夷岩茶</div>
            <div style="font-size:0.72rem;color:var(--text-secondary);margin-top:4px">${isZh ? "外形肥壮紧结呈蛙皮状砂绿；香气馥郁岩韵显；汤橙黄清澈；滋味醇厚回甘。" : "Sturdy twisted leaves; orchid-rock aroma; bright amber liquor; rich lingering sweetness."}</div>
          </div>
          <div class="acc-item open" style="padding:10px">
            <div style="font-weight:700;font-size:0.82rem;color:var(--primary)">GB/T 18650-2008 · 龙井茶</div>
            <div style="font-size:0.72rem;color:var(--text-secondary);margin-top:4px">${isZh ? "扁平光润挺直尖削；清香持久；鲜醇甘爽；汤嫩绿明亮清澈。" : "Flat, smooth, needle-tipped; crisp chestnut-floral aroma; sweet fresh broth."}</div>
          </div>
          <div class="acc-item open" style="padding:10px">
            <div style="font-weight:700;font-size:0.82rem;color:var(--primary)">GB/T 30375-2026 · 茶叶贮存</div>
            <div style="font-size:0.72rem;color:var(--text-secondary);margin-top:4px">${isZh ? "统一相对湿度 < 70%；特种绿茶 < 10℃ 冷藏；白茶/黑茶/紧压茶 < 30℃ 干仓。" : "RH < 70%; specialty greens < 10°C; aged white/dark/compressed teas < 30°C dry storage."}</div>
          </div>
        `}
      `;
      phoneBody.querySelectorAll("[data-ctab]").forEach((b) =>
        b.addEventListener("click", () => {
          codexPhoneTab = b.dataset.ctab;
          renderPhoneScreen();
        })
      );
      return;
    }

    // AI Screen
    const sample = AI_SAMPLES[aiSampleKey];
    phoneBody.innerHTML = `
      <div class="app-topbar">
        <span class="app-title">✦ ${isZh ? "快速识茶 · 阅后即焚" : "Quick Identify · Ephemeral"}</span>
        <span class="mini-chip">${isZh ? "桌面长按直达" : "Shortcut"}</span>
      </div>
      <div class="app-pill-row">
        <button type="button" class="app-pill ${aiSampleKey === "oolong" ? "active" : ""}" data-ais="oolong">${isZh ? "示例：干茶照片" : "Sample: Dry Leaf"}</button>
        <button type="button" class="app-pill ${aiSampleKey === "puerh" ? "active" : ""}" data-ais="puerh">${isZh ? "示例：茶饼棉纸" : "Sample: Tea Cake"}</button>
      </div>
      <div class="acc-item open" style="padding:11px">
        <div style="font-weight:800;font-size:0.9rem">${isZh ? sample.nameZh : sample.nameEn}</div>
        <div style="font-size:0.7rem;color:var(--text-muted);margin:2px 0 7px">${isZh ? sample.srcZh : sample.srcEn}</div>
        <div class="notes-box" style="margin-bottom:7px;background:var(--primary-tint);color:var(--primary);border:none">
          <strong>${isZh ? "推荐冲泡：" : "Brew Guide: "}</strong>${isZh ? sample.brewZh : sample.brewEn}
        </div>
        <div style="font-size:0.72rem;color:var(--text-secondary)">${isZh ? sample.codexZh : sample.codexEn}</div>
      </div>
      <div class="acc-item open" style="padding:10px">
        <button type="button" class="tier-btn active" id="sim-ai-ask">
          <span>✦ ${isZh ? sample.qa.q1Zh : sample.qa.q1En}</span>
          <span>${aiAsked ? "✓" : "→"}</span>
        </button>
        ${aiAsked ? `<div style="margin-top:6px;font-size:0.73rem;color:var(--text-secondary)">${isZh ? sample.qa.a1Zh : sample.qa.a1En}</div>` : ""}
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:auto">
        <button type="button" class="app-pill" style="padding:8px" data-ai-save="wish">${isZh ? "收入种草" : "Save Wishlist"}</button>
        <button type="button" class="app-pill active" style="padding:8px" data-ai-save="drink">${isZh ? "收入茶柜（在喝）" : "Add to Cabinet"}</button>
      </div>
      ${aiSavedToast ? `<div style="text-align:center;font-size:0.72rem;color:var(--primary);font-weight:700">${aiSavedToast}</div>` : ""}
    `;
    phoneBody.querySelectorAll("[data-ais]").forEach((b) =>
      b.addEventListener("click", () => {
        aiSampleKey = b.dataset.ais;
        aiAsked = false;
        aiSavedToast = "";
        renderPhoneScreen();
      })
    );
    document.getElementById("sim-ai-ask")?.addEventListener("click", () => {
      aiAsked = true;
      renderPhoneScreen();
    });
    phoneBody.querySelectorAll("[data-ai-save]").forEach((b) =>
      b.addEventListener("click", () => {
        aiSavedToast = b.dataset.aiSave === "wish"
          ? (isZh ? "✓ 已携带识别字段与压缩照片预填至「种草」" : "✓ Prefilled into Wishlist with compressed photo")
          : (isZh ? "✓ 已携带识别字段与压缩照片预填至「茶柜」" : "✓ Prefilled into Cabinet with compressed photo");
        renderPhoneScreen();
      })
    );
  }

  function setScreen(screen) {
    activeScreen = screen;
    phoneNavBtns.forEach((b) => b.classList.toggle("active", b.dataset.screen === screen));
    chapterCards.forEach((c) => c.classList.toggle("active", c.dataset.screen === screen));
    renderPhoneScreen();
  }

  /* =========================================================
     6. Render Tea Science Lab (Oxidation + Ratio + 6 Myths)
     ========================================================= */
  function renderOxidationLab() {
    const isZh = lang === "zh";
    const nodesEl = document.getElementById("ox-nodes");
    const active = OXIDATION_DATA.find((d) => d.id === activeOxId) || OXIDATION_DATA[0];
    if (!nodesEl) return;

    nodesEl.innerHTML = OXIDATION_DATA.map((d) => `
      <button type="button" class="ox-node ${d.id === active.id ? "active" : ""}" data-ox-id="${d.id}">
        <span class="tea-dot" style="background:${d.color}"></span>
        <span>${isZh ? d.nameZh : d.nameEn}</span>
      </button>
    `).join("");

    document.getElementById("ox-badge").textContent = isZh ? active.oxZh : active.oxEn;
    document.getElementById("ox-name").textContent = isZh ? active.nameZh : active.nameEn;
    document.getElementById("ox-sub").textContent = isZh ? active.subZh : active.subEn;
    document.getElementById("ox-insight").textContent = isZh ? active.insightZh : active.insightEn;
    document.getElementById("ox-meta").textContent = isZh ? active.metaZh : active.metaEn;

    const chain = isZh ? active.chainZh : active.chainEn;
    document.getElementById("ox-chain").innerHTML = chain
      .map((step, idx) => `${idx ? "<span>→</span>" : ""}<span class="chain-step ${idx === active.pivot ? "pivot" : ""}">${step}</span>`)
      .join("");

    nodesEl.querySelectorAll("[data-ox-id]").forEach((b) =>
      b.addEventListener("click", () => {
        activeOxId = b.dataset.oxId;
        renderOxidationLab();
      })
    );
  }

  function renderRatioSlider() {
    const slider = document.getElementById("ratio-slider");
    if (!slider) return;
    const isZh = lang === "zh";
    const val = parseFloat(slider.value);
    const band = RATIO_BANDS.find((b) => val <= b.max) || RATIO_BANDS[RATIO_BANDS.length - 1];
    document.getElementById("ratio-val").textContent = val.toFixed(1);
    document.getElementById("ratio-band-title").textContent = isZh ? band.titleZh : band.titleEn;
    document.getElementById("ratio-taste").textContent = isZh ? band.tasteZh : band.tasteEn;
    document.getElementById("ratio-fit").textContent = isZh ? band.fitZh : band.fitEn;
    document.getElementById("ratio-why").textContent = isZh ? band.whyZh : band.whyEn;
  }

  function renderMythsGrid() {
    const grid = document.getElementById("myths-grid");
    if (!grid) return;
    const isZh = lang === "zh";
    grid.innerHTML = MYTHS_DATA.map((m, idx) => `
      <article class="myth-card glass-panel reveal in" data-myth-idx="${idx}">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span class="verdict-pill ${m.v}">${isZh ? m.labelZh : m.labelEn}</span>
          <span style="font-size:0.76rem;color:var(--text-muted)">${isZh ? "点击查看依据 ▾" : "Tap to inspect ▾"}</span>
        </div>
        <h3 style="margin:2px 0 0;font-size:1.02rem">${isZh ? m.claimZh : m.claimEn}</h3>
        <div class="myth-detail">
          <p style="margin:0 0 8px">${isZh ? m.sumZh : m.sumEn}</p>
          <div style="padding:8px 10px;border-radius:8px;background:var(--primary-tint);color:var(--primary);font-weight:600">
            ${isZh ? m.betterZh : m.betterEn}
          </div>
        </div>
      </article>
    `).join("");

    grid.querySelectorAll(".myth-card").forEach((card) =>
      card.addEventListener("click", () => card.classList.toggle("open"))
    );
  }

  /* =========================================================
     7. Theme, I18N, Scroll Rail, Reveal & Release Hydration
     ========================================================= */
  function applyTheme(next) {
    theme = next;
    document.documentElement.setAttribute("data-theme", next);
    localStorage.setItem("teago_theme", next);
    const btn = document.getElementById("theme-toggle");
    if (btn) btn.textContent = next === "dark" ? "☀️" : "🌙";
  }

  function applyLang(next) {
    lang = next;
    localStorage.setItem("teago_lang", next);
    document.documentElement.lang = next === "zh" ? "zh-CN" : "en";
    const dict = I18N[next] || I18N.zh;
    document.title = dict.page_title;
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const k = el.getAttribute("data-i18n");
      if (!k || !(k in dict)) return;
      if (k === "hero_title" || k === "sci_attr") {
        el.innerHTML = dict[k];
      } else {
        el.textContent = dict[k];
      }
    });
    const langBtn = document.getElementById("lang-toggle");
    if (langBtn) langBtn.textContent = next === "zh" ? "EN" : "中文";
    renderPhoneScreen();
    renderOxidationLab();
    renderRatioSlider();
    renderMythsGrid();
  }

  async function hydrateLatestRelease() {
    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!resp.ok) return;
      const data = await resp.json();
      const tag = data.tag_name || "v1.0.3";
      const pubDate = (data.published_at || "").slice(0, 10) || "Latest";
      const apkAsset = Array.isArray(data.assets)
        ? data.assets.find((a) => typeof a.name === "string" && a.name.endsWith(".apk"))
        : null;

      document.getElementById("nav-version-pill").textContent = tag;
      document.getElementById("hero-release-badge").textContent = tag;
      document.getElementById("dl-version").textContent = tag;
      document.getElementById("dl-date").textContent = pubDate;
      if (data.html_url) document.getElementById("dl-notes-btn").href = data.html_url;

      if (apkAsset) {
        const sizeMb = `${(apkAsset.size / (1024 * 1024)).toFixed(2)} MB`;
        document.getElementById("dl-size").textContent = sizeMb;
        document.getElementById("hero-release-badge").textContent = `${tag} · ${sizeMb}`;
        if (apkAsset.browser_download_url) {
          document.getElementById("hero-download-btn").href = apkAsset.browser_download_url;
          document.getElementById("dl-apk-btn").href = apkAsset.browser_download_url;
        }
        document.getElementById("dl-asset-name").textContent = `Asset: ${apkAsset.name} (${sizeMb})`;
      }
    } catch {
      // Graceful fallback to static Releases link
    }
  }

  function initScrollAndAnimations() {
    const railBar = document.querySelector(".spectrum-rail > i");
    if (railBar) {
      let ticking = false;
      const draw = () => {
        const h = document.documentElement.scrollHeight - window.innerHeight;
        railBar.style.width = `${h > 0 ? Math.min(1, window.scrollY / h) * 100 : 0}%`;
        ticking = false;
      };
      window.addEventListener("scroll", () => {
        if (!ticking) {
          ticking = true;
          requestAnimationFrame(draw);
        }
      }, { passive: true });
      draw();
    }

    const reveals = Array.from(document.querySelectorAll(".reveal"));
    if ("IntersectionObserver" in window && !window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      document.documentElement.classList.add("has-anim");
      const io = new IntersectionObserver((entries) => {
        entries.forEach((en) => {
          if (en.isIntersecting) {
            en.target.classList.add("in");
            io.unobserve(en.target);
          }
        });
      }, { threshold: 0.08, rootMargin: "0px 0px -6% 0px" });
      reveals.forEach((el) => io.observe(el));
      setTimeout(() => reveals.forEach((el) => el.classList.add("in")), 2600);
    } else {
      reveals.forEach((el) => el.classList.add("in"));
    }

    if ("IntersectionObserver" in window) {
      const stageIo = new IntersectionObserver((entries) => {
        entries.forEach((en) => {
          if (en.isIntersecting && en.target.dataset.screen) {
            setScreen(en.target.dataset.screen);
          }
        });
      }, { rootMargin: "-38% 0px -45% 0px", threshold: 0.1 });
      chapterCards.forEach((card) => stageIo.observe(card));
    }
  }

  document.getElementById("lang-toggle")?.addEventListener("click", () => applyLang(lang === "zh" ? "en" : "zh"));
  document.getElementById("theme-toggle")?.addEventListener("click", () => applyTheme(theme === "dark" ? "light" : "dark"));
  document.getElementById("ratio-slider")?.addEventListener("input", renderRatioSlider);

  phoneNavBtns.forEach((b) => b.addEventListener("click", () => setScreen(b.dataset.screen)));
  chapterCards.forEach((c) => c.addEventListener("click", () => setScreen(c.dataset.screen)));

  applyTheme(theme);
  applyLang(lang);
  initScrollAndAnimations();
  hydrateLatestRelease();
})();
