(() => {
  const REPO = "LiuliNing/TeaGo";
  const SCREENS = [
    { src: "assets/screenshots/01-cabinet.png", altZh: "TeaGo 茶柜首页", altEn: "TeaGo Tea Cabinet" },
    { src: "assets/screenshots/02-detail.png", altZh: "TeaGo 茶品详情页", altEn: "TeaGo Tea Detail" },
    { src: "assets/screenshots/03-tasting.png", altZh: "TeaGo 国标评茶页", altEn: "TeaGo GB Tasting" },
    { src: "assets/screenshots/04-form.png", altZh: "TeaGo 新建茶卡页", altEn: "TeaGo Tea Card Form" },
  ];

  const I18N = {
    zh: {
      page_title: "TeaGo — 个人茶叶感官审评与 Obsidian 知识沉淀系统",
      nav_features: "核心特性",
      nav_preview: "界面预览",
      nav_sync: "零后端同步",
      nav_download: "下载安装",
      hero_eyebrow: "宣纸青瓷美学 · 国标 GB/T 23776-2018 · 零后端同步",
      hero_title: "随手拍茶评茶，<br />扫码沉淀至你的 Obsidian",
      hero_lead:
        "无需云服务器与账号绑定。在茶桌前用手机完成 AI 识图建卡、11 类国标手风琴点选打分与风味轮记录，局域网一扫直达个人 Obsidian 茶库永久留存。",
      hero_cta_download: "下载 Android APK",
      hero_cta_releases: "全部版本 Releases",
      hero_cta_docs: "项目文档",
      tea_green: "绿茶",
      tea_white: "白茶",
      tea_yellow: "黄茶",
      tea_oolong: "乌龙茶",
      tea_black: "红茶",
      tea_dark: "黑茶",
      badge_gb_label: "GB/T 23776 客观分",
      badge_sync_label: "零后端直连",
      badge_sync_val: "Obsidian 分区托管",
      feat_kicker: "核心能力",
      feat_title: "专为品茶人与 Obsidian 知识库打磨的每一处细节",
      feat_sub: "将严谨茶叶国标、轻量化 AI 识图与本地优先哲学融合在一套「宣纸青瓷」体验之中。",
      f1_title: "国标 GB/T 23776-2018 全 11 类选项式审评",
      f1_desc:
        "覆盖绿、工夫红、红碎、乌龙、黑散、紧压、白、黄、花、袋泡与粉茶 11 种国标审评形态，内置对应茶水比与分泡倒计时器。五因子采用手风琴 4 档基线 + 特征/缺陷标签点选自动算分，并保留 ±1 分微调与历史旧分零漂移回显。",
      f1_c2: "4 档基线 + 加减分标签",
      f1_c3: "内置审评倒计时",
      f2_title: "桌面长按 · 拍照录入 & 快速识茶",
      f2_desc:
        "长按桌面图标直达相机：「拍照录入」自动识图填 16 项档案；「快速识茶」支持包装/干茶/茶汤通用识图、联动图鉴与多轮追问，阅后即焚或一键收入茶柜。",
      f2_c1: "桌面快捷方式",
      f2_c2: "阅后即焚",
      f3_title: "128 词双态风味轮 & 32 份国标库",
      f3_desc:
        "8 大色彩风味家族 128 词，支持 8 扇区交互风味轮与双击直填短评；离线内置 32 份茶叶国标与《中国茶图鉴》自动匹配。",
      f3_c2: "一茶一键匹配图鉴",
      f4_title: "双轨评分与四宫格茶柜",
      f4_desc:
        "客观国标分与个人三级喜爱色标严格解耦，首页支持 2×2 固定四宫格拼图、克价/斤价核算与自定义喜爱调色板。",
      f4_c1: "克价/斤价实时算",
      f4_c2: "三色喜爱标",
      f5_title: "微信风局域网零后端同步",
      f5_desc:
        "桌面端按需启停 HTTP 服务，手机 CameraX 扫码并发探测、WebP + SHA-256 去重秒传，还支持扫码将桌面库完整恢复回手机。",
      f5_c2: "双向可恢复",
      f6_title: "Obsidian 分区所有权保护（Zoned Ownership）",
      f6_desc:
        "以不可变 tea_id 映射每一篇笔记，无论如何重命名或移动文件都不丢失关联。同步时仅更新 Frontmatter 托管字段与 TEAGO:AUTO 区块，你在自动区外写的品茶随笔、[[双链]] 与外部评测剪藏永远原封不动。",
      prev_kicker: "界面展示",
      prev_title: "宣纸与青瓷之间的克制美学",
      prev_sub: "高留白、1dp 细线卡片与等宽数字排版，让注意力回到茶叶本身。",
      g1_title: "01 · 茶柜首页",
      g1_desc: "2×2 固定四宫格拼图（包装/干茶/汤色/茶底），双层状态与茶类筛选，列表/网格视图切换与三色喜爱标直选。",
      g2_title: "02 · 茶品详情",
      g2_desc: "四态图轮播、单克/斤价成本卡、图鉴与 AI 速查卡、多轮 AI 问茶抽屉、五因子评语摘要与完整品饮时间线。",
      g3_title: "03 · 国标与主观评茶",
      g3_desc: "11 类国标审评形态切换、内置泡次倒计时、五因子手风琴选项自动打分、耐泡/回甘口感与 128 词双态风味轮。",
      g4_title: "04 · 新建与拍包装茶卡",
      g4_desc: "正反面拍照压缩留档，AI 一次抽取 16 项国标/SC/配料/日期档案并保留手填内容，支持桌面长按直达。",
      prev_note: "提示：当前展示为早期 Stitch 原型参考图，实际 App 已迭代至手风琴选项评分与四宫格拼图；点击左侧标签或使用键盘 ← → 方向键切换预览。",
      sync_kicker: "零后端同步",
      sync_title: "一扫直连 Obsidian，你的笔记永远只属于你",
      sync_sub: "桌面端仅在弹窗开启时监听局域网，同步完即关闭；自动区与手写区严格隔离。",
      s1_title: "手机离线记录，WebP 自动压图去重",
      s1_desc: "Room 本地落库；照片自动 EXIF 摆正并压缩至长边 ≤1600px WebP，以 SHA-256 哈希命名。",
      s2_title: "Obsidian 出码，CameraX 并发探测秒连",
      s2_desc: "手机扫码后并发测试局域网 IP 并校验 X-Sync-Token，跳过桌面端已有的图片，仅增量上传缺失资源。",
      s3_title: "分区渲染 Markdown + Bases 看板",
      s3_desc: "同步更新 YAML 托管属性、自动区块与 Tea-Cabinet.base 视图，并内嵌无损快照供随时扫码恢复。",
      zone_auto_badge: "TeaGo 自动托管区（同步时仅刷新此处）",
      zone_user_badge: "用户自由随笔区（同步时 100% 原封不动）",
      dl_kicker: "立即获取",
      dl_title: "下载最新版本，开始你的茶桌档案",
      dl_sub: "自动获取 GitHub 最新正式 Release；无须等待应用商店审核。",
      dl_card_title: "Android 客户端（签名正式包）",
      dl_meta_ver: "最新版本",
      dl_meta_size: "安装包大小",
      dl_meta_date: "发布日期",
      dl_btn_apk: "直接下载最新 APK",
      dl_btn_notes: "查看 Release 说明与 SHA-256",
      guide_title: "快速配置提示",
      guide_1: "支持 Android 10 及以上机型；覆盖安装即可升级，本地茶柜与评测数据完整保留。",
      guide_2: "若开启 AI 识包装与快速识茶，可在首页右上角 ⚙️ 设置中填写任一 OpenAI 兼容多模态模型 Key（仅存于本机）。",
      guide_3: "如需同步至电脑知识库，请按仓库说明构建或安装 Obsidian 插件 teago-ob-plugin，同一 Wi-Fi 下扫码即可。",
      footer_contract: "同步契约",
    },
    en: {
      page_title: "TeaGo — Pocket Tea Tasting Journal & Obsidian Sync",
      nav_features: "Features",
      nav_preview: "Screenshots",
      nav_sync: "LAN Sync",
      nav_download: "Download",
      hero_eyebrow: "Warm Paper & Celadon · GB/T 23776-2018 · Zero Backend",
      hero_title: "Log Tea at the Table,<br />Sync Straight to Obsidian",
      hero_lead:
        "No cloud servers or accounts required. Capture tea packaging with Vision AI, score against all 11 national standard profiles, and scan a QR code to archive Markdown notes in Obsidian.",
      hero_cta_download: "Download Android APK",
      hero_cta_releases: "All Releases",
      hero_cta_docs: "Documentation",
      tea_green: "Green",
      tea_white: "White",
      tea_yellow: "Yellow",
      tea_oolong: "Oolong",
      tea_black: "Black",
      tea_dark: "Dark",
      badge_gb_label: "GB/T 23776 Score",
      badge_sync_label: "Zero-Backend",
      badge_sync_val: "Obsidian Zoned Notes",
      feat_kicker: "Capabilities",
      feat_title: "Crafted for Tea Drinkers and Local-First Vaults",
      feat_sub: "Combining formal sensory standards, optional Vision AI, and clean Warm Paper & Celadon ergonomics.",
      f1_title: "11-Profile GB/T 23776-2018 Tap-to-Score Rubric",
      f1_desc:
        "Covers all 11 official tea categories with dedicated steep timers. Score Shape, Liquor, Aroma, Taste, and Infused Leaf via an accordion 4-tier rubric plus positive/defect tags and ±1 fine-tuning.",
      f1_c2: "4 Tiers + Modifier Tags",
      f1_c3: "Built-in Steep Timer",
      f2_title: "Launcher Shortcuts: Capture & Quick Identify",
      f2_desc:
        "Long-press the app icon to launch the camera immediately: auto-extract 16 packaging fields or run ephemeral Quick Identify on leaves, liquor, or tins with AI follow-up Q&A.",
      f2_c1: "App Shortcuts",
      f2_c2: "Ephemeral Mode",
      f3_title: "128-Term Flavor Wheel & 32 Standards Codex",
      f3_desc:
        "Interactive 8-family flavor wheel with search and double-tap note insertion, paired with 32 offline national standards and Tea Codex matching.",
      f3_c2: "Auto Codex Matching",
      f4_title: "Dual-Track Scoring & Quad Collage Cabinet",
      f4_desc:
        "Keeps objective GB scores strictly decoupled from customizable 3-tier preference badges, featuring 2×2 quad collages and per-gram cost math.",
      f4_c1: "Per-Gram Costing",
      f4_c2: "3-Tier Palette",
      f5_title: "Zero-Backend QR LAN Bidirectional Sync",
      f5_desc:
        "On-demand desktop HTTP server inside Obsidian with WeChat-style CameraX scanning, SHA-256 deduplicated WebP transfer, and full vault restore.",
      f5_c2: "Restore Supported",
      f6_title: "Obsidian Zoned Ownership Protection",
      f6_desc:
        "Notes are keyed by immutable tea_id so renaming files never breaks sync. Only managed YAML frontmatter and the TEAGO:AUTO block are updated—your personal notes and [[wikilinks]] remain untouched.",
      prev_kicker: "Interface Showcase",
      prev_title: "Serene Paper & Celadon Craftsmanship",
      prev_sub: "Generous whitespace, crisp 1dp borders, and tabular monospace numbers keep focus on the tea.",
      g1_title: "01 · Tea Cabinet",
      g1_desc: "Fixed 2×2 quad-photo collage (Packaging/Dry/Liquor/Leaf), dual-layer filters, list/grid toggle, and 3-tier preference pills.",
      g2_title: "02 · Tea Detail",
      g2_desc: "4-slot gallery, per-gram cost breakdown, Codex & AI quick card, multi-turn AI advisor, and full tasting timeline.",
      g3_title: "03 · GB Tasting Evaluation",
      g3_desc: "Switch across 11 GB/T 23776 profiles, run built-in steep timers, tap accordion factor rubrics, and pick from the 128-term flavor wheel.",
      g4_title: "04 · Tea Card Form & Packaging OCR",
      g4_desc: "Compress front/back packaging photos to WebP and extract up to 16 label fields via Vision AI without overwriting manual edits.",
      prev_note: "Note: Early Stitch mockups are shown here; the live app includes accordion GB scoring and quad collages. Click tabs or press ← → arrow keys to switch.",
      sync_kicker: "Zero-Backend Sync",
      sync_title: "Scan Once to Archive in Obsidian—Data Stays Yours",
      sync_sub: "The desktop plugin listens on LAN only while its sync modal is open, cleanly separating auto zones from your prose.",
      s1_title: "Offline Mobile Capture & WebP Deduplication",
      s1_desc: "Stored locally in Room; photos are EXIF-oriented, compressed to ≤1600px WebP, and named by SHA-256.",
      s2_title: "QR Pairing & Multi-NIC Probing",
      s2_desc: "Scan the desktop QR code to probe LAN addresses, verify X-Sync-Token, and upload only missing media assets.",
      s3_title: "Zoned Markdown & Bases View",
      s3_desc: "Updates managed frontmatter, TEAGO:AUTO blocks, and Tea-Cabinet.base with an embedded lossless snapshot.",
      zone_auto_badge: "TEAGO:AUTO Managed Zone (Updated on Sync)",
      zone_user_badge: "Personal Notes Zone (100% Untouched)",
      dl_kicker: "Get Started",
      dl_title: "Download the Latest Release",
      dl_sub: "Hydrated directly from GitHub Releases—signed APK ready for Android 10+.",
      dl_card_title: "Android Client (Signed Release APK)",
      dl_meta_ver: "Latest Version",
      dl_meta_size: "APK Size",
      dl_meta_date: "Released",
      dl_btn_apk: "Download Latest APK",
      dl_btn_notes: "Release Notes & SHA-256",
      guide_title: "Quick Setup Notes",
      guide_1: "Requires Android 10+ (API 29+). Install over an existing version to keep all local teas and tasting logs.",
      guide_2: "For Packaging OCR and Quick Identify, add any OpenAI-compatible Vision API key in ⚙️ Settings (stored locally only).",
      guide_3: "For Obsidian sync, build or install teago-ob-plugin into your desktop vault and scan on the same Wi-Fi.",
      footer_contract: "Sync Contract",
    },
  };

  let currentLang = localStorage.getItem("teago_lang") || ((navigator.language || "").toLowerCase().startsWith("zh") ? "zh" : "en");
  let currentTheme =
    localStorage.getItem("teago_theme") ||
    (window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
  let currentScreenIdx = 0;

  const langBtn = document.getElementById("lang-toggle");
  const themeBtn = document.getElementById("theme-toggle");
  const heroImg = document.getElementById("hero-phone-img");
  const galleryImg = document.getElementById("gallery-phone-img");
  const dotBtns = Array.from(document.querySelectorAll("#hero-dots .dot-btn"));
  const galleryTabs = Array.from(document.querySelectorAll("#gallery-tabs .gallery-tab"));

  function applyTheme(theme) {
    currentTheme = theme;
    document.documentElement.setAttribute("data-theme", theme);
    localStorage.setItem("teago_theme", theme);
    if (themeBtn) themeBtn.textContent = theme === "dark" ? "☀️" : "🌙";
  }

  function applyLang(lang) {
    currentLang = lang;
    localStorage.setItem("teago_lang", lang);
    document.documentElement.lang = lang === "zh" ? "zh-CN" : "en";
    const dict = I18N[lang] || I18N.zh;
    document.title = dict.page_title;
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (!key || !(key in dict)) return;
      if (key === "hero_title") {
        el.innerHTML = dict[key];
      } else {
        el.textContent = dict[key];
      }
    });
    if (langBtn) langBtn.textContent = lang === "zh" ? "EN" : "中文";
    updateScreen(currentScreenIdx);
  }

  function updateScreen(idx) {
    currentScreenIdx = ((idx % SCREENS.length) + SCREENS.length) % SCREENS.length;
    const item = SCREENS[currentScreenIdx];
    const altText = currentLang === "zh" ? item.altZh : item.altEn;
    if (heroImg) {
      heroImg.src = item.src;
      heroImg.alt = altText;
    }
    if (galleryImg) {
      galleryImg.src = item.src;
      galleryImg.alt = altText;
    }
    dotBtns.forEach((btn, i) => btn.classList.toggle("active", i === currentScreenIdx));
    galleryTabs.forEach((tab, i) => tab.classList.toggle("active", i === currentScreenIdx));
  }

  async function hydrateLatestRelease() {
    try {
      const resp = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!resp.ok) return;
      const data = await resp.json();
      const tag = data.tag_name || "v1.0.2";
      const pubDate = (data.published_at || "").slice(0, 10) || "Latest";
      const apkAsset = Array.isArray(data.assets)
        ? data.assets.find((a) => typeof a.name === "string" && a.name.endsWith(".apk"))
        : null;

      const navPill = document.getElementById("nav-version-pill");
      const heroBadge = document.getElementById("hero-release-badge");
      const heroBtn = document.getElementById("hero-download-btn");
      const dlVer = document.getElementById("dl-version");
      const dlSize = document.getElementById("dl-size");
      const dlDate = document.getElementById("dl-date");
      const dlApkBtn = document.getElementById("dl-apk-btn");
      const dlNotesBtn = document.getElementById("dl-notes-btn");
      const dlAssetName = document.getElementById("dl-asset-name");

      if (navPill) navPill.textContent = tag;
      if (heroBadge) heroBadge.textContent = tag;
      if (dlVer) dlVer.textContent = tag;
      if (dlDate) dlDate.textContent = pubDate;
      if (dlNotesBtn && data.html_url) dlNotesBtn.href = data.html_url;

      if (apkAsset) {
        const sizeMb = `${(apkAsset.size / (1024 * 1024)).toFixed(2)} MB`;
        if (dlSize) dlSize.textContent = sizeMb;
        if (heroBadge) heroBadge.textContent = `${tag} · ${sizeMb}`;
        if (heroBtn && apkAsset.browser_download_url) heroBtn.href = apkAsset.browser_download_url;
        if (dlApkBtn && apkAsset.browser_download_url) dlApkBtn.href = apkAsset.browser_download_url;
        if (dlAssetName) dlAssetName.textContent = `Asset: ${apkAsset.name} (${sizeMb})`;
      }
    } catch {
      // Offline or API rate-limited: graceful fallback to Releases page links already set in HTML.
    }
  }

  langBtn?.addEventListener("click", () => applyLang(currentLang === "zh" ? "en" : "zh"));
  themeBtn?.addEventListener("click", () => applyTheme(currentTheme === "dark" ? "light" : "dark"));
  dotBtns.forEach((btn) => btn.addEventListener("click", () => updateScreen(Number(btn.dataset.idx || 0))));
  galleryTabs.forEach((tab) => tab.addEventListener("click", () => updateScreen(Number(tab.dataset.idx || 0))));

  document.addEventListener("keydown", (e) => {
    if (e.key === "ArrowLeft") updateScreen(currentScreenIdx - 1);
    if (e.key === "ArrowRight") updateScreen(currentScreenIdx + 1);
  });

  applyTheme(currentTheme);
  applyLang(currentLang);
  hydrateLatestRelease();
})();
