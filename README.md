# TeaGo — 个人茶叶感官审评与 Obsidian 知识沉淀系统

**TeaGo** 采用「**Android 随身采集评茶 + Obsidian 桌面端长期沉淀**」的双端零后端架构：在喝茶现场通过手机 App 完成低摩擦茶卡录入、三态拍照、国标 `GB/T 23776-2018` 五因子打分与个人主观评价，再复用 `WalkGo` 局域网纯扫码协议直连桌面端 Obsidian 插件，将数据以分区托管 Markdown 与压缩 WebP 附件沉淀至个人库 `28-Tea/` 目录。

## 仓库目录结构（Monorepo）

```text
TeaGo/
├── AGENTS.md                  # 仓库级 Agent 协作与工程红线
├── README.md                  # 仓库总览（本文件）
├── .gitignore                 # 忽略 local.properties、密钥、构建产物与 node_modules
├── .vscode/tasks.json         # IDE 构建、装包与插件编译任务
├── scripts/deploy-android.ps1 # Android 本地增量/全量构建与真机装包脚本
├── docs/                      # 单一事实来源（SSOT）产品、架构、契约、UI 与 Stitch 原型
│   ├── README.md              # 文档索引与版本兼容矩阵
│   ├── CODE_MAP.md            # 代码与文档快速定位索引
│   ├── contracts/             # App <-> Obsidian 插件跨端同步契约
│   ├── plans/                 # 里程碑执行计划（ExecPlan）
│   └── stitch/                # Stitch 生成的「宣纸青瓷」UI 原型与 DESIGN.md
├── teago-app/                 # Android 客户端（Kotlin + Jetpack Compose + Room + CameraX）
└── teago-ob-plugin/           # Obsidian 桌面端插件（TypeScript + 按需局域网 HTTP 接收器）
```

## 快速入口

- **Agent 与开发必读**：[AGENTS.md](AGENTS.md) · [文档索引 (docs/README.md)](docs/README.md) · [代码定位索引 (docs/CODE_MAP.md)](docs/CODE_MAP.md)
- **核心设计文档**：[PRD 产品文档](docs/prd.md) · [架构设计](docs/architecture.md) · [UI 设计规范（宣纸青瓷）](docs/ui-design-guidelines.md) · [v0.1 扫码同步契约](docs/contracts/v0.1-sync-contract.md)
- **当前实施计划**：[v0.1 MVP 实施计划](docs/plans/2026-12-28-v0.1-mvp-execplan.md) · [待办清单](docs/TODOLIST.md)
