# TeaGo 测试与验收规范（v0.1 MVP）

## 1. 文档与契约一致性

- [ ] 已按 [README.md](README.md) 与 [CODE_MAP.md](CODE_MAP.md) 索引定位受影响模块。
- [ ] `teago-app` 与 `teago-ob-plugin` 严格遵守 [v0.1 局域网扫码同步契约](contracts/v0.1-sync-contract.md) 的接口路径、JSON 字段与覆盖语义。
- [ ] 变更协议、数据结构或页面交互时已同步更新主文档与 [CHANGELOG.md](CHANGELOG.md)。

## 2. 密钥安全与生产库隔离验收

- [ ] `teago-app/local.properties`、`*.jks`、`*.keystore`、`.env*` 均被 `.gitignore` 排除，未进入 Git 历史与构建产物。
- [ ] 自动化脚本、构建流程与测试代码未触碰个人生产库 `D:\AiWorkspace\AIObsidian\`。

## 3. Android 核心闭环验收（`teago-app`）

- [ ] **茶柜首页（`01-tea-cabinet`）**：5 档状态胶囊（含数量统计）、六大茶类筛选、关键词搜索、列表/网格切换正常工作；双轨分值（青瓷 `国标` / 琥珀 `喜爱` / 灰底 `待评`）展示准确。
- [ ] **新建/编辑茶卡（`04-tea-card-form`）**：六大茶类 2×3 选区、常用国标快选与手动输入、购入总价与净重实时计算 `¥/g` 与 `¥/泡`（`0` 或空值时不出现 `NaN` / `Infinity`）。
- [ ] **国标五因子权数与双轨计算（`03-tasting-evaluation`）**：
  - 乌龙茶自动套用 `20% / 10% / 30% / 30% / 10%`；绿/白/黄/红/黑茶套用 `25% / 10% / 25% / 30% / 10%`；
  - 滑动五项因子实时更新加权总分（保留 1 位小数）；个人喜爱分、耐泡度、回甘、咖啡因与复购意愿独立落库不串改国标分。
- [ ] **一茶多评与详情页（`02-tea-detail`）**：同一款茶多次评测后，详情页 Hero 三态切换（干茶/汤色/叶底）、最新五因子进度条、风味标签云与时间线均正确刷新；删除最新一条评测后回退至次新评测聚合值。
- [ ] **三联拍照与 WebP 去重压缩**：CameraX 拍照或相册导入后，自动按 EXIF 纠偏并压缩为长边 ≤ `1600px` 的 WebP，相同图片重复引用时复用既有 SHA-256 文件。
- [ ] **记茶与茶谱 Tab**：`记茶` 页可查看最近评测流并快速选茶进入评测页；`茶谱` 页离线可读 `GB/T 30766`、`GB/T 23776` 权数与风味轮词典。

## 4. 微信风格扫码与双向同步验收（App ↔ Obsidian 插件）

- [ ] **按需启停与二维码生成**：打开桌面端 Obsidian「TeaGo：扫码同步」弹窗时，插件在局域网启动临时 HTTP 服务并生成 `teago-push-session` 二维码；关闭弹窗立即释放端口。
- [ ] **纯扫码并发探测与媒体去重**：App 扫码后自动并发探测 `candidateBaseUrls` 免手输 IP；首次同步上传 WebP 图片至 `28-Tea/assets/<sha256>.webp`，二次重复同步同一图片时 `media/check` 命中跳过上传。
- [ ] **分区所有权与 `tea_id` 主键保护**：
  - 在 Obsidian 中手写 `## 个人随笔与外部评测` 正文及 `[[...]]` 双链，App 修改该茶卡评分并再次同步后，手写随笔与双链**100% 原样保留**；
  - 在 Obsidian 中将某茶卡 Markdown 文件改名或移动到 `28-Tea/teas/乌龙/` 子目录后再次同步，插件按 Frontmatter `tea_id` 精准更新原文件，不产生重复文件。
- [ ] **Obsidian → App 全量恢复**：Obsidian 插件生成 `teago-restore-bundle` 二维码，清理手机数据（或更换测试机）扫码恢复后，茶卡、历史评测与照片完整还原，且未出现在恢复包中的手机本地其他茶卡不被误删。
- [ ] **Obsidian Bases 视图**：`28-Tea/Tea-Cabinet.base` 在 Obsidian 中可正常切换「在喝茶柜」「双轨高分榜」「性价比口粮茶」「茶类图鉴卡片」「种草与避雷池」。

## 5. 手动构建与真机验证入口

- **Android（`teago-app`）**：IDE 按 `Ctrl + Shift + B` 或执行 `.\scripts\deploy-android.ps1`（可选 `-BuildOnly` / `-FullRebuild`），安装后确认 `adb logcat -d -s AndroidRuntime:E SQLiteDatabase:E` 无崩溃。
- **Obsidian 插件（`teago-ob-plugin`）**：执行 `pnpm --dir teago-ob-plugin build` 与核心渲染/协议单测（如有），手动复制到个人库测试时先做备份。
