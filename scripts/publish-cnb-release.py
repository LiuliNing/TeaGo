#!/usr/bin/env python3
"""
TeaGo CNB（cnb.cool）Release 自动双发脚本。

仅使用 Python 标准库：
1. 若未配置 CNB_TOKEN 或 --repo 为空，平滑跳过并返回 0（不阻断 GitHub 主发布）；
2. 将当前 Tag（以及必要时 HEAD 分支）同步推送至 CNB 公开仓库（全程严格脱敏 Token）；
3. 查询或创建/更新 CNB Release；
4. 按 CNB 两阶段预签名上传规范（asset-upload-url -> PUT -> verify_url）上传所有附件。
"""

from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

CNB_API_BASE = "https://api.cnb.cool"


def _mask_secret(text: str, secret: str) -> str:
    if not secret:
        return text
    return text.replace(secret, "***")


def _run_git(args: list[str], secret: str) -> tuple[int, str]:
    proc = subprocess.run(
        ["git", *args],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    combined = ((proc.stdout or "") + "\n" + (proc.stderr or "")).strip()
    return proc.returncode, _mask_secret(combined, secret)


def sync_git_tag_to_cnb(repo: str, tag: str, token: str) -> None:
    """将当前提交与目标 Tag 推送到 CNB 仓库，确保 Release 绑定在真实提交上。"""
    code_shallow, out_shallow = _run_git(["rev-parse", "--is-shallow-repository"], secret=token)
    if code_shallow == 0 and out_shallow.strip().lower() == "true":
        code_unshallow, out_unshallow = _run_git(["fetch", "--unshallow", "origin"], secret=token)
        if code_unshallow == 0:
            print("Unshallowed repository history before CNB push.")
        else:
            print(f"Note: failed to unshallow repository ({out_unshallow})")

    encoded_token = urllib.parse.quote(token, safe="")
    auth_remote = f"https://cnb:{encoded_token}@cnb.cool/{repo}.git"

    # 先尝试同步当前提交到 main（非强制，兼容空仓初始化或正常快进；已有冲突不阻断后续 Tag 推送）
    code_branch, out_branch = _run_git(
        ["push", auth_remote, "HEAD:refs/heads/main"],
        secret=token,
    )
    if code_branch == 0:
        print(f"Synced HEAD -> CNB main ({repo})")
    else:
        print(f"Note: skipped updating CNB main branch ({out_branch})")

    # 强制同步当前 Release Tag，保证 Tag 指向本次构建提交
    code_tag, out_tag = _run_git(
        ["push", auth_remote, "--force", f"HEAD:refs/tags/{tag}"],
        secret=token,
    )
    if code_tag != 0:
        raise RuntimeError(f"Failed to push tag '{tag}' to CNB: {out_tag}")
    print(f"Synced tag '{tag}' -> CNB ({repo})")


def cnb_api_json(
    method: str,
    url: str,
    token: str,
    payload: dict | None = None,
    allow_404: bool = False,
) -> tuple[int, dict | None]:
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": "application/vnd.cnb.api+json",
        "User-Agent": "TeaGo-CI-Publisher/1.0",
    }
    data_bytes = None
    if payload is not None:
        headers["Content-Type"] = "application/json"
        data_bytes = json.dumps(payload, ensure_ascii=False).encode("utf-8")

    req = urllib.request.Request(url, data=data_bytes, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            raw = resp.read().decode("utf-8", errors="replace").strip()
            return resp.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as err:
        raw_err = err.read().decode("utf-8", errors="replace").strip()
        if allow_404 and err.code == 404:
            return 404, None
        raise RuntimeError(
            f"CNB API {method} {url} failed with HTTP {err.code}: {_mask_secret(raw_err, token)}"
        ) from err


def ensure_cnb_release(repo: str, tag: str, title: str, body: str, token: str) -> str:
    """按 Tag 查询 Release；不存在则创建，存在则更新标题与说明，返回 release_id。"""
    quoted_tag = urllib.parse.quote(tag, safe="")
    tag_url = f"{CNB_API_BASE}/{repo}/-/releases/tags/{quoted_tag}"
    status, existing = cnb_api_json("GET", tag_url, token, allow_404=True)

    if status == 200 and existing and existing.get("id"):
        release_id = str(existing["id"])
        patch_url = f"{CNB_API_BASE}/{repo}/-/releases/{release_id}"
        cnb_api_json(
            "PATCH",
            patch_url,
            token,
            payload={
                "name": title,
                "body": body,
                "draft": False,
                "prerelease": False,
                "make_latest": "true",
            },
        )
        print(f"Updated existing CNB release id={release_id} for tag={tag}")
        return release_id

    create_url = f"{CNB_API_BASE}/{repo}/-/releases"
    _, created = cnb_api_json(
        "POST",
        create_url,
        token,
        payload={
            "tag_name": tag,
            "name": title,
            "body": body,
            "draft": False,
            "prerelease": False,
            "make_latest": "true",
        },
    )
    if not created or not created.get("id"):
        raise RuntimeError(f"CNB create release did not return an id: {created}")
    release_id = str(created["id"])
    print(f"Created CNB release id={release_id} for tag={tag}")
    return release_id


def put_binary_presigned(upload_url: str, file_path: Path) -> None:
    """向预签名对象存储地址 PUT 原始文件字节流（绝不附带 CNB Authorization 头）。"""
    data = file_path.read_bytes()
    req = urllib.request.Request(
        upload_url,
        data=data,
        headers={
            "Content-Type": "application/octet-stream",
            "Content-Length": str(len(data)),
        },
        method="PUT",
    )
    try:
        with urllib.request.urlopen(req, timeout=180) as resp:
            if resp.status not in (200, 201, 204):
                raise RuntimeError(f"Unexpected PUT status {resp.status} for {file_path.name}")
    except urllib.error.HTTPError as err:
        raw_err = err.read().decode("utf-8", errors="replace").strip()
        raise RuntimeError(f"PUT upload failed for {file_path.name}: HTTP {err.code} {raw_err}") from err


def upload_release_asset(repo: str, release_id: str, file_path: Path, token: str) -> None:
    if not file_path.is_file():
        raise FileNotFoundError(f"Attachment file not found: {file_path}")

    req_url = f"{CNB_API_BASE}/{repo}/-/releases/{release_id}/asset-upload-url"
    _, info = cnb_api_json(
        "POST",
        req_url,
        token,
        payload={
            "asset_name": file_path.name,
            "size": file_path.stat().st_size,
            "overwrite": True,
            "ttl": 0,
        },
    )
    if not info:
        raise RuntimeError(f"Empty asset-upload-url response for {file_path.name}")

    upload_url = str(info.get("upload_url") or "").strip()
    verify_url = str(info.get("verify_url") or "").strip()
    if not upload_url or not verify_url:
        raise RuntimeError(f"Missing upload_url or verify_url for {file_path.name}: {info}")

    if verify_url.startswith("/"):
        verify_url = f"{CNB_API_BASE}{verify_url}"

    put_binary_presigned(upload_url, file_path)
    cnb_api_json("POST", verify_url, token)
    print(f"Uploaded CNB release asset: {file_path.name} ({file_path.stat().st_size} bytes)")


def main() -> int:
    parser = argparse.ArgumentParser(description="Publish release & assets to CNB (cnb.cool).")
    parser.add_argument("--repo", default="", help="CNB group/repo slug, e.g. TeaGo-2027/TeaGo")
    parser.add_argument("--tag", required=True, help="Release tag, e.g. v1.3.0")
    parser.add_argument("--title", required=True, help="Release title")
    parser.add_argument("--body-file", required=True, help="Path to Markdown release notes file")
    parser.add_argument("--files", nargs="+", required=True, help="Attachment files to upload")
    args = parser.parse_args()

    token = os.environ.get("CNB_TOKEN", "").strip()
    repo = args.repo.strip().strip("/")
    if not token:
        print("CNB_TOKEN is not set; skipping CNB mirror release cleanly.")
        return 0
    if not repo:
        print("CNB repo slug is empty; skipping CNB mirror release cleanly.")
        return 0

    body_path = Path(args.body_file)
    body = body_path.read_text(encoding="utf-8") if body_path.is_file() else ""

    sync_git_tag_to_cnb(repo=repo, tag=args.tag.strip(), token=token)
    release_id = ensure_cnb_release(
        repo=repo,
        tag=args.tag.strip(),
        title=args.title.strip(),
        body=body,
        token=token,
    )

    for raw_file in args.files:
        file_path = Path(raw_file)
        last_err: Exception | None = None
        for attempt in range(1, 3):
            try:
                upload_release_asset(repo=repo, release_id=release_id, file_path=file_path, token=token)
                last_err = None
                break
            except Exception as exc:
                last_err = exc
                if attempt == 1:
                    print(f"Retrying CNB asset upload for {file_path.name} after error: {_mask_secret(str(exc), token)}")
                    time.sleep(2)
        if last_err is not None:
            raise last_err

    print(f"CNB Release URL: https://cnb.cool/{repo}/-/releases/tag/{args.tag.strip()}")
    print(f"CNB Manifest URL: https://cnb.cool/{repo}/-/releases/latest/download/update-manifest.json")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        token = os.environ.get("CNB_TOKEN", "").strip()
        print(f"ERROR: {_mask_secret(str(exc), token)}", file=sys.stderr)
        raise SystemExit(1)
