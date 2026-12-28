# TeaGo 架构设计方案

## 1. 架构目标

TeaGo 采用**本地优先、零独立后端、按次局域网扫码协同**的双端架构：

- **Android 客户端（`teago-app`）**：使用 Room SQLite 作为本地唯一实时读写库，离线完成茶卡建档、国标五因子与主观评分、三态照片压缩与本地管理，不依赖互联网或常驻后端即可完整使用。
- **Obsidian 桌面端插件（`teago-ob-plugin`）**：利用 Obsidian 桌面端（Electron + Node.js）内置运行时，在用户点击打开同步弹窗时**按需启停**临时局域网 HTTP 服务，直接承担媒体去重接收、Markdown 分区渲染落盘与恢复包打包，消除独立服务器运维成本。
- **面向未来的后端平滑演进**：`teago-app` 严格面向 REST 同步契约（`docs/contracts/v0.1-sync-contract.md`）编程，完全不感知二维码服务端是 Obsidian 插件还是独立服务器；未来若扩展 `teago-server`（Spring Boot 3.5 + SQLite + Flyway）与 `teago-web-ui`，App 端同步链路无需改动协议。

## 2. 总体架构

```text
┌─────────────────────────────────────────────────────────────────┐
│  Android 客户端 (teago-app)                                      │
│  Kotlin 2.2 + Jetpack Compose + Room 2.8 + CameraX 1.4          │
│  - 茶柜首页 / 茶品详情 / 国标与主观评茶 / 新建茶卡 / 记茶 & 茶谱      │
│  - 微信风格扫码器 (CameraX + ZXing) + WebP 压缩 & SHA-256 去重     │
└───────────────────────────────▲─────────────────────────────────┘
                                │ 局域网按次 HTTP 配对 (X-Sync-Token)
                                │ teago-push-session / teago-restore-bundle
                                │ 媒体占位符: media:<sha256>
┌───────────────────────────────▼─────────────────────────────────┐
│  Obsidian 桌面端插件 (teago-ob-plugin, isDesktopOnly: true)      │
│  TypeScript 5.7 + esbuild + Node http/os/crypto/fs              │
│  - 按需局域网 HTTP 服务 (弹窗打开即启，关闭即销毁，绑定 0.0.0.0)     │
│  - 分区 Markdown 渲染器 (按 tea_id 定位，仅改 Frontmatter & AUTO 区)│
│  - 恢复包构造器 + Bases (.base) 视图初始化                        │
└───────────────────────────────┬─────────────────────────────────┘
                                │ 写入个人库 (仅用户手动触发同步时)
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│  Obsidian 个人知识库 (AIObsidian/28-Tea/)                        │
│  ├── Tea-Cabinet.base        # 原生 Bases 多维茶柜视图           │
│  ├── teas/<tea_id>.md        # 茶卡笔记（托管区 + 自由随笔双链区）  │
│  ├── assets/<sha256>.webp    # SHA-256 内容寻址压缩茶照           │
│  └── standards/              # GB/T 国标分类与风味轮速查笔记       │
└─────────────────────────────────────────────────────────────────┘
```

## 3. 技术基线与版本锁定

严格沿用 `WalkGo` 经本机验证的稳定工具链基线，不主动追高实验主版本：

### 3.1 Android 客户端（`teago-app`）

| 类别 | 选型与版本 | 说明 |
| :--- | :--- | :--- |
| 应用标识 | `applicationId = com.teago` | 独立命名空间，不与 `com.motoGo` 冲突 |
| 编译环境 | `compileSdk = 37`, `minSdk = 29`, `targetSdk = 36`, `Java 17` | 命令行通过本机 `JDK 21` + Android CLI Tools 构建 |
| 构建与语言 | `AGP 9.2.1`, `Kotlin 2.2.21`, `KSP 2.3.9` | 与 `WalkGo-App` 完全一致 |
| UI 框架 | `Compose BOM 2026.06.00`, `Material3`, `activity-compose 1.13.0`, `lifecycle 2.11.0` | 纯 Compose，禁止 View/XML 混写业务页 |
| 本地存储 | `Room 2.8.4` (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`) | 开启 `room.schemaLocation` 导出 Schema |
| 相机与扫码 | `CameraX 1.4.2`, `zxing-android-embedded 4.3.0`（仅用内核解码，UI 全自绘） | 复用 WalkGo 微信风格全屏扫码方案 |
| 网络与图片 | `OkHttp 5.4.0`, `Coil 2.7.0` | 局域网同步与本地 WebP/缩略图展示 |
| 测试依赖 | `junit 4.13.2`, `kotlinx-coroutines-test 1.10.2`, `robolectric 4.16.1` | 与 `WalkGo-App` 一致 |
| 明确裁剪 | **不引入高德地图 SDK、定位服务与 AI 大模型依赖** | v0.1 保持极简轻量化 |

### 3.2 Obsidian 桌面端插件（`teago-ob-plugin`）

| 类别 | 选型与版本 | 说明 |
| :--- | :--- | :--- |
| 运行环境 | Obsidian 桌面端（`isDesktopOnly: true`），Node.js 22/24 LTS | 依赖 Node `http` / `os` / `crypto` / `fs` 模块 |
| 包管理器 | `pnpm 10.x` | 锁定 `pnpm-lock.yaml`，禁止混用 npm/yarn |
| 语言与构建 | `TypeScript 5.7.x`, `esbuild` | 输出单文件 `main.js` + `manifest.json` + `styles.css` |
| 核心依赖 | `obsidian`, `qrcode` | 仅引入必要轻量依赖 |

## 4. 工程目录与 Obsidian 存储布局

### 4.1 Monorepo 代码仓库布局（`D:\AiWorkspace\codex\TeaGo\`）

```text
TeaGo/
├── AGENTS.md
├── README.md
├── .gitignore
├── .vscode/tasks.json
├── scripts/deploy-android.ps1
├── docs/
│   ├── contracts/v0.1-sync-contract.md
│   ├── plans/2026-12-28-v0.1-mvp-execplan.md
│   └── stitch/
├── teago-app/                     # Android Gradle 工程
└── teago-ob-plugin/               # Obsidian TypeScript 插件工程
```

### 4.2 Obsidian 目标目录布局（`28-Tea/`）

```text
28-Tea/
├── Tea-Cabinet.base               # Obsidian 原生 Bases 多维看板配置
├── standards/                     # 只读参考：GB/T 30766、GB/T 23776、GB/T 14487 速查
├── assets/                        # 压缩茶照，命名：<sha256>.webp
└── teas/                          # 每款茶一个 Markdown 文件，以 frontmatter tea_id 唯一关联
    └── 武夷山正岩老枞水仙.md      # 首次创建按茶名命名；后续即使用户改名/移动子目录仍按 tea_id 精准更新
```

## 5. 架构边界与隔离原则

1. **开发库与个人生产库隔离**：开发、构建、测试阶段不得直接读写 `D:\AiWorkspace\AIObsidian\`；`teago-ob-plugin` 在本地调试时可使用仓库外的临时测试 Vault 或单元测试 Mock Vault。
2. **UI 与数据源隔离**：Compose 界面层（`*Screen`）严禁直接持有 `DAO`、`OkHttpClient` 或文件 `File` 读写逻辑，统一通过 `ViewModel` → `Repository` 访问。
3. **局域网服务生命周期严格受限**：`teago-ob-plugin` 不得在插件加载（`onload`）时常驻监听端口，必须在用户打开「扫码同步 / 恢复到手机」弹窗时启动、关闭弹窗或同步完成后立即 `server.close()` 释放端口。
