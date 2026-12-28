# TeaGo 版本变更日志（CHANGELOG）

本文件记录 `teago-app`、`teago-ob-plugin` 与项目文档体系的语义化版本演进（`MAJOR.MINOR.PATCH` + Android `versionCode`）。

---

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
