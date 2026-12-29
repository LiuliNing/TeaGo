<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="site/assets/teago-banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="site/assets/teago-banner-light.svg" />
  <img alt="TeaGo — Warm Paper and Celadon Tea Journal" src="site/assets/teago-banner-light.svg" width="100%" />
</picture>

<br />

**简体中文** ｜ [English](README.en.md) ｜ [产品官网](https://liulining.github.io/TeaGo/) ｜ [下载最新 APK](https://github.com/LiuliNing/TeaGo/releases/latest)

<p>
  <a href="https://github.com/LiuliNing/TeaGo/releases/latest"><img src="https://img.shields.io/github/v/release/LiuliNing/TeaGo?color=2F664E&label=Release&style=flat-square" alt="Latest Release" /></a>
  <a href="https://liulining.github.io/TeaGo/"><img src="https://img.shields.io/badge/Website-GitHub%20Pages-4E9A78?style=flat-square" alt="Website" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-2F664E?style=flat-square" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Obsidian-Desktop%20Plugin-B87A28?style=flat-square" alt="Obsidian Desktop" />
  <img src="https://img.shields.io/badge/Standard-GB%2FT%2023776--2018-626C65?style=flat-square" alt="GB/T 23776-2018" />
  <img src="https://img.shields.io/badge/Sync-Zero--Backend%20LAN%20QR-2F664E?style=flat-square" alt="Zero-Backend LAN QR" />
</p>

<p>
  <strong>「宣纸青瓷」离线随身评茶 App + Obsidian 桌面端零后端知识库同步系统</strong><br />
  随手拍茶、依国标精准审评、风味轮记录，局域网一扫直达个人 Obsidian 茶库永久沉淀。
</p>

</div>

---

## ✨ 为什么选择 TeaGo？

TeaGo 将**手机端低摩擦采集**与**桌面端长期知识沉淀**合二为一——无需购买云服务器、无需注册账号，所有茶卡、照片与品饮笔记始终掌握在你自己手中。

| 核心能力 | 亮点说明 |
| :--- | :--- |
| 🏛️ **国标 `GB/T 23776-2018` 选项审评** | 内置表 4 **全 11 类国标审评形态**（绿/红/红碎/乌龙/黑散/紧压/白/黄/花/袋泡/粉茶）与对应倒计时冲泡法；五因子（外形/汤色/香气/滋味/叶底）采用手风琴 **4 档基线 + 特征/缺陷标签**点选自动算分，并支持 `±1` 微调。 |
| 📸 **桌面长按「拍照录入 & 快速识茶」** | 桌面长按图标直达相机：**拍照录入**拍完第 1 张自动 AI 识图填 16 项档案；**快速识茶**支持包装/干茶/茶汤/棉纸通用识图、联动本地图鉴、多轮 AI 追问及一键「收入种草 / 茶柜（在喝）」，阅后即焚不留冗余。 |
| 🎨 **双轨解耦 + 128 词双态风味轮** | 严格解耦国标加权客观分（0.1 精度）与个人三级喜爱色标（支持首页自定义调色板）；依据 `GB/T 14487` 收录 8 大色彩风味家族 128 词，支持 8 扇区交互风味轮、全库搜词、单击选词、双击追加短评。 |
| 📖 **32 份国家标准 & 《中国茶图鉴》联动** | 离线内置 28 项名茶产品/地标国标与 4 项基础国标，支持茶卡自动匹配图鉴词条、一键套用冲泡水温/投茶参数与「AI 茶情速查 + 多轮问茶」。 |
| 📡 **零后端局域网扫码双向同步** | 复用微信风格 CameraX 全屏扫码，多网卡并发探测、`media:<sha256>` WebP 去重秒传；既支持手机推送至 Obsidian，也支持扫码将 Obsidian 笔记恢复回手机。 |
| 🛡️ **Obsidian 分区所有权（Zoned Ownership）** | 插件仅更新 YAML Frontmatter 托管键与 `TEAGO:AUTO` 自动化区块，**绝不覆盖**你在自动区外撰写的个人随笔、双链 `[[...]]` 与外部评测剪藏；按不可变 `tea_id` 映射笔记，随心改文件名也不丢关联。 |

---

## 📱 界面预览（宣纸青瓷）

> 下图为早期 Stitch 设计稿预览（真实 App 已陆续迭代升级为四宫格拼图、AI 包装识图与手风琴国标审评）。你可以在 [`site/assets/screenshots/`](site/assets/screenshots/README.md) 同名替换真机截图。

<table>
  <tr>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/01-cabinet.png" alt="茶柜首页" width="100%" /><br />
      <sub><strong>01 · 茶柜首页</strong><br />四宫格拼图、双层筛选与三色喜爱标</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/02-detail.png" alt="茶品详情" width="100%" /><br />
      <sub><strong>02 · 茶品详情</strong><br />四态画廊、克价/斤价核算与 AI 速查</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/03-tasting.png" alt="国标评茶" width="100%" /><br />
      <sub><strong>03 · 国标评茶</strong><br />11 类形态审评、倒计时与风味轮</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/04-form.png" alt="新建茶卡" width="100%" /><br />
      <sub><strong>04 · 新建茶卡</strong><br />拍包装 AI 识字建卡与 16 项档案</sub>
    </td>
  </tr>
</table>

---

## 🔄 零后端双端协同架构

```mermaid
flowchart LR
    A["📱 TeaGo Android App<br/>Room 离线库 · WebP + SHA-256"] -->|"1. 扫描桌面二维码<br/>并发探测局域网 HTTP"| B["🖥️ Obsidian 桌面端插件<br/>按需监听 0.0.0.0 · X-Sync-Token 鉴权"]
    B -->|"2. SHA-256 去重上传<br/>写入 assets/&lt;sha256&gt;.webp"| C["📂 28-Tea/ Vault 目录<br/>按 tea_id 索引 Markdown"]
    C -->|"3. 分区渲染 TEAGO:AUTO<br/>保留自由随笔与 [[双链]]"| D["📊 Tea-Cabinet.base<br/>Bases 多维茶柜看板"]
    B -.->|"逆向扫码恢复备份<br/>teago-restore-bundle"| A
```

---

## 🚀 快速上手

### 1. 安装 Android 客户端（普通用户）

1. 前往 [GitHub Releases](https://github.com/LiuliNing/TeaGo/releases/latest) 下载最新的签名安装包 `TeaGo-v*-release.apk`（建议顺手核对 `SHA256SUMS.txt`）。
2. 在手机上直接安装即可（小米 HyperOS / MIUI 如提示「未知来源应用」，允许安装即可；后续版本升级直接覆盖安装，本地茶柜与评测数据完整保留）。
3. *(可选)* 点击茶柜首页右上角 **⚙️ 设置**，填入兼容 OpenAI 格式的多模态视觉模型（支持 DeepSeek、阿里云百炼、智谱、硅基流动、OpenRouter 等），即可开启「拍包装自动填表」「桌面长按快速识茶」与「AI 茶学顾问」。

### 2. 配对 Obsidian 桌面端同步

1. 构建或安装 [`teago-ob-plugin`](teago-ob-plugin/README.md) 至你的 Obsidian 仓库插件目录并启用。
2. 在 Obsidian 侧边栏点击 **TeaGo 同步** 打开局域网接收二维码（默认优先 `28-Tea/` 根目录）。
3. 在手机 TeaGo 首页点击右上角 **扫码图标** 扫描屏幕二维码，几秒内即可完成增量传图与分区 Markdown 同步。

<details>
<summary>🛠️ <strong>开发者指南：仓库目录结构与本地构建命令</strong></summary>

```text
TeaGo/
├── AGENTS.md                  # 仓库级工程规范与协作红线
├── README.md / README.en.md   # 中英双语门面文档
├── site/                      # 独立 GitHub Pages 宣传官网（零构建纯静态资源）
├── scripts/
│   ├── deploy-android.ps1     # Android 增量/全量构建与真机 adb 装包脚本
│   └── generate-release-notes.py # CI 自动生成 GitHub Release 发布页脚本
├── docs/                      # 单一事实来源（SSOT）：PRD、架构、契约、国标、Stitch 原型
├── teago-app/                 # Android 客户端（Kotlin + Compose + Room v5 + CameraX）
└── teago-ob-plugin/           # Obsidian 桌面端插件（TypeScript + esbuild + Vitest）
```

- **Android 本地构建与装包**（需 JDK 17/21 与 Android SDK）：
  ```powershell
  # 复制 local.properties.example 为 teago-app/local.properties 并填入 sdk.dir
  .\scripts\deploy-android.ps1
  # 或轻量 Kotlin 编译检查
  .\teago-app\gradlew.bat -p teago-app :app:compileDebugKotlin
  ```
- **Obsidian 插件检查与构建**：
  ```powershell
  pnpm --dir teago-ob-plugin typecheck
  pnpm --dir teago-ob-plugin test
  pnpm --dir teago-ob-plugin build
  ```

</details>

---

## 📚 文档索引与版本兼容矩阵

| 模块 / 文档 | 说明 | 当前版本 | 链接 |
| :--- | :--- | :--- | :--- |
| **Android 客户端** | Kotlin · Compose · Room v5 · CameraX | `1.0.2` (`versionCode = 7`) | [teago-app/README.md](teago-app/README.md) |
| **Obsidian 插件** | TypeScript · 按需 HTTP 服务 · 分区渲染 | `1.0.0` (`minAppVersion: 1.9.0`) | [teago-ob-plugin/README.md](teago-ob-plugin/README.md) |
| **同步协议契约** | 双端二维码、9 个 REST 端点与覆盖语义（SSOT） | `v1` | [v0.1-sync-contract.md](docs/contracts/v0.1-sync-contract.md) |
| **文档中心 & 路线图** | PRD、架构、UI 规范、待办清单与更新日志 | `1.0.2` | [docs/README.md](docs/README.md) · [CHANGELOG](docs/CHANGELOG.md) · [TODOLIST](docs/TODOLIST.md) |
