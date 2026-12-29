# TeaGo 详细设计文档

本文档定义 `teago-app`（Room 数据模型、国标权数与成本算法、图片压缩规则）与 `teago-ob-plugin`（Obsidian 分区 Markdown 模板、Bases 视图规范）的具体实现细节。

---

## 1. Android Room 数据库设计（`TeaGoDatabase` v3）

### 1.1 `tea_items`（茶品主表）

| 字段名 | SQLite 类型 | 约束 / 说明 |
| :--- | :--- | :--- |
| `tea_id` | `TEXT` | **PK**，不可变主键，格式 `tea_<epochMillis>_<4位随机hex>`（例：`tea_1798438800000_a3f9`） |
| `name` | `TEXT` | 非空，茶品全称（例：`武夷山正岩老枞水仙`） |
| `category` | `TEXT` | 非空，枚举：`GREEN`（绿茶）/ `WHITE`（白茶）/ `YELLOW`（黄茶）/ `OOLONG`（乌龙茶）/ `BLACK`（红茶）/ `DARK`（黑茶） |
| `status` | `TEXT` | 非空，枚举：`WISHLIST`（种草）/ `DRINKING`（在喝）/ `AGING`（存茶）/ `FINISHED`（已喝完）/ `AVOID`（避雷） |
| `brand` | `TEXT` | 非空，默认 `""`，品牌或制茶师 |
| `origin` | `TEXT` | 非空，默认 `""`，产地 |
| `harvest_year` | `INTEGER` | 可空，采摘/生产年份（例：`2025`） |
| `standard_code` | `TEXT` | 非空，默认 `""`，执行标准号（例：`GB/T 18745-2006`） |
| `grade` | `TEXT` | 非空，默认 `""`，等级（如 `特级` / `一级` / `二级`） |
| `purchase_price` | `REAL` | 可空，购入总价（元） |
| `net_weight_g` | `REAL` | 可空，净含量（克） |
| `remaining_weight_g` | `REAL` | 可空，当前余量（克） |
| `cover_dry_ref` | `TEXT` | 可空，默认封面干茶照 `media:<sha256>` |
| `cover_liquor_ref` | `TEXT` | 可空，最近汤色照 `media:<sha256>` |
| `cover_leaf_ref` | `TEXT` | 可空，最近叶底照 `media:<sha256>` |
| `packaging_photos_json` | `TEXT` | 非空，默认 `"[]"`，包装正反面 1~2 张 `media:<sha256>` JSON 数组（v2 新增） |
| `ingredients` | `TEXT` | 非空，默认 `""`，配料（v2 新增） |
| `production_license` | `TEXT` | 非空，默认 `""`，食品生产许可证号（v2 新增） |
| `manufacturer` | `TEXT` | 非空，默认 `""`，生产厂名（v2 新增） |
| `manufacturer_address` | `TEXT` | 非空，默认 `""`，生产地址（v2 新增） |
| `raw_material_date` | `TEXT` | 非空，默认 `""`，原料日期（v2 新增） |
| `production_date` | `TEXT` | 非空，默认 `""`，生产日期（v2 新增） |
| `shelf_life` | `TEXT` | 非空，默认 `""`，保质期（v2 新增） |
| `storage_condition` | `TEXT` | 非空，默认 `""`，贮存条件（v2 新增） |
| `codex_entry_id` | `TEXT` | 非空，默认 `""`，关联《中国茶图鉴》词条 ID（v3 新增） |
| `codex_entry_name` | `TEXT` | 非空，默认 `""`，关联《中国茶图鉴》词条名（v3 新增） |
| `latest_gb_score` | `REAL` | 可空，最近一次品饮的国标加权分（保留 1 位小数） |
| `latest_personal_score` | `INTEGER` | 可空，最近一次品饮的个人喜爱分（`0~100`） |
| `repurchase_intent` | `TEXT` | 非空，默认 `UNDECIDED`，枚举：`MUST_BUY`（强烈复购）/ `NEUTRAL`（随缘）/ `AVOID`（避雷）/ `UNDECIDED`（未定） |
| `flavor_tags_json` | `TEXT` | 非空，默认 `"[]"`，聚合最近评测的风味标签 JSON 数组 |
| `created_at` | `TEXT` | 非空，ISO-8601 UTC/带偏移时间戳 |
| `updated_at` | `TEXT` | 非空，ISO-8601 时间戳（每次茶卡或下属评测变更均刷新） |
| `is_deleted` | `INTEGER` | 非空，默认 `0`（软删除标记，同步后供墓碑处理） |

### 1.2 `tasting_sessions`（品饮评测记录表，支持一茶多评）

| 字段名 | SQLite 类型 | 约束 / 说明 |
| :--- | :--- | :--- |
| `session_id` | `TEXT` | **PK**，格式 `sess_<epochMillis>_<4位随机hex>` |
| `tea_id` | `TEXT` | **FK** → `tea_items.tea_id`（`ON DELETE CASCADE`），索引列 |
| `tasted_at` | `TEXT` | 非空，ISO-8601 品饮时间 |
| `vessel` | `TEXT` | 非空，枚举：`EVAL_CUP`（审评杯）/ `GAIWAN`（盖碗）/ `ZISHA`（紫砂壶）/ `MUG`（大杯） |
| `leaf_grams` | `REAL` | 可空，投茶量（g） |
| `water_temp_c` | `INTEGER` | 可空，水温（℃） |
| `volume_ml` | `INTEGER` | 可空，容器容量（ml） |
| `score_shape` | `INTEGER` | 非空，`60~100` 外形得分 |
| `score_liquor_color` | `INTEGER` | 非空，`60~100` 汤色得分 |
| `score_aroma` | `INTEGER` | 非空，`60~100` 香气得分 |
| `score_taste` | `INTEGER` | 非空，`60~100` 滋味得分 |
| `score_infused_leaf` | `INTEGER` | 非空，`60~100` 叶底得分 |
| `gb_weighted_score` | `REAL` | 非空，按茶类权数计算后的国标加权分（保留 1 位小数） |
| `personal_score` | `INTEGER` | 非空，`0~100` 个人喜爱分 |
| `endurance` | `TEXT` | 非空，枚举：`FIVE_PLUS`（5泡+）/ `EIGHT_PLUS`（8泡+）/ `TEN_PLUS`（10泡+） |
| `aftertaste` | `TEXT` | 非空，枚举：`WEAK`（弱）/ `MEDIUM`（中）/ `STRONG`（强） |
| `caffeine_level` | `TEXT` | 非空，枚举：`LOW`（低）/ `MEDIUM`（中）/ `HIGH`（高） |
| `repurchase_intent` | `TEXT` | 非空，枚举：`MUST_BUY` / `NEUTRAL` / `AVOID` |
| `flavor_tags_json` | `TEXT` | 非空，默认 `"[]"`，风味标签 JSON 字符串数组 |
| `notes` | `TEXT` | 非空，默认 `""`，品饮短评 |
| `dry_photo_ref` | `TEXT` | 可空，`media:<sha256>` |
| `liquor_photo_ref` | `TEXT` | 可空，`media:<sha256>` |
| `leaf_photo_ref` | `TEXT` | 可空，`media:<sha256>` |
| `updated_at` | `TEXT` | 非空，ISO-8601 时间戳 |

### 1.3 `media_assets`（本地媒体索引表）

| 字段名 | SQLite 类型 | 约束 / 说明 |
| :--- | :--- | :--- |
| `sha256` | `TEXT` | **PK**，64 位小写十六进制 SHA-256 |
| `local_path` | `TEXT` | 非空，App 私有目录相对路径（`media/<sha256>.webp`） |
| `mime_type` | `TEXT` | 非空，默认 `"image/webp"` |
| `width` | `INTEGER` | 非空，压缩后宽度（px） |
| `height` | `INTEGER` | 非空，压缩后高度（px） |
| `byte_size` | `INTEGER` | 非空，文件字节数 |
| `created_at` | `TEXT` | 非空，ISO-8601 时间戳 |

> **聚合刷新规则**：每次新增、编辑或删除 `tasting_sessions` 后，Repository 在同一事务内按 `tasting_sessions.tasted_at DESC` 取最新一条评测，同步刷新 `tea_items` 的 `latest_gb_score`、`latest_personal_score`、`repurchase_intent`、`flavor_tags_json`、`cover_*_ref`（优先最新评测图，空缺时保留原有封面）与 `updated_at`。

---

## 2. 国家标准规则引擎与内置词库

### 2.1 `GB/T 23776-2018` 五项因子权重矩阵（`GbScoringEngine`）

| 茶类枚举 | 中文名 | 外形 | 汤色 | 香气 | 滋味 | 叶底 | 合计 |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `GREEN` | 绿茶 | 25% | 10% | 25% | 30% | 10% | 100% |
| `WHITE` | 白茶 | 25% | 10% | 25% | 30% | 10% | 100% |
| `YELLOW` | 黄茶 | 25% | 10% | 25% | 30% | 10% | 100% |
| `OOLONG` | 乌龙茶 | **20%** | 10% | **30%** | 30% | 10% | 100% |
| `BLACK` | 红茶 | 25% | 10% | 25% | 30% | 10% | 100% |
| `DARK` | 黑茶 | 25% | 10% | 25% | 30% | 10% | 100% |

计算公式（四舍五入保留 1 位小数）：
```text
gbWeightedScore = round1(
    shape * wShape + liquorColor * wColor + aroma * wAroma + taste * wTaste + infusedLeaf * wLeaf
)
```

### 2.2 常用地理标志与茶叶产品执行标准快选表（`TeaDictionaries`）

- **绿茶**：`GB/T 18650 龙井茶`、`GB/T 14456.1 绿茶`、`GB/T 18957 黄山毛峰`、`GB/T 19460 洞庭碧螺春`
- **白茶**：`GB/T 22291 白茶`、`GB/T 32743 政和白茶`
- **黄茶**：`GB/T 32719.4 黄茶`、`GB/T 19697 君山银针`
- **乌龙茶**：`GB/T 18745 武夷岩茶`、`GB/T 19598 安溪铁观音`、`GB/T 30357.6 凤凰单丛`、`GB/T 30357.1 乌龙茶`
- **红茶**：`GB/T 13738.2 工夫红茶`、`GB/T 22112 祁门红茶`、`GB/T 22113 坦洋工夫`
- **黑茶**：`GB/T 22111 普洱茶`、`GB/T 9833.1 紧压茶`、`GB/T 32719.5 黑茶`

### 2.3 风味轮内置标签库（基于 `GB/T 14487-2017` 与 `T/CTSS 58-2022`，8 大家族 128 词）

| 色彩家族 | 色系 | 代表风味词（共 128 词，详情与评茶统一分色） |
| :--- | :---: | :--- |
| `花香` | 胭脂粉 | 兰花香、栀子花、桂花香、蜜兰香、茉莉香、玫瑰香、玉兰香、杏花香、水仙花、山野花香、荷花香、芝兰香、野菊香等（16 词） |
| `果香` | 柑橘橙 | 蜜桃香、柑橘香、熟果香、枣香、干桂圆、荔枝香、青苹果、梅子香、杏干香、葡萄香、百香果、陈皮香等（16 词） |
| `甜香乳香` | 蜂蜜金 | 毫香、蜜香、冰糖甜、焦糖甜、蔗糖甜、麦芽糖、奶油乳香、米汤香、红薯甜、烤红薯、糖炒栗子、花蜜甜等（14 词） |
| `清鲜植草` | 竹叶绿 | 嫩栗香、熟栗香、豆香、炒豆香、清香、青草香、竹叶香、海苔香、芦苇叶、松针香、薄荷清凉、粽叶香、鲜爽等（15 词） |
| `焙火木质` | 炭焙褐 | 焙火香、炭焙香、轻火香、中足火、锅巴香、坚果香、木质香、老枞木味、松烟香、矿物质感、肉桂辛香等（15 词） |
| `陈韵菌药` | 沉香紫 | 陈香、药香、樟香、参香、槟榔香、糯米香、枣木陈香、菌花香、金花香、仓香、梅子陈韵、沉香等（14 词） |
| `汤感韵味` | 青瓷绿 | 醇厚、甘醇、浓强、清甜、顺滑、绵柔、稠厚米汤感、饱满、水路细腻、回甘生津、喉韵深长、岩韵、茶气足等（20 词） |
| `常见弊病` | 朱砂红 | 青涩、青草腥、苦涩不化、锁喉、燥感、高火焦味、闷味、水味、淡薄、粗老、陈杂味、堆味、仓霉味、酸馊等（18 词） |

> 评茶页自动按当前茶类置顶 14 个高频词（`★ 本茶常用`），并提供交互式 8 扇区风味轮抽屉、实时搜词与 `TeaCustomFlavorsStore` 自定义风味词持久化复用。

### 2.4 单泡成本估算公式（`TeaCostCalculator`）

- 默认单泡投茶基数：`5.0g`（`TEA_DEFAULT_BREW_GRAMS = 5.0`）。
- 当 `purchasePrice != null && purchasePrice >= 0 && netWeightG != null && netWeightG > 0`：
  - `pricePerGram = purchasePrice / netWeightG`
  - `pricePerBrew = pricePerGram * 5.0`
- 若 `netWeightG <= 0` 或为空，安全返回 `null`（UI 展示 `—`），严禁除零或显示 `NaN` / `Infinity`。

---

## 3. 图片采集与压缩规范（`TeaPhotoEncoder`）

1. 支持 CameraX 现拍与系统相册（Photo Picker）导入。
2. 读取 EXIF `Orientation` 标签完成自动旋转纠偏。
3. 等比缩放至长边 ≤ `1600px`（原图更小时不放大）。
4. 编码为 `Bitmap.CompressFormat.WEBP_LOSSY`（API 30+）或 `WEBP`（API 29），质量 `82`。
5. 对最终编码字节流计算 **64 位小写 SHA-256**，写入 `filesDir/media/<sha256>.webp` 并插入 `media_assets`（已存在同哈希文件时直接复用，零重复落盘）。

---

## 4. Obsidian 分区 Markdown 与 Bases 设计

### 4.1 笔记文件命名与主键定位

- 初次写入目标目录 `28-Tea/teas/` 时，使用安全清洗后的茶名作为文件名（如 `武夷山正岩老枞水仙.md`，冲突时追加 `tea_id` 后 4 位）。
- 后续同步时，插件扫描 `28-Tea/` 内所有 `.md` 文件解析 Frontmatter `tea_id` 建立内存索引 `Map<teaId, TFile>`：**即使用户在 Obsidian 里重命名了文件或移入子文件夹，仍精准更新原文件**，绝不生成重复文件。

### 4.2 标准 Markdown 分区模板

```markdown
---
tea_id: tea_1798438800000_a3f9
type: tea
name: 武夷山正岩老枞水仙
category: 乌龙茶
status: 在喝
brand: 海堤
origin: 武夷山
year: 2025
standard: GB/T 18745-2006
grade: 一级
price: 165
weight_g: 100
remaining_g: 35
price_per_gram: 1.65
gb_score: 89.5
personal_score: 92
repurchase: 强烈复购
flavor_tags:
  - 兰花香
  - 焙火香
  - 岩韵
updated_at: 2026-12-28T14:20:00+08:00
---

# 武夷山正岩老枞水仙

<!-- TEAGO:AUTO:START -->
> [!info] TeaGo 同步档案（此区块由 TeaGo 自动维护，请勿在标记内手写内容）
> **状态**：在喝 ｜ **茶类**：乌龙茶 ｜ **标准**：`GB/T 18745-2006`（一级）
> **成本**：购入 `¥165` / `100g`（`¥1.65/g` · 约 `¥8.25/泡`）｜ **余量**：`35g`
> **双轨评分**：国标加权 **89.5**（GB/T 23776）｜ 个人喜爱 **92**（强烈复购）

## 茶样留影

| 干茶 | 汤色 | 叶底 |
| :---: | :---: | :---: |
| ![[28-Tea/assets/<sha256_dry>.webp\|220]] | ![[28-Tea/assets/<sha256_liquor>.webp\|220]] | ![[28-Tea/assets/<sha256_leaf>.webp\|220]] |

## 最新国标五因子审评

| 审评因子 | 权重 | 得分 |
| :--- | :---: | :---: |
| 外形 | 20% | 88 |
| 汤色 | 10% | 90 |
| 香气 | 30% | 91 |
| 滋味 | 30% | 90 |
| 叶底 | 10% | 86 |

## 品饮记录时间线

### 2025-05-12 · 盖碗 110ml · 7g · 100℃
- **评分**：国标 `89.5` ｜ 个人喜爱 `92` ｜ 耐泡 `8泡+` ｜ 回甘 `强` ｜ 咖啡因刺激 `低`
- **风味**：#兰花香 #焙火香 #岩韵
- **笔记**：前三泡兰花香显，四泡后木质枞味出，汤感醇厚回甘持久。
<!-- TEAGO:AUTO:END -->

## 个人随笔与外部评测

<!-- 此标题及以下区域归用户自由编辑，TeaGo 同步时绝不修改 -->
```

> **分区替换规则**：更新已存在笔记时，仅用合并后的托管 YAML 字段刷新 Frontmatter（保留用户额外添加的自定义 Frontmatter 字段如 `aliases`、`cssclasses` 或关联健康链接），并用新渲染块替换 `<!-- TEAGO:AUTO:START -->` 到 `<!-- TEAGO:AUTO:END -->` 之间的内容；若文件中缺少标记，则在 Frontmatter 之后安全追加，绝不覆盖现有正文。托管块末尾同时内嵌一行紧凑注释 `<!-- TEAGO:DATA:v1 <base64> -->` 用于 Obsidian → App 恢复包无损还原多条品饮记录。

### 4.3 `28-Tea/Tea-Cabinet.base` 原生视图规划

插件初始化时自动生成 `28-Tea/Tea-Cabinet.base`（若文件已存在则不覆盖用户自定义修改），默认包含以下视图：
1. **在喝茶柜**（Table）：过滤 `type == "tea" && status == "在喝"`，展示名称、茶类、克价、余量、国标分、喜爱分、复购。
2. **双轨高分榜**（Table）：按 `gb_score` / `personal_score` 降序对比。
3. **性价比口粮茶**（Table）：过滤 `price_per_gram > 0`，按 `price_per_gram` 升序 + `personal_score` 筛选。
4. **茶类图鉴卡片**（Cards）：按 `category` 分组展示封面与风味标签。
5. **种草与避雷池**（Table）：过滤 `status == "种草" || status == "避雷"`。

---

## 5. 茶叶包装视觉识别（`TeaPackagingVisionService`）

- **配置与密钥隔离**：`TeaAiSettingsStore` 读取用户在本机弹窗保存的 `visionBaseUrl`、`visionApiKey`、`visionModel`，留空时回退 `teago-app/local.properties` 注入的 `BuildConfig.VISION_*`（均被 `.gitignore` 排除）。内置 DeepSeek、阿里云百炼、智谱、硅基流动、OpenRouter 预设。
- **调用与防盲答约束**：支持 1~2 张包装正反面照片（EXIF 纠偏后压至长边 ≤ `1280px` JPEG Data URL），对 DeepSeek 非 `reasoner` 模型默认注入 `thinking: {"type":"disabled"}` 并在 400/422 时回退；严格检测纯文本模型拒答话术，禁止静默降级盲答。
- **抽取结构与空项补齐**：严格解析 RFC 8259 JSON（`name`、`category`、`brand`、`origin`、`harvestYear`、`standardCode`、`grade`、`netWeightG`），仅回填表单当前为空的字段，完整保留用户已手填内容。
