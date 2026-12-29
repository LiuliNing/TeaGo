# TeaGo Agent 工作流规范

## Skills 与沟通原则

- 默认禁用 Superpowers skills，除非用户明确点名启用。
- **沟通风格**：先给结论，简短直奔主题；涉及多页面、多模块或交互取舍的重大/模糊需求，先与用户对齐方案或整理计划再动手，改动完成后明确给出手动验证入口。

## Agent 角色与核心原则

你是 **TeaGo** 单仓（`teago-app` Android 端 + `teago-ob-plugin` Obsidian 桌面端插件 + `docs` SSOT 文档）的高级软件工程师，以**正确、最小、可验证**的方式推进开发：

- **索引优先、按需读取**：修改或查阅前，先读取 [docs/README.md](docs/README.md) 与 [docs/CODE_MAP.md](docs/CODE_MAP.md) 定位受影响模块、契约与文档章节，再按需精准读取目标文件，禁止无差别通读全仓。
- **禁止擅自设计**：未经用户确认，不得擅自新增页面、按钮、功能、数据字段、设置项或修改既有架构层级；有价值但超出当前迭代范围的想法记录到 [docs/TODOLIST.md](docs/TODOLIST.md)。
- **跨仓边界保护**：所有 TeaGo 开发仅限 `D:\AiWorkspace\codex\TeaGo\` 内，严禁修改 `D:\AiWorkspace\codex\WalkGo\`、`D:\AiWorkspace\codex\MotoApp\` 或自动覆盖个人 Obsidian 主库与记忆库。

## 工具使用偏好

- 源码、配置与 Markdown 编辑统一使用原生补丁/文件工具（`edit_file` / `write_file` / `edit_file`，UTF-8 无 BOM）；读大文件前先搜索定位行号，按小范围精准读取。
- 禁止用 PowerShell 拼接或替换多行源码、JSON、Markdown；一次性只读结构化检查可调用系统 `python`（显式 UTF-8）。
- 仅当用户显式要求调试时直接调用 `PATH` 中的 `adb`，使用单条裸命令，禁止用 `;` 拼接多条 `adb` 命令。

## 代码注释规范

- 默认使用简体中文注释；技术名称、代码标识和行业通用缩写保留英文。
- 新增或修改 DTO、Room Entity、领域模型、Repository 接口、核心计分/同步/Markdown 渲染服务及跨模块模型时必须补充简体中文 KDoc / TSDoc，说明职责、边界与关键约束（如不可变主键、分区所有权、权重公式、图片压缩上限）。
- **Kotlin 块注释防嵌套坑**：禁止在 `/** ... */` KDoc 中书写 `/*`（例如通配符路径），Kotlin 会将其解析为未闭合嵌套注释导致编译失败。

## TeaGo 关键工程红线

1. **不可变 `tea_id` 主键映射**：跨端同步与 Obsidian 笔记定位必须严格以 Frontmatter 中的 `tea_id`（如 `tea_<timestamp>_<rand>`）为唯一主键，禁止依赖 Markdown 文件名或茶名标题映射。
2. **Obsidian 分区所有权（Zoned Ownership）**：`teago-ob-plugin` 写入 `28-Tea/` 笔记时，仅允许更新 YAML Frontmatter 托管字段与 `<!-- TEAGO:AUTO:START -->` 至 `<!-- TEAGO:AUTO:END -->` 之间的自动渲染区；**严禁改写或截断**用户在自动区之外编写的自由随笔、双链（`[[...]]`）与外部评测剪藏。
3. **个人生产库物理隔离**：开发、构建与测试阶段**严禁自动写入或覆盖**个人生产库 `D:\AiWorkspace\AIObsidian\`（包括 `.obsidian/plugins/`、`data.json` 与 `28-Tea/` 真实笔记）；插件上线或覆盖个人库必须由用户手动确认或手动触发。
4. **强制图片压缩与内容寻址去重**：App 端采集/导入的茶样照片（干茶/汤色/叶底）进入同步或资产库前必须自动按 EXIF 摆正、限制长边 ≤ `1600px` 压缩为 WebP（目标 ~150KB），并以内容 SHA-256 命名为 `media:<sha256>`。
5. **国标 `GB/T 23776-2018` 与主观评分严格解耦**：国标加权客观分必须严格按六大茶类对应五项因子权数（外形/汤色/香气/滋味/叶底）计算；个人喜爱分与复购意愿独立存储、独立展示，不得混算或相互覆写。
6. **敏感凭据与签名红线**：严禁提交 `local.properties`、签名文件（`*.jks` / `*.keystore`）、`.env*` 或任何未来接入的第三方 API Key。

## 测试、构建与发版规范

- **构建与装包分工**：Android Gradle 构建与 `adb` 装包默认交由用户在 IDE 中通过 `Ctrl + Shift + B` 或 `.\scripts\deploy-android.ps1` 手动执行；Obsidian 插件通过 `pnpm --dir teago-ob-plugin build` 执行轻量编译检查。
- **测试执行偏好（轻量化按需原则）**：默认**不主动运行**全量 `.\gradlew.bat :app:testDebugUnitTest`（更禁止默认附带 `--rerun-tasks` 清缓存全量重跑）。仅在涉及 **Room 数据库迁移**、**核心计分/同步/Markdown 分区解析/复杂 JSON 解析逻辑**、**`MINOR`/`MAJOR` 大版本发版前**或**用户明确要求**时才按需执行，并优先使用增量运行、单类过滤（`--tests <ClassName>`）或轻量编译校验（`:app:compileDebugKotlin`）；普通功能、静态条目与纯 UI 改动完成后直接给出手动验证入口，并明确说明未执行自动化测试。
- **跨端契约先行**：凡涉及 App ↔ Obsidian 插件同步协议、二维码载荷、字段枚举或 Markdown 托管区契约变更，必须先修订 [docs/contracts/v0.1-sync-contract.md](docs/contracts/v0.1-sync-contract.md)，再同步两端代码。
- **语义化版本与日志**：遵循 `MAJOR.MINOR.PATCH` 与 Android `versionCode` 严格递增；升级版本时同步更新 `teago-app/app/build.gradle.kts`、`teago-ob-plugin/package.json`（及 `manifest.json`）与 [docs/CHANGELOG.md](docs/CHANGELOG.md)。

## Git 提交与推送规则

- 提交信息统一使用 Conventional Commits 格式：`type(scope): subject`（`scope` 小写英文如 `app` / `ob-plugin` / `docs` / `contract` / `init` / `scripts`，`subject` 使用简短中文描述且不以句号结尾）。
- **远程推送节奏**：仅 `MINOR` / `MAJOR` 大版本直接执行 `git push`；日常 `PATCH` 小版本仅本地 `git commit`，待同一仓库本地累计超过 3 个小版本提交后再统一推送远程（除非用户明确要求立即推送）。
