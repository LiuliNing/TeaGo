# TeaGo 文档索引

本目录保存 **TeaGo** 当前有效的产品、架构、详细设计、UI 规范、开发规范、跨端同步契约与验收标准，是全项目的**单一事实来源（SSOT）**。

## 阅读顺序

> **按需读取建议**：日常开发先阅读本文档与 [代码定位索引 (CODE_MAP)](CODE_MAP.md) 定位受影响模块、契约与文档章节，再按需查阅下列主文档中的相关章节，避免无差别通读全部文档。

1. [PRD 产品设计文档](prd.md)
2. [架构设计方案](architecture.md)
3. [详细设计文档](detailed-design.md)
4. [UI 设计规范（宣纸青瓷）](ui-design-guidelines.md)
5. [开发规范](development-guidelines.md)
6. [测试与验收规范](test-acceptance.md)

## 目录职责

- `contracts/`：App ↔ Obsidian 插件共享同步协议契约（SSOT，见 [v0.1 局域网扫码同步契约](contracts/v0.1-sync-contract.md)）。
- `plans/`：分阶段里程碑执行计划（ExecPlan，见 [v0.1 MVP 实施计划](plans/2026-12-28-v0.1-mvp-execplan.md)）。
- `stitch/`：Stitch 生成的「宣纸青瓷」UI 原型归档与 [原型索引](stitch/README.md)。
- [待办清单 (TODOLIST)](TODOLIST.md)：按 P0 / P1 / P2 排期的版本演进与扩展特性清单。
- [版本变更日志 (CHANGELOG)](CHANGELOG.md)：记录 `teago-app`、`teago-ob-plugin` 与文档体系的语义化版本演进。

## 文档同步规则

任何代码、数据结构、页面交互、同步协议、计分规则或测试策略变更，都必须同步更新对应主文档或契约文档。主文档与实现不一致时，优先修正文档和计划，不得继续扩大实现范围。

## 双端版本兼容矩阵

| 模块 | 位置 / 配置 | 当前版本 | 目标（v0.1 MVP） | 状态 |
| :--- | :--- | :--- | :--- | :--- |
| **Android (`teago-app`)** | `teago-app/app/build.gradle.kts` | `0.1.0`（`versionCode = 1`） | `0.1.0`（`versionCode = 1`） | 已实现，单测与 Debug 构建通过（待真机联调） |
| **Obsidian 插件 (`teago-ob-plugin`)** | `teago-ob-plugin/package.json` | `0.1.0`（`minAppVersion: 1.9.0`） | `0.1.0`（`minAppVersion: 1.9.0`） | 已实现，类型检查/单测/构建通过（待实库联调） |
| **同步契约 (`sync-protocol`)** | `docs/contracts/v0.1-sync-contract.md` | `v1` | `v1` | 已定稿 |
| **文档与治理 (`docs`)** | `docs/CHANGELOG.md` | `0.1.0` | `0.1.0` | 已同步 |

> **兼容基线**：`TeaGo v0.1` = `teago-app 0.1.x` + `teago-ob-plugin 0.1.x`（均遵循 `sync-protocol v1`）。
