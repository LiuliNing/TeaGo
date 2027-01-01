#!/usr/bin/env python3
"""
TeaGo 应用内更新清单（update-manifest.json）生成器。

复用 generate-release-notes.py 的 CHANGELOG 段落提取与版本读取逻辑，生成供 Android 端
直接解析的静态 JSON 清单，并将 CNB 国内高速通道排在下载列表首位、GitHub 官方源作为兜底。
"""

from __future__ import annotations

import argparse
import importlib.util
import json
import re
from datetime import datetime, timezone
from pathlib import Path


def _load_release_notes_helpers():
    script_path = Path(__file__).resolve().parent / "generate-release-notes.py"
    spec = importlib.util.spec_from_file_location("teago_release_notes", script_path)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"无法加载脚本：{script_path}")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def clean_release_notes_for_mobile(markdown_body: str, max_chars: int = 1600) -> str:
    """将 CHANGELOG Markdown 段落清洗为手机弹窗易读的精简纯文本。"""
    lines: list[str] = []
    for raw_line in markdown_body.splitlines():
        line = raw_line.strip()
        if not line or line == "---":
            continue
        # 去掉粗体星号与反引号包裹，保留语义符号
        line = re.sub(r"\*\*([^*]+)\*\*", r"\1", line)
        line = re.sub(r"`([^`]+)`", r"\1", line)
        # 去掉 Markdown 链接语法 [text](url) -> text
        line = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", line)
        # 统一列表前缀
        if line.startswith("- "):
            line = "• " + line[2:].strip()
        elif line.startswith("### "):
            line = line[4:].strip()
        lines.append(line)

    cleaned = "\n".join(lines).strip()
    if not cleaned:
        cleaned = "本次更新包含功能优化与稳定性改进。"
    if len(cleaned) > max_chars:
        cleaned = cleaned[: max_chars - 1].rstrip() + "…"
    return cleaned


def build_update_manifest(
    tag: str,
    apk_name: str,
    apk_bytes: int,
    sha256: str,
    github_repo: str,
    cnb_repo: str,
    changelog_path: Path,
    gradle_path: Path,
) -> dict:
    helpers = _load_release_notes_helpers()
    changelog_text = changelog_path.read_text(encoding="utf-8") if changelog_path.exists() else ""
    matched_ver, raw_body = helpers.extract_changelog_section(changelog_text, tag)
    app_ver, raw_ver_code = helpers.read_app_version_info(gradle_path)

    version_name = (
        app_ver
        if app_ver and app_ver != "—"
        else (matched_ver or tag.strip().lstrip("vV"))
    )
    version_code = int(raw_ver_code) if str(raw_ver_code).isdigit() else 0

    clean_gh = github_repo.strip().strip("/")
    clean_cnb = cnb_repo.strip().strip("/")

    download_urls: list[dict[str, str]] = []
    if clean_cnb:
        download_urls.append(
            {
                "label": "CNB 国内高速通道",
                "url": f"https://cnb.cool/{clean_cnb}/-/releases/download/{tag}/{apk_name}",
            }
        )
    if clean_gh:
        download_urls.append(
            {
                "label": "GitHub 官方源",
                "url": f"https://github.com/{clean_gh}/releases/download/{tag}/{apk_name}",
            }
        )

    github_release_page = f"https://github.com/{clean_gh}/releases/tag/{tag}"
    cnb_release_page = (
        f"https://cnb.cool/{clean_cnb}/-/releases/tag/{tag}" if clean_cnb else github_release_page
    )

    return {
        "schemaVersion": 1,
        "tag": tag,
        "versionCode": version_code,
        "versionName": version_name,
        "publishedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "apkName": apk_name,
        "sizeBytes": apk_bytes,
        "sha256": sha256.strip().lower(),
        "releaseNotes": clean_release_notes_for_mobile(raw_body),
        "releasePageUrl": cnb_release_page,
        "fallbackReleasePageUrl": github_release_page,
        "downloadUrls": download_urls,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate TeaGo update-manifest.json.")
    parser.add_argument("--tag", required=True, help="Release tag, e.g. v1.3.0")
    parser.add_argument("--apk-name", required=True, help="Packaged APK filename")
    parser.add_argument("--apk-bytes", required=True, type=int, help="Exact APK file size in bytes")
    parser.add_argument("--sha256", required=True, help="Lowercase SHA-256 hex digest of APK")
    parser.add_argument("--github-repo", default="LiuliNing/TeaGo", help="GitHub owner/repo slug")
    parser.add_argument("--cnb-repo", default="TeaGo-2027/TeaGo", help="CNB group/repo slug (empty to omit)")
    parser.add_argument("--changelog", default="docs/CHANGELOG.md", help="Path to CHANGELOG.md")
    parser.add_argument("--gradle", default="teago-app/app/build.gradle.kts", help="Path to app build.gradle.kts")
    parser.add_argument("--output", required=True, help="Output JSON file path")
    args = parser.parse_args()

    manifest = build_update_manifest(
        tag=args.tag.strip(),
        apk_name=args.apk_name.strip(),
        apk_bytes=args.apk_bytes,
        sha256=args.sha256,
        github_repo=args.github_repo,
        cnb_repo=args.cnb_repo,
        changelog_path=Path(args.changelog),
        gradle_path=Path(args.gradle),
    )

    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
        newline="\n",
    )
    print(f"Generated update manifest: {out_path} (versionCode={manifest['versionCode']}, versionName={manifest['versionName']})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
