# TeaGo 版本变更日志（CHANGELOG）

本文件记录 `teago-app`、`teago-ob-plugin` 与项目文档体系的语义化版本演进（`MAJOR.MINOR.PATCH` + Android `versionCode`）。

---

## [1.3.3] - 2027-01-01（`teago-app` `1.3.3` `versionCode = 14` / `teago-ob-plugin` `1.1.0` / 同步协议 `v1.1`）
**Obsidian 同步协议 `v1.1` 全量对齐、泡茶倒计时清磬提示音与新用户示例茶体验包**
- **双端同步契约升级至 `v1.1`（`docs/contracts/v0.1-sync-contract.md`）**：
  - 正式对齐 `PUERH` 独立普洱茶、4 档物理状态（历史 `AVOID` 归口为 `FINISHED` + `避坑`）、4 档主观口碑（`必囤/口粮/无感/避坑/未标`）、`THREE_PLUS`/`NONE` 枚举与茶卡/功夫泡扩展字段（`purchaseChannel`、`craftFeatures`、`evalMode`、`gbEvalProfile`、`factorSelections`、`waterType`、`wakingState`、`steepCurve`、`isBestBrew`）；
  - `GET /api/v1/sync/ping` 新增可选 `protocolVersion: "1.1"` 与 `pluginVersion: "1.1.0"`，新增第 10 个可选端点 `POST /api/v1/sync/restore-bundles/{bundleId}/progress`（App 侧容错上报，保持向后兼容 `1.0.0`）。
- **`teago-ob-plugin` 升级至 `1.1.0`（`types.ts` + `ZonedTeaNoteRenderer.ts` + `BasesTemplateGenerator.ts` + `LanAddressDetector.ts` + `LanSyncServer.ts` + 弹窗与设置）**：
  - **渲染与国标对齐**：支持 `GB/T 23776-2018` 表 4 全 11 类权数（修正乌龙茶为 `20/5/30/35/10`、新增紧压茶/花茶/粉茶等），支持 `factorSelections` 分档评语列；`DAILY` 日常品饮严格隔离，不再渲染国标审评表或输出假 `85.0`；新增「`## ★ 最佳泡法`」、购入渠道/工艺特征、前中后段出汤曲线及单次品饮照渲染；Frontmatter 停止生成僵尸 `remaining_g: null`；
  - **新版 Bases 与国标速查**：`Tea-Cabinet.base` 升级为 `在喝茶柜`、`必囤与口粮榜`、`双轨高分榜`、`存茶陈化仓`、`茶类图鉴卡片`、`种草与避坑池`，国标速查补齐独立普洱茶与表 4 全部 11 类权数；插件设置页新增「更新 Bases 视图与国标速查（自动备份旧版）」手动按钮，默认初始化仍绝不覆盖已有文件；
  - **抗干扰与弹窗体验**：过滤 Clash/Mihomo/Tailscale/WireGuard/WSL 等代理及虚拟网卡并剔除 `198.18.0.0/15` fake-ip 网段；扫码与恢复弹窗新增过期倒计时、「刷新二维码」按钮与防火墙提示，恢复下载图片自动推流进度并在完成后更新至 100%。
- **Android 端同步体验与稳定性升级（`TeaGoLanSyncClient` + `SyncDtos` + `TeaGoSyncSheet`）**：
  - 修复 `SyncJsonMapper.encodeSession` 将 `UNDECIDED` 强转为 `NEUTRAL` 的语义问题；
  - 重构 `probeFirstAvailableUrl` 为基于 `Channel` 的真并发竞速（并拦截 `198.18.0.0/15` 虚网段），解决首路快速失败退化串行卡顿问题；推送失败时向 OB 弹窗上报失败状态，跳过本地缺失图片并明确计数；
  - 恢复确认抽屉增加前 6 款茶名预览清单，恢复全流程实时回传拉图/写库/完成/失败进度给 OB 弹窗。
- **泡茶倒计时「温润清磬/茶铃」声音提示（`TeaBrewChimePlayer` + `QuickTastingTabScreen` + `TastingEvalScreen` + `TeaGoNavHost`）**：
  - 纯代码 `AudioTrack` 合成双音清磬泛音余韵（`880 Hz → 1318.5 Hz`，零外部音频与权限依赖，尊重系统静音/震动模式）；
  - 同时覆盖「茶桌 · 泡茶台」全局倒计时与「评茶页」内嵌倒计时（日常/国标模式），茶桌计时卡右上角提供持久化响铃/静音切换图标。
- **新用户内置示例茶体验包（`TeaSampleCatalog` + `TeaSampleOnboardingDialog` + `TeaCabinetScreen` + `TeaSettingsScreen` + `TeaRepository`）**：
  - 内置「普洱专场体验（3 款）」与「七大茶类全体验（7 款）」及配套压缩茶照，支持空茶柜弹窗或茶柜/设置页随时导入、单茶类补入与一键无损清空（不影响用户自建茶卡）；
  - 局域网同步至 Obsidian 时自动排除 `tea_sample_*` 示例茶，茶账本统计在存在自建茶卡时自动剔除示例茶避免污染真实花销与口碑数据。

---

## [1.3.2] - 2027-01-01（`teago-app` `1.3.2` `versionCode = 13` / `teago-ob-plugin` `1.0.0` 保持向后兼容）
**新手泡茶流程动画剧场、3D 惯性手感、茶谱顺序调整与《中国茶图鉴》书目致谢**
- **「新手泡茶指南」全套交互动画升级（`TeaBrewFlowAnimationStage` + `TeaVessel3DCanvas` + `TeaBeginnerDiagrams` + `BeginnerGuideScreen`）**：
  - 「懂流程」Tab 顶部新增固定 `222.dp` 交互式泡茶流程动画剧场，按「日常懒人泡（3 步）」与「标准功夫泡（6 步）」及 7 大茶类实时联动汤色渐变、高冲/低斟手法、留缝散热与读秒圆环，支持连播/单步切换及点击步卡双向定位；
  - 3D 器皿舞台新增切换入场缓旋、拖拽松手惯性阻尼、平滑复位与盖碗/飘逸杯一键弹簧「拆开/合拢」，俯视茶席为选中节点及壶承增加扩散波纹；
  - 「不踩坑」新增盖碗「正确·捏外沿 vs 错误·抓碗肚」动态对比与 75°C–100°C「看水泡判水温」烧水气泡互动模拟器。
- **茶谱顺序优化与《中国茶图鉴》书目致谢（`TeaCodexScreen` + `TeaSettingsScreen` + 双语 README）**：
  - 茶谱四段顺序调整为 `名茶图鉴 | 国标速查 | 茶学速读 | AI 问茶`（默认进入首屏为名茶图鉴，AI 问茶置于最末位并同步更新「已点亮」徽章索引）；
  - 在 `README.md`、`README.en.md` 致谢章节及 App 设置「关于 TeaGo → 参考标准、书目致谢与隐私说明」中补充李韬著《中国茶图鉴》（江苏凤凰科学技术出版社，2021 年 3 月，ISBN `978-7-5713-1380-7`）参考书目署名与开源茶学致谢。

---

## [1.3.1] - 2027-01-01（`teago-app` `1.3.1` `versionCode = 12` / `teago-ob-plugin` `1.0.0` 保持向后兼容）
**泡茶台多泡闭环、图鉴模糊引用、无 Key 网页 AI 导入、新手舞台定高修复与在线检查更新**
- **泡茶台全局防漂移计时与多泡流程闭环（`TeaBrewTimerController` + `TeaBrewPlanBuilder` + `QuickTastingTabScreen`）**：
  - 将泡茶计时状态升级至 `AppContainer` 应用级单调时钟（`SystemClock.elapsedRealtime()`），切页、切 Tab 或熄屏不重置不漂移；离开「茶桌」时底栏显示实时倒计时 / `出汤` 徽标并在到点时震动 + Toast 提醒；
  - 支持点击大号计时数字或 `+ 自定义` 弹窗设置任意分秒（内置 `90s / 2分 / 3分(国标) / 5分(国标)` 快选）及 `-5s / +5s` 运行中不中断微调；
  - 选茶上桌或从茶卡详情页（「★ 最佳泡法 / 图鉴推荐 / AI 速查 / 茶类默认」）点「开泡」直达茶桌，按优先级自动生成「可选润茶 + 第 1~8+ 泡递增秒数」流程，泡完点 `记入茶卡 →` 自动带出汤节奏（`SteepCurveRecord`）与器具水温进评茶页。
- **新建茶卡前置图鉴引用、模糊搜索优化与无 Key 网页 AI 兜底**：
  - 将「从《中国茶图鉴》快速引用品种」上移至基础信息卡片顶部，选中后自动补齐空白茶名、茶类与产区（绝不覆盖已有手填内容）；
  - 优化 `TeaCodexMatcher.searchEntries` 与 `CodexPickerDialog`：移除 40 条截断限制，包含搜索字的所有茶均展示，并按「完全 > 前缀 > 连续包含 > 全字子序列/无序 > 产地子类 > 部分字」严格排序；
  - 在 `PackagingOcrCard` 底部新增折叠式无 Key 网页 AI 兜底入口，提供「复制识图提示词」与「粘贴 JSON 导入」（自动剥离 Markdown 围栏、前后说明、中文全角引号与尾随逗号）。
- **新手指南舞台定高修复与应用内在线更新**：
  - 统一锁定新手指南 `TeaVessel3DStage`、`TeaToolVectorDiagram` 与 `InteractiveTeaTableMap` 舞台高度为 `242.dp`，消除在马克杯、飘逸杯、盖碗与俯视茶席间切换时的高度跳动；
  - 新增应用内更新检查与 APK 下载安装控制器（`TeaAppUpdateController` + `TeaUpdateDialog` + `scripts/generate-update-manifest.py` + `scripts/publish-cnb-release.py`）。

---

## [1.3.0] - 2027-01-01（`teago-app` `1.3.0` `versionCode = 11` / `teago-ob-plugin` `1.0.0` 保持向后兼容）
**「新手泡茶指南」、纯 Compose 3D 器皿交互拆解与茶桌一键开泡**
- **离线新手科普与实操目录（`TeaBeginnerCatalog`）**：
  - 梳理 12 件实用器皿与茶席工具（零门槛 2 件、功夫核心 4 件、进阶与工具 6 件），逐件提供「用来干嘛 / 新手买不买 / 家里怎么平替 / 防踩坑提示」；
  - 构建「日常懒人泡（3 步）」与「标准功夫泡（6 步）」双路径实操步骤，实时联动 7 大茶类（绿/白/黄/乌龙/红/黑/普洱）的水温、投茶量、润茶判断与首泡秒数；
  - 收录 3 个无秤/无温度计家用土办法及 6 大常见翻车速救卡。
- **纯 Compose 轻量 3D 旋转体引擎与茶席交互图解（`TeaVessel3DCanvas` + `TeaBeginnerDiagrams`）**：
  - 零外部 3D 依赖、全动态适配浅/深色（「墨松茶室」）与 6 套茶席主题；
  - 8 件核心器皿支持手指 360° 拖拽旋转、青瓷/线稿切换与一键复位，盖碗（「天盖·人碗·地托」）与飘逸杯（「茶水分离内胆与开关」）支持 0%–100% 滑块爆炸拆解及 3D 引线标注；
  - 4 件茶席工具配备同风格 2D 矢量结构线稿，并新增交互式俯视茶席摆台图与盖碗「三指防烫握法」结构图解。
- **全屏专题页、双主入口与两处克制微触点（`BeginnerGuideScreen` + `TeaGoNavHost` + `QuickTastingTabScreen`）**：
  - 「茶桌」顶栏右侧与「茶谱 → 茶学速读」首屏提供显眼入口，「茶柜」0 茶空状态与「评茶页 → 器具行 `?` 按钮」提供轻量直达（老茶客日常零干扰）；
  - 「懂流程」支持一键带当前茶类推荐首泡秒数跳回「茶桌」功夫泡计时器并展示参数提示条；不改动 Room 数据库与 Obsidian 同步契约。

---

## [1.2.0] - 2027-01-01（`teago-app` `1.2.0` `versionCode = 10` / `teago-ob-plugin` `1.0.0` 保持向后兼容）
**多配色方案主题体系、「墨松茶室」深色模式与设置页自定义主色**
- **外观配色持久化与动态色盘引擎（`TeaThemeStore` + `TeaGoTokens` + `TeaGoTheme`）**：
  - 新增 `TeaThemeStore`（SharedPreferences），支持拖动 HSV 滑块零磁盘 I/O 实时预览并在松手时落盘；
  - 重构 `TeaGoColors` 为基于 `LocalTeaGoPalette` 的动态 `@Composable @ReadOnlyComposable` 令牌读取，全应用页面零破坏响应配色与深浅切换，`MainActivity` 联动系统状态栏与导航栏亮/暗图标；
  - 落地「墨松茶室（`#161A18` + `#6AD0A2`）」深色模式与 `TeaGoCategoryPalette` / `TeaGoStatusPalette` / `InteractiveFlavorWheelCanvas` / `FlavorTagChip` 深色对比度自适应；
  - 内置 6 套东方茶席预设（宣纸青瓷 / 琥珀岩韵 / 祁红朱砂 / 青花靛蓝 / 紫砂古韵 / 松烟极简）与自定义主色派生（自动压低过亮主容器亮度保证白字可读，「琥珀岩韵」副轨自动切为互补青瓷绿）；
  - 支持 3 档页面底色风格（`宣纸暖白` / `素雅纯净` / `主色微染`）。
- **全屏设置「外观配色」交互（`TeaThemeSettingsSection` + `TeaSettingsScreen`）**：
  - 设置页顶部升级为 `AI 配置 | 外观配色 | 关于 TeaGo` 三段切换；
  - 「外观配色」内置实时迷你茶卡预览、显示模式切换（浅色/深色/跟随系统）、2 列 3 色圆点预设网格、自定义主色调节器（8 茶席快捷色点 + HSV 三轴滑块 + `#RRGGBB` HEX 应用）、底色风格切换与一键恢复默认宣纸青瓷。

---

## [1.1.0] - 2027-01-01（`teago-app` `1.1.0` `versionCode = 9` / `teago-ob-plugin` `1.0.0` 保持向后兼容）
**产品全景重构：茶柜瘦身与茶账本洞察、茶桌双模式功夫泡评茶、双通道 DeepSeek「AI 问茶」**
- **茶柜与建卡重构（Phase 1）**：
  - 物理状态精简为 4 档（`种草 / 在喝 / 存茶 / 已喝完`），移除状态中语义重复的 `避雷`，Room `v6`（`MIGRATION_5_6`）自动将历史 `AVOID` 迁移为 `已喝完 + 避坑`；
  - 新增独立「普洱茶」分类（`PUERH`，不混入黑茶 `DARK`），迁移旧库中普洱茶记录并同步更新建卡、筛选、图鉴、国标（`GB/T 22111`）与 AI 识图映射；
  - 个人主观口碑色标固定使用默认 4 档（`必囤 / 口粮 / 无感 / 避坑 / 未标`），取消自定义配色入口，支持首页与评茶页直选；
  - 移除建卡表单断链的「当前余量 (g)」输入，新增高价值字段「购入渠道/来源」与「季别/工艺特征」（AI 拍包装同步提取）；
  - 茶柜首页升级：顶部茶类筛选重构为 **2×4 无拖动矩阵**（全部 + 7 大茶类，含色点与实时计数），升级为**全色环高区分度茶类色板**及 4 档状态语义分色，顶栏图标语义分层；新增**智能默认**（在喝 > 存茶 > 种草 > 已喝完）、**按茶类归类**（含分组头）共 8 种排序并支持**持久化记忆排序与列表/网格视图**，提供口碑快筛与轻量「茶账本洞察」抽屉；
- **茶桌工作台与双模式功夫泡评茶（Phase 2）**：
  - 底栏 C 位「记茶」升级为「茶桌」工作台，内置独立功夫茶分泡计时器、`在喝/存茶` 优先开泡条与点击直编品饮时间线；
  - 评茶页拆分为「日常品饮（30 秒轻记）」与「国标审评（GB/T 23776）」双模式，日常品饮不生成也不覆盖茶卡国标分；
  - 恢复紧凑单行「本次留影（可选）」三小槽，支持在评茶页直接标定 4 档口碑，新增「冲泡用水」「醒茶/润茶」「前中后段出汤变化」与「★ 最佳泡法记忆」一键复用；
  - 日常品饮计时器与茶桌工作台统一为功夫泡秒级计时（`5s / 8s / 10s / 15s / 20s / 30s / 45s / 60s` 与 1~12 泡），国标审评模式明示「国标审评 · 实验室强浸提审评法，非日常饮用泡法」，避免与日常泡法混淆；
  - 内置「AI 冲泡排障调参」助手，结合茶卡与当泡参数快速给出下一泡调参建议。
- **AI 双通道、全屏设置中心与茶谱重构（Phase 3）**：
  - 顶栏设置图标升级为标准齿轮，原设置弹窗升级为独立全屏「设置与关于中心」（`AI 配置 | 关于 TeaGo`），取消口碑四色自定义，新增版本历程、本地数据概览/安全清缓存、参考国标与隐私声明及项目外链（官网/GitHub/Releases/GPL-3.0）；
  - `TeaAiSettingsStore` 升级为 `Vision 识图 + DeepSeek 文本问茶` 双通道（双 Key 独立 AES-256-GCM 加密，未单配问茶时优雅回退复用识图配置），并支持自定义与一键恢复多维度专业评茶师默认提示词；
  - 茶谱重构为 `AI 问茶 | 名茶图鉴 | 国标速查 | 茶学速读` 4 段（合并原泡茶茶学与茶学祛魅）；`AI 问茶` 支持场景快问、`@引用茶柜茶卡` 与本地轻量对话持久化。

---

## [1.0.3] - 2026-12-29（`teago-app` `1.0.3` `versionCode = 8` / `teago-ob-plugin` `1.0.0` 暂未改动）

### 新增与丰富（`teago-app` & `site` & `docs`）
- **4 段式茶谱（`TeaCodex`）与茶学实验室**：新增 `TeaCultureCatalog.kt`，补充 6 大茶类氧化光谱与工艺路径、5 档茶多酚/氨基酸适饮风味带、16 条茶学误区与辟谣，以及 7 篇「茶学深读」科普文章；`TeaCodexScreen` / `TeaCodexSections` 升级为 4 Tab 导航（`总纲` / `工艺图鉴` / `冲泡百科` / `误区辟谣`）并内置交互式茶学实验室卡片。
- **产品发布页与文档重构**：重新设计 `site/` 发布页（宣纸微噪点与青瓷流光背景、毛玻璃卡片、双层固定手机交互舞台、工艺氧化与误区辟谣互动实验室），配备定制宣纸青瓷棚拍产品模拟图与真实 App 交互 UI 模拟器（含 `AI 识茶` 与 `茶情速查`），新增 4 张同步最新 UI 的矢量示意图（`ui-01-cabinet.svg` ~ `ui-04-ai.svg`），重构中英文 `README.md` 与 `README.en.md` 聚焦搜茶、评茶、记茶、茶谱与 AI 联动。

---

## [1.0.2] - 2026-12-29（`teago-app` `1.0.2` `versionCode = 7` / `teago-ob-plugin` `1.0.0` 暂未改动）
**中英双语 GitHub 门面、独立宣纸青瓷官网（GitHub Pages）与自动化精品 Release 发布页**
- **仓库门面与共享视觉资产（`README` + `site/assets/`）**：
  - 定制亮/暗双模式矢量 Banner（`teago-banner-light.svg` / `teago-banner-dark.svg`），并在 `site/assets/screenshots/` 建立共享界面图集；
  - 重写中文 [README.md](../README.md)、新增英文 [README.en.md](../README.en.md)，同步更新 `teago-app` 与 `teago-ob-plugin` 模块说明文档。
- **GitHub Releases 自动美化发布页（CI）**：
  - 新增 `scripts/generate-release-notes.py` 与 `.github/release.yml`，升级 `.github/workflows/release-apk.yml`：每次打标发布时自动提取对应版本 `CHANGELOG.md` 亮点，生成含官网入口、Android 安装与 HyperOS 提示、双端兼容矩阵及 SHA-256 校验块的精品发布页正文。
- **独立 GitHub Pages 宣传官网（`site/` + `deploy-pages.yml`）**：
  - 上线零构建依赖纯静态宣纸青瓷官网，支持亮/暗双主题、中/英双语切换、手机框 4 屏交互轮播、Obsidian 分区所有权示例及最新 Release APK 直链动态拉取，并接入 `deploy-pages.yml` 自动部署。
- **规划与工程治理**：
  - 在 `docs/TODOLIST.md` 新增「设置页增加版本信息与更新说明」P1 待办；同步 `AGENTS.md` 轻量化按需测试规范。

## [1.0.1] - 2026-12-29（`teago-app` `1.0.1` `versionCode = 6` / `teago-ob-plugin` `1.0.0` 暂未改动）
**桌面图标长按快捷识茶录入与国标审评选项化升级（Android 端）**
- **桌面长按静态快捷方式（`teago-app`）**：
  - 新增 `拍照录入` 与 `快速识茶` 2 项桌面长按快捷入口（`res/xml/shortcuts.xml` + `MainActivity` 冷/热启动单次路由消费，App 内保持原有界面不新增按钮）；
  - `拍照录入` 直达新建茶卡并自动拉起相机，拍完第 1 张照片若已配置 AI 视觉模型自动识图填表，仍支持补拍第 2 张；
  - `快速识茶` 新增独立阅后即焚识茶页（`TeaQuickIdentifyService` + `QuickIdentifyScreen`），支持包装/干茶/茶汤/茶饼棉纸通用识茶、补拍/相册选图、图鉴自动联动、多轮 AI 追问及一键「收入种草 / 收入茶柜（在喝）」。
- **评茶页国标选项化、留影暂隐与口感扩充（`teago-app` + 契约）**：
  - 评测页通过显式开关 `ENABLE_TASTING_PHOTO_CAPTURE = false` 暂时隐藏「茶样留影」入口，保留底层逻辑与详情页四态画廊以便后续恢复；
  - 新增 `GbFactorReviewCatalog`，将国标五因子滑块升级为全 11 类国标审评形态的「4 档品质基线（甲/乙/丙/欠佳）+ 正向亮点加分 / 常见缺陷扣分」手风琴点选自动打分（含 `±1` 微调与历史旧分零漂移反推），Room 增量迁移至 `v5`（`MIGRATION_4_5`）并在详情页展示评语摘要；
  - 耐泡度新增 `3泡+`（`THREE_PLUS`，默认调整为 `5泡+`）、回甘生津新增 `无`（`NONE`，默认调整为 `中`），同步修订 `docs/contracts/v0.1-sync-contract.md`（`teago-ob-plugin` 留待后续统一同步）。

## [1.0.0] - 2026-12-29（`teago-app` `1.0.0` `versionCode = 5` / `teago-ob-plugin` `1.0.0`）
**TeaGo 1.0 正式发布：国标 `GB/T 23776-2018` 审评闭环、32 份国标离线速查、OB 分类茶谱重构、风味轮防跳动修复与 AI 茶情问答**
- **风味轮防跳动与评茶流程国标化（`teago-app`）**：
  - 修复 `FlavorWheelExplorerSheet` 弹窗（固定 `560dp`、风味轮置顶、下方词条区独立滚动）与 `FlavorWheelCard`（已选条最小高度占位 + 词条区最小高度锁定 `204dp`），彻底消除切换风味家族或首次点选时的界面上下跳动；
  - 依据 `GB/T 23776-2018` 表 4 新增 `GbEvalProfile` 全 11 类审评形态（修正乌龙 `20/5/30/35/10`、黑茶散茶 `20/15/25/30/10`，补全紧压茶、花茶、红碎茶、袋泡茶、粉茶）及智能推断；
  - 评茶页新增顶部审评顺序导引条、一键套用国标参数、内置分泡倒计时器（含乌龙盖碗三泡法揭盖嗅香中途提示与到期震动）、五因子滑块 `甲/乙/丙` 档位徽章及可展开「附录 B 甲乙丙 / 单品国标 / 图鉴感官」对照卡；Room 升级至 `v4`（`MIGRATION_3_4` 保留历史数据）。
- **32 份国家标准库与 OB 分类茶谱重构（`teago-app`）**：
  - 新增 `GbStandardsCatalog`，整合 28 项核心产品国标（含绿/白/黄/乌龙/红/黑/花茶/抹茶/袋泡茶）及 `GB/T 30766` 分类、`GB/T 23776` 审评、`GB/T 14487` 术语、`GB/T 30375-2026` 贮存温湿度规范，并同步更新新建茶卡常用国标快选；
  - `TeaCodexRepository` 在解析层自动补齐名茶二级子类（乌龙四大产区、普洱生熟、世界名茶及绿/白/黄/红/黑/花茶工艺与产区分类），支持「乌龙茶 ↔ 青茶（乌龙茶）」工艺概述联动；
  - 重构茶谱三段体验：名茶图鉴增加二级子类筛选与茶类工艺概述卡；泡茶茶学新增全文搜索、OB 专题过滤与「中国茶 8 维分类体系」直达卡；国标速查拆分为 5 段全量速查；图鉴详情页自动关联对应单品国标参考卡。
- **详情页 AI 问茶、一键复制茶名与成本行对齐（`teago-app`）**：
  - 完全复用首页现有 AI 配置，新增 `TeaAiAdvisorService` 与按茶品私有持久化 `TeaAiKnowledgeStore`（支持「AI 茶情速查卡」+「多轮 AI 问茶抽屉」+「按 AI 参数开评」直达评茶页）；
  - 茶品详情页标题旁新增茶名一键复制小按钮；成本区移除余量列，改为单行 4 列严格对齐的 `购入 | 净量 | 克价 | 斤价`。
- **双端发布基线对齐（`teago-ob-plugin` `1.0.0`）**：
  - 同步提升 `teago-ob-plugin` 版本至 `1.0.0`，与 `teago-app 1.0.0` 保持一致的 `sync-protocol v1` 兼容基线。

## [0.4.0] - 2026-12-28（`teago-app` `0.4.0` `versionCode = 4` / `teago-ob-plugin` `0.3.0`）
**首页固定四图拼凑、自定义三级喜爱色标、详情单图管理与折叠紧凑排版、《中国茶图鉴》方案 B 四位一体联动**
- **首页四图拼凑与三色喜爱体系（`teago-app`）**：
  - 新增 `TeaQuadPhotoCollage`，列表与双列网格统一固定展示 **2×2 四宫格**（左上包装、右上干茶、左下汤色、右下茶底，缺图显示「包/干/汤/底」，全空显示叶标）；
  - 统一列表与网格 7 项字段展示，彻底移除数值型个人喜爱度；新增首页直选三级喜爱色标（喜欢 / 一般 / 不喜 / 未标），并在首页右上角 `TeaGo 设置`（`TeaPreferenceColorsStore`）支持色板自定义与恢复默认；
  - 同步移除详情页个人喜爱分块、评茶页数值喜爱度滑块与复购选项，以及 `记茶` 页喜爱分展示。
- **详情与评茶体验升级（`teago-app`）**：
  - 详情页支持 5 个照片槽位（包装正面/背面、干茶、汤色、茶底）直接在 Hero 处增拍/选相册及在大图内独立「重拍 / 换相册 / 删除」；
  - `PackagingDetailInfoCard` 默认折叠，全面收紧详情与评茶页卡片、因子进度条、滑块与时间线行距。
- **《中国茶图鉴》方案 B 与四位一体联动（双端）**：
  - 新增本地通用解析脚本 `scripts/import-codex-epub.py`（全量产出 `codex_local.json` 与压缩 `codex_images/` 受 `.gitignore` 保护仅留本机，同时附带 `--export-ob-dir` 导出开关；内置 `codex_builtin.json` 兜底）；
  - Room 升级至 `v3`（`MIGRATION_2_3`），落地「茶卡自动匹配与手动绑定 → 详情智能冲泡推荐 → 评茶一键套用与五因子感官对照尺 → 双向超链与茶谱点亮收集」；
  - `teago-ob-plugin` (`0.3.0`) 支持同步 `codexEntryId` / `codexEntryName` 并在 `TEAGO:AUTO` 区块自动生成 `[[28-Tea/codex/...]]` 双链。

- **风味词库扩充与双态风味轮（`teago-app`）**：
  - 依据 `GB/T 14487-2017` 与 `T/CTSS 58-2022` 扩充至 **8 大色彩风味家族 128 词**，内置六大茶类 14 词智能常用置顶，并新增 `TeaCustomFlavorsStore` 持久复用自定义风味词；
  - 重新设计评茶风味标签为双态交互：默认紧凑态提供「已选汇总条 + `★ 本茶常用` + 8 色家族胶囊」，点「风味轮 / 搜词」展开交互式 8 扇区 Canvas 风味轮与全库实时搜词；全应用共享 8 家族柔和着色；
  - 同步修复 `TeaGoNavHost` 路由 `instanceId` 隔离，彻底解决新建茶卡残留上一次录入信息的问题。

## [0.3.0] - 2026-12-28（`teago-app` `0.3.0` `versionCode = 3` / `teago-ob-plugin` `0.2.0`）
**修复评测保存级联删除 Bug、包装图与 8 项详细标签闭环、全屏大图查看器与详情排版对齐**
- **严重 Bug 修复（`teago-app`）**：
  - 将 `TeaItemDao.upsert` 与 `TastingSessionDao.upsert` 由 `OnConflictStrategy.REPLACE` 替换为 Room `@Upsert`，彻底根治保存评测或编辑茶卡时 `ON DELETE CASCADE` 误删已保存评测记录的问题，并新增 `TeaRepositoryCascadeTest` 回归测试。
- **包装照片与详细标签闭环（双端）**：
  - 升级 Room 数据库至 `v2`（含 `MIGRATION_1_2` 无损迁移），新增 `packaging_photos_json` 与 8 项标签字段（配料、生产许可证号、生产厂名、生产地址、原料日期、生产日期、保质期、贮存条件）；
  - 新建/编辑茶卡持久化压缩保存 1~2 张包装图（≤`1600px` WebP）并增加可折叠「04 包装详细标签」卡；同步升级 `TeaPackagingVisionService` 一次抽取全部 16 项字段；
  - 详情页顶部轮播扩展为 **包装 / 干茶 / 汤色 / 茶底**（支持正反面切换），茶柜首页无品饮照时自动回退显示包装图；`teago-ob-plugin` (`0.2.0`) 同步渲染包装图与「包装标签信息」表。
- **交互与视觉修复（`teago-app`）**：
  - 移除茶卡表单页内冗余 `AI 配置` 入口，统一收敛至首页右上角 ⚙️；
  - 修复茶品详情页 Card 1 标题与元信息 `FlowRow` 垂直居中对齐问题；
  - 新增通用全屏图片大图查看器 `TeaImageLightboxDialog`（双指缩放、双击放大、左右滑动、评茶底部「重拍 / 换相册 / 删除」）。

## [0.2.0] - 2026-12-28（`teago-app` `0.2.0` `versionCode = 2` / `teago-ob-plugin` `0.1.0`）
**AI 拍包装自动填表与评茶交互细节升级（圆点式滑块、风味双击快填、直达拍照）**
- **AI 拍包装识字自动填表（`teago-app`）**：
  - 新增 `TeaAiSettingsStore`、`TeaPackagingVisionService` 与轻量 `TeaAiSettingsDialog`（复用 WalkGo 同款 DeepSeek / 阿里云百炼 / 智谱 / 硅基流动 / OpenRouter 多厂商预设，并支持 `local.properties` 默认 `VISION_*` 注入）；
  - 新建/编辑茶卡页顶部新增「拍包装识字（1~2 张正反面）」，识别后自动补齐空缺字段并完整保留用户已手填内容。
- **评茶与拍照体验升级（`teago-app`）**：
  - 新增自定义 `TeaGoCircleSlider`（`6dp` 圆角轨道 + `18dp` 带白色描边圆点拇指），将国标五因子与个人喜爱度滑块还原为 Stitch 原型圆点样式；
  - `FlavorWheelCard` 风味标签支持**单击切换选中、双击确保选中并自动以顿号追加填入品饮短评**；
  - 彻底移除干茶/汤色/叶底拍照提示弹窗，点击槽位直接拉起系统相机，槽位角标直达系统相册。

## [0.1.0] - 2026-12-28（`teago-app` `0.1.0` `versionCode = 1` / `teago-ob-plugin` `0.1.0`）
**TeaGo v0.1 MVP 双端核心闭环完成（宣纸青瓷评茶 App + Obsidian 零后端扫码同步插件）**
- **Android 客户端（`teago-app` `0.1.0`，`versionCode = 1`）**：
  - 完成 Room v1 本地持久化（`tea_items` / `tasting_sessions` / `media_assets`）、`GB/T 23776-2018` 五因子加权计分引擎、`TeaCostCalculator` 单泡成本估算、`TeaDictionaries` 内置国标与风味词库，以及 EXIF 纠偏 + ≤`1600px` WebP 压缩 + SHA-256 内容寻址去重（`TeaPhotoEncoder`）；
  - 按 Stitch「宣纸青瓷」原型高保真落地茶柜首页（列表/网格、双层状态/茶类筛选、搜索）、新建/编辑茶卡页、茶品详情页（240dp 三态图轮播、双轨评分与时间线）、国标与主观评茶页（三态留影、器具参数、五因子滑块、个人主观感受与风味轮标签）、`记茶` 速记页与 `茶谱` 国标速查页；
  - 复用 WalkGo CameraX + ZXing 自绘微信风格全屏扫码器，打通并发探测、SHA-256 去重上传与恢复包按 `tea_id` 还原闭环。
- **Obsidian 桌面端插件（`teago-ob-plugin` `0.1.0`）**：
  - 实现按需启停的局域网 HTTP 接收器（`LanSyncServer` + `LanAddressDetector`，支持 `teago-push-session` 与 `teago-restore-bundle` 共 9 个 `/api/v1/` 端点与 `X-Sync-Token` 鉴权）；
  - 实现 `ZonedTeaNoteRenderer` 与 `TeaVaultStore`，严格按不可变 `tea_id` 定位笔记并仅更新托管 Frontmatter 与 `TEAGO:AUTO` 区块（含无损快照），保留自由随笔与双链；
  - 内置 `BasesTemplateGenerator`，一键生成 `28-Tea/Tea-Cabinet.base` 与国标速查笔记。

## [0.0.1-init] - 2026-12-28
**项目开发前初始化：完成治理规范、SSOT 文档体系、局域网同步契约与 Stitch 原型归档**
- **工程治理与自动化**：
  - 初始化 Git 仓库与 `.gitignore`，沉淀仓库级 [AGENTS.md](../AGENTS.md)（含不可变 `tea_id`、Obsidian 分区所有权、个人生产库隔离等六大工程红线）；
  - 创建 [README.md](../README.md)、[.vscode/tasks.json](../.vscode/tasks.json)（Android Debug/Release 与插件构建任务）、[scripts/deploy-android.ps1](../scripts/deploy-android.ps1)（对齐 WalkGo 增量/全量装包脚本）及 `teago-app/`、`teago-ob-plugin/` 模块配置说明。
- **SSOT 文档与同步契约**：
  - 建立 `docs/` 索引体系（[README.md](README.md)、[CODE_MAP.md](CODE_MAP.md)、[prd.md](prd.md)、[architecture.md](architecture.md)、[detailed-design.md](detailed-design.md)、[ui-design-guidelines.md](ui-design-guidelines.md)、[development-guidelines.md](development-guidelines.md)、[test-acceptance.md](test-acceptance.md)）；
  - 定稿 [v0.1 局域网扫码同步契约](contracts/v0.1-sync-contract.md)（零独立后端、Obsidian 插件按需 HTTP 接收器、`teago-push-session` 与 `teago-restore-bundle`）；
  - 输出 [v0.1 MVP 实施计划](plans/2026-12-28-v0.1-mvp-execplan.md) 与 [待办清单](TODOLIST.md)。
- **UI 原型归档**：
  - 将本地下载的 Stitch「宣纸青瓷」设计系统与 4 个核心移动端页面重构归档至 [docs/stitch/](stitch/README.md)。
