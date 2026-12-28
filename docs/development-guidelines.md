# TeaGo 开发规范

本规范沿用 `WalkGo` 工程治理标准并针对 TeaGo 双端零后端架构做精简适配。

## 1. 文档优先（索引先行、按需读取）

开发前先阅读 [docs/README.md](README.md) 与 [docs/CODE_MAP.md](CODE_MAP.md) 定位受影响模块、契约与章节，再按需查阅相关主文档或 `docs/contracts/` 契约；禁止每次开局无差别通读全部文档。若设计文档不存在或与需求冲突，须先修订文档并与用户确认，不得越界实现。

## 2. 禁止擅自设计

未经用户确认，不得擅自新增页面、按钮、功能、数据字段、设置项或架构层级（如擅自引入云端账号、AI 识图或独立后端服务）。发现有价值但超出 v0.1 范围的想法，统一记录至 [TODOLIST.md](TODOLIST.md)。

## 3. Android 技术与 Compose 规范（`teago-app`）

- **技术栈约束**：默认使用 Kotlin、Jetpack Compose、Material3、ViewModel、Repository、Coroutines、Flow、Room、CameraX、OkHttp、Coil；**默认禁止引入** LiveData、DataBinding、ButterKnife、RxJava、Java Activity、高德 SDK。
- **单向数据流结构**：页面默认采用 `Route -> ViewModel -> UiState -> Screen`（动作使用 `UiAction`，一次性导航/提示事件使用 `UiEvent`）。
- **文件行数约束**：单个 Kotlin 文件软上限 **400 行**，超过时及时拆分子组件、状态模型或 Helper。
- **Room 规范**：Entity、DAO、Repository 严格分层；UI/Composable 不得直接访问 DAO 或在主线程执行磁盘/数据库 IO；结构变更须提供 Migration 或明确说明开发期重建策略。

## 4. Obsidian 插件技术规范（`teago-ob-plugin`）

- **模块划分**：按 `server/`（按需 HTTP 服务与局域网地址探测）、`sync/`（会话注册与恢复包构建）、`markdown/`（`tea_id` 索引、分区渲染与 Bases 生成）、`ui/`（Modal 弹窗与设置页）清晰分层。
- **桌面端专用边界**：`manifest.json` 必须声明 `"isDesktopOnly": true`，严禁在移动端 Obsidian 环境中调用 Node `http` / `os` / `fs`。
- **防端口泄漏与防覆盖**：HTTP 服务仅在用户打开同步/恢复弹窗时启动并在关闭时销毁；除用户主动触发同步外，开发测试绝不写入个人生产库 `D:\AiWorkspace\AIObsidian\`。

## 5. TeaGo 六大工程红线

1. **不可变 `tea_id` 主键**：跨端同步与 Obsidian 笔记映射以 `tea_id` 为唯一键，严禁按文件名或茶名覆盖。
2. **Obsidian 分区所有权**：仅更新 Frontmatter 托管字段与 `<!-- TEAGO:AUTO:START -->` … `<!-- TEAGO:AUTO:END -->` 区块，**严禁修改或截断**用户自由随笔与双链。
3. **生产库物理隔离**：自动化脚本、构建与单测禁止读写 `D:\AiWorkspace\AIObsidian\`。
4. **强制图片压缩与 SHA-256 去重**：茶样照片必须经 EXIF 纠偏并压缩至长边 ≤ `1600px` WebP，统一以 `media:<sha256>` 引用。
5. **国标客观分与个人喜爱分解耦**：`GB/T 23776-2018` 五因子加权分独立计算展示，不与个人喜爱分混算。
6. **密钥与签名隔离**：`local.properties`、`*.jks`、`*.keystore`、`.env*` 一律不入库。

## 6. 依赖版本锁定规则

默认禁止主动升级 Kotlin、AGP、Gradle、Compose、Room、CameraX、OkHttp、JDK、Node.js、pnpm、TypeScript 等基线版本，禁止在 `package.json` 使用 `latest`、`next`、`*` 等无上限版本范围，必须提交 `pnpm-lock.yaml`。如确需升级，须先说明原因、影响范围、回退方案并同步更新 [architecture.md](architecture.md)。

## 7. 中文注释规范

- 统一使用简体中文注释（技术术语与缩写保留英文）。
- Kotlin 公开类型、数据类、Repository、核心算法使用 KDoc；TypeScript 导出类型、接口与核心渲染/同步函数使用 TSDoc。
- **Kotlin 块注释防嵌套坑**：严禁在 `/** ... */` KDoc 中书写 `/*` 字符序列。
- 尚未实现的跨版本能力必须明确标注 MVP 占位，不得暗示已具备能力。

## 8. Agent 编辑、构建与测试偏好

- 源码与文档统一用原生编辑工具（`edit_file` / `write_file`，UTF-8 无 BOM），禁止用 PowerShell 写入多行中文文件。
- Android 构建与真机装包默认交由用户手动执行 `.\scripts\deploy-android.ps1` 或 IDE `Ctrl + Shift + B`；插件使用 `pnpm --dir teago-ob-plugin build` 检查。
- 除核心计分/同步/分区解析逻辑变更或用户明确要求外，不主动新增或跑全量测试；完成后给出明确手动验证步骤。

## 9. 文档同步

凡涉及产品范围、数据结构、页面交互、同步契约或版本基线变更，未同步更新对应文档与 [CHANGELOG.md](CHANGELOG.md) 前，不得声明任务完成。
