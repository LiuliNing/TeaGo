#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
TeaGo 方案 B 离线图鉴解析脚本（仅仓库保留通用解析脚本，绝不提交原书或私人构建产物）：
- 自动读取本机《中国茶图鉴 (李韬).epub》，结构化抽取全部名茶词条、六维感官特征、三联冲泡参数、识/泡/品指南、典故及茶学/泡茶文章；
- 在 Windows 下调用系统自带 System.Drawing 将名茶配图无依赖缩放为长边 <=600px JPEG，写入 Android `assets/codex_images/`；
- 生成 Android 私有完整图鉴库 `assets/codex_local.json`；
- 支持可选 `--export-ob-dir <目录>` 一键导出为 Obsidian Markdown 图鉴卡片（供 `[[28-Tea/codex/...]]` 双链引用，默认不触碰任何个人主库）。
"""

from __future__ import annotations

import argparse
import html
import json
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path
from typing import Any


GROUP_TO_TEA_CATEGORY = {
    "绿茶": "GREEN",
    "白茶": "WHITE",
    "黄茶": "YELLOW",
    "乌龙茶": "OOLONG",
    "青茶（乌龙茶）": "OOLONG",
    "红茶": "BLACK",
    "黑茶": "DARK",
    "普洱茶": "DARK",
}

NON_TEA_SKIP_TITLES = {
    "目录",
    "自序",
    "特别致谢",
    "声 明",
    "声明",
}

VESSEL_KEYWORDS = [
    ("EVAL_CUP", ["审评杯", "玻璃杯"]),
    ("ZISHA", ["紫砂壶", "紫砂"]),
    ("MUG", ["大杯", "马克杯", "飘逸杯"]),
    ("GAIWAN", ["盖碗", "白瓷盖碗", "宝瓶"]),
]


def clean_text(raw: str) -> str:
    text = re.sub(r"<br\s*/?>", " ", raw, flags=re.IGNORECASE)
    text = re.sub(r"<[^>]+>", "", text)
    text = html.unescape(text)
    text = re.sub(r"[\r\n\t]+", " ", text)
    text = re.sub(r"\s+", " ", text).strip()
    return text


def normalize_group_label(raw_group: str) -> str:
    g = clean_text(raw_group)
    if "乌龙" in g or "青茶" in g:
        return "乌龙茶"
    if "世界名茶" in g:
        return "世界名茶"
    return g


def infer_world_tea_category(sub_cat: str, name: str) -> str:
    combined = f"{sub_cat} {name}"
    if "绿茶" in combined or "玉露" in combined or "抹茶" in combined or "煎茶" in combined or "狭山茶" in combined:
        return "GREEN"
    if "红茶" in combined or "大吉岭" in combined or "阿萨姆" in combined or "伯爵" in combined or "乌瓦" in combined or "汀布拉" in combined or "尼尔吉里" in combined:
        return "BLACK"
    return ""


def parse_temp_c(temp_text: str) -> int | None:
    if not temp_text:
        return None
    range_m = re.search(r"(\d{2,3})\s*[~～\-－至到]\s*(\d{2,3})", temp_text)
    if range_m:
        lo, hi = int(range_m.group(1)), int(range_m.group(2))
        return round((lo + hi) / 2)
    single_m = re.search(r"(\d{2,3})", temp_text)
    if single_m:
        val = int(single_m.group(1))
        if 35 <= val <= 100:
            return val
    if "沸水" in temp_text or "滚水" in temp_text:
        return 100
    return None


def infer_vessel_hint(brew_text: str, tea_category: str) -> str:
    for code, kws in VESSEL_KEYWORDS:
        if any(k in brew_text for k in kws):
            return code
    if tea_category in ("GREEN", "YELLOW"):
        return "EVAL_CUP"
    if tea_category == "DARK":
        return "ZISHA"
    return "GAIWAN"


def sanitize_filename(name: str) -> str:
    cleaned = re.sub(r'[<>:"/\\|?*\x00-\x1f]', " ", name)
    cleaned = re.sub(r"\s+", " ", cleaned).strip()
    return cleaned or "unnamed_tea"


def resolve_zip_img_path(html_path: str, src: str) -> str:
    base_dir = posix_dirname(html_path)
    joined = posix_normpath(f"{base_dir}/{src}" if base_dir else src)
    return joined.lstrip("/")


def posix_dirname(p: str) -> str:
    idx = p.rfind("/")
    return p[:idx] if idx >= 0 else ""


def posix_normpath(p: str) -> str:
    parts: list[str] = []
    for seg in p.split("/"):
        if not seg or seg == ".":
            continue
        if seg == "..":
            if parts:
                parts.pop()
        else:
            parts.append(seg)
    return "/".join(parts)


def parse_tea_html(
    part_path: str,
    html_text: str,
    toc_title: str,
    group_label: str,
    zip_names_set: set[str],
) -> dict[str, Any] | None:
    is_tea_page = (
        ("〔外形〕" in html_text or "〔色泽〕" in html_text or "〔汤色〕" in html_text)
        or ('class="box-background"' in html_text and 'class="kuan"' in html_text)
    )
    if not is_tea_page:
        return None

    # 1. 名称与子类
    sub_cat = ""
    name = ""
    h3_m = re.search(r'<h3[^>]*class="text-title"[^>]*>(.*?)</h3>', html_text, re.DOTALL | re.IGNORECASE)
    if h3_m:
        h3_inner = h3_m.group(1)
        sub_m = re.search(r'<span[^>]*class="content-word-small"[^>]*>(.*?)</span>', h3_inner, re.DOTALL | re.IGNORECASE)
        if sub_m:
            sub_cat = clean_text(sub_m.group(1))
            rest = h3_inner[:sub_m.start()] + " " + h3_inner[sub_m.end():]
            name = clean_text(rest)
        else:
            name = clean_text(h3_inner)
    if not name:
        name = clean_text(toc_title)
        if sub_cat and name.startswith(sub_cat):
            name = name[len(sub_cat):].strip()

    # 2. 产地
    origin = ""
    auth_m = re.search(r'<p[^>]*class="author"[^>]*>(.*?)</p>', html_text, re.DOTALL | re.IGNORECASE)
    if auth_m:
        origin = clean_text(auth_m.group(1))
        origin = re.sub(r"^产地（原产地）\s*[：:]\s*", "", origin)
        origin = re.sub(r"^原产地\s*[：:]\s*", "", origin)
        origin = re.sub(r"^产地\s*[：:]\s*", "", origin).strip("。")

    # 3. 简介
    intro = ""
    for cls in ("bodytext-no1", "preface-text-copy"):
        intro_m = re.search(rf'<p[^>]*class="{cls}"[^>]*>(.*?)</p>', html_text, re.DOTALL | re.IGNORECASE)
        if intro_m:
            intro = clean_text(intro_m.group(1))
            if intro:
                break

    # 4. 六维感官特征
    sensory = {
        "shape": "",
        "color": "",
        "liquorColor": "",
        "aroma": "",
        "taste": "",
        "infusedLeaf": "",
    }
    key_map = {
        "外形": "shape",
        "色泽": "color",
        "汤色": "liquorColor",
        "香气": "aroma",
        "滋味": "taste",
        "叶底": "infusedLeaf",
    }
    for p_m in re.finditer(r"<p[^>]*>(.*?)</p>", html_text, re.DOTALL | re.IGNORECASE):
        p_txt = clean_text(p_m.group(1))
        for zh_key, eng_key in key_map.items():
            prefix = f"〔{zh_key}〕"
            if p_txt.startswith(prefix):
                sensory[eng_key] = p_txt[len(prefix):].strip()

    # 5. 三联冲泡参数
    dosage = ""
    temp_text = ""
    first_steep = ""
    box_m = re.search(r'<div[^>]*class="box-background"[^>]*>(.*?)</div>', html_text, re.DOTALL | re.IGNORECASE)
    if box_m:
        box_inner = box_m.group(1)
        segments = [clean_text(seg) for seg in re.split(r"<img[^>]*>", box_inner, flags=re.IGNORECASE)]
        segments = [s for s in segments if s]
        if len(segments) >= 1:
            dosage = segments[0]
        if len(segments) >= 2:
            temp_text = segments[1]
        if len(segments) >= 3:
            first_steep = segments[2]

    # 6. 识 / 泡 / 品
    guide = {"identify": "", "brew": "", "taste": ""}
    for k_m in re.finditer(
        r'<p[^>]*>\s*<span[^>]*class="kuan"[^>]*>(识|泡|品)</span>(.*?)</p>',
        html_text,
        re.DOTALL | re.IGNORECASE,
    ):
        kind = k_m.group(1)
        txt = clean_text(k_m.group(2))
        if kind == "识":
            guide["identify"] = txt
        elif kind == "泡":
            guide["brew"] = txt
        elif kind == "品":
            guide["taste"] = txt

    # 7. 典故
    lore_title = ""
    lore_text = ""
    h5_m = re.search(r'<h5[^>]*class="text-title2"[^>]*>(.*?)</h5>(.*)', html_text, re.DOTALL | re.IGNORECASE)
    if h5_m:
        lore_title = clean_text(h5_m.group(1))
        tail = h5_m.group(2)
        lore_ps = [clean_text(m.group(1)) for m in re.finditer(r"<p[^>]*>(.*?)</p>", tail, re.DOTALL | re.IGNORECASE)]
        lore_text = "\n".join([p for p in lore_ps if p])

    # 8. 配图提取（忽略 00038/00039/00139/00243 等图标，优先 normal-img1）
    image_zip_path = ""
    img_candidates = re.findall(
        r'<div[^>]*class="normal-c"[^>]*>\s*<img[^>]*src="([^"]+)"',
        html_text,
        re.DOTALL | re.IGNORECASE,
    )
    if not img_candidates:
        img_candidates = re.findall(r'<img[^>]*class="normal-img\d+"[^>]*src="([^"]+)"', html_text, re.IGNORECASE)
    for src in img_candidates:
        resolved = resolve_zip_img_path(part_path, src)
        if resolved in zip_names_set:
            image_zip_path = resolved
            break

    norm_group = normalize_group_label(group_label)
    tea_cat = GROUP_TO_TEA_CATEGORY.get(norm_group, "")
    if not tea_cat and norm_group == "世界名茶":
        tea_cat = infer_world_tea_category(sub_cat, name)

    stem = Path(part_path).stem
    return {
        "id": f"codex_{stem}",
        "name": name,
        "group": norm_group,
        "subCategory": sub_cat or norm_group,
        "teaCategory": tea_cat,
        "origin": origin,
        "intro": intro,
        "sensory": sensory,
        "brew": {
            "dosage": dosage,
            "tempText": temp_text,
            "tempC": parse_temp_c(temp_text),
            "firstSteepText": first_steep,
            "vesselHint": infer_vessel_hint(guide["brew"], tea_cat),
        },
        "guide": guide,
        "loreTitle": lore_title,
        "loreText": lore_text,
        "sourceImageZipPath": image_zip_path,
        "imageAsset": "",
    }


def parse_guide_html(part_path: str, html_text: str, section: str, sub_section: str, title: str) -> dict[str, Any] | None:
    paragraphs: list[str] = []
    for m in re.finditer(r"<p[^>]*>(.*?)</p>", html_text, re.DOTALL | re.IGNORECASE):
        txt = clean_text(m.group(1))
        if txt and len(txt) > 1:
            paragraphs.append(txt)
    if not paragraphs:
        return None
    stem = Path(part_path).stem
    summary = paragraphs[0][:90] + ("…" if len(paragraphs[0]) > 90 else "")
    return {
        "id": f"guide_{stem}",
        "section": clean_text(section),
        "subSection": clean_text(sub_section),
        "title": clean_text(title),
        "summary": summary,
        "paragraphs": paragraphs[:18],
    }


def resize_images_windows(pairs: list[tuple[bytes, Path]], max_edge: int, quality: int = 76) -> int:
    """使用 Windows .NET System.Drawing 一次性批量压缩缩放图片为 JPEG。"""
    if not pairs:
        return 0
    with tempfile.TemporaryDirectory() as tmp_dir:
        tmp_path = Path(tmp_dir)
        manifest_rows = []
        for idx, (raw_bytes, dst_path) in enumerate(pairs):
            src_file = tmp_path / f"in_{idx}{dst_path.suffix}"
            src_file.write_bytes(raw_bytes)
            dst_path.parent.mkdir(parents=True, exist_ok=True)
            manifest_rows.append({"src": str(src_file), "dst": str(dst_path)})

        manifest_file = tmp_path / "manifest.json"
        manifest_file.write_text(json.dumps(manifest_rows, ensure_ascii=False), encoding="utf-8")

        ps_script = tmp_path / "resize.ps1"
        ps_script.write_text(
            f"""
Add-Type -AssemblyName System.Drawing
$items = Get-Content -Raw -Encoding UTF8 '{str(manifest_file)}' | ConvertFrom-Json
$jpegCodec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object {{ $_.MimeType -eq 'image/jpeg' }}
$encParams = New-Object System.Drawing.Imaging.EncoderParameters(1)
$encParams.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter([System.Drawing.Imaging.Encoder]::Quality, [long]{quality})
$maxEdge = {max_edge}
$count = 0
foreach ($item in $items) {{
    try {{
        $img = [System.Drawing.Image]::FromFile($item.src)
        $w = $img.Width
        $h = $img.Height
        $longest = [Math]::Max($w, $h)
        if ($longest -gt $maxEdge) {{
            $scale = $maxEdge / [double]$longest
            $nw = [Math]::Max(1, [int][Math]::Round($w * $scale))
            $nh = [Math]::Max(1, [int][Math]::Round($h * $scale))
            $bmp = New-Object System.Drawing.Bitmap($nw, $nh)
            $g = [System.Drawing.Graphics]::FromImage($bmp)
            $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $g.DrawImage($img, 0, 0, $nw, $nh)
            $bmp.Save($item.dst, $jpegCodec, $encParams)
            $g.Dispose()
            $bmp.Dispose()
        }} else {{
            $img.Save($item.dst, $jpegCodec, $encParams)
        }}
        $img.Dispose()
        $count++
    }} catch {{
        Copy-Item -Force $item.src $item.dst
    }}
}}
Write-Output "RESIZED_COUNT=$count"
""".strip(),
            encoding="utf-8",
        )
        proc = subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(ps_script)],
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
        )
        if proc.returncode != 0:
            raise RuntimeError(f"PowerShell 图片缩放失败: {proc.stderr}")
        return len(pairs)


def export_obsidian_codex(
    teas: list[dict[str, Any]],
    guides: list[dict[str, Any]],
    out_dir: Path,
    img_source_dir: Path | None,
) -> tuple[int, int]:
    """按《中国茶图鉴》原书四大章节与子章节分层导出 Obsidian 笔记、配图与总目录。"""
    out_dir.mkdir(parents=True, exist_ok=True)
    assets_out = out_dir / "assets"
    if img_source_dir and img_source_dir.exists():
        assets_out.mkdir(parents=True, exist_ok=True)

    # 1. 安全清理之前扁平导出留在 out_dir 根目录下的脚本产物（仅限带 tea-codex 标记的 .md）
    for root_md in out_dir.glob("*.md"):
        try:
            head = "\n".join(root_md.read_text(encoding="utf-8", errors="ignore").splitlines()[:20])
            if "type: tea-codex" in head:
                root_md.unlink()
        except OSError:
            pass

    tea_group_dirs = {
        "绿茶": "02-中国茶图鉴/01-绿茶",
        "白茶": "02-中国茶图鉴/02-白茶",
        "黄茶": "02-中国茶图鉴/03-黄茶",
        "乌龙茶": "02-中国茶图鉴/04-乌龙茶",
        "红茶": "02-中国茶图鉴/05-红茶",
        "黑茶": "02-中国茶图鉴/06-黑茶",
        "普洱茶": "02-中国茶图鉴/07-普洱茶",
        "花茶": "02-中国茶图鉴/08-花茶",
        "非茶之茶": "02-中国茶图鉴/09-非茶之茶",
        "世界名茶": "04-世界名茶",
    }
    guide_sub_dirs = {
        ("中国茶基本知识", "茶史"): "01-中国茶基本知识/01-茶史",
        ("中国茶基本知识", "茶的分类"): "01-中国茶基本知识/02-茶的分类",
        ("泡茶与品饮", "茶叶选购"): "03-泡茶与品饮/01-茶叶选购",
        ("泡茶与品饮", "茶叶储存"): "03-泡茶与品饮/02-茶叶储存",
        ("泡茶与品饮", "宜茶之水"): "03-泡茶与品饮/03-宜茶之水",
        ("泡茶与品饮", "茶器选配"): "03-泡茶与品饮/04-茶器选配",
        ("泡茶与品饮", "泡茶技法"): "03-泡茶与品饮/05-泡茶技法",
        ("泡茶与品饮", "品茶文化"): "03-泡茶与品饮/06-品茶文化",
        ("泡茶与品饮", "茶之辅"): "03-泡茶与品饮/07-茶之辅",
    }

    index_entries: dict[str, list[tuple[str, str]]] = {}

    def record_index(folder_rel: str, title: str, md_stem: str) -> None:
        index_entries.setdefault(folder_rel, []).append((title, f"{folder_rel}/{md_stem}"))

    tea_count = 0
    for tea in teas:
        folder_rel = tea_group_dirs.get(tea["group"], f"02-中国茶图鉴/{sanitize_filename(tea['group'])}")
        target_dir = out_dir / folder_rel
        target_dir.mkdir(parents=True, exist_ok=True)
        fname = sanitize_filename(tea["name"])
        md_path = target_dir / f"{fname}.md"
        if md_path.exists():
            # 同名不同产区/工艺兜底避免覆盖
            existing_head = "\n".join(md_path.read_text(encoding="utf-8", errors="ignore").splitlines()[:8])
            if f'codex_id: "{tea["id"]}"' not in existing_head:
                fname = f"{fname}-{tea['id'].replace('codex_', '')}"
                md_path = target_dir / f"{fname}.md"

        sensory = tea["sensory"]
        brew = tea["brew"]
        guide = tea["guide"]

        lines = [
            "---",
            f'codex_id: "{tea["id"]}"',
            "type: tea-codex",
            f'name: "{tea["name"]}"',
            f'group: "{tea["group"]}"',
            f'sub_category: "{tea["subCategory"]}"',
            f'origin: "{tea["origin"]}"',
            f'temp_c: {brew["tempC"] if brew["tempC"] is not None else "null"}',
            "---",
            "",
            f"# {tea['name']}",
            "",
            f"> **章节**：{folder_rel} ｜ **分类**：{tea['group']} · {tea['subCategory']} ｜ **产地**：{tea['origin'] or '未知'}",
            "",
        ]
        if tea["imageAsset"] and img_source_dir:
            src_img = img_source_dir / Path(tea["imageAsset"]).name
            if src_img.exists():
                dst_img = assets_out / src_img.name
                if not dst_img.exists():
                    dst_img.write_bytes(src_img.read_bytes())
                lines.append(f"![[{dst_img.name}|320]]")
                lines.append("")

        if tea["intro"]:
            lines.extend([tea["intro"], ""])

        lines.extend([
            "## 推荐冲泡参数",
            "",
            f"- **投茶量**：{brew['dosage'] or '—'}",
            f"- **水温**：{brew['tempText'] or '—'}",
            f"- **首泡时间**：{brew['firstSteepText'] or '—'}",
            "",
            "## 标准感官特征",
            "",
            f"- **外形**：{sensory['shape'] or '—'}",
            f"- **色泽**：{sensory['color'] or '—'}",
            f"- **汤色**：{sensory['liquorColor'] or '—'}",
            f"- **香气**：{sensory['aroma'] or '—'}",
            f"- **滋味**：{sensory['taste'] or '—'}",
            f"- **叶底**：{sensory['infusedLeaf'] or '—'}",
            "",
            "## 识 · 泡 · 品",
            "",
            f"- **识**：{guide['identify'] or '—'}",
            f"- **泡**：{guide['brew'] or '—'}",
            f"- **品**：{guide['taste'] or '—'}",
        ])
        if tea["loreTitle"] and tea["loreText"]:
            lines.extend(["", f"## {tea['loreTitle']}", "", tea["loreText"]])

        md_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
        record_index(folder_rel, tea["name"], fname)
        tea_count += 1

    guide_count = 0
    for idx, g in enumerate(guides, start=1):
        sec = g["section"]
        sub = g["subSection"]
        if sec == "茶类概述":
            norm_grp = normalize_group_label(sub)
            folder_rel = tea_group_dirs.get(norm_grp, f"02-中国茶图鉴/{sanitize_filename(norm_grp)}")
            fname = f"00-{sanitize_filename(g['title'])}"
        else:
            folder_rel = guide_sub_dirs.get((sec, sub), f"01-中国茶基本知识/{sanitize_filename(sub)}")
            fname = f"{idx:02d}-{sanitize_filename(g['title'])}"

        target_dir = out_dir / folder_rel
        target_dir.mkdir(parents=True, exist_ok=True)
        md_path = target_dir / f"{fname}.md"
        g_lines = [
            "---",
            f'codex_id: "{g["id"]}"',
            "type: tea-codex-guide",
            f'title: "{g["title"]}"',
            f'section: "{sec}"',
            f'sub_section: "{sub}"',
            "---",
            "",
            f"# {g['title']}",
            "",
            f"> **所属章节**：{sec} / {sub}",
            "",
            *g["paragraphs"],
            "",
        ]
        md_path.write_text("\n".join(g_lines), encoding="utf-8")
        record_index(folder_rel, g["title"], fname)
        guide_count += 1

    # 生成全书总目录索引
    toc_lines = [
        "---",
        "type: tea-codex-index",
        'title: "中国茶图鉴总目录"',
        "---",
        "",
        "# 中国茶图鉴（按原书章节目录分类）",
        "",
        f"> 收录名茶 **{tea_count}** 款、茶学与泡茶指南 **{guide_count}** 篇。",
        "",
    ]
    for folder_rel in sorted(index_entries.keys()):
        toc_lines.append(f"## {folder_rel}")
        toc_lines.append("")
        for title, rel_no_ext in index_entries[folder_rel]:
            toc_lines.append(f"- [[{rel_no_ext}|{title}]]")
        toc_lines.append("")
    (out_dir / "00-中国茶图鉴总目录.md").write_text("\n".join(toc_lines), encoding="utf-8")

    return tea_count, guide_count


def main() -> int:
    parser = argparse.ArgumentParser(description="TeaGo 方案 B《中国茶图鉴》EPUB 本地解析脚本")
    parser.add_argument("--epub", type=str, default="", help="EPUB 文件路径，留空自动探测 Downloads 目录")
    parser.add_argument(
        "--android-assets",
        type=str,
        default="teago-app/app/src/main/assets",
        help="Android assets 输出目录（默认 teago-app/app/src/main/assets）",
    )
    parser.add_argument("--max-image-edge", type=int, default=600, help="图鉴配图长边像素上限（默认 600）")
    parser.add_argument("--no-images", action="store_true", help="仅导出文字与冲泡 JSON，不提取配图")
    parser.add_argument("--export-ob-dir", type=str, default="", help="可选：手动导出 Obsidian 图鉴 Markdown 目录")
    args = parser.parse_args()

    epub_path: Path | None = Path(args.epub) if args.epub else None
    if epub_path is None or not epub_path.exists():
        downloads = Path.home() / "Downloads"
        matches = sorted(downloads.glob("*中国茶图鉴*.epub"))
        if matches:
            epub_path = matches[0]
    if not epub_path or not epub_path.exists():
        print("错误：未找到《中国茶图鉴》EPUB，请通过 --epub 指定文件路径。", file=sys.stderr)
        return 1

    assets_dir = Path(args.android_assets)
    assets_dir.mkdir(parents=True, exist_ok=True)
    images_dir = assets_dir / "codex_images"

    teas: list[dict[str, Any]] = []
    guides: list[dict[str, Any]] = []
    image_jobs: list[tuple[bytes, Path]] = []

    with zipfile.ZipFile(epub_path) as z:
        zip_names = z.namelist()
        zip_names_set = set(zip_names)
        ncx_name = next((n for n in zip_names if n.endswith(".ncx")), None)
        if not ncx_name:
            print("错误：EPUB 缺少 toc.ncx 目录文件。", file=sys.stderr)
            return 1

        ncx_root = ET.fromstring(z.read(ncx_name))
        ns = {"n": "http://www.daisy.org/z3986/2005/ncx/"}
        nav_map = ncx_root.find("n:navMap", ns)
        if nav_map is None:
            print("错误：toc.ncx 中缺少 navMap。", file=sys.stderr)
            return 1

        def strip_frag(src: str) -> str:
            return src.split("#", 1)[0]

        for l1 in nav_map.findall("n:navPoint", ns):
            l1_label = clean_text(l1.findtext("n:navLabel/n:text", default="", namespaces=ns))
            if l1_label in NON_TEA_SKIP_TITLES:
                continue

            if l1_label == "中国茶图鉴":
                for l2 in l1.findall("n:navPoint", ns):
                    l2_label = clean_text(l2.findtext("n:navLabel/n:text", default="", namespaces=ns))
                    for l3 in l2.findall("n:navPoint", ns):
                        l3_label = clean_text(l3.findtext("n:navLabel/n:text", default="", namespaces=ns))
                        part = strip_frag(l3.find("n:content", ns).attrib.get("src", ""))
                        if part not in zip_names_set:
                            continue
                        raw_html = z.read(part).decode("utf-8", errors="replace")
                        tea_obj = parse_tea_html(part, raw_html, l3_label, l2_label, zip_names_set)
                        if tea_obj:
                            teas.append(tea_obj)
                        else:
                            g_obj = parse_guide_html(part, raw_html, "茶类概述", l2_label, l3_label)
                            if g_obj:
                                guides.append(g_obj)

            elif "世界名茶" in l1_label:
                for l2 in l1.findall("n:navPoint", ns):
                    l2_label = clean_text(l2.findtext("n:navLabel/n:text", default="", namespaces=ns))
                    part = strip_frag(l2.find("n:content", ns).attrib.get("src", ""))
                    if part not in zip_names_set:
                        continue
                    raw_html = z.read(part).decode("utf-8", errors="replace")
                    tea_obj = parse_tea_html(part, raw_html, l2_label, "世界名茶", zip_names_set)
                    if tea_obj:
                        teas.append(tea_obj)

            elif l1_label in ("中国茶基本知识", "泡茶与品饮"):
                for l2 in l1.findall("n:navPoint", ns):
                    l2_label = clean_text(l2.findtext("n:navLabel/n:text", default="", namespaces=ns))
                    for l3 in l2.findall("n:navPoint", ns):
                        l3_label = clean_text(l3.findtext("n:navLabel/n:text", default="", namespaces=ns))
                        part = strip_frag(l3.find("n:content", ns).attrib.get("src", ""))
                        if part not in zip_names_set:
                            continue
                        raw_html = z.read(part).decode("utf-8", errors="replace")
                        g_obj = parse_guide_html(part, raw_html, l1_label, l2_label, l3_label)
                        if g_obj:
                            guides.append(g_obj)

        # 处理图片导出与缩放
        if not args.no_images:
            images_dir.mkdir(parents=True, exist_ok=True)
            for tea in teas:
                src_zip = tea.pop("sourceImageZipPath", "")
                if src_zip and src_zip in zip_names_set:
                    out_name = f"{tea['id']}.jpg"
                    dst_file = images_dir / out_name
                    image_jobs.append((z.read(src_zip), dst_file))
                    tea["imageAsset"] = f"codex_images/{out_name}"
        else:
            for tea in teas:
                tea.pop("sourceImageZipPath", "")

    resized_cnt = 0
    if image_jobs:
        if os.name == "nt":
            resized_cnt = resize_images_windows(image_jobs, max_edge=args.max_image_edge)
        else:
            for raw_b, dst in image_jobs:
                dst.write_bytes(raw_b)
            resized_cnt = len(image_jobs)

    payload = {
        "schemaVersion": 1,
        "edition": "local_full",
        "sourceBook": "中国茶图鉴（李韬 · 本地完整图文版）",
        "teas": teas,
        "guides": guides,
    }
    json_out = assets_dir / "codex_local.json"
    json_out.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")

    img_total_mb = sum(p.stat().st_size for p in images_dir.glob("*")) / 1048576 if images_dir.exists() else 0.0
    print(f"[TeaGo Codex] 解析完成：名茶 {len(teas)} 款，茶学文章 {len(guides)} 篇")
    print(f"[TeaGo Codex] JSON 输出：{json_out} ({round(json_out.stat().st_size / 1024, 1)} KB)")
    if image_jobs:
        print(f"[TeaGo Codex] 配图输出：{resized_cnt} 张，累计 {img_total_mb:.2f} MB -> {images_dir}")

    if args.export_ob_dir:
        ob_dir = Path(args.export_ob_dir)
        ob_teas, ob_guides = export_obsidian_codex(
            teas,
            guides,
            ob_dir,
            images_dir if not args.no_images else None,
        )
        print(f"[TeaGo Codex] 已按原书大章节目录导出 {ob_teas} 款名茶 + {ob_guides} 篇茶学指南 + 总目录至：{ob_dir}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
