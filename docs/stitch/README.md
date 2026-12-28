# TeaGo Stitch 原型设计归档索引

本目录存放由 Stitch 生成并下载落盘的 **TeaGo 宣纸青瓷（Warm Paper & Celadon）** 移动端核心原型资产，供 Jetpack Compose 界面实现时高保真还原。

## 1. Stitch 远端项目信息

- **Stitch 项目名称**：`TeaGo`
- **Project ID**：`10848309101389131000`
- **设计系统名称**：`TeaGo 宣纸青瓷`（Asset ID：`17313047374001631476`）
- **Design System 规范**：[DESIGN.md](DESIGN.md)

## 2. 本地归档页面清单

| 序号 | 页面名称 | 本地目录 | 原型 HTML | 视觉截图 | 说明 |
| :---: | :--- | :--- | :--- | :--- | :--- |
| 01 | **茶柜首页** | `01-tea-cabinet/` | [code.html](01-tea-cabinet/code.html) | [screen.png](01-tea-cabinet/screen.png) | 顶栏计数/搜索/扫码/视图切换、双层筛选胶囊、双轨评分卡片、`+ 记一款茶` 悬浮按钮、三栏底栏 |
| 02 | **茶品详情页** | `02-tea-detail/` | [code.html](02-tea-detail/code.html) | [screen.png](02-tea-detail/screen.png) | 240dp 干茶/汤色/叶底三态轮播、基础与成本卡、国标五项权重横条 + 喜爱分、品饮时间线、双键底栏 |
| 03 | **国标与主观评茶页** | `03-tasting-evaluation/` | [code.html](03-tasting-evaluation/code.html) | [screen.png](03-tasting-evaluation/screen.png) | 吸顶实时双分值、三态拍照槽、冲泡器具参数、GB/T 23776 五因子青瓷滑块、琥珀主观感受卡、风味轮标签选择器 |
| 04 | **新建茶卡页** | `04-tea-card-form/` | [code.html](04-tea-card-form/code.html) | [screen.png](04-tea-card-form/screen.png) | 5 档状态分段控件、六大茶类 2×3 选区、常用国标快选与等级、总价/净重实时单价估算横幅 |
| 05 | **扫码同步页（复用规划）** | — | — | — | 复用 `WalkGo-App` 的微信风格 CameraX 全屏扫码取景器 + 底部 24dp 同步进度抽屉，仅将高亮主色切换为青瓷绿（`#2F664E` / `#4E9A78`），详见 [UI 设计规范](../ui-design-guidelines.md) 与 [同步契约](../contracts/v0.1-sync-contract.md) |

## 3. 省 Token 开发读取规范

1. 实现某一具体 Compose 页面时，优先阅读 [UI 设计规范](../ui-design-guidelines.md) 与对应目录的单个 `code.html`（已包含精确 Tailwind 色值、圆角、字号、间距和层级）。
2. 仅在需要核对整体视觉比例或留白时，以低/中分辨率查看对应的 `screen.png`；禁止在单次会话中无差别批量加载全部大图。
