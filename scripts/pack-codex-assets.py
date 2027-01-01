#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TeaGo 离线图鉴资产打包与校验脚本：
将本机 `teago-app/app/src/main/assets/` 中的 `codex_local.json` 与 `codex_images/`
校验无误后打包为跨平台确定性的 `codex-assets.tar.gz` 及 `codex-assets.sha256`，
供私有仓库托管与 GitHub Actions 发版流水线只读注入。
"""

from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import sys
import tarfile
from pathlib import Path


def validate_codex_assets(assets_dir: Path) -> tuple[Path, list[Path], int]:
    """校验 codex_local.json 与 codex_images/ 完整性并返回待打包路径。"""
    json_path = assets_dir / "codex_local.json"
    images_dir = assets_dir / "codex_images"

    if not json_path.is_file():
        raise FileNotFoundError(f"缺少完整图鉴索引文件：{json_path}")
    if not images_dir.is_dir():
        raise FileNotFoundError(f"缺少图鉴配图目录：{images_dir}")

    try:
        payload = json.loads(json_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        raise ValueError(f"codex_local.json 不是合法 UTF-8 JSON：{exc}") from exc

    edition = payload.get("edition")
    teas = payload.get("teas")
    if edition != "local_full":
        raise ValueError(f"codex_local.json 的 edition 必须为 'local_full'，当前为：{edition!r}")
    if not isinstance(teas, list) or len(teas) == 0:
        raise ValueError("codex_local.json 的 teas 列表为空或格式无效")

    missing_images: list[str] = []
    for entry in teas:
        if not isinstance(entry, dict):
            continue
        rel_asset = str(entry.get("imageAsset") or "").strip()
        if not rel_asset:
            continue
        target = assets_dir / Path(rel_asset)
        if not target.is_file():
            missing_images.append(rel_asset)

    if missing_images:
        preview = ", ".join(missing_images[:5])
        raise FileNotFoundError(
            f"检测到 {len(missing_images)} 个 imageAsset 引用的配图缺失（示例：{preview}）"
        )

    image_files = sorted(
        (p for p in images_dir.iterdir() if p.is_file()),
        key=lambda p: p.name,
    )
    if not image_files:
        raise FileNotFoundError(f"配图目录为空：{images_dir}")

    return json_path, image_files, len(teas)


def compute_sha256(file_path: Path) -> str:
    """计算文件的小写 SHA-256 十六进制摘要。"""
    digest = hashlib.sha256()
    with file_path.open("rb") as fp:
        for chunk in iter(lambda: fp.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def pack_codex_assets(assets_dir: Path, output_dir: Path) -> tuple[Path, Path, int, int]:
    """校验并打包离线图鉴资产至指定输出目录，返回产物路径与条目统计。"""
    json_path, image_files, tea_count = validate_codex_assets(assets_dir)

    output_dir.mkdir(parents=True, exist_ok=True)
    archive_path = output_dir / "codex-assets.tar.gz"
    sha_path = output_dir / "codex-assets.sha256"

    # 固定 mtime 与 gzip header，确保在 Windows 下生成确定性的 POSIX tar.gz 归档
    with archive_path.open("wb") as raw_fp:
        with gzip.GzipFile(filename="", mode="wb", fileobj=raw_fp, mtime=0) as gz_fp:
            with tarfile.open(fileobj=gz_fp, mode="w", format=tarfile.PAX_FORMAT) as tar:
                def add_deterministic(src: Path, arcname: str) -> None:
                    info = tar.gettarinfo(str(src), arcname=arcname)
                    info.uid = 0
                    info.gid = 0
                    info.uname = "root"
                    info.gname = "root"
                    info.mtime = 0
                    info.mode = 0o644
                    with src.open("rb") as src_fp:
                        tar.addfile(info, src_fp)

                add_deterministic(json_path, "codex_local.json")
                for img_path in image_files:
                    add_deterministic(img_path, f"codex_images/{img_path.name}")

    expected_members = 1 + len(image_files)
    with tarfile.open(archive_path, "r:gz") as verify_tar:
        members = verify_tar.getnames()
        if len(members) != expected_members:
            raise RuntimeError(
                f"归档校验失败：期望 {expected_members} 个条目，实际 {len(members)} 个"
            )

    sha256_hex = compute_sha256(archive_path)
    sha_path.write_text(f"{sha256_hex}  codex-assets.tar.gz\n", encoding="utf-8", newline="\n")

    size_mb = archive_path.stat().st_size / 1048576
    print(f"[TeaGo Codex Pack] 校验通过：名茶 {tea_count} 款，配图 {len(image_files)} 张")
    print(f"[TeaGo Codex Pack] 归档输出：{archive_path} ({size_mb:.2f} MB)")
    print(f"[TeaGo Codex Pack] SHA-256 ：{sha256_hex} -> {sha_path}")
    return archive_path, sha_path, tea_count, len(image_files)


def main() -> int:
    parser = argparse.ArgumentParser(description="TeaGo 离线图鉴资产校验与打包工具")
    parser.add_argument(
        "--assets-dir",
        type=Path,
        default=Path("teago-app/app/src/main/assets"),
        help="Android assets 目录（默认 teago-app/app/src/main/assets）",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=Path("build/codex-pack"),
        help="压缩包与校验文件输出目录（默认 build/codex-pack）",
    )
    args = parser.parse_args()

    try:
        pack_codex_assets(args.assets_dir, args.output_dir)
    except Exception as exc:
        print(f"[ERROR] {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
