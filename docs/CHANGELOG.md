# TeaGo 版本变更日志（CHANGELOG）

本文件记录 `teago-app`、`teago-ob-plugin` 与项目文档体系的语义化版本演进（`MAJOR.MINOR.PATCH` + Android `versionCode`）。

---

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
