<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="site/assets/teago-banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="site/assets/teago-banner-light.svg" />
  <img alt="TeaGo — Warm Paper and Celadon Tea Journal" src="site/assets/teago-banner-light.svg" width="100%" />
</picture>

<br />

[简体中文](README.md) ｜ **English** ｜ [Official Site](https://liulining.github.io/TeaGo/) ｜ [Latest Release](https://github.com/LiuliNing/TeaGo/releases/latest)

<p>
  <a href="https://github.com/LiuliNing/TeaGo/releases/latest"><img src="https://img.shields.io/github/v/release/LiuliNing/TeaGo?color=2F664E&label=Release&style=flat-square" alt="Latest Release" /></a>
  <a href="https://liulining.github.io/TeaGo/"><img src="https://img.shields.io/badge/Website-GitHub%20Pages-4E9A78?style=flat-square" alt="Website" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-2F664E?style=flat-square" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Obsidian-Desktop%20Plugin-B87A28?style=flat-square" alt="Obsidian Desktop" />
  <img src="https://img.shields.io/badge/Standard-GB%2FT%2023776--2018-626C65?style=flat-square" alt="GB/T 23776-2018" />
  <img src="https://img.shields.io/badge/Sync-Zero--Backend%20LAN%20QR-2F664E?style=flat-square" alt="Zero-Backend LAN QR" />
</p>

<p>
  <strong>Warm Paper &amp; Celadon Offline Tea Tasting Journal + Zero-Backend Obsidian Vault Sync</strong><br />
  Snap tea packaging, score tastings against Chinese National Standard <code>GB/T 23776-2018</code>, and sync straight to your personal Obsidian vault over local Wi-Fi.
</p>

</div>

---

## ✨ Why TeaGo?

TeaGo pairs **low-friction mobile capture at the tea table** with **long-term local Markdown curation in Obsidian** — no cloud backend, no account lock-in, and complete ownership of your tasting data.

| Feature | Highlights |
| :--- | :--- |
| 🏛️ **`GB/T 23776-2018` Tap-to-Score Rubric** | Covers all **11 national tea evaluation profiles** (Green, Congou Black, Broken Black, Oolong, Loose Dark, Compressed, White, Yellow, Scented, Teabag, Powder) with built-in steep timers and accordion 4-tier + modifier tag scoring (`±1` fine-tuning included). |
| 📸 **Launcher Long-Press Shortcuts** | Long-press the app icon for **Capture & Log** (snap packaging to auto-fill 16 fields via Vision AI) or **Quick Identify** (identify packaging, dry leaves, or liquor on the spot with ephemeral privacy, Codex matching, AI Q&A, and one-tap save to cabinet). |
| 🎨 **Dual-Track Scoring & 128-Term Flavor Wheel** | Strictly separates objective `GB/T 23776` weighted scores from customizable 3-tier personal preference badges; includes an interactive 8-family, 128-descriptor flavor wheel with search and double-tap note insertion. |
| 📖 **32 National Standards & Tea Codex** | Built-in offline reference for 28 tea product/GI standards and 4 general standards, linked directly to tea cards for one-tap brew parameters and AI tea advisor Q&A. |
| 📡 **Zero-Backend LAN QR Sync** | WeChat-style CameraX QR scanner with multi-NIC probing and SHA-256 deduplicated WebP transfer (`≤1600px`). Push tastings to Obsidian or restore an entire vault bundle back to a phone. |
| 🛡️ **Obsidian Zoned Ownership** | Updates only managed YAML frontmatter keys and the `TEAGO:AUTO` block keyed by immutable `tea_id` — your personal essays, `[[wikilinks]]`, and clipped reviews outside the zone are never overwritten. |

---

## 📱 Interface Gallery (Warm Paper & Celadon)

> Early Stitch design mockups shown below (the live app further adds 2×2 quad-photo collages, Vision AI packaging extraction, and accordion GB scoring). Real device screenshots can replace files in [`site/assets/screenshots/`](site/assets/screenshots/README.md).

<table>
  <tr>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/01-cabinet.png" alt="Tea Cabinet" width="100%" /><br />
      <sub><strong>01 · Tea Cabinet</strong><br />Quad collage, filters &amp; dual-track badges</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/02-detail.png" alt="Tea Detail" width="100%" /><br />
      <sub><strong>02 · Tea Detail</strong><br />4-slot gallery, cost/gram &amp; AI advisor</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/03-tasting.png" alt="Tasting Evaluation" width="100%" /><br />
      <sub><strong>03 · GB Tasting</strong><br />11 profiles, steep timer &amp; flavor wheel</sub>
    </td>
    <td align="center" width="25%">
      <img src="site/assets/screenshots/04-form.png" alt="New Tea Card" width="100%" /><br />
      <sub><strong>04 · Tea Card Form</strong><br />AI packaging OCR &amp; 16 archive fields</sub>
    </td>
  </tr>
</table>

---

## 🔄 Zero-Backend Architecture

```mermaid
flowchart LR
    A["📱 TeaGo Android App<br/>Offline Room DB · WebP + SHA-256"] -->|"1. Scan Desktop QR<br/>Parallel LAN Probing"| B["🖥️ Obsidian Desktop Plugin<br/>On-Demand 0.0.0.0 HTTP · X-Sync-Token"]
    B -->|"2. SHA-256 Dedup Upload<br/>assets/&lt;sha256&gt;.webp"| C["📂 28-Tea/ Vault Folder<br/>Indexed by Immutable tea_id"]
    C -->|"3. Update TEAGO:AUTO Zone<br/>Preserve User Notes &amp; [[Links]]"| D["📊 Tea-Cabinet.base<br/>Obsidian Bases Database View"]
    B -.->|"Reverse QR Restore<br/>teago-restore-bundle"| A
```

---

## 🚀 Getting Started

### 1. Install the Android App

1. Download the latest signed APK (`TeaGo-v*-release.apk`) from [GitHub Releases](https://github.com/LiuliNing/TeaGo/releases/latest) (optional: verify integrity with `SHA256SUMS.txt`).
2. Install directly on Android 10+ (API 29+). Upgrading over an existing build preserves all local tea cards and tasting history.
3. *(Optional)* Tap **⚙️ Settings** in the top-right corner of the Tea Cabinet and enter any OpenAI-compatible Vision API endpoint/key/model to enable packaging OCR, Quick Identify, and AI Tea Advisor.

### 2. Sync with Obsidian Desktop

1. Build or install [`teago-ob-plugin`](teago-ob-plugin/README.md) into your Obsidian vault's plugins folder and enable it.
2. Open the **TeaGo Sync** modal in Obsidian to spin up the ephemeral LAN HTTP server and QR code.
3. Tap the **QR Scanner** icon in TeaGo Android and scan the screen to push notes/photos or restore backups.

<details>
<summary>🛠️ <strong>Developer Setup &amp; Monorepo Layout</strong></summary>

```text
TeaGo/
├── AGENTS.md                     # Engineering guidelines & redlines
├── README.md / README.en.md      # Bilingual repository entrypoints
├── site/                         # Zero-build static GitHub Pages website
├── scripts/
│   ├── deploy-android.ps1        # Local Android build & adb deploy script
│   └── generate-release-notes.py # CI Release Notes generator from CHANGELOG.md
├── docs/                         # SSOT documentation, contracts & Stitch mockups
├── teago-app/                    # Android client (Kotlin + Compose + Room v5 + CameraX)
└── teago-ob-plugin/              # Obsidian desktop plugin (TypeScript + esbuild + Vitest)
```

- **Build Android (`teago-app`)**:
  ```powershell
  # Copy teago-app/local.properties.example to teago-app/local.properties and set sdk.dir
  .\teago-app\gradlew.bat -p teago-app :app:compileDebugKotlin
  ```
- **Build Obsidian Plugin (`teago-ob-plugin`)**:
  ```powershell
  pnpm --dir teago-ob-plugin typecheck
  pnpm --dir teago-ob-plugin test
  pnpm --dir teago-ob-plugin build
  ```

</details>

---

## 📚 Documentation & Compatibility Matrix

| Module / Doc | Summary | Version | Link |
| :--- | :--- | :--- | :--- |
| **Android App** | Kotlin · Compose · Room v5 · CameraX | `1.0.2` (`versionCode = 7`) | [teago-app/README.md](teago-app/README.md) |
| **Obsidian Plugin** | TypeScript · Ephemeral HTTP · Zoned Markdown | `1.0.0` (`minAppVersion: 1.9.0`) | [teago-ob-plugin/README.md](teago-ob-plugin/README.md) |
| **Sync Contract** | QR payloads, 9 REST endpoints & merge semantics (SSOT) | `v1` | [v0.1-sync-contract.md](docs/contracts/v0.1-sync-contract.md) |
| **Docs & Roadmap** | PRD, architecture, UI tokens, TODOs & changelog | `1.0.2` | [docs/README.md](docs/README.md) · [CHANGELOG](docs/CHANGELOG.md) · [TODOLIST](docs/TODOLIST.md) |
