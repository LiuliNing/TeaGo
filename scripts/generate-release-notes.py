#!/usr/bin/env python3
"""
TeaGo GitHub Release 发布页自动化排版生成器。

从 docs/CHANGELOG.md 提取对应版本的更新亮点，结合 APK 产物信息、SHA-256 校验值与
双端兼容基线，输出结构化、高颜值的 Markdown 发布页正文。
"""

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path


def extract_changelog_section(changelog_text: str, raw_tag: str) -> tuple[str, str]:
    """按版本号提取 CHANGELOG.md 对应小节；未命中精确版本时回退提取最新一节。"""
    normalized = raw_tag.strip().lstrip("vV")
    # 匹配 形如 ## [1.0.1] - 2026-12-29（...）
    pattern = re.compile(r"^##\s+\[([^\]]+)\]([^\n]*)\n", re.MULTILINE)
    matches = list(pattern.finditer(changelog_text))
    if not matches:
        return normalized, "_暂无变更日志摘要，请参考下方源码对比记录。_"

    target_idx: int | None = None
    for idx, m in enumerate(matches):
        ver = m.group(1).strip()
        if ver == normalized or ver == raw_tag.strip():
            target_idx = idx
            break

    if target_idx is None:
        # 兜底取第一段正式版本记录
        target_idx = 0

    start = matches[target_idx].end()
    end = matches[target_idx + 1].start() if target_idx + 1 < len(matches) else len(changelog_text)
    header_ver = matches[target_idx].group(1).strip()
    body = changelog_text[start:end].strip()
    # 去掉尾部孤立分隔线
    body = re.sub(r"\n---\s*$", "", body).strip()
    return header_ver, body or "_本版本为维护性发布，具体改动见对比链接。_"


def read_app_version_info(gradle_path: Path) -> tuple[str, str]:
    """从 build.gradle.kts 读取 versionName 与 versionCode。"""
    if not gradle_path.exists():
        return "—", "—"
    text = gradle_path.read_text(encoding="utf-8")
    ver_name_m = re.search(r'versionName\s*=\s*"([^"]+)"', text)
    ver_code_m = re.search(r"versionCode\s*=\s*(\d+)", text)
    return (
        ver_name_m.group(1) if ver_name_m else "—",
        ver_code_m.group(1) if ver_code_m else "—",
    )


def read_ob_plugin_version(pkg_path: Path) -> str:
    """从 teago-ob-plugin/package.json 读取插件版本号。"""
    if not pkg_path.exists():
        return "1.0.0"
    try:
        data = json.loads(pkg_path.read_text(encoding="utf-8"))
        return str(data.get("version") or "1.0.0")
    except Exception:
        return "1.0.0"


def build_release_markdown(
    tag: str,
    apk_name: str,
    apk_size: str,
    sha256: str,
    repo: str,
    site_url: str,
    changelog_path: Path,
    gradle_path: Path,
    ob_pkg_path: Path,
    prev_tag: str,
) -> str:
    changelog_text = changelog_path.read_text(encoding="utf-8") if changelog_path.exists() else ""
    matched_ver, highlights_body = extract_changelog_section(changelog_text, tag)
    app_ver, version_code = read_app_version_info(gradle_path)
    ob_ver = read_ob_plugin_version(ob_pkg_path)

    display_app_ver = app_ver if app_ver != "—" else matched_ver
    compare_line = (
        f"- **完整变更对比（Full Changelog）**：[`{prev_tag}...{tag}`](https://github.com/{repo}/compare/{prev_tag}...{tag})"
        if prev_tag and prev_tag != tag
        else f"- **代码快照（Source Tag）**：[`{tag}`](https://github.com/{repo}/tree/{tag})"
    )

    lines = [
        '<div align="center">',
        "",
        f"### 🍵 TeaGo `{tag}` 正式发布",
        "",
        (
            f"[![官网](https://img.shields.io/badge/Website-TeaGo%20官网-2F664E?style=flat-square)]({site_url}) "
            f"[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-4E9A78?style=flat-square)](#%E4%B8%8B%E8%BD%BD%E4%B8%8E%E5%AE%89%E8%A3%85%E6%8C%87%E5%8D%97) "
            f"[![Standard](https://img.shields.io/badge/GB%2FT%2023776--2018-v{display_app_ver}-B87A28?style=flat-square)](https://github.com/{repo}/blob/main/docs/CHANGELOG.md)"
        ),
        "",
        "> **「宣纸青瓷」离线随身评茶 App · 零后端局域网扫码沉淀至 Obsidian**  ",
        f"> *Warm Paper & Celadon Pocket Tea Journal — Signed Android APK release `{tag}`.*",
        "",
        "</div>",
        "",
        "---",
        "",
        "## ✨ 本次更新亮点",
        "",
        highlights_body,
        "",
        "---",
        "",
        "## 📦 下载与安装指南",
        "",
        "| 发布资产 | 适用平台 | 文件大小 | 说明 |",
        "| :--- | :--- | :---: | :--- |",
        f"| **`{apk_name}`** | Android 10+ (`API 29+`, `arm64-v8a` 等全兼容签名包) | `{apk_size}` | 正式签名安装包，支持覆盖升级保留本地数据 |",
        "| **`SHA256SUMS.txt`** | Windows / macOS / Linux | `< 1 KB` | APK 文件完整性校验摘要 |",
        "",
        "1. 在上方 **Assets** 折叠区下载 `TeaGo-...-release.apk` 到 Android 手机并直接安装。",
        "2. **小米 HyperOS / MIUI / 华为等系统提示**：首次安装第三方应用如遇「未知来源应用」或安全提醒，选择允许本次安装即可；**保留旧版茶柜数据**请直接覆盖安装，切勿先卸载。",
        "3. **AI 视觉与问茶**：安装后点击茶柜首页右上角 **⚙️ 设置**，填入兼容 OpenAI 格式的多模态模型（如 DeepSeek / 百炼 / 智谱 / OpenRouter）即可开启拍包装填表、桌面长按快速识茶与 AI 茶学顾问。",
        "",
        "---",
        "",
        "## 🔄 双端版本兼容矩阵",
        "",
        "| 模块 | 当前版本 | 同步协议 | 备注 |",
        "| :--- | :---: | :---: | :--- |",
        f"| **Android 客户端 (`teago-app`)** | `{display_app_ver}` (`versionCode = {version_code}`) | `sync-protocol v1.1` | 本次 Release 安装包 |",
        f"| **Obsidian 桌面端插件 (`teago-ob-plugin`)** | `{ob_ver}` (`minAppVersion: 1.9.0`) | `sync-protocol v1.1` | 向后兼容 v1，支持局域网扫码双向同步 |",
        "",
        "---",
        "",
        "## 🔐 文件完整性校验（SHA-256）",
        "",
        "```text",
        f"{sha256}  {apk_name}",
        "```",
        "",
        "<details>",
        "<summary>展开查看本地校验命令（Windows PowerShell / Linux / macOS）</summary>",
        "",
        "```powershell",
        f"# Windows PowerShell\nGet-FileHash .\\{apk_name} -Algorithm SHA256",
        "```",
        "",
        "```bash",
        f"# Linux / macOS\nsha256sum -c SHA256SUMS.txt",
        "```",
        "",
        "</details>",
        "",
        "---",
        "",
        "## 🔗 相关链接",
        "",
        compare_line,
        f"- **项目主页与介绍**：[{site_url}]({site_url})",
        f"- **完整更新日志**：[`docs/CHANGELOG.md`](https://github.com/{repo}/blob/main/docs/CHANGELOG.md)",
        f"- **双端同步契约**：[`docs/contracts/v0.1-sync-contract.md`](https://github.com/{repo}/blob/main/docs/contracts/v0.1-sync-contract.md)",
        "",
    ]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate formatted TeaGo GitHub Release notes.")
    parser.add_argument("--tag", required=True, help="Release tag, e.g. v1.0.1")
    parser.add_argument("--apk-name", required=True, help="Packaged APK filename")
    parser.add_argument("--apk-size", required=True, help="Human-readable APK size, e.g. 18.4 MB")
    parser.add_argument("--sha256", required=True, help="Lowercase SHA-256 hex digest of APK")
    parser.add_argument("--repo", default="LiuliNing/TeaGo", help="GitHub owner/repo slug")
    parser.add_argument("--site-url", default="https://liulining.github.io/TeaGo/", help="Project website URL")
    parser.add_argument("--changelog", default="docs/CHANGELOG.md", help="Path to CHANGELOG.md")
    parser.add_argument("--gradle", default="teago-app/app/build.gradle.kts", help="Path to app build.gradle.kts")
    parser.add_argument("--ob-package", default="teago-ob-plugin/package.json", help="Path to OB plugin package.json")
    parser.add_argument("--prev-tag", default="", help="Optional previous git tag for compare link")
    parser.add_argument("--output", required=True, help="Output markdown file path")
    args = parser.parse_args()

    md = build_release_markdown(
        tag=args.tag,
        apk_name=args.apk_name,
        apk_size=args.apk_size,
        sha256=args.sha256,
        repo=args.repo,
        site_url=args.site_url,
        changelog_path=Path(args.changelog),
        gradle_path=Path(args.gradle),
        ob_pkg_path=Path(args.ob_package),
        prev_tag=args.prev_tag.strip(),
    )
    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(md, encoding="utf-8", newline="\n")
    print(f"Generated release notes: {out_path} ({len(md)} chars)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
