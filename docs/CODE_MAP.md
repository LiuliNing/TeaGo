# TeaGo 代码与文档定位索引

> 本索引用于快速定位模块、文件路径与核心符号（控制在 100 行内）。改代码前先查本表定位路径，再按需小范围读取目标文件。

## 一、Android 端（`teago-app/app/src/main/java/com/teago/`）

| 页面 / 模块 | 核心文件 | 关键符号 |
|---|---|---|
| 应用入口 / DI 容器 | `MainActivity.kt` / `TeaGoApplication.kt` / `di/AppContainer.kt` / `res/xml/shortcuts.xml` | `MainActivity`, `TeaGoApplication`, `AppContainer`, `TeaGoShortcutAction` |
| 主题与设计令牌 | `ui/theme/TeaGoTheme.kt` / `ui/theme/TeaGoTokens.kt` | `TeaGoTheme`, `TeaGoPalette`, `LocalTeaGoPalette`, `TeaGoColors`, `buildTeaGoPalette`, `TeaGoCategoryPalette`, `TeaGoStatusPalette` |
| 图标与通用组件 | `ui/components/TeaGoIcons.kt`, `TeaCommonComponents.kt`, `TeaGoCircleSlider.kt`, `TeaImageLightboxDialog.kt`, `TeaQuadPhotoCollage.kt`, `TeaFlavorComponents.kt` | `TeaGoIcons`, `TeaGoCircleSlider`, `TeaMediaImage`, `TeaImageLightboxDialog`, `TeaQuadPhotoCollage`, `InteractiveFlavorWheelCanvas`, `FlavorWheelExplorerSheet` |
| 全屏设置与关于中心 | `ui/settings/TeaSettingsScreen.kt`, `ui/settings/TeaThemeSettingsSection.kt`, `ui/update/TeaUpdateDialog.kt` | `TeaSettingsScreen`, `TeaThemeSettingsSection`, `TeaUpdateDialog` |
| 主导航壳 / 三栏底栏 | `ui/navigation/TeaGoNavHost.kt` | `TeaGoNavHost`, `TeaGoBottomTab`, `TeaGoRoute` |
| 01 茶柜首页 | `ui/cabinet/TeaCabinetViewModel.kt`, `TeaCabinetScreen.kt`, `TeaCabinetCards.kt`, `TeaCabinetInsightsSheet.kt`, `TeaSampleOnboardingDialog.kt` | `TeaCabinetRoute`, `TeaCabinetViewModel`, `TeaCabinetSort`, `TeaCabinetInsightsSheet`, `TeaSampleOnboardingDialog` |
| 02 茶品详情页 | `ui/detail/TeaDetailViewModel.kt`, `TeaDetailScreen.kt`, `TeaDetailComponents.kt`, `TeaDetailAiComponents.kt` | `TeaDetailRoute`, `TeaDetailViewModel`, `TeaDetailHeroCarousel`, `TeaAiQuickCardSection`, `TeaAiChatBottomSheet` |
| 03 国标与主观评茶页 | `ui/tasting/TastingEvalViewModel.kt`, `TastingEvalScreen.kt`, `TastingEvalSections.kt`, `TastingEvalSubjectiveCard.kt` | `TastingEvalRoute`, `TastingEvalViewModel`, `GbFactorsCard`, `PersonalSubjectiveCard`, `FlavorWheelCard` |
| 04 新建/编辑茶卡页 | `ui/form/TeaCardFormViewModel.kt`, `TeaCardFormScreen.kt`, `TeaCardFormComponents.kt` | `TeaCardFormRoute`, `TeaCardFormViewModel`, `TeaCardFormScreen`, `TeaFormPrefillDraft` |
| 快速识茶（桌面快捷） | `ui/identify/QuickIdentifyViewModel.kt`, `QuickIdentifyScreen.kt` | `QuickIdentifyRoute`, `QuickIdentifyViewModel`, `QuickIdentifyScreen` |
| 底栏 Tab 2 & 3 | `ui/journal/QuickTastingTabScreen.kt`, `TeaBrewTimerController.kt`, `ui/codex/TeaCodexScreen.kt`, `CodexAiChatTab.kt`, `TeaCodexSections.kt`, `TeaCodexDetailScreen.kt`, `CodexPickerDialog.kt` | `QuickTastingTabScreen` (茶桌), `TeaBrewTimerController`, `TeaCodexScreen` (4段), `CodexAiChatTab`, `CodexGuidesTabContent`, `CodexMythsTabContent`, `CodexGbStandardsTabContent` |
| 新手泡茶指南（3D） | `ui/beginner/BeginnerGuideScreen.kt`, `TeaVessel3DCanvas.kt`, `TeaBeginnerDiagrams.kt`, `TeaBrewFlowAnimationStage.kt` | `BeginnerGuideScreen`, `TeaVessel3DStage`, `InteractiveTeaTableMap`, `GaiwanGripDiagram`, `WaterTempBubbleSimulator`, `TeaBrewFlowAnimationStage` |
| 茶谱与新手离线库 | `data/codex/TeaCodexRepository.kt`, `TeaCodexModels.kt`, `TeaCodexMatcher.kt`, `TeaCultureCatalog.kt`, `TeaBeginnerCatalog.kt` | `TeaCodexRepository`, `TeaCodexMatcher`, `TeaCultureCatalog`, `TeaBeginnerCatalog` (12器皿/双路径/7类配方) |
| 05 微信风格扫码与同步 | `ui/sync/TeaGoQrScannerScreen.kt`, `TeaGoSyncSheet.kt`, `TeaGoSyncViewModel.kt`, `platform/QrCodeAnalyzer.kt` | `TeaGoQrScannerRoute`, `TeaGoSyncSheet`, `TeaGoSyncViewModel`, `QrCodeAnalyzer` |
| 拍照压缩、扫码与音效 | `platform/TeaPhotoEncoder.kt`, `platform/TeaBrewChimePlayer.kt`, `platform/QrCodeAnalyzer.kt` | `TeaPhotoEncoder`, `TeaBrewChimePlayer`, `QrCodeAnalyzer` |
| 领域规则与内置词库 | `domain/TeaModels.kt`, `TeaBrewPlanBuilder.kt`, `GbScoringEngine.kt`, `GbStandardsCatalog.kt`, `GbFactorReviewCatalog.kt`, `TeaCostCalculator.kt`, `TeaDictionaries.kt`, `TeaReleaseNotesCatalog.kt`, `TeaSampleCatalog.kt` | `TeaCategory` (含 PUERH), `TeaBrewPlanBuilder`, `GbScoringEngine`, `GbEvalProfile`, `GbStandardsCatalog`, `GbFactorReviewCatalog`, `TeaCostCalculator`, `TeaDictionaries`, `TeaReleaseNotesCatalog`, `TeaSampleCatalog` |
| Room 持久化与仓库 | `data/local/TeaGoDatabase.kt`, `dao/TeaDaos.kt`, `entity/TeaEntities.kt`, `data/repository/TeaRepository.kt` | `TeaGoDatabase` (v6), `TeaRepository`, `TeaItemEntity`, `TastingSessionEntity`, `MediaAssetEntity` |
| 局域网与 AI / 更新服务 | `data/sync/TeaGoLanSyncClient.kt`, `SyncDtos.kt`, `data/ai/TeaAiSettingsStore.kt`, `TeaSecretCipher.kt`, `TeaAiNetworkSecurity.kt`, `TeaPackagingVisionService.kt`, `TeaQuickIdentifyService.kt`, `TeaAiAdvisorService.kt`, `TeaAiKnowledgeStore.kt`, `TeaGlobalChatStore.kt`, `data/update/*`, `data/prefs/*`, `data/codex/*` | `TeaGoLanSyncClient`, `TeaAiSettingsStore`, `TeaAppUpdateController`, `TeaAppUpdateService`, `TeaUpdatePolicy`, `TeaThemeStore`, `TeaCodexRepository` |

## 二、Obsidian 桌面端插件（`teago-ob-plugin/src/`）

| 模块 | 核心文件 | 关键职责 |
|---|---|---|
| 插件主入口与设置 | `main.ts`, `settings.ts`, `types.ts` | 注册 Ribbon / 命令面板入口，管理 `28-Tea` 根目录与监听端口配置 |
| 按需局域网 HTTP 服务 | `server/LanSyncServer.ts`, `server/LanAddressDetector.ts` | 随弹窗按需启停 `0.0.0.0` HTTP 服务，校验 `X-Sync-Token`，实现 `/api/v1/` 9 个端点 |
| 扫码弹窗与恢复出码 | `ui/SyncQrModal.ts`, `ui/RestoreQrModal.ts` | 展示推送/恢复二维码、实时设备连接与传输进度条 |
| 分区 Markdown 与 Bases | `markdown/ZonedTeaNoteRenderer.ts`, `TeaVaultStore.ts`, `BasesTemplateGenerator.ts` | 按 `tea_id` 索引笔记，更新 Frontmatter 与 `TEAGO:AUTO` 托管块（含 `TEAGO:DATA:v1` 快照），初始化 `.base` 与国标速查 |

## 三、文档与原型按需跳转锚点

| 主题 | 文档路径与章节 |
|---|---|
| 产品闭环与 v0.1 边界 | [prd.md](prd.md) §1–§4 |
| 零后端架构与版本锁定 | [architecture.md](architecture.md) §1–§5 |
| Room Schema、国标权重与 OB 分区模板 | [detailed-design.md](detailed-design.md) §1–§4 |
| 宣纸青瓷 Design Token 与 5 屏规范 | [ui-design-guidelines.md](ui-design-guidelines.md) §1–§3 |
| 开发红线与编码规范 | [development-guidelines.md](development-guidelines.md) §1–§9 |
| 局域网扫码双向同步协议（SSOT） | [contracts/v0.1-sync-contract.md](contracts/v0.1-sync-contract.md) §1–§5 |
| v0.1 MVP 执行里程碑 | [plans/2026-12-28-v0.1-mvp-execplan.md](plans/2026-12-28-v0.1-mvp-execplan.md) |
| Stitch 原型索引 | [stitch/README.md](stitch/README.md) |
