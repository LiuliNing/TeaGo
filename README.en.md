<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="site/assets/teago-banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="site/assets/teago-banner-light.svg" />
  <img alt="TeaGo — Warm Paper and Celadon Tea Journal" src="site/assets/teago-banner-light.svg" width="100%" />
</picture>

<br />

[简体中文](README.md) ｜ **English** ｜ [Interactive Website](https://liulining.github.io/TeaGo/) ｜ [Latest Release](https://github.com/LiuliNing/TeaGo/releases/latest)

<p>
  <a href="https://github.com/LiuliNing/TeaGo/releases/latest"><img src="https://img.shields.io/github/v/release/LiuliNing/TeaGo?color=2F664E&label=Release&style=flat-square" alt="Latest Release" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-134E37?style=flat-square" alt="License: GPL-3.0" /></a>
  <a href="https://liulining.github.io/TeaGo/"><img src="https://img.shields.io/badge/Website-Interactive%20Demo-4E9A78?style=flat-square" alt="Website" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-2F664E?style=flat-square" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Standard-GB%2FT%2023776--2018-626C65?style=flat-square" alt="GB/T 23776-2018" />
  <img src="https://img.shields.io/badge/AI-Vision%20%26%20Tea%20Advisor-B87A28?style=flat-square" alt="AI Vision" />
</p>

<p>
  <strong>Warm Paper &amp; Celadon Offline Tea Journal, Codex Encyclopedia &amp; AI Tea Companion</strong><br />
  Snap tea leaves or packaging to identify &amp; brew, score against 11 national standard profiles, log nuances on a 128-term flavor wheel, and browse 16 science-backed myth checks offline.
</p>

</div>

---

## ✨ Core Experience: Search · Taste · Log · Codex · AI

**TeaGo** puts a quiet, local-first tea studio and reference encyclopedia in your pocket — offline-ready, ad-free, and zero cloud lock-in.

| Pillar | Highlights |
| :--- | :--- |
| 🔍 **Instant Search & Quad-Collage Cabinet** | Fixed **2×2 quad-photo tiles** (Packaging / Dry / Liquor / Leaf) with dual status & category filters, instant search across tea names, origins, standards, or flavors, per-gram costing, and customizable 3-tier preference badges. |
| 🏛️ **11-Profile `GB/T 23776-2018` Tap-to-Score** | Built-in steep timers and accordion **4-tier rubrics + positive/defect modifier tags** across all 11 official tea categories (`±1` fine-tuning included), plus expanded endurance (`3+ steeps`) and aftertaste (`None`) options. |
| 🎡 **128-Term Interactive Flavor Wheel** | 8 color-coded descriptor families from `GB/T 14487`, featuring an interactive 8-sector wheel, full search, and double-tap insertion directly into tasting notes. |
| 📖 **4-Tab Tea Codex & Science Lab** | **Tea Atlas + Tea Science + Myth Checks + GB Standards**: auto-match teas to Codex brew params; play with the **Oxidation Spectrum**, **Phenol/Amino Ratio Slider**, 7 deep-science essays, **16 tea myth fact-checks**, and **32 offline standards**. |
| ✦ **Launcher Shortcuts & AI Tea Companion** | Long-press the app icon for **Capture & Log** (16-field packaging OCR) or ephemeral **Quick Identify** (leaves/liquor/tins) with Codex linkage, multi-turn AI Q&A, and one-tap save to Cabinet or Wishlist. |

---

## 📱 Latest UI Showcase (Warm Paper & Celadon)

> High-craft vector previews reflecting the latest TeaGo UI. Try the live clickable screens directly on the [Interactive Website](https://liulining.github.io/TeaGo/#stage).

<table>
  <tr>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/ui-01-cabinet.svg" alt="Quad-Collage Cabinet" width="100%" /><br />
      <sub><strong>01 · Search &amp; Quad Cabinet</strong><br />2×2 collage · 3-tier badges · cost/g</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/ui-02-tasting.svg" alt="GB Accordion Scoring" width="100%" /><br />
      <sub><strong>02 · Accordion GB Scoring</strong><br />4 tiers + modifier tags · ±1 fine-tune</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/ui-03-wheel-codex.svg" alt="Flavor Wheel & 4-Tab Codex" width="100%" /><br />
      <sub><strong>03 · Wheel &amp; 4-Tab Codex</strong><br />Oxidation lab · 16 myths · 32 GB</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/ui-04-ai.svg" alt="Quick Identify & AI Q&A" width="100%" /><br />
      <sub><strong>04 · Quick ID &amp; AI Advisor</strong><br />Launcher shortcut · multi-turn Q&amp;A</sub>
    </td>
  </tr>
</table>

---

## 🚀 Getting Started

1. **Install Android App**: Download the latest signed `TeaGo-v*-release.apk` from [GitHub Releases](https://github.com/LiuliNing/TeaGo/releases/latest) (Android 10+; upgrading in place preserves all local data).
2. **Optional Vision AI**: Open **⚙️ Settings** in the top-right corner and enter any OpenAI-compatible Vision API key (stored locally only) to unlock Packaging OCR, Quick Identify, and AI Tea Advisor.
3. **Optional Power Add-On · Local Obsidian Sync**: Obsidian users can pair [`teago-ob-plugin`](teago-ob-plugin/README.md) over local Wi-Fi QR sync—zoned ownership updates only `TEAGO:AUTO` blocks while keeping personal essays and `[[wikilinks]]` untouched.

<details>
<summary>🛠️ <strong>Developer Layout & Local Build</strong></summary>

```text
TeaGo/
├── AGENTS.md                     # Engineering guidelines & redlines
├── README.md / README.en.md      # Bilingual repository entrypoints
├── site/                         # Zero-build interactive GitHub Pages website
├── scripts/
│   ├── deploy-android.ps1        # Local Android build & adb deploy script
│   └── generate-release-notes.py # CI Release Notes generator from CHANGELOG.md
├── docs/                         # SSOT documentation, contracts & prototypes
├── teago-app/                    # Android client (Kotlin + Compose + Room v5 + CameraX)
└── teago-ob-plugin/              # Optional Obsidian desktop plugin (TypeScript + esbuild)
```

- **Compile Check**: `.\teago-app\gradlew.bat -p teago-app :app:compileDebugKotlin`

</details>

---

## 🙏 Credits & Documentation

- **Tea Atlas Bibliography**: The Tea Atlas taxonomy, origin notes, and baseline brewing references in TeaGo Codex are gratefully credited to *Chinese Tea Atlas* (*《中国茶图鉴》*) by **Li Tao (李韬)**, Jiangsu Phoenix Science and Technology Press, March 2021 (ISBN `978-7-5713-1380-7`). This repository ships only objective condensed entries and a local parser script (no book text or artwork is redistributed); please support the author by purchasing the official edition.
- **Tea Science Attribution**: The 7 deep-science essays, Oxidation Spectrum, Phenol/Amino Ratio Slider, and 16 myth fact-checks in TeaGo Codex are adapted with gratitude from [AetheriaCosmi/tea-culture](https://github.com/AetheriaCosmi/tea-culture).

| Module / Doc | Summary | Version | Link |
| :--- | :--- | :--- | :--- |
| **Android App** | Kotlin · Compose · Room v5 · CameraX | `1.0.3` (`versionCode = 8`) | [teago-app/README.md](teago-app/README.md) |
| **Obsidian Plugin (Optional)** | TypeScript · Ephemeral HTTP · Zoned Markdown | `1.0.0` (`minAppVersion: 1.9.0`) | [teago-ob-plugin/README.md](teago-ob-plugin/README.md) |
| **Sync Contract** | QR payloads, 9 REST endpoints & merge semantics | `v1` | [v0.1-sync-contract.md](docs/contracts/v0.1-sync-contract.md) |
| **Docs & Roadmap** | PRD, architecture, UI tokens, TODOs & changelog | `1.0.3` | [docs/README.md](docs/README.md) · [CHANGELOG](docs/CHANGELOG.md) · [TODOLIST](docs/TODOLIST.md) |

## 📜 License & Security

TeaGo is licensed under the [GNU GPL-3.0](LICENSE). Please report security vulnerabilities privately as described in [SECURITY.md](SECURITY.md).
