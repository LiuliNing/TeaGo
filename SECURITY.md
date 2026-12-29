# 安全策略 / Security Policy

## 支持的版本 / Supported Versions

当前仅以下主线版本接收安全更新与漏洞修复，旧版本请升级至最新 Release：

| 模块 / Module | 支持版本 / Supported | 说明 / Notes |
| :--- | :--- | :--- |
| `teago-app` (Android) | `1.0.x` (最新 Release) | 请从 [GitHub Releases](https://github.com/LiuliNing/TeaGo/releases/latest) 获取官方签名 APK |
| `teago-ob-plugin` (Obsidian) | `1.0.x` | 仅建议搭配本地桌面端 Obsidian 库使用 |

---

## 私下上报漏洞 / Reporting a Vulnerability

如果您发现 TeaGo 存在安全隐患或潜在漏洞，**请勿**在公开的 GitHub Issue、Discussion 或 Pull Request 中直接披露漏洞利用细节、个人 API Key、签名凭据或真实隐私数据。

请优先通过 GitHub 私有安全报告通道提交：

- 👉 [私下上报安全漏洞 / Report a vulnerability](https://github.com/LiuliNing/TeaGo/security/advisories/new)

### 建议在报告中包含以下信息

1. **受影响模块与版本**：例如 `teago-app 1.0.3`、`teago-ob-plugin 1.0.0` 或 `.github/workflows/*`。
2. **问题描述与影响范围**：涉及的数据边界、网络入口或权限风险。
3. **最小复现步骤**：文字步骤、脱敏后的配置示例或日志片段（请先移除任何真实 Key / Token）。

维护者将在收到报告后尽量于 **7 天内** 确认收到并评估修复方案，修复发布前请协助保持信息非公开。

---

## 重点关注的安全范围 / Security Scope

TeaGo 为本地优先（Local-First）应用，当前重点守护以下边界：

- **Android 客户端凭据与传输安全**：用户自行配置的视觉/问答 AI API Key 使用 Android Keystore（AES-256-GCM）加密存储并排除出系统云备份与设备迁移；AI 服务请求层强制校验 `https://` 与现代 TLS；Release 构建强制置空内置调试 Key 并开启 R8 混淆。
- **局域网纯扫码同步安全**：局域网同步使用一次性会话 Token（`X-Sync-Token`），Android 端限制仅连接私网/回环地址并禁用重定向；Obsidian 端仅限写入目标笔记库 `28-Tea/` 内的托管区域与 SHA-256 媒体目录。
- **供应链与发布流水线**：第三方依赖漏洞、构建脚本与 `.github/workflows/*` 发布流程中的签名密钥保护。

---

## Security Policy (English)

Please **do not** report security vulnerabilities through public GitHub issues, discussions, or pull requests.

Instead, please report them privately via GitHub Security Advisories:

- 👉 [https://github.com/LiuliNing/TeaGo/security/advisories/new](https://github.com/LiuliNing/TeaGo/security/advisories/new)

When reporting an issue, please include the affected component (`teago-app`, `teago-ob-plugin`, or CI workflows), version number, impact summary, and minimal sanitized reproduction steps. You should receive an acknowledgment within **7 days**.
