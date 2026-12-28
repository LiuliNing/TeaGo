# teago-ob-plugin（Obsidian 桌面端同步插件）

> 当前状态：待按 [v0.1 MVP 实施计划](../docs/plans/2026-12-28-v0.1-mvp-execplan.md) M1–M2 里程碑搭建 TypeScript + esbuild 插件工程。

## 定位与技术基线

- **定位**：在桌面端 Obsidian 内提供按需启停的局域网 HTTP 接收与恢复服务（`isDesktopOnly: true`），免除独立 Spring Boot 后端运维，通过二维码与 `teago-app` 完成双向同步，并按分区所有权规则渲染 `28-Tea/` 笔记与 `.base` 视图。
- **技术栈**：`TypeScript 5.7.x` + `esbuild` + `obsidian` API + Node 内置 `http` / `os` / `crypto` / `fs/promises` + `qrcode`，包管理器锁定 `pnpm`（必须提交 `pnpm-lock.yaml`）。

## 生产库隔离与手动部署约定

- 开发构建产物（`main.js`、`manifest.json`、`styles.css`）留在当前模块目录或 `dist/`，**严禁**在自动化脚本中直接覆盖个人生产库 `D:\AiWorkspace\AIObsidian\`。
- 本地构建检查命令：`pnpm --dir teago-ob-plugin build`。
- 确认测试无误后，由用户手动将构建产物复制到 `D:\AiWorkspace\AIObsidian\.obsidian\plugins\teago-sync\` 并在 Obsidian 中启用。
