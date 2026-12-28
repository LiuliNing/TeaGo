# teago-app（Android 客户端模块）

> 当前状态：待按 [v0.1 MVP 实施计划](../docs/plans/2026-12-28-v0.1-mvp-execplan.md) M1 里程碑生成 Gradle/Compose 工程脚手架。

## 技术基线（对齐 WalkGo-App）

- 包名 / `applicationId`：`com.teago`
- 构建基线：`AGP 9.2.1` + `Kotlin 2.2.21` + `KSP 2.3.9` + `Compose BOM 2026.06.00`
- 本地存储与媒体：`Room 2.8.4` + `CameraX 1.4.2` + `Coil 2.7.0` + `OkHttp 5.4.0` + `ZXing 4.3.0`
- 编译环境：`compileSdk 37` / `minSdk 29` / `targetSdk 36` / `Java 17`（命令行 JDK 21 编译）

## 本地配置

1. 将 [local.properties.example](local.properties.example) 复制为 `local.properties`（已被 `.gitignore` 忽略，严禁提交）。
2. 填入本机 Android SDK 路径（如 `sdk.dir=C\:\\Users\\LiuLiNing\\AppData\\Local\\Android\\Sdk`）；如需 Release 签名，再填入本地签名配置。
3. 真机调试通过仓库根目录 `.\scripts\deploy-android.ps1` 或 IDE `Ctrl + Shift + B` 执行。
