# TeaGo 代码与文档定位索引

> 本索引用于快速定位模块、规划文件路径与核心符号（控制在 100 行内）。标记为 `[规划]` 的文件将在 [v0.1 MVP 实施计划](plans/2026-12-28-v0.1-mvp-execplan.md) 中逐批落地。

## 一、Android 端（`teago-app/app/src/main/java/com/teago/`）

| 页面 / 模块 | 规划文件 | 核心符号（规划） |
|---|---|---|
| 应用入口 / DI 容器 | `MainActivity.kt` / `TeaGoApplication.kt` / `di/AppContainer.kt` `[规划]` | `MainActivity`, `TeaGoApplication`, `AppContainer` |
| 主题与设计令牌 | `ui/theme/TeaGoTheme.kt` / `TeaGoTokens.kt` `[规划]` | `TeaGoTheme`, `TeaGoColors`, `TeaGoCategoryPalette` |
| 主导航壳 / 三栏底栏 | `ui/navigation/TeaGoNavHost.kt` `[规划]` | `TeaGoNavHost`, `TeaGoBottomTab` |
| 01 茶柜首页 | `ui/cabinet/TeaCabinetRoute.kt`, `TeaCabinetViewModel.kt`, `TeaCabinetScreen.kt` `[规划]` | `TeaCabinetRoute`, `TeaCabinetViewModel`, `TeaCabinetUiState` |
| 02 茶品详情页 | `ui/detail/TeaDetailRoute.kt`, `TeaDetailViewModel.kt`, `TeaDetailScreen.kt` `[规划]` | `TeaDetailRoute`, `TeaDetailViewModel`, `TeaDetailUiState` |
| 03 国标与主观评茶页 | `ui/tasting/TastingEvalRoute.kt`, `TastingEvalViewModel.kt`, `TastingEvalScreen.kt` `[规划]` | `TastingEvalRoute`, `TastingEvalViewModel`, `TastingEvalUiState` |
| 04 新建/编辑茶卡页 | `ui/form/TeaCardFormRoute.kt`, `TeaCardFormViewModel.kt`, `TeaCardFormScreen.kt` `[规划]` | `TeaCardFormRoute`, `TeaCardFormViewModel`, `TeaCardFormUiState` |
| 底栏 Tab 2：记茶速记页 | `ui/journal/QuickTastingTabScreen.kt` `[规划]` | `QuickTastingTabScreen` |
| 底栏 Tab 3：国标茶谱速查 | `ui/codex/TeaCodexScreen.kt` `[规划]` | `TeaCodexScreen` |
| 05 微信风格扫码与同步 | `ui/sync/TeaGoQrScannerScreen.kt`, `TeaGoSyncSheet.kt`, `platform/QrCodeAnalyzer.kt` `[规划]` | `TeaGoQrScannerScreen`, `TeaGoSyncViewModel` |
| 拍照压缩与媒体管理 | `platform/TeaPhotoEncoder.kt`, `ui/components/TeaPhotoCaptureSlot.kt` `[规划]` | `TeaPhotoEncoder` |
| 领域规则与内置词库 | `domain/GbScoringEngine.kt`, `domain/TeaDictionaries.kt`, `domain/TeaCostCalculator.kt` `[规划]` | `GbScoringEngine`, `TeaDictionaries`, `TeaCostCalculator` |
| Room 持久化与仓库 | `data/local/TeaGoDatabase.kt`, `data/local/dao/TeaDaos.kt`, `data/local/entity/TeaEntities.kt`, `data/repository/TeaRepository.kt` `[规划]` | `TeaGoDatabase`, `TeaItemEntity`, `TastingSessionEntity`, `MediaAssetEntity` |
| 局域网同步客户端 | `data/sync/TeaGoLanSyncClient.kt`, `data/sync/SyncDtos.kt` `[规划]` | `TeaGoLanSyncClient`, `TeaPushPayloadDto` |

## 二、Obsidian 桌面端插件（`teago-ob-plugin/src/`）

| 模块 | 规划文件 | 核心职责（规划） |
|---|---|---|
| 插件主入口与设置 | `main.ts`, `settings.ts` `[规划]` | 注册 Ribbon / 命令面板入口，管理 `28-Tea` 目标目录与端口配置 |
| 按需局域网 HTTP 服务 | `server/LanSyncServer.ts`, `server/LanAddressDetector.ts`, `server/SyncSessionRegistry.ts` `[规划]` | 随弹窗按需启停 `0.0.0.0` HTTP 服务，校验 `X-Sync-Token`，提供 `/api/v1/sync/*` |
| 扫码弹窗与恢复出码 | `ui/SyncQrModal.ts`, `ui/RestoreQrModal.ts` `[规划]` | 展示配对/恢复二维码、实时传输进度条与摘要 |
| 分区 Markdown 渲染器 | `markdown/ZonedTeaNoteRenderer.ts`, `markdown/TeaVaultStore.ts` `[规划]` | 按 `tea_id` 索引笔记，仅更新 Frontmatter 与 `TEAGO:AUTO` 托管块 |
| 恢复包与 Bases 生成 | `sync/RestoreBundleBuilder.ts`, `markdown/BasesTemplateGenerator.ts` `[规划]` | 打包 `28-Tea/` 数据供手机恢复；初始化 `Tea-Cabinet.base` 与国标速查 |

## 三、文档与原型按需跳转锚点

| 主题 | 文档路径与章节 |
|---|---|
| 产品闭环与 v0.1 边界 | [prd.md](prd.md) §1–§4 |
| 零后端架构与版本锁定 | [architecture.md](architecture.md) §1–§4 |
| Room Schema、国标权重与 OB 分区模板 | [detailed-design.md](detailed-design.md) §1–§6 |
| 宣纸青瓷 Design Token 与 5 屏规范 | [ui-design-guidelines.md](ui-design-guidelines.md) §1–§5 |
| 开发红线与编码规范 | [development-guidelines.md](development-guidelines.md) §1–§10 |
| 局域网扫码双向同步协议（SSOT） | [contracts/v0.1-sync-contract.md](contracts/v0.1-sync-contract.md) §1–§7 |
| v0.1 MVP 执行里程碑 | [plans/2026-12-28-v0.1-mvp-execplan.md](plans/2026-12-28-v0.1-mvp-execplan.md) |
| Stitch 原型索引 | [stitch/README.md](stitch/README.md) |
