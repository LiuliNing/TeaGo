# teago-ob-plugin（TeaGo Obsidian 桌面端同步插件）

> **当前版本**：`1.0.0`（`minAppVersion: 1.9.0`）｜ **运行模式**：`isDesktopOnly: true`

`teago-ob-plugin` 是 **TeaGo** 的桌面端知识沉淀接收器：在 Obsidian 内按需启动轻量局域网 HTTP 服务，免除独立后端与数据库运维，通过二维码与手机端 `teago-app` 完成安全、去重的双向数据同步。

## 核心职责

- **按需启停局域网服务**：仅在打开「扫码同步（接收手机数据）」或「恢复到手机」弹窗时监听 `0.0.0.0` HTTP 端口，实现 `/api/v1/` 全部 9 个 REST 端点与 `X-Sync-Token` 鉴权，关闭弹窗即销毁服务。
- **分区所有权（Zoned Ownership）**：严格以 YAML Frontmatter 中的不可变 `tea_id` 定位笔记，仅更新托管 Frontmatter 键与 `<!-- TEAGO:AUTO:START -->` 至 `<!-- TEAGO:AUTO:END -->` 区块，完整保留自由随笔、双链 `[[...]]` 与外部评测。
- **无损快照与图鉴联动**：在自动区嵌入 `TEAGO:DATA:v1` 无损恢复快照、包装/茶样 WebP 附件（`28-Tea/assets/<sha256>.webp`）、包装标签表、图鉴双链，并内置 `Tea-Cabinet.base` 视图模板生成器。

## 技术基线

- **技术栈**：`TypeScript 5.7.x` + `esbuild` + `obsidian` API + Node 内置 `http` / `os` / `crypto` / `fs/promises` + `qrcode` + `Vitest`
- **包管理器**：锁定 `pnpm`（`pnpm-lock.yaml`）

## 构建、测试与手动安装

```powershell
# 类型检查、单元测试与生产构建
pnpm --dir teago-ob-plugin typecheck
pnpm --dir teago-ob-plugin test
pnpm --dir teago-ob-plugin build
```

- 构建产物（`main.js`、`manifest.json`、`styles.css`）保持隔离，不自动覆写个人生产库；验证无误后，手动复制到个人 Obsidian 仓库的 `.obsidian/plugins/teago-sync/` 目录并在插件设置中启用即可。

## 相关文档

- [根目录介绍](../README.md) · [跨端同步契约 (SSOT)](../docs/contracts/v0.1-sync-contract.md) · [版本变更日志](../docs/CHANGELOG.md)
