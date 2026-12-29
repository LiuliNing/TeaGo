# teago-app（TeaGo Android 客户端）

> **当前版本**：`1.0.3`（`versionCode = 8`）｜ **设计风格**：宣纸青瓷（Warm Paper & Celadon）

`teago-app` 是 **TeaGo** 的移动端离线采集与专业评茶客户端，专注于喝茶现场的低摩擦记录、国标感官审评与 AI 辅助识茶。

## 核心能力

- **茶柜管理与双轨呈现**：固定 2×2 四宫格拼图（包装 / 干茶 / 汤色 / 茶底）、双层状态与六大茶类筛选、自定义三级喜爱色标调色板、克价/斤价实时核算。
- **桌面长按双快捷入口**：支持长按桌面图标直达「拍照录入」（拍完自动 AI 识图填表）与「快速识茶」（通用识图、联动图鉴、多轮追问、阅后即焚与一键收入茶柜）。
- **国标 `GB/T 23776-2018` 审评引擎**：覆盖全 11 类国标审评形态与分泡倒计时器；五因子采用手风琴 4 档基线 + 特征/缺陷标签点选自动算分（含 `±1` 微调），Room `v5` 持久化。
- **风味轮与茶谱国标库**：128 词 8 色风味轮、32 份国家茶叶标准离线速查、《中国茶图鉴》自动匹配与 AI 茶情问答。
- **零后端扫码同步**：CameraX 全屏扫码器，支持局域网并发探测、WebP（≤`1600px`）+ SHA-256 去重上传及恢复包还原。

## 技术基线

- 包名 / `applicationId`：`com.teago`
- 构建基线：`AGP 9.2.1` + `Kotlin 2.2.21` + `KSP 2.3.9` + `Compose BOM 2026.06.00`
- 本地存储与媒体：`Room 2.8.4`（Schema `v5`）+ `CameraX 1.4.2` + `Coil 2.7.0` + `OkHttp 5.4.0` + `ZXing 4.3.0`
- 编译环境：`compileSdk 37` / `minSdk 29` / `targetSdk 36` / `Java 17`（命令行 JDK 21 编译）

## 本地构建与调试

1. 将 [local.properties.example](local.properties.example) 复制为 `local.properties`（已被 `.gitignore` 忽略，严禁提交）。
2. 填入本机 Android SDK 路径（`sdk.dir=<你的 Android SDK 路径>`）；如需 Release 签名或默认视觉模型注入，可按示例追加配置。
3. 常用命令（仓库根目录执行）：
   ```powershell
   # 轻量 Kotlin 编译检查
   .\teago-app\gradlew.bat -p teago-app :app:compileDebugKotlin

   # 增量/全量构建并安装到真机
   .\scripts\deploy-android.ps1
   ```

## 相关文档

- [根目录介绍](../README.md) · [文档中心](../docs/README.md) · [代码定位索引](../docs/CODE_MAP.md) · [版本变更日志](../docs/CHANGELOG.md)
