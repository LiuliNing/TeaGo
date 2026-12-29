(() => {
  const REPO = "LiuliNing/TeaGo";

  /* =========================================================
     1. Interactive Phone Simulator & Tea Mood Data
     ========================================================= */
  const TEA_MOODS = {
    green: { color: "#3B7A57", a1: "rgba(59, 122, 87, 0.38)", a2: "rgba(130, 178, 126, 0.26)", a3: "rgba(78, 154, 120, 0.26)", spot: "rgba(59, 122, 87, 0.12)" },
    white: { color: "#6A7B76", a1: "rgba(126, 148, 138, 0.36)", a2: "rgba(218, 206, 174, 0.28)", a3: "rgba(155, 174, 166, 0.25)", spot: "rgba(106, 123, 118, 0.12)" },
    yellow: { color: "#B5892A", a1: "rgba(202, 154, 52, 0.34)", a2: "rgba(222, 186, 102, 0.26)", a3: "rgba(181, 137, 42, 0.22)", spot: "rgba(181, 137, 42, 0.13)" },
    oolong: { color: "#B85D2A", a1: "rgba(196, 106, 52, 0.36)", a2: "rgba(214, 152, 74, 0.26)", a3: "rgba(184, 93, 42, 0.24)", spot: "rgba(184, 93, 42, 0.13)" },
    black: { color: "#9E342D", a1: "rgba(176, 62, 52, 0.34)", a2: "rgba(212, 122, 68, 0.26)", a3: "rgba(158, 52, 45, 0.22)", spot: "rgba(158, 52, 45, 0.13)" },
    dark: { color: "#5C4338", a1: "rgba(116, 82, 64, 0.36)", a2: "rgba(168, 120, 74, 0.26)", a3: "rgba(92, 67, 56, 0.24)", spot: "rgba(92, 67, 56, 0.13)" },
  };

  const DEMO_TEAS = [
    {
      id: "t1",
      nameZh: "老枞水仙（武夷岩茶）",
      nameEn: "Wuyi Old-Bush Shuixian",
      catZh: "乌龙",
      catEn: "Oolong",
      catColor: "#B85D2A",
      catBg: "#FAECE4",
      statusZh: "在喝",
      statusEn: "Drinking",
      metaZh: "福建·武夷山 · 2026",
      metaEn: "Wuyi · 2026",
      priceZh: "¥0.40/g·¥200/斤",
      priceEn: "¥0.40/g · ¥200/500g",
      scoreZh: "待评",
      scoreEn: "Pending",
      scored: false,
      pref: 1,
      quadFull: null,
      pkgThumb: "assets/demos/shuixian-pkg.jpg?v=2",
    },
    {
      id: "t2",
      nameZh: "奇兰（手工岩茶）",
      nameEn: "Qilan Rock Oolong",
      catZh: "乌龙",
      catEn: "Oolong",
      catColor: "#B85D2A",
      catBg: "#FAECE4",
      statusZh: "在喝",
      statusEn: "Drinking",
      metaZh: "福建南靖 · 2026",
      metaEn: "Nanjing · 2026",
      priceZh: "单价 —",
      priceEn: "Price —",
      scoreZh: "国标 85.2",
      scoreEn: "GB 85.2",
      scored: true,
      pref: 0,
      quadFull: "assets/demos/qilan-quad.jpg?v=2",
      pkgThumb: null,
    },
    {
      id: "t3",
      nameZh: "昔归古树 普洱茶（熟茶）",
      nameEn: "Xigui Old-Tree Ripe Pu-erh",
      catZh: "黑茶",
      catEn: "Dark",
      catColor: "#5C4338",
      catBg: "#F1EBE8",
      statusZh: "在喝",
      statusEn: "Drinking",
      metaZh: "云南临沧 · 2018 · GB/T 22111",
      metaEn: "Lincang · 2018 · GB/T 22111",
      priceZh: "¥0.67/g·¥336/斤",
      priceEn: "¥0.67/g · ¥336/500g",
      scoreZh: "国标 98.8",
      scoreEn: "GB 98.8",
      scored: true,
      pref: 0,
      quadFull: "assets/demos/xigui-quad.jpg?v=2",
      pkgThumb: null,
    },
  ];

  const GB_PROFILES = {
    COMPRESSED: {
      labelZh: "紧压茶 (20/10/30/35/5)",
      labelEn: "Compressed (20/10/30/35/5)",
      weights: { shape: 20, liquor: 10, aroma: 30, taste: 35, leaf: 5 },
      factors: [
        { key: "shape", nameZh: "外形", nameEn: "Shape", w: 20, pos: [{ l: "端正紧实", d: 3 }, { l: "条索清晰", d: 2 }], neg: [{ l: "略松散", d: -3 }] },
        { key: "aroma", nameZh: "香气", nameEn: "Aroma", w: 30, pos: [{ l: "陈香/山野花蜜显", d: 3 }, { l: "挂杯留香", d: 2 }], neg: [{ l: "轻堆味", d: -3 }, { l: "微闷", d: -4 }] },
        { key: "taste", nameZh: "滋味", nameEn: "Taste", w: 35, pos: [{ l: "绸滑米汤感", d: 3 }, { l: "回甘持久", d: 3 }], neg: [{ l: "微水味", d: -3 }] },
      ],
    },
    OOLONG: {
      labelZh: "乌龙茶 (20/5/30/35/10)",
      labelEn: "Oolong (20/5/30/35/10)",
      weights: { shape: 20, liquor: 5, aroma: 30, taste: 35, leaf: 10 },
      factors: [
        { key: "shape", nameZh: "外形", nameEn: "Shape", w: 20, pos: [{ l: "砂绿油润", d: 3 }, { l: "紧结重实", d: 3 }], neg: [{ l: "黄片偏多", d: -3 }] },
        { key: "aroma", nameZh: "香气", nameEn: "Aroma", w: 30, pos: [{ l: "兰花/果香高扬", d: 3 }, { l: "岩韵显", d: 3 }], neg: [{ l: "微火燥", d: -3 }] },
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

  // App-accurate 8 pastel flavor families (5 terms per family so Hero cloud stays balanced)
  const WHEEL_FAMILIES = [
    { id: "floral", nameZh: "花香", nameEn: "Floral", fill: "#F5DDE3", activeStroke: "#9E4863", dot: "#D67B95", text: "#7E3249", tagsZh: ["兰花香", "栀子花", "桂花香", "蜜兰香", "茉莉香"], tagsEn: ["Orchid", "Gardenia", "Osmanthus", "Honey Orchid", "Jasmine"] },
    { id: "fruity", nameZh: "果香", nameEn: "Fruity", fill: "#FAE6D4", activeStroke: "#B06127", dot: "#E08E50", text: "#8A4A1B", tagsZh: ["蜜桃香", "柑橘皮", "荔枝甜", "熟果香", "梅子酸"], tagsEn: ["Peach", "Citrus", "Lychee", "Ripe Fruit", "Plum"] },
    { id: "sweet", nameZh: "甜香", nameEn: "Sweet", fill: "#FBF1D4", activeStroke: "#A1791B", dot: "#D4A642", text: "#7D5D12", tagsZh: ["冰糖甜", "蜂蜜韵", "焦糖香", "枣甜香", "蔗糖香"], tagsEn: ["Rock Sugar", "Honey", "Caramel", "Jujube", "Cane"] },
    { id: "fresh", nameZh: "清鲜", nameEn: "Fresh", fill: "#E1F0E5", activeStroke: "#387851", dot: "#5DA679", text: "#2A5E3E", tagsZh: ["豆香", "嫩栗香", "清冽鲜", "竹叶青", "高汤感"], tagsEn: ["Soy Bean", "Chestnut", "Crisp Umami", "Bamboo", "Brothy"] },
    { id: "roast", nameZh: "焙木", nameEn: "Roast", fill: "#EFE6DE", activeStroke: "#80533C", dot: "#AD7C60", text: "#633F2C", tagsZh: ["老枞苔藓", "炭火香", "米糕香", "雪松木", "桂皮香"], tagsEn: ["Mossy Wood", "Charcoal", "Toasted Rice", "Cedar", "Cinnamon"] },
    { id: "aged", nameZh: "陈药", nameEn: "Aged", fill: "#EAE6F3", activeStroke: "#61518A", dot: "#907EC2", text: "#4B3D6E", tagsZh: ["净仓陈香", "荷叶香", "药香", "参香", "樟木香"], tagsEn: ["Clean Aged", "Lotus Leaf", "Herbal", "Ginseng", "Camphor"] },
    { id: "mouth", nameZh: "汤感", nameEn: "Broth", fill: "#E2EFE8", activeStroke: "#2E6B59", dot: "#529B86", text: "#235446", tagsZh: ["稠滑米汤", "清凉喉韵", "生津快", "胶质感", "回甘强"], tagsEn: ["Silky Broth", "Cooling Throat", "Juicy", "Thick", "Sweet Finish"] },
    { id: "defect", nameZh: "弊病", nameEn: "Flaws", fill: "#F5E2E2", activeStroke: "#A34545", dot: "#CF6B6B", text: "#853434", tagsZh: ["青臭味", "闷酸味", "轻仓味", "烟焦味", "水闷气"], tagsEn: ["Grassy", "Sour", "Musty", "Scorched", "Stewed"] },
  ];

  const CODEX_ENTRIES = [
    { nameZh: "西湖龙井", nameEn: "West Lake Longjing", subZh: "炒青绿茶", subEn: "Pan-Fired Green", originZh: "浙江省杭州市西湖景区内，尤以狮、云、龙、虎、梅为核心产区", originEn: "West Lake Scenic Area, Hangzhou, Zhejiang", brewZh: "85℃ · 第一泡1分钟", brewEn: "85°C · 1st steep 1m", img: "assets/demos/codex-longjing.jpg" },
    { nameZh: "碧螺春", nameEn: "Dongting Biluochun", subZh: "炒青绿茶", subEn: "Pan-Fired Green", originZh: "江苏省苏州市吴中区太湖之中的洞庭山", originEn: "Dongting Mountain, Suzhou, Jiangsu", brewZh: "80℃ · 第一泡20秒", brewEn: "80°C · 1st steep 20s", img: "assets/demos/codex-biluochun.jpg" },
    { nameZh: "六安瓜片", nameEn: "Lu'an Guapian", subZh: "烘青绿茶", subEn: "Baked Green", originZh: "安徽省六安市金寨县齐山村一带", originEn: "Jinzhai County, Lu'an, Anhui", brewZh: "85℃ · 第一泡40秒", brewEn: "85°C · 1st steep 40s", img: "assets/demos/codex-guapian.jpg" },
  ];

  const OXIDATION_DATA = [
    { id: "green", pct: 5, color: "#3B7A57", nameZh: "绿茶", nameEn: "Green", oxZh: "≈ 0% · 杀青在最前", oxEn: "≈ 0% · Fixation First", subZh: "高温瞬间灭活多酚氧化酶，保留最多鲜味氨基酸与儿茶素。", subEn: "High heat denatures polyphenol oxidase immediately, preserving amino acids & catechins.", chainZh: ["鲜叶", "摊放", "杀青", "揉捻", "干燥"], chainEn: ["Fresh Leaf", "Withering", "Fixation", "Rolling", "Drying"], pivot: 2, insightZh: "关键：180–260℃ 锅温或蒸汽几十秒定格氧化；此后不再依赖酶促变化。", insightEn: "Key: 180–260°C pan/steam stops enzymatic oxidation within seconds.", metaZh: "代表：西湖龙井 · 碧螺春 · 玉露 ｜ 宜冷藏 6 个月内鲜饮", metaEn: "Examples: Longjing, Biluochun, Gyokuro · Best chilled within 6 months" },
    { id: "white", pct: 18, color: "#6A7B76", nameZh: "白茶", nameEn: "White", oxZh: "约 5–15% · 轻氧化", oxEn: "5–15% · Light Oxidation", subZh: "不杀青、不揉捻，靠温湿度控制缓慢萎凋，黄酮含量高。", subEn: "No fixation or rolling—gentle long withering lets enzymes work slowly.", chainZh: ["鲜叶", "长时萎凋", "干燥"], chainEn: ["Fresh Leaf", "Long Withering", "Drying"], pivot: 1, insightZh: "关键：工序最少却最考究摊晾温湿度，以时间换取清甜毫香。", insightEn: "Key: Minimal processing relying strictly on airflow, temperature, and humidity.", metaZh: "代表：白毫银针 · 白牡丹 · 寿眉 ｜ 干仓可陈化转枣药香", metaEn: "Examples: Silver Needle, White Peony, Shoumei · Ages cleanly when dry" },
    { id: "yellow", pct: 34, color: "#B5892A", nameZh: "黄茶", nameEn: "Yellow", oxZh: "约 10–20% · 闷黄", oxEn: "10–20% · Smothering", subZh: "杀青后再湿热闷黄，靠非酶促氧化消解青涩转为甜香。", subEn: "After fixation, warm-humid smothering drives non-enzymatic mellowing.", chainZh: ["鲜叶", "杀青", "闷黄", "揉捻", "干燥"], chainEn: ["Fresh Leaf", "Fixation", "Yellowing", "Rolling", "Drying"], pivot: 2, insightZh: "关键：酶已灭活，闷黄数小时至数日赋予栗香与温润甘甜。", insightEn: "Key: Enzymes are already inactive; moist heat softens astringency into sweet warmth.", metaZh: "代表：君山银针 · 蒙顶黄芽 · 霍山黄芽", metaEn: "Examples: Junshan Silver Needle, Mengding Huangya" },
    { id: "oolong", pct: 56, color: "#B85D2A", nameZh: "乌龙茶", nameEn: "Oolong", oxZh: "约 15–70% · 部分氧化", oxEn: "15–70% · Partial Oxidation", subZh: "摇青破损叶缘形成「绿叶红镶边」，随后杀青定格花果香。", subEn: "Bruising leaf edges creates an oxidation gradient before fixation locks in florals.", chainZh: ["鲜叶", "萎凋", "做青(摇青)", "杀青", "揉捻", "焙火"], chainEn: ["Fresh Leaf", "Withering", "Bruising", "Fixation", "Rolling", "Roasting"], pivot: 2, insightZh: "关键：唯一在同一片叶子内部制造氧化梯度的工艺，激发百种芳香物质。", insightEn: "Key: The only craft building an oxidation gradient within a single leaf.", metaZh: "代表：武夷岩茶 · 铁观音 · 凤凰单丛 · 东方美人", metaEn: "Examples: Wuyi Rock Tea, Tieguanyin, Dancong, Oriental Beauty" },
    { id: "black", pct: 80, color: "#9E342D", nameZh: "红茶", nameEn: "Black", oxZh: "约 80–95% · 酶促氧化", oxEn: "80–95% · Full Oxidation", subZh: "全程不杀青，揉捻破碎细胞让多酚充分氧化成茶黄素与茶红素。", subEn: "No fixation; rolling ruptures cells for full enzymatic oxidation—no microbes involved.", chainZh: ["鲜叶", "萎凋", "揉捻", "发酵(酶促氧化)", "干燥"], chainEn: ["Fresh Leaf", "Withering", "Rolling", "Oxidation", "Drying"], pivot: 3, insightZh: "关键：中文称「发酵」实为英文译误，全程靠茶叶自身氧化酶而非微生物。", insightEn: "Key: Called 'fermentation' in translation, it is purely enzymatic oxidation.", metaZh: "代表：正山小种 · 祁门工夫 · 滇红 · 大吉岭", metaEn: "Examples: Lapsang Souchong, Keemun, Dianhong, Darjeeling" },
    { id: "dark", pct: 95, color: "#5C4338", nameZh: "黑茶", nameEn: "Dark", oxZh: "微生物发酵维度", oxEn: "Microbial Fermentation", subZh: "杀青先杀死氧化酶，再通过温湿渥堆引入黑曲霉等微生物转化。", subEn: "Fixation kills leaf enzymes first; external microbes drive post-fermentation.", chainZh: ["鲜叶", "杀青", "揉捻", "渥堆(微生物)", "干燥/压制"], chainEn: ["Fresh Leaf", "Fixation", "Rolling", "Piling (Microbes)", "Pressing"], pivot: 3, insightZh: "关键：六大茶类中唯一真正的微生物发酵茶，不在同一条氧化度坐标上。", insightEn: "Key: The only true microbially fermented category among the six teas.", metaZh: "代表：普洱熟茶 · 安化茯砖 · 广西六堡茶", metaEn: "Examples: Ripe Pu-erh, Fu Brick, Liu Bao" },
  ];

  const RATIO_BANDS = [
    { max: 6, color: "#2F664E", titleZh: "极低酚氨比 (< 6.0)", titleEn: "Ultra-Low Ratio (< 6.0)", tasteZh: "极鲜甜、近乎无涩，汤如高汤般绵润。", tasteEn: "Intense umami sweetness with virtually zero astringency.", fitZh: "适制：覆下抹茶（玉露）、安吉白茶", fitEn: "Ideal for: Shaded Gyokuro/Matcha, Anji White Tea", whyZh: "茶氨酸占绝对优势，苦涩多酚极少，忌高温久闷。", whyEn: "L-theanine dominates over polyphenols; avoid boiling water." },
    { max: 10, color: "#4E8A68", titleZh: "低至中酚氨比 (6.0–10.0)", titleEn: "Low–Mid Ratio (6.0–10.0)", tasteZh: "鲜爽为骨、微涩为衣，收口清冽回甜。", tasteEn: "Crisp freshness backed by gentle structure and clean finish.", fitZh: "适制：明前龙井、碧螺春、芽型白茶/黄茶", fitEn: "Ideal for: Early-spring Longjing, Biluochun, Silver Needle", whyZh: "典型江南早春区间，氨基储备足且骨感平衡。", whyEn: "Classic spring harvest balance between umami and body." },
    { max: 14, color: "#B5892A", titleZh: "均衡酚氨比 (10.0–14.0)", titleEn: "Balanced Ratio (10.0–14.0)", tasteZh: "醇和平衡、兼有厚度与清甜，冲泡容错率高。", tasteEn: "Round, balanced, forgiving across brewing styles.", fitZh: "适制：清香乌龙、白牡丹、夏秋优质绿茶", fitEn: "Ideal for: Light Oolong, White Peony, mid-season greens", whyZh: "氮代谢与碳代谢势均力敌，适合萎凋做青生香。", whyEn: "Balanced carbon-nitrogen metabolism supports floral crafting." },
    { max: 19, color: "#B85D2A", titleZh: "较高酚氨比 (14.0–19.0)", titleEn: "High Ratio (14.0–19.0)", tasteZh: "浓强有劲、收敛感显，涩后生津落差大。", tasteEn: "Bold structure with strong briskness and rebounding sweetness.", fitZh: "适制：焙火岩茶、工夫红茶、云南晒青", fitEn: "Ideal for: Roasted Rock Oolong, Congou Black, Raw Pu-erh", whyZh: "多酚丰沛，做青或酶促氧化后可转化为浓醇茶红素。", whyEn: "Abundant polyphenols convert into rich thearubigins upon oxidation." },
    { max: 99, color: "#7B3A2C", titleZh: "高酚氨比 (> 19.0)", titleEn: "Very High Ratio (> 19.0)", tasteZh: "生饮强涩浓烈；充分氧化或发酵后汤红浓厚重。", tasteEn: "Intensely brisk raw; deep, malty, and full-bodied once oxidized.", fitZh: "适制：云南大叶种红茶（滇红）、熟普", fitEn: "Ideal for: Yunnan Assamica Black (Dianhong), Ripe Pu-erh", whyZh: "大叶种高多酚底盘正是浓强红茶与陈化熟茶的绝佳原料。", whyEn: "High catechin density fuels bold black and fermented dark teas." },
  ];

  const MYTHS_DATA = [
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "红茶是「全发酵茶」", claimEn: "Black tea is 'fully fermented'", sumZh: "红茶核心变化是自身酶促氧化，而不是微生物发酵；六类中只有黑茶（渥堆）是微生物发酵。", sumEn: "Black tea relies on endogenous enzymatic oxidation without microbes; only Dark tea is true microbial fermentation.", betterZh: "更准确：红茶是氧化度最高（80–95%）的酶促氧化茶。", betterEn: "More accurate: Highest enzymatic oxidation (80–95%), not microbial fermentation." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "「洗茶」能洗掉农残和脏东西", claimEn: "A quick rinse washes away pesticides", sumZh: "常见农残多为脂溶性，几秒热水冲不掉；倒掉头泡反而损失溶出最快的鲜味氨基酸。", sumEn: "Common pesticides are fat-soluble and unaffected by a 3-second rinse, which mainly discards umami amino acids.", betterZh: "更准确：绿/白/红茶无需洗；紧压茶与老茶第一泡是「润茶醒茶」。", betterEn: "More accurate: Skip rinsing for green/white/black; compressed & aged teas rinse to awaken leaves." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "白茶「一年茶，三年药，七年宝」", claimEn: "White tea turns into medicine in 3 years", sumZh: "清代前无此古训，系 2010 年前后营销话语；干仓陈放会改变香气风味，但无临床阶梯药效依据。", sumEn: "A modern marketing slogan from ~2010. Dry storage shifts flavor toward jujube/herbal notes, but offers no clinical drug effect.", betterZh: "更准确：陈放改变风味，价值取决于干仓品质与适口度。", betterEn: "More accurate: Aging changes aroma; value depends on clean dry storage and taste." },
    { v: "myth", labelZh: "误解/神话", labelEn: "Myth", claimZh: "隔夜茶有毒、致癌", claimEn: "Overnight tea is toxic & carcinogenic", sumZh: "亚硝酸盐远低于腌菜与安全限值；真正风险是夏季室温放置一夜导致的微生物滋生变质。", sumEn: "Nitrite levels remain far below food limits. The real risk at room temp is bacterial spoilage, not nitrites.", betterZh: "更准确：室温久置防变质建议倒掉，密封冷藏则安全。", betterEn: "More accurate: Spoilage is microbial—discard if left warm, safe when chilled." },
    { v: "half", labelZh: "半真", labelEn: "Partial", claimZh: "「明前茶」一定是最好的茶", claimEn: "Pre-Qingming tea is always the best", sumZh: "仅适用于江南早春绿茶的鲜嫩指标；乌龙需开面叶做青，红茶黑茶更不以清明论优劣。", sumEn: "Only an indicator of delicate umami for Jiangnan green teas; oolong requires mature leaves to build floral aroma.", betterZh: "更准确：明前代表早春绿茶的鲜爽稀缺，并非全茶类通则。", betterEn: "More accurate: Applies to spring green tea freshness, not all tea categories." },
    { v: "half", labelZh: "半真", labelEn: "Partial", claimZh: "紫砂壶越贵越好，且一壶不事二茶", claimEn: "Yixing pots must serve only one tea", sumZh: "双气孔保温与轻微吸附风味是真的，但「透气呼吸」常被夸大；功能性客观审评盖碗更优。", sumEn: "Heat retention and aroma adsorption are real, though 'breathing' is exaggerated; porcelain gaiwan wins for neutral tasting.", betterZh: "更准确：紫砂重泥料安全与工艺，跨香型分壶泡更不易串味。", betterEn: "More accurate: Prioritize clay safety & craft; separate pots mainly prevent aroma crossover." },
  ];

  /* =========================================================
     2. Bilingual Static I18N Dictionary
     ========================================================= */
  const I18N = {
    zh: {
      page_title: "TeaGo — 宣纸青瓷离线评茶、茶谱百科与 AI 识茶手账",
      nav_stage: "交互体验",
      nav_science: "茶学实验室",
      nav_download: "下载安装",
      hero_title: "搜茶、评茶、记茶、<br />装进口袋里的茶学百科",
      hero_lead: "拍一拍 AI 识茶，点一点国标评茶；128 词风味轮与 304 款中国名茶装进口袋。",
      hero_cta_download: "下载 Android APK",
      hero_cta_try: "把玩下方新版 UI 交互屏 ↓",
      hm_atlas: "名茶图鉴",
      hm_wheel: "交互风味轮",
      hm_gb_val: "11 类",
      hm_gb: "国标审评",
      hm_offline: "离线隐私",
      tea_green: "绿茶", tea_white: "白茶", tea_yellow: "黄茶", tea_oolong: "乌龙茶", tea_black: "红茶", tea_dark: "黑茶",
      deck_tea_name: "昔归古树 普洱茶（熟茶）",
      deck_tea_meta: "黑茶 · 云南临沧 · GB/T 22111",
      deck_score: "国标 98.8",
      deck_price_gram: "克价 ¥0.67/g",
      deck_price_jin: "斤价 ¥336/斤",
      deck_rubric_line: "外形 96 · 汤色 100 · 香气 100 · 滋味 100 · 回甘强",
      deck_wheel_title: "128 词双态风味轮",
      deck_wheel_sub: "8 大风味家族直接显词，单击选词、双击自动写入茶评短语。",
      tag_ai: "✦ 联动 AI 识茶风味词 · 一键生成品饮短评",
      stage_kicker: "Interactive Product Tour",
      stage_title: "所见即所得：点一点右侧最新 UI 手机屏",
      stage_sub: "左侧精览 5 大核心模块，右侧手机屏高度还原真实 App 界面，可直接切 Tab 体验。",
      c1_title: "四宫格茶柜与极速搜茶",
      c1_desc: "2×2 实拍拼图配克价/斤价，状态与茶类双层过滤，搜茶记茶一眼定位。",
      c1_t1: "四宫格拼图", c1_t2: "双层过滤", c1_t3: "喜爱度标定",
      c5_title: "拍照 AI 识茶与茶情速查",
      c5_desc: "随手拍茶罐、干茶或茶汤，AI 瞬间识茶给冲泡参数，支持多轮追问并一键入柜。",
      c5_t1: "桌面长按直达", c5_t2: "多轮 AI 问茶", c5_t3: "阅后即焚",
      c2_title: "11 类国标手风琴点选评茶",
      c2_desc: "甲/乙/丙/欠佳 4 档点选加亮点缺陷标签，不用拖滑块即得国标加权分。",
      c2_t1: "手风琴 4 档点选", c2_t2: "±1 微调", c2_t3: "审评倒计时",
      c3_title: "128 词 8 扇区交互风味轮",
      c3_desc: "按 GB/T 14487 划分八大色系，扇区直显风味家族，双击自动写入品饮短评。",
      c3_t1: "8 大风味扇区", c3_t2: "双击填短评",
      c4_title: "4 段茶谱与《中国茶图鉴》",
      c4_desc: "304 款名茶图鉴、67 篇泡茶茶学、16 条祛魅与 32 份国标，全部离线可查。",
      c4_t1: "304 名茶实图", c4_t2: "16 条祛魅", c4_t3: "32 份国标",
      pnav_cab: "茶柜", pnav_ai: "AI识茶", pnav_taste: "评茶", pnav_wheel: "风味轮", pnav_codex: "茶谱",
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
      hero_title: "Search, Taste, Log,<br />A Pocket Encyclopedia of Tea",
      hero_lead: "Snap for AI tea ID, tap for GB scoring — 128 flavors & 304 Chinese teas in your pocket.",
      hero_cta_download: "Download Android APK",
      hero_cta_try: "Try the Live UI Phone Stage ↓",
      hm_atlas: "Tea Varieties",
      hm_wheel: "Flavor Terms",
      hm_gb_val: "11 GB",
      hm_gb: "Scoring Rubrics",
      hm_offline: "Offline First",
      tea_green: "Green", tea_white: "White", tea_yellow: "Yellow", tea_oolong: "Oolong", tea_black: "Black", tea_dark: "Dark",
      deck_tea_name: "Xigui Old-Tree Ripe Pu-erh",
      deck_tea_meta: "Dark Tea · Lincang · GB/T 22111",
      deck_score: "GB 98.8",
      deck_price_gram: "¥0.67/g",
      deck_price_jin: "¥336/500g",
      deck_rubric_line: "Shape 96 · Liquor 100 · Aroma 100 · Taste 100 · Strong Return",
      deck_wheel_title: "128-Term Flavor Wheel",
      deck_wheel_sub: "Hover or tap a sector to inspect its descriptors; double-tap to insert notes.",
      tag_ai: "✦ Linked to AI Tea ID · One-tap tasting notes",
      stage_kicker: "Interactive Product Tour",
      stage_title: "Hands-On Preview: Tap the Live Phone Screen",
      stage_sub: "Browse 5 focused chapters on the left and interact with the real-UI Android simulator on the right.",
      c1_title: "Quad-Photo Cabinet & Instant Search",
      c1_desc: "2×2 real photo collages with per-g & per-500g pricing and dual status/category filters.",
      c1_t1: "Quad Collage", c1_t2: "Dual Filters", c1_t3: "3-Tier Palette",
      c5_title: "Snap for AI Tea ID & Quick Lookup",
      c5_desc: "Photograph canisters, dry leaves, or liquor for instant brew specs, multi-turn Q&A, and one-tap cabinet save.",
      c5_t1: "Launcher Shortcut", c5_t2: "Multi-Turn Q&A", c5_t3: "Ephemeral",
      c2_title: "11-Profile GB/T 23776 Tap-to-Score",
      c2_desc: "Select A/B/C/Below tiers plus highlight/defect tags across 11 official profiles—no sliders required.",
      c2_t1: "4-Tier Accordion", c2_t2: "±1 Fine-Tune", c2_t3: "Steep Timer",
      c3_title: "128-Term 8-Sector Flavor Wheel",
      c3_desc: "Color-coded GB/T 14487 sectors labeled directly on the wheel; double-tap notes into your review.",
      c3_t1: "8 Labeled Sectors", c3_t2: "Double-Tap Fill",
      c4_title: "4-Tab Codex & Chinese Tea Atlas",
      c4_desc: "304 illustrated varieties, 67 brewing guides, 16 myth checks, and 32 national standards offline.",
      c4_t1: "304 Real Photos", c4_t2: "16 Myth Checks", c4_t3: "32 Standards",
      pnav_cab: "Cabinet", pnav_ai: "AI ID", pnav_taste: "Tasting", pnav_wheel: "Wheel", pnav_codex: "Codex",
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
     3. State & DOM References
     ========================================================= */
  let lang = localStorage.getItem("teago_lang") || ((navigator.language || "").toLowerCase().startsWith("zh") ? "zh" : "en");
  let theme = localStorage.getItem("teago_theme") || (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
  let activeScreen = "cabinet";
  let activeMood = "green";

  let heroWheelId = "floral";
  const heroPickedTags = new Set(["兰花香", "Orchid"]);

  let cabQuery = "";
  let cabCatFilter = "ALL";
  let cabStatusFilter = "ALL";

  let aiMode = "identify";
  let aiAsked = false;
  let aiSavedToast = "";

  let gbProfileKey = "COMPRESSED";
  let gbOpenFactor = "aroma";
  const gbState = {
    shape: { tier: "A", base: 92, mods: [], offset: 0 },
    aroma: { tier: "A", base: 92, mods: ["陈香/山野花蜜显"], offset: 0 },
    taste: { tier: "A", base: 92, mods: ["绸滑米汤感"], offset: 0 },
  };
  let prevTotalGb = 92.5;
  let timerSeconds = 180;
  let timerRunning = false;
  let timerIntervalId = null;
  let endScoreSteeps = "5泡+";
  let endScoreReturn = "中";

  let activeWheelId = "floral";
  let selectedFlavors = ["兰花香", "蜜兰香"];
  let wheelQuery = "";

  let codexPhoneTab = "atlas";
  let activeOxId = "oolong";

  const phoneBody = document.getElementById("phone-app-body");
  const phoneNavBtns = Array.from(document.querySelectorAll("#phone-bottom-nav .pnav-btn"));
  const navSlider = document.getElementById("pnav-slider");
  const chapterCards = Array.from(document.querySelectorAll("#chapter-list .chapter-card"));
  const moodButtons = Array.from(document.querySelectorAll(".tea-tag[data-tea-mood]"));
  const prefersReducedMotion = () => window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* =========================================================
     4. Tea Mood Switcher & Interactive Hero Flavor Wheel
     ========================================================= */
  function applyTeaMood(moodKey) {
    const mood = TEA_MOODS[moodKey] || TEA_MOODS.green;
    activeMood = moodKey;
    const rootStyle = document.documentElement.style;
    rootStyle.setProperty("--tea-aura-1", mood.a1);
    rootStyle.setProperty("--tea-aura-2", mood.a2);
    rootStyle.setProperty("--tea-aura-3", mood.a3);
    rootStyle.setProperty("--spotlight-tint", mood.spot);
    rootStyle.setProperty("--tea-active-color", mood.color);
    moodButtons.forEach((btn) => btn.classList.toggle("active", btn.dataset.teaMood === moodKey));
  }

  function buildWheelSvg(activeId, centerSubText, sizeClass) {
    const isZh = lang === "zh";
    const cx = 100;
    const cy = 100;
    const r = 84;
    const activeFam = WHEEL_FAMILIES.find((w) => w.id === activeId) || WHEEL_FAMILIES[0];

    const wedges = WHEEL_FAMILIES.map((w, i) => {
      const a0 = ((i * 45 - 90) * Math.PI) / 180;
      const a1 = (((i + 1) * 45 - 90) * Math.PI) / 180;
      const mid = ((i * 45 + 22.5 - 90) * Math.PI) / 180;
      const isAct = w.id === activeId;
      const pop = isAct ? 6 : 0;
      const dx = (pop * Math.cos(mid)).toFixed(1);
      const dy = (pop * Math.sin(mid)).toFixed(1);
      const x0 = (cx + r * Math.cos(a0)).toFixed(1);
      const y0 = (cy + r * Math.sin(a0)).toFixed(1);
      const x1 = (cx + r * Math.cos(a1)).toFixed(1);
      const y1 = (cy + r * Math.sin(a1)).toFixed(1);
      const lx = (cx + 58 * Math.cos(mid)).toFixed(1);
      const ly = (cy + 58 * Math.sin(mid) + 3.5).toFixed(1);
      const label = isZh ? w.nameZh : w.nameEn;

      return `
        <g class="wheel-sector ${isAct ? "active" : ""}" data-wheel-id="${w.id}" transform="translate(${dx},${dy})">
          <path d="M${cx} ${cy} L${x0} ${y0} A${r} ${r} 0 0 1 ${x1} ${y1} Z"
                fill="${w.fill}" stroke="${isAct ? w.activeStroke : "#FFFFFF"}" stroke-width="${isAct ? "2.2" : "1.5"}" />
          <text x="${lx}" y="${ly}" text-anchor="middle" font-size="${isZh ? "10.5" : "8.5"}" font-weight="${isAct ? "800" : "600"}" fill="${w.text}">${label}</text>
        </g>
      `;
    }).join("");

    return `
      <svg class="${sizeClass}" viewBox="-6 -6 212 212">
        ${wedges}
        <circle cx="100" cy="100" r="32" fill="var(--card-solid)" stroke="var(--glass-border)" stroke-width="1.2" />
        <text x="100" y="97" text-anchor="middle" font-size="11.5" font-weight="800" fill="${activeFam.text}">${isZh ? activeFam.nameZh : activeFam.nameEn}</text>
        <text x="100" y="112" text-anchor="middle" font-size="8.5" font-weight="600" fill="var(--text-muted)">${centerSubText}</text>
      </svg>
    `;
  }

  function renderHeroFlavorCloud() {
    const cloud = document.getElementById("hero-flavor-cloud");
    if (!cloud) return;
    const isZh = lang === "zh";
    const fam = WHEEL_FAMILIES.find((w) => w.id === heroWheelId) || WHEEL_FAMILIES[0];
    const tags = isZh ? fam.tagsZh : fam.tagsEn;
    cloud.innerHTML = tags.map((tag) => {
      const picked = heroPickedTags.has(tag);
      return `<button type="button" class="flavor-pill ${picked ? "picked" : ""}" data-hero-tag="${tag}"><i class="fdot" style="background:${fam.dot}"></i><span>${tag}</span></button>`;
    }).join("");
    cloud.querySelectorAll("[data-hero-tag]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tg = btn.dataset.heroTag;
        if (heroPickedTags.has(tg)) heroPickedTags.delete(tg);
        else heroPickedTags.add(tg);
        renderHeroFlavorCloud();
      });
    });
  }

  function renderHeroWheel() {
    const mount = document.getElementById("hero-wheel-mount");
    if (!mount) return;
    const isZh = lang === "zh";
    mount.innerHTML = buildWheelSvg(heroWheelId, isZh ? "16 词 · GB" : "16 terms", "wheel-svg-hero");
    const svgEl = mount.querySelector("svg");
    if (svgEl) {
      svgEl.style.width = "100%";
      svgEl.style.height = "100%";
    }
    mount.querySelectorAll("[data-wheel-id]").forEach((sector) => {
      const selectSector = () => {
        const nextId = sector.dataset.wheelId;
        if (!nextId || nextId === heroWheelId) return;
        heroWheelId = nextId;
        renderHeroWheel();
      };
      sector.addEventListener("click", selectSector);
      sector.addEventListener("mouseenter", selectSector);
    });
    renderHeroFlavorCloud();
  }

  /* =========================================================
     5. Sliding Phone Bottom Nav Capsule & Steep Timer
     ========================================================= */
  function updateNavSlider() {
    if (!navSlider) return;
    const activeBtn = phoneNavBtns.find((b) => b.classList.contains("active")) || phoneNavBtns[0];
    if (!activeBtn) return;
    navSlider.style.width = `${activeBtn.offsetWidth}px`;
    navSlider.style.transform = `translateX(${activeBtn.offsetLeft}px)`;
  }

  function stopSteepTimer() {
    if (timerIntervalId) {
      clearInterval(timerIntervalId);
      timerIntervalId = null;
    }
    timerRunning = false;
  }

  function formatTimer(sec) {
    const m = String(Math.floor(sec / 60)).padStart(2, "0");
    const s = String(sec % 60).padStart(2, "0");
    return `${m}:${s}`;
  }

  /* =========================================================
     6. Render 5 Interactive Phone Screens
     ========================================================= */
  function computeFactorScore(fSpec, stateObj) {
    const modSum = stateObj.mods.reduce((acc, label) => {
      const m = [...fSpec.pos, ...fSpec.neg].find((x) => x.l === label);
      return acc + (m ? m.d : 0);
    }, 0);
    return Math.max(60, Math.min(100, stateObj.base + modSum + stateObj.offset));
  }

  function computeTotalGbNum() {
    const prof = GB_PROFILES[gbProfileKey];
    const s = computeFactorScore(prof.factors[0], gbState.shape);
    const a = computeFactorScore(prof.factors[1], gbState.aroma);
    const t = computeFactorScore(prof.factors[2], gbState.taste);
    const w = prof.weights;
    return Number(((s * w.shape + 88 * w.liquor + a * w.aroma + t * w.taste + 88 * w.leaf) / 100).toFixed(1));
  }

  function animateGbScore(el, fromVal, toVal, prefix) {
    if (!el) return;
    if (prefersReducedMotion() || Math.abs(toVal - fromVal) < 0.05) {
      el.textContent = `${prefix} ${toVal.toFixed(1)}`;
      return;
    }
    el.classList.remove("gb-score-pop");
    void el.offsetWidth;
    el.classList.add("gb-score-pop");
    const start = performance.now();
    const duration = 260;
    const step = (now) => {
      const p = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - p, 3);
      const cur = fromVal + (toVal - fromVal) * eased;
      el.textContent = `${prefix} ${cur.toFixed(1)}`;
      if (p < 1) requestAnimationFrame(step);
      else prevTotalGb = toVal;
    };
    requestAnimationFrame(step);
  }

  function triggerScreenTransition() {
    if (!phoneBody || prefersReducedMotion()) return;
    phoneBody.classList.remove("screen-enter");
    void phoneBody.offsetWidth;
    phoneBody.classList.add("screen-enter");
  }

  function renderPhoneScreen(withTransition = false) {
    if (!phoneBody) return;
    if (withTransition) triggerScreenTransition();
    const isZh = lang === "zh";

    if (activeScreen !== "tasting" && timerIntervalId) {
      stopSteepTimer();
    }

    // 1) CABINET
    if (activeScreen === "cabinet") {
      const filtered = DEMO_TEAS.filter((t) => {
        const q = cabQuery.trim().toLowerCase();
        const matchCat = cabCatFilter === "ALL" || t.catZh === cabCatFilter;
        const matchSt = cabStatusFilter === "ALL" || t.statusZh === cabStatusFilter;
        const matchQ = !q || [t.nameZh, t.nameEn, t.metaZh, t.catZh, t.priceZh].some((s) => s.toLowerCase().includes(q));
        return matchCat && matchSt && matchQ;
      });
      const prefLabels = isZh ? ["● 喜欢", "○ 未标", "● 一般"] : ["● Like", "○ Unset", "● Neutral"];
      const prefStyles = [
        "background:var(--primary-tint);color:var(--primary)",
        "background:var(--bg-soft);color:var(--text-muted)",
        "background:var(--secondary-tint);color:var(--secondary)",
      ];

      phoneBody.innerHTML = `
        <div class="app-topbar">
          <div style="display:flex;align-items:center;gap:6px">
            <span class="app-title">TeaGo</span>
            <span class="mini-chip mono" style="border-radius:999px;padding:1px 7px">${filtered.length} ${isZh ? "款" : "teas"}</span>
          </div>
          <div class="app-icon-cluster"><span>🔍</span><span>⛶</span><span>⊞</span><span>⇌</span></div>
        </div>
        <div class="app-pill-row">
          ${["ALL", "种草", "在喝", "存茶"].map((s) => `
            <button type="button" class="app-pill ${cabStatusFilter === s ? "active" : ""}" data-cab-st="${s}">
              ${s === "ALL" ? (isZh ? "全部" : "All") : s === "在喝" ? (isZh ? "在喝 3" : "Drink 3") : (isZh ? s : s === "种草" ? "Wish" : "Aging")}
            </button>
          `).join("")}
        </div>
        <div class="app-pill-row">
          ${["ALL", "乌龙", "黑茶"].map((c) => `
            <button type="button" class="app-pill ${cabCatFilter === c ? "active" : ""}" data-cab-cat="${c}">
              ${c === "ALL" ? (isZh ? "全部茶类" : "All Types") : (isZh ? c : c === "乌龙" ? "Oolong" : "Dark")}
            </button>
          `).join("")}
        </div>
        <input class="app-search" id="sim-cab-search" type="text" value="${cabQuery.replace(/"/g, "&quot;")}" placeholder="${isZh ? "搜茶名、产区或国标号…" : "Search name, origin, standard…"}" />
        ${filtered.map((t) => `
          <div class="tea-mini-card" style="align-items:center">
            ${t.quadFull ? `<img class="quad-img-full" src="${t.quadFull}" alt="${t.nameZh}" />` : `
              <div class="quad-grid">
                <img class="quad-cell-photo" src="${t.pkgThumb}" alt="${t.nameZh}" />
                <div class="quad-cell" style="background:#EAE6DF;color:#5C4338">${isZh ? "干" : "Dr"}</div>
                <div class="quad-cell" style="background:#F7EFE2;color:#B5892A">${isZh ? "汤" : "Lq"}</div>
                <div class="quad-cell" style="background:#E6F0E8;color:#3B7A57">${isZh ? "底" : "Lf"}</div>
              </div>
            `}
            <div class="tea-mini-info">
              <div style="display:flex;align-items:center;justify-content:space-between;gap:4px">
                <div class="tea-mini-title">${isZh ? t.nameZh : t.nameEn}</div>
                <span class="flavor-pill" style="background:${t.catBg};color:${t.catColor};border:none;font-size:0.64rem;padding:1px 6px">${isZh ? t.catZh : t.catEn}</span>
              </div>
              <div class="tea-mini-sub">${isZh ? t.metaZh : t.metaEn}</div>
              <div class="tea-mini-badges">
                <span class="mini-chip mono" style="font-size:0.62rem;padding:2px 5px;white-space:nowrap">${isZh ? t.priceZh : t.priceEn}</span>
                <span class="gb-badge mono" style="${t.scored ? "" : "background:var(--secondary-tint);color:var(--secondary)"}">${isZh ? t.scoreZh : t.scoreEn}</span>
                <button type="button" class="pref-btn" style="${prefStyles[t.pref]};margin-left:auto" data-pref-id="${t.id}">${prefLabels[t.pref]}</button>
              </div>
            </div>
          </div>
        `).join("") || `<div style="padding:20px;text-align:center;font-size:0.78rem;color:var(--text-muted)">${isZh ? "无匹配茶卡" : "No matching teas"}</div>`}
        <button type="button" class="phone-fab" id="sim-add-tea">${isZh ? "+ 记一款茶" : "+ Add Tea"}</button>
      `;

      const inputEl = document.getElementById("sim-cab-search");
      inputEl?.addEventListener("input", (e) => {
        cabQuery = e.target.value;
        const pos = e.target.selectionStart;
        renderPhoneScreen(false);
        const nextIn = document.getElementById("sim-cab-search");
        if (nextIn) { nextIn.focus(); nextIn.setSelectionRange(pos, pos); }
      });
      phoneBody.querySelectorAll("[data-cab-st]").forEach((b) => b.addEventListener("click", () => { cabStatusFilter = b.dataset.cabSt; renderPhoneScreen(false); }));
      phoneBody.querySelectorAll("[data-cab-cat]").forEach((b) => b.addEventListener("click", () => { cabCatFilter = b.dataset.cabCat; renderPhoneScreen(false); }));
      phoneBody.querySelectorAll("[data-pref-id]").forEach((b) => b.addEventListener("click", () => {
        const item = DEMO_TEAS.find((x) => x.id === b.dataset.prefId);
        if (item) item.pref = (item.pref + 1) % 3;
        renderPhoneScreen(false);
      }));
      document.getElementById("sim-add-tea")?.addEventListener("click", () => setScreen("ai"));
      return;
    }

    // 2) AI VISION
    if (activeScreen === "ai") {
      phoneBody.innerHTML = `
        <div class="app-topbar">
          <div>
            <span class="app-title">✦ ${isZh ? "AI 识茶" : "AI Vision"}</span>
            <div style="font-size:0.66rem;color:var(--text-muted)">${isZh ? "包装 / 干茶 / 茶汤随手拍 · 阅后即焚" : "Snap tins, dry leaf, or liquor · Ephemeral"}</div>
          </div>
          <span class="mini-chip">${isZh ? "长按直达" : "Shortcut"}</span>
        </div>
        <div class="app-pill-row">
          <button type="button" class="app-pill ${aiMode === "identify" ? "active" : ""}" data-aim="identify">${isZh ? "快速识茶 (2/2)" : "Quick ID (2/2)"}</button>
          <button type="button" class="app-pill ${aiMode === "lookup" ? "active" : ""}" data-aim="lookup">${isZh ? "茶卡 AI 茶情速查" : "Card AI Lookup"}</button>
        </div>

        ${aiMode === "identify" ? `
          <div class="acc-item open" style="padding:9px">
            <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.72rem;font-weight:700">
              <span>${isZh ? "待识别照片 (2/2)" : "Captured Photos (2/2)"}</span>
              <span style="color:var(--primary)">${isZh ? "重拍 · 重新识别" : "Retake"}</span>
            </div>
            <div class="ai-photo-strip">
              <div class="ai-photo-card"><img src="assets/demos/ai-rougui-1.jpg?v=2" alt="虎啸岩肉桂茶罐产品图" /></div>
              <div class="ai-photo-card"><img src="assets/demos/ai-rougui-2.jpg?v=2" alt="虎啸岩肉桂与干茶平铺产品图" /></div>
            </div>
          </div>

          <div class="acc-item open" style="padding:10px">
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:6px">
              <div>
                <div style="font-weight:800;font-size:0.88rem">${isZh ? "虎啸岩肉桂（武夷岩茶）" : "Huxiaoyan Rougui (Wuyi Rock)"}</div>
                <div class="app-pill-row" style="margin-top:4px">
                  <span class="flavor-pill" style="background:#FAECE4;color:#B85D2A;border:none;font-size:0.65rem">${isZh ? "乌龙茶" : "Oolong"}</span>
                  <span class="mini-chip" style="font-size:0.64rem">${isZh ? "茶叶包装 · 把握度高" : "Packaging · High Conf."}</span>
                </div>
              </div>
              <button type="button" class="pref-btn" style="background:var(--primary-tint);color:var(--primary);white-space:nowrap" id="sim-ai-ask">✦ ${isZh ? "继续问 AI" : "Ask AI"}</button>
            </div>

            <div class="app-pill-row" style="margin:7px 0">
              <span class="mini-chip" style="font-size:0.64rem">${isZh ? "福建·武夷山" : "Wuyi, Fujian"}</span>
              <span class="mini-chip" style="font-size:0.64rem">${isZh ? "特级" : "Special"}</span>
              <span class="mini-chip mono" style="font-size:0.64rem">GB/T 18745</span>
              <span class="mini-chip mono" style="font-size:0.64rem">100g</span>
            </div>

            <div class="notes-box" style="margin-bottom:6px;background:var(--bg)">
              <strong style="color:var(--primary)">${isZh ? "风味与工艺看点：" : "Flavor & Craft: "}</strong>
              ${isZh ? "桂皮辛香、花果香与炭焙火香交织，汤感醇厚、岩韵足。" : "Cinnamon spice & floral charcoal roast with rich mineral body."}
            </div>

            <div class="ai-brew-trio">
              <div class="ai-brew-cell"><span>${isZh ? "器皿 / 投茶" : "Vessel"}</span><strong>${isZh ? "盖碗 7g/110ml" : "Gaiwan 7g"}</strong></div>
              <div class="ai-brew-cell"><span>${isZh ? "水温" : "Temp"}</span><strong>95~100℃</strong></div>
              <div class="ai-brew-cell"><span>${isZh ? "首泡" : "1st"}</span><strong>${isZh ? "5~10秒" : "5–10s"}</strong></div>
            </div>

            ${aiAsked ? `
              <div class="notes-box" style="margin-top:6px;background:var(--primary-tint);color:var(--primary);border:none">
                <strong>Q: ${isZh ? "怎么区分正岩与外山肉桂？" : "How to spot true Zhengyan?"}</strong><br />
                ${isZh ? "A: 正岩肉桂辛锐桂皮香清冽不刺鼻，吞咽后两颊生津迅速且喉底有清凉矿物骨感。" : "A: Look for crisp natural cinnamon bark spice and fast, cooling mineral salivation."}
              </div>
            ` : ""}
          </div>

          <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:auto">
            <button type="button" class="app-pill" style="padding:7px" data-ai-save="wish">${isZh ? "收入种草" : "Wishlist"}</button>
            <button type="button" class="app-pill active" style="padding:7px" data-ai-save="drink">${isZh ? "收入茶柜（在喝）" : "Save Cabinet"}</button>
          </div>
          ${aiSavedToast ? `<div style="text-align:center;font-size:0.7rem;color:var(--primary);font-weight:700">${aiSavedToast}</div>` : ""}
        ` : `
          <div class="acc-item open" style="padding:10px">
            <div style="display:flex;gap:10px;align-items:center;margin-bottom:8px">
              <img src="assets/demos/xigui-quad.jpg?v=2" alt="昔归古树" style="width:48px;height:48px;border-radius:10px;object-fit:cover" />
              <div>
                <div style="font-weight:800;font-size:0.86rem">${isZh ? "昔归古树 普洱茶（熟茶）" : "Xigui Old-Tree Ripe Pu-erh"}</div>
                <div style="font-size:0.68rem;color:var(--text-muted)">${isZh ? "黑茶 · 云南临沧 · 2018 · GB/T 22111" : "Dark · Lincang · 2018"}</div>
              </div>
            </div>
            <div class="price-quad">
              <div><span>${isZh ? "购入" : "Paid"}</span><strong class="mono">¥240</strong></div>
              <div><span>${isZh ? "净量" : "Net"}</span><strong class="mono">357g</strong></div>
              <div><span>${isZh ? "克价" : "Per g"}</span><strong class="mono">¥0.67/g</strong></div>
              <div><span>${isZh ? "斤价" : "500g"}</span><strong class="mono" style="color:var(--secondary)">¥336/斤</strong></div>
            </div>
          </div>
          <div class="acc-item open" style="padding:10px">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px">
              <strong style="font-size:0.8rem">✦ ${isZh ? "AI 茶情速查" : "AI Tea Briefing"}</strong>
              <span class="mini-chip" style="font-size:0.64rem">${isZh ? "按 AI 参数开评 →" : "Brew & Score →"}</span>
            </div>
            <p style="margin:0 0 7px;font-size:0.72rem;color:var(--text-secondary)">
              ${isZh ? "以云南大叶种晒青毛茶渥堆陈化数年，茶汤稠厚如米汤，陈香、枣香与木质药香交融。" : "Aged sun-dried Assamica ripe cake; thick rice-broth mouthfeel with aged jujube & herbal aroma."}
            </p>
            <div class="ai-brew-trio">
              <div class="ai-brew-cell"><span>${isZh ? "器皿" : "Pot"}</span><strong>${isZh ? "紫砂壶 8g" : "Yixing 8g"}</strong></div>
              <div class="ai-brew-cell"><span>${isZh ? "水温" : "Temp"}</span><strong>100℃</strong></div>
              <div class="ai-brew-cell"><span>${isZh ? "首泡" : "1st"}</span><strong>10~15s</strong></div>
            </div>
          </div>
        `}
      `;

      phoneBody.querySelectorAll("[data-aim]").forEach((b) => b.addEventListener("click", () => { aiMode = b.dataset.aim; aiSavedToast = ""; renderPhoneScreen(false); }));
      document.getElementById("sim-ai-ask")?.addEventListener("click", () => { aiAsked = !aiAsked; renderPhoneScreen(false); });
      phoneBody.querySelectorAll("[data-ai-save]").forEach((b) => b.addEventListener("click", () => {
        aiSavedToast = b.dataset.aiSave === "wish"
          ? (isZh ? "✓ 已带 12 项识别字段预填至「种草」" : "✓ Prefilled 12 OCR fields into Wishlist")
          : (isZh ? "✓ 已带压缩照片与参数收入「在喝」茶柜" : "✓ Saved to Drinking Cabinet");
        renderPhoneScreen(false);
      }));
      return;
    }

    // 3) TASTING (with animated GB score & real countdown timer)
    if (activeScreen === "tasting") {
      const prof = GB_PROFILES[gbProfileKey];
      const tiers = [
        { code: "A", badgeZh: "甲", badgeEn: "A", base: 92, zh: "端正紧实 · 特征突出纯正", en: "Distinct, pure & tight" },
        { code: "B", badgeZh: "乙", badgeEn: "B", base: 84, zh: "尚纯正 · 无明显杂异味", en: "Clean, balanced & fair" },
        { code: "C", badgeZh: "丙", badgeEn: "C", base: 74, zh: "尚纯 · 微粗老或略带杂", en: "Mildly coarse or flat" },
        { code: "D", badgeZh: "欠佳", badgeEn: "D", base: 64, zh: "霉闷酸馊或明显缺陷", en: "Off-notes / harsh defect" },
      ];
      const targetScore = computeTotalGbNum();

      phoneBody.innerHTML = `
        <div class="app-topbar">
          <div>
            <span class="app-title">${isZh ? "国标选项审评" : "GB Tap-to-Score"}</span>
            <div style="font-size:0.64rem;color:var(--text-muted)">${isZh ? "审评序：外形→冲泡→汤色→香气→滋味→叶底" : "Shape → Brew → Liquor → Aroma → Taste"}</div>
          </div>
          <span class="gb-badge mono" id="gb-score-readout">${isZh ? "国标" : "GB"} ${prevTotalGb.toFixed(1)}</span>
        </div>
        <div class="app-pill-row">
          ${Object.keys(GB_PROFILES).map((k) => `
            <button type="button" class="app-pill ${gbProfileKey === k ? "active" : ""}" data-gb-prof="${k}">
              ${isZh ? GB_PROFILES[k].labelZh : GB_PROFILES[k].labelEn}
            </button>
          `).join("")}
        </div>
        <div class="notes-box" style="display:flex;justify-content:space-between;align-items:center;gap:6px">
          <span><strong class="mono" id="sim-timer-readout" style="font-size:0.86rem;color:var(--primary)">${formatTimer(timerSeconds)}</strong> · ${isZh ? "第1泡 3m / 第2泡 6m" : "Steep 1: 3m"}</span>
          <div style="display:flex;gap:4px">
            <button type="button" class="app-pill active" id="sim-timer-btn">${timerRunning ? (isZh ? "暂停" : "Pause") : (isZh ? "开始计时" : "Start")}</button>
            <button type="button" class="app-pill" id="sim-timer-reset">${isZh ? "重置" : "Reset"}</button>
          </div>
        </div>
        ${prof.factors.map((f) => {
          const st = gbState[f.key];
          const sc = computeFactorScore(f, st);
          const isOpen = gbOpenFactor === f.key;
          return `
            <div class="acc-item ${isOpen ? "open" : ""}">
              <button type="button" class="acc-head" data-acc-key="${f.key}">
                <span>${isZh ? f.nameZh : f.nameEn} ×${f.w}% · ${st.tier === "D" ? (isZh ? "欠佳" : "D") : st.tier}${isZh ? "档" : ""}</span>
                <span class="mono" style="color:var(--primary)">${sc} ${isOpen ? "▲" : "▼"}</span>
              </button>
              ${isOpen ? `
                <div class="acc-body">
                  ${tiers.map((tr) => `
                    <button type="button" class="tier-btn ${st.tier === tr.code ? "active" : ""}" data-tier="${tr.code}" data-fk="${f.key}">
                      <span><span class="tier-tag-badge">${isZh ? tr.badgeZh : tr.badgeEn}</span>${isZh ? tr.zh : tr.en}</span>
                      <span class="mono">${tr.base}</span>
                    </button>
                  `).join("")}
                  <div style="font-size:0.65rem;color:var(--primary);font-weight:700">${isZh ? "正向亮点" : "Positives"}</div>
                  <div class="app-pill-row">
                    ${f.pos.map((m) => `<button type="button" class="mod-btn pos ${st.mods.includes(m.l) ? "active" : ""}" data-mod="${m.l}" data-fk="${f.key}">${m.l} +${m.d}</button>`).join("")}
                  </div>
                  <div style="font-size:0.65rem;color:var(--danger);font-weight:700">${isZh ? "常见缺陷" : "Defects"}</div>
                  <div class="app-pill-row">
                    ${f.neg.map((m) => `<button type="button" class="mod-btn neg ${st.mods.includes(m.l) ? "active" : ""}" data-mod="${m.l}" data-fk="${f.key}">${m.l} ${m.d}</button>`).join("")}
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
        <div class="notes-box" style="display:flex;flex-direction:column;gap:5px">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span style="color:var(--text-muted)">${isZh ? "耐泡" : "Steeps"}</span>
            <div class="taste-pill-row">
              ${["3泡+", "5泡+", "8泡+", "10泡+"].map((v) => `<button type="button" class="taste-opt ${endScoreSteeps === v ? "active" : ""}" data-steeps="${v}">${v}</button>`).join("")}
            </div>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span style="color:var(--text-muted)">${isZh ? "回甘" : "Finish"}</span>
            <div class="taste-pill-row">
              ${["无", "弱", "中", "强"].map((v) => `<button type="button" class="taste-opt ${endScoreReturn === v ? "active" : ""}" data-ret="${v}">${isZh ? v : (v === "无" ? "None" : v === "弱" ? "Weak" : v === "中" ? "Med" : "Strong")}</button>`).join("")}
            </div>
          </div>
        </div>
      `;

      animateGbScore(document.getElementById("gb-score-readout"), prevTotalGb, targetScore, isZh ? "国标" : "GB");
      prevTotalGb = targetScore;

      document.getElementById("sim-timer-btn")?.addEventListener("click", () => {
        if (timerRunning) {
          stopSteepTimer();
          renderPhoneScreen(false);
        } else {
          if (timerSeconds <= 0) timerSeconds = 180;
          timerRunning = true;
          renderPhoneScreen(false);
          timerIntervalId = setInterval(() => {
            timerSeconds = Math.max(0, timerSeconds - 1);
            const readout = document.getElementById("sim-timer-readout");
            if (readout) readout.textContent = formatTimer(timerSeconds);
            if (timerSeconds === 0) {
              stopSteepTimer();
              renderPhoneScreen(false);
            }
          }, 1000);
        }
      });
      document.getElementById("sim-timer-reset")?.addEventListener("click", () => {
        stopSteepTimer();
        timerSeconds = 180;
        renderPhoneScreen(false);
      });
      phoneBody.querySelectorAll("[data-gb-prof]").forEach((b) => b.addEventListener("click", () => {
        gbProfileKey = b.dataset.gbProf;
        gbState.shape.mods = []; gbState.aroma.mods = []; gbState.taste.mods = [];
        renderPhoneScreen(false);
      }));
      phoneBody.querySelectorAll("[data-acc-key]").forEach((b) => b.addEventListener("click", () => {
        gbOpenFactor = gbOpenFactor === b.dataset.accKey ? "" : b.dataset.accKey;
        renderPhoneScreen(false);
      }));
      phoneBody.querySelectorAll("[data-tier]").forEach((b) => b.addEventListener("click", () => {
        const st = gbState[b.dataset.fk];
        st.tier = b.dataset.tier;
        st.base = { A: 92, B: 84, C: 74, D: 64 }[b.dataset.tier];
        st.offset = 0;
        renderPhoneScreen(false);
      }));
      phoneBody.querySelectorAll("[data-mod]").forEach((b) => b.addEventListener("click", () => {
        const st = gbState[b.dataset.fk];
        const lbl = b.dataset.mod;
        st.mods = st.mods.includes(lbl) ? st.mods.filter((x) => x !== lbl) : [...st.mods, lbl];
        renderPhoneScreen(false);
      }));
      phoneBody.querySelectorAll("[data-step]").forEach((b) => b.addEventListener("click", () => {
        gbState[b.dataset.fk].offset += Number(b.dataset.step);
        renderPhoneScreen(false);
      }));
      phoneBody.querySelectorAll("[data-steeps]").forEach((b) => b.addEventListener("click", () => { endScoreSteeps = b.dataset.steeps; renderPhoneScreen(false); }));
      phoneBody.querySelectorAll("[data-ret]").forEach((b) => b.addEventListener("click", () => { endScoreReturn = b.dataset.ret; renderPhoneScreen(false); }));
      return;
    }

    // 4) FLAVOR WHEEL
    if (activeScreen === "wheel") {
      const fam = WHEEL_FAMILIES.find((w) => w.id === activeWheelId) || WHEEL_FAMILIES[0];
      const allTags = isZh ? fam.tagsZh : fam.tagsEn;
      const shownTags = wheelQuery.trim()
        ? allTags.filter((x) => x.toLowerCase().includes(wheelQuery.trim().toLowerCase()))
        : allTags;

      phoneBody.innerHTML = `
        <div class="app-topbar">
          <div style="display:flex;align-items:center;gap:6px">
            <span class="app-title">${isZh ? "茶叶风味轮图谱" : "Tea Flavor Wheel"}</span>
            <span class="gb-badge mono">${isZh ? "已选" : "Picked"} ${selectedFlavors.length}</span>
          </div>
          <span style="font-size:0.75rem;font-weight:700;color:var(--primary)">${isZh ? "完成" : "Done"}</span>
        </div>
        <input class="app-search" id="sim-wheel-search" type="text" value="${wheelQuery.replace(/"/g, "&quot;")}" placeholder="${isZh ? "搜风味词（如：兰花、冰糖、堆味）" : "Search flavor note…"}" />
        <div class="wheel-wrap">
          ${buildWheelSvg(activeWheelId, isZh ? `已选 ${selectedFlavors.length}` : `${selectedFlavors.length} picked`, "wheel-svg")}
          <div style="font-size:0.7rem;font-weight:700;color:${fam.text};align-self:flex-start">
            ${isZh ? `${fam.nameZh}（点击选词，写入短评）` : `${fam.nameEn} (Click to add note)`}
          </div>
          <div class="app-pill-row" style="width:100%">
            ${shownTags.map((tag) => {
              const sel = selectedFlavors.includes(tag);
              return `<button type="button" class="app-pill ${sel ? "active" : ""}" data-wheel-tag="${tag}"><i class="fdot" style="background:${sel ? "#fff" : fam.dot}"></i>${tag}</button>`;
            }).join("")}
          </div>
          <div class="notes-box">
            <div style="font-weight:700;color:var(--primary);margin-bottom:2px">${isZh ? "品饮短评" : "Tasting Note"}</div>
            <div>${selectedFlavors.length ? selectedFlavors.join("、") : (isZh ? "点选上方风味词生成短评" : "Click tags above to compose")}</div>
          </div>
        </div>
      `;

      const ws = document.getElementById("sim-wheel-search");
      ws?.addEventListener("input", (e) => {
        wheelQuery = e.target.value;
        const pos = e.target.selectionStart;
        renderPhoneScreen(false);
        const nextWs = document.getElementById("sim-wheel-search");
        if (nextWs) { nextWs.focus(); nextWs.setSelectionRange(pos, pos); }
      });
      phoneBody.querySelectorAll("[data-wheel-id]").forEach((p) => {
        p.addEventListener("click", () => { activeWheelId = p.dataset.wheelId; renderPhoneScreen(false); });
      });
      phoneBody.querySelectorAll("[data-wheel-tag]").forEach((b) =>
        b.addEventListener("click", () => {
          const tg = b.dataset.wheelTag;
          selectedFlavors = selectedFlavors.includes(tg) ? selectedFlavors.filter((x) => x !== tg) : [...selectedFlavors, tg];
          renderPhoneScreen(false);
        })
      );
      return;
    }

    // 5) TEA CODEX
    phoneBody.innerHTML = `
      <div class="app-topbar">
        <div>
          <span class="app-title">${isZh ? "中国茶图鉴" : "Chinese Tea Atlas"}</span>
          <div style="font-size:0.64rem;color:var(--text-muted)">${isZh ? "304 名茶 · 67 茶学 · 16 祛魅 · 32 国标" : "304 Teas · 67 Science · 16 Myths · 32 GB"}</div>
        </div>
        <span class="gb-badge mono">${isZh ? "已点亮 4/304" : "4/304"}</span>
      </div>
      <div class="app-pill-row">
        <button type="button" class="app-pill ${codexPhoneTab === "atlas" ? "active" : ""}" data-ctab="atlas">${isZh ? "名茶图鉴" : "Atlas"}</button>
        <button type="button" class="app-pill ${codexPhoneTab === "science" ? "active" : ""}" data-ctab="science">${isZh ? "泡茶茶学" : "Science"}</button>
        <button type="button" class="app-pill ${codexPhoneTab === "myths" ? "active" : ""}" data-ctab="myths">${isZh ? "茶学祛魅" : "Myths"}</button>
        <button type="button" class="app-pill ${codexPhoneTab === "gb" ? "active" : ""}" data-ctab="gb">${isZh ? "国标速查" : "GB"}</button>
      </div>
      ${codexPhoneTab === "atlas" ? CODEX_ENTRIES.map((e) => `
        <div class="codex-card">
          <img class="codex-thumb" src="${e.img}" alt="${e.nameZh}" />
          <div style="min-width:0;flex:1">
            <div style="display:flex;align-items:center;gap:6px">
              <strong style="font-size:0.84rem">${isZh ? e.nameZh : e.nameEn}</strong>
              <span class="mini-chip" style="font-size:0.64rem;padding:1px 6px">${isZh ? e.subZh : e.subEn}</span>
            </div>
            <div style="font-size:0.69rem;color:var(--text-muted);margin:2px 0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${isZh ? e.originZh : e.originEn}</div>
            <div style="font-size:0.7rem;color:var(--primary);font-weight:600">${isZh ? e.brewZh : e.brewEn}</div>
          </div>
        </div>
      `).join("") : codexPhoneTab === "science" ? `
        <div class="acc-item open" style="padding:10px;background:var(--primary-tint)">
          <strong style="font-size:0.8rem;color:var(--primary)">✦ ${isZh ? "茶学交互实验室 · 氧化光谱与酚氨比" : "Tea Lab · Oxidation & Polyphenol Ratio"}</strong>
          <div style="font-size:0.71rem;color:var(--text-secondary);margin-top:4px">${isZh ? "一轴看懂六大茶类工艺分岔与鲜涩风味密码（下方网页可互动体验）。" : "Visualizing six-tea processing divergences and briskness balance."}</div>
        </div>
        <div class="acc-item open" style="padding:10px">
          <div style="font-size:0.66rem;color:var(--primary)">${isZh ? "中国茶基本知识 · 茶史" : "Tea History"}</div>
          <strong style="font-size:0.82rem">${isZh ? "第一片茶与“茶”字的演变" : "The First Leaf & Etymology"}</strong>
          <div style="font-size:0.71rem;color:var(--text-secondary);margin-top:3px">${isZh ? "从药用“神叶”走向唐宋煎点、明清散茶冲泡的三次喝法演进。" : "Tracing tea from herbal decoction to Song whisking and loose-leaf steeping."}</div>
        </div>
      ` : codexPhoneTab === "myths" ? MYTHS_DATA.slice(0, 3).map((m, idx) => `
        <div class="acc-item open" style="padding:9px 10px">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:3px">
            <span class="verdict-pill ${m.v}">${isZh ? m.labelZh : m.labelEn}</span>
            <span class="mono" style="font-size:0.66rem;color:var(--text-muted)">#0${idx + 1}</span>
          </div>
          <div style="font-weight:700;font-size:0.8rem;margin-bottom:2px">${isZh ? m.claimZh : m.claimEn}</div>
          <div style="font-size:0.71rem;color:var(--text-secondary)">${isZh ? m.sumZh : m.sumEn}</div>
        </div>
      `).join("") : `
        <div class="acc-item open" style="padding:10px">
          <strong style="font-size:0.8rem;color:var(--primary)">GB/T 30766-2014 · ${isZh ? "茶叶分类" : "Tea Classification"}</strong>
          <div style="font-size:0.71rem;color:var(--text-secondary);margin-top:4px">${isZh ? "绿茶(杀青→揉捻→干燥) · 白茶(萎凋→干燥) · 黄茶(闷黄) · 乌龙(做青) · 红茶(发酵) · 黑茶(渥堆)" : "Standard craft tree across Green, White, Yellow, Oolong, Black & Dark teas."}</div>
        </div>
        <div class="acc-item open" style="padding:10px">
          <strong style="font-size:0.8rem;color:var(--primary)">GB/T 30375-2026 · ${isZh ? "茶叶贮存" : "Tea Storage"}</strong>
          <div style="font-size:0.71rem;color:var(--text-secondary);margin-top:4px">${isZh ? "相对湿度 < 70%；绿茶 < 10℃ 密封冷藏；白/黑/紧压茶 < 30℃ 干仓。" : "RH < 70%; greens < 10°C chilled; aged white/dark < 30°C dry storage."}</div>
        </div>
      `}
    `;
    phoneBody.querySelectorAll("[data-ctab]").forEach((b) =>
      b.addEventListener("click", () => { codexPhoneTab = b.dataset.ctab; renderPhoneScreen(false); })
    );
  }

  function setScreen(screen) {
    const changed = screen !== activeScreen;
    activeScreen = screen;
    phoneNavBtns.forEach((b) => b.classList.toggle("active", b.dataset.screen === screen));
    chapterCards.forEach((c) => c.classList.toggle("active", c.dataset.screen === screen));
    updateNavSlider();
    renderPhoneScreen(changed);
  }

  /* =========================================================
     7. Render Tea Science Lab (Oxidation Gauge + Ratio Track + Smooth Myths)
     ========================================================= */
  function renderOxidationLab() {
    const isZh = lang === "zh";
    const nodesEl = document.getElementById("ox-nodes");
    const thumbEl = document.getElementById("ox-meter-thumb");
    const active = OXIDATION_DATA.find((d) => d.id === activeOxId) || OXIDATION_DATA[0];
    if (!nodesEl) return;

    nodesEl.innerHTML = OXIDATION_DATA.map((d) => `
      <button type="button" class="ox-node ${d.id === active.id ? "active" : ""}" data-ox-id="${d.id}">
        <span class="tea-dot" style="background:${d.color}"></span>
        <span>${isZh ? d.nameZh : d.nameEn}</span>
      </button>
    `).join("");

    if (thumbEl) {
      thumbEl.style.left = `${active.pct}%`;
      thumbEl.style.setProperty("--ox-thumb-color", active.color);
    }

    document.getElementById("ox-badge").textContent = isZh ? active.oxZh : active.oxEn;
    document.getElementById("ox-name").textContent = isZh ? active.nameZh : active.nameEn;
    document.getElementById("ox-sub").textContent = isZh ? active.subZh : active.subEn;
    document.getElementById("ox-insight").textContent = isZh ? active.insightZh : active.insightEn;
    document.getElementById("ox-meta").textContent = isZh ? active.metaZh : active.metaEn;

    const chain = isZh ? active.chainZh : active.chainEn;
    document.getElementById("ox-chain").innerHTML = chain
      .map((step, idx) => `${idx ? "<span>→</span>" : ""}<span class="chain-step ${idx === active.pivot ? "pivot" : ""}" style="animation-delay:${idx * 38}ms">${step}</span>`)
      .join("");

    nodesEl.querySelectorAll("[data-ox-id]").forEach((b) =>
      b.addEventListener("click", () => { activeOxId = b.dataset.oxId; renderOxidationLab(); })
    );
  }

  function renderRatioSlider() {
    const slider = document.getElementById("ratio-slider");
    if (!slider) return;
    const isZh = lang === "zh";
    const val = parseFloat(slider.value);
    const min = parseFloat(slider.min || "3");
    const max = parseFloat(slider.max || "26");
    const pct = Math.max(0, Math.min(100, ((val - min) / (max - min)) * 100));
    const band = RATIO_BANDS.find((b) => val <= b.max) || RATIO_BANDS[RATIO_BANDS.length - 1];

    slider.style.setProperty("--ratio-pct", `${pct.toFixed(1)}%`);
    slider.style.setProperty("--ratio-color", band.color);

    const badgeEl = document.getElementById("ratio-val");
    badgeEl.textContent = val.toFixed(1);
    badgeEl.style.color = band.color;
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
          <span style="font-size:0.76rem;color:var(--text-muted)">${isZh ? "点击查看依据" : "Tap to inspect"} <span class="myth-arrow">▾</span></span>
        </div>
        <h3 style="margin:2px 0 0;font-size:1.02rem">${isZh ? m.claimZh : m.claimEn}</h3>
        <div class="myth-detail">
          <div class="myth-detail-inner">
            <p style="margin:0 0 8px">${isZh ? m.sumZh : m.sumEn}</p>
            <div style="padding:8px 10px;border-radius:8px;background:var(--primary-tint);color:var(--primary);font-weight:600">
              ${isZh ? m.betterZh : m.betterEn}
            </div>
          </div>
        </div>
      </article>
    `).join("");

    grid.querySelectorAll(".myth-card").forEach((card) =>
      card.addEventListener("click", () => card.classList.toggle("open"))
    );
  }

  /* =========================================================
     8. Tactile Pointer Physics (Spotlight + 3D Phone Tilt + Count-Up)
     ========================================================= */
  function initTactileSurfaceEffects() {
    if (prefersReducedMotion() || !(window.matchMedia && window.matchMedia("(hover: hover)").matches)) {
      return;
    }

    document.querySelectorAll(".glass-panel, .hero-metric-item, .tea-tag").forEach((el) => {
      el.addEventListener("pointermove", (e) => {
        const rect = el.getBoundingClientRect();
        el.style.setProperty("--mx", `${e.clientX - rect.left}px`);
        el.style.setProperty("--my", `${e.clientY - rect.top}px`);
      }, { passive: true });
    });

    const bezel = document.querySelector(".phone-bezel");
    const stickyWrap = document.querySelector(".phone-sticky");
    if (bezel && stickyWrap) {
      let targetRx = 0;
      let targetRy = 0;
      let curRx = 0;
      let curRy = 0;
      let rafId = null;

      const tick = () => {
        curRx += (targetRx - curRx) * 0.16;
        curRy += (targetRy - curRy) * 0.16;
        bezel.style.setProperty("--rx", `${curRx.toFixed(2)}deg`);
        bezel.style.setProperty("--ry", `${curRy.toFixed(2)}deg`);
        if (Math.abs(targetRx - curRx) > 0.03 || Math.abs(targetRy - curRy) > 0.03) {
          rafId = requestAnimationFrame(tick);
        } else {
          rafId = null;
        }
      };

      stickyWrap.addEventListener("pointermove", (e) => {
        const r = bezel.getBoundingClientRect();
        const nx = Math.max(-1, Math.min(1, ((e.clientX - r.left) / r.width) * 2 - 1));
        const ny = Math.max(-1, Math.min(1, ((e.clientY - r.top) / r.height) * 2 - 1));
        targetRy = nx * 4.2;
        targetRx = -ny * 3.6;
        bezel.style.setProperty("--gx", `${(((nx + 1) / 2) * 100).toFixed(1)}%`);
        bezel.style.setProperty("--gy", `${(((ny + 1) / 2) * 100).toFixed(1)}%`);
        bezel.style.setProperty("--glare-op", "1");
        if (!rafId) rafId = requestAnimationFrame(tick);
      }, { passive: true });

      stickyWrap.addEventListener("pointerleave", () => {
        targetRx = 0;
        targetRy = 0;
        bezel.style.setProperty("--glare-op", "0");
        if (!rafId) rafId = requestAnimationFrame(tick);
      });
    }
  }

  function animateHeroMetrics() {
    if (prefersReducedMotion()) return;
    document.querySelectorAll(".hero-metric-item strong[data-count]").forEach((el) => {
      const target = Number(el.dataset.count);
      const suffix = el.dataset.suffix || "";
      if (!Number.isFinite(target)) return;
      const start = performance.now();
      const duration = 760;
      const frame = (now) => {
        const p = Math.min(1, (now - start) / duration);
        const eased = 1 - Math.pow(1 - p, 3);
        el.textContent = `${Math.round(target * eased)}${suffix}`;
        if (p < 1) requestAnimationFrame(frame);
      };
      requestAnimationFrame(frame);
    });
  }

  /* =========================================================
     9. Theme, I18N, Scroll Rail, Reveal & Release Hydration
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
    renderHeroWheel();
    renderPhoneScreen(false);
    requestAnimationFrame(updateNavSlider);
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
      // Graceful fallback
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
        if (!ticking) { ticking = true; requestAnimationFrame(draw); }
      }, { passive: true });
      draw();
    }

    const reveals = Array.from(document.querySelectorAll(".reveal"));
    if ("IntersectionObserver" in window && !prefersReducedMotion()) {
      document.documentElement.classList.add("has-anim");
      const io = new IntersectionObserver((entries) => {
        entries.forEach((en) => {
          if (en.isIntersecting) { en.target.classList.add("in"); io.unobserve(en.target); }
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
          if (en.isIntersecting && en.target.dataset.screen) setScreen(en.target.dataset.screen);
        });
      }, { rootMargin: "-38% 0px -45% 0px", threshold: 0.1 });
      chapterCards.forEach((card) => stageIo.observe(card));
    }
  }

  document.getElementById("lang-toggle")?.addEventListener("click", () => applyLang(lang === "zh" ? "en" : "zh"));
  document.getElementById("theme-toggle")?.addEventListener("click", () => applyTheme(theme === "dark" ? "light" : "dark"));
  document.getElementById("ratio-slider")?.addEventListener("input", renderRatioSlider);
  moodButtons.forEach((btn) => btn.addEventListener("click", () => applyTeaMood(btn.dataset.teaMood)));

  phoneNavBtns.forEach((b) => b.addEventListener("click", () => setScreen(b.dataset.screen)));
  chapterCards.forEach((c) => c.addEventListener("click", () => setScreen(c.dataset.screen)));
  window.addEventListener("resize", updateNavSlider);

  applyTeaMood(activeMood);
  applyTheme(theme);
  applyLang(lang);
  initScrollAndAnimations();
  initTactileSurfaceEffects();
  animateHeroMetrics();
  hydrateLatestRelease();
})();
