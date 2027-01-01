import type { App, TFile } from "obsidian";

/** 模板升级结果汇总 */
export interface TemplateUpgradeResult {
  updatedFiles: string[];
  backupFiles: string[];
  skippedFiles: string[];
}

/** 生成 Obsidian Bases 多维茶柜配置文件内容（YAML .base 格式 · v1.1） */
export function buildTeaCabinetBaseContent(teaRootDir: string): string {
  const root = teaRootDir.replace(/^\/+|\/+$/g, "") || "28-Tea";
  return `filters:
  and:
    - file.inFolder("${root}/teas")
    - type == "tea"
properties:
  name:
    displayName: 茶品名称
  category:
    displayName: 茶类
  status:
    displayName: 状态
  brand:
    displayName: 品牌/制茶师
  origin:
    displayName: 产区
  year:
    displayName: 年份
  standard:
    displayName: 执行标准
  channel:
    displayName: 购入渠道
  craft:
    displayName: 季别/工艺
  weight_g:
    displayName: 净重(g)
  price_per_gram:
    displayName: 元/克
  gb_score:
    displayName: 国标分
  personal_score:
    displayName: 喜爱分
  repurchase:
    displayName: 主观口碑
  best_brew:
    displayName: 最佳泡法
  flavor_tags:
    displayName: 风味标签
views:
  - type: table
    name: 在喝茶柜
    filters:
      and:
        - status == "在喝"
    order:
      - name
      - category
      - origin
      - craft
      - price_per_gram
      - gb_score
      - personal_score
      - repurchase
      - best_brew
  - type: table
    name: 必囤与口粮榜
    filters:
      or:
        - repurchase == "必囤"
        - repurchase == "口粮"
    order:
      - repurchase
      - name
      - category
      - price_per_gram
      - personal_score
      - gb_score
      - channel
  - type: table
    name: 双轨高分榜
    order:
      - name
      - category
      - gb_score
      - personal_score
      - repurchase
      - standard
      - flavor_tags
  - type: table
    name: 存茶陈化仓
    filters:
      and:
        - status == "存茶"
    order:
      - name
      - category
      - year
      - origin
      - craft
      - personal_score
      - repurchase
  - type: cards
    name: 茶类图鉴卡片
    order:
      - name
      - category
      - status
      - gb_score
      - personal_score
      - repurchase
      - flavor_tags
  - type: table
    name: 种草与避坑池
    filters:
      or:
        - status == "种草"
        - repurchase == "避坑"
    order:
      - status
      - repurchase
      - name
      - category
      - origin
      - channel
      - price_per_gram
      - personal_score
`;
}

/** 生成国家标准茶叶审评与分类速查笔记（v1.1 含独立普洱茶与表 4 全 11 类权数） */
export function buildStandardsNoteContent(): string {
  return `---
type: tea-reference
updated_at: 2027-01-01
---

# 茶叶国家标准感官审评与分类速查

> 本文件由 TeaGo 自动初始化，供 Obsidian 内横向对照国标体系。

## 1. 六大基本茶类（GB/T 30766-2014）与独立普洱茶

| 茶类 | 加工核心工艺 | 典型代表与标准 |
| :--- | :--- | :--- |
| **绿茶** | 杀青（不发酵） | 西湖龙井（\`GB/T 18650\`）、黄山毛峰、洞庭碧螺春 |
| **白茶** | 萎凋、干燥（微发酵） | 白毫银针、白牡丹、福鼎寿眉（\`GB/T 22291\`） |
| **黄茶** | 闷黄（轻发酵） | 君山银针、蒙顶黄芽、霍山黄芽 |
| **乌龙茶** | 做青（半发酵） | 武夷岩茶（\`GB/T 18745\`）、安溪铁观音（\`GB/T 19598\`）、凤凰单丛（\`GB/T 30357.6\`） |
| **红茶** | 发酵（全发酵） | 祁门红茶、滇红工夫、正山小种（\`GB/T 13738.2\`） |
| **黑茶** | 渥堆（后发酵） | 安化黑茶、六堡茶、青砖茶 |
| **普洱茶** | 云南大叶种晒青毛茶（生茶/熟茶） | 普洱生茶、普洱熟茶（独立地理标志 \`GB/T 22111-2008\`） |

## 2. GB/T 23776-2018 表 4 感官审评五项因子权数（全 11 类审评形态）

| 审评形态 | 外形 | 汤色 | 香气 | 滋味 | 叶底 | 合计 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| 绿茶 / 白茶 / 黄茶 / 工夫红茶 / 小种红茶 | 25% | 10% | 25% | **30%** | 10% | 100% |
| 红碎茶 | 20% | 10% | **30%** | **30%** | 10% | 100% |
| **乌龙茶** | 20% | 5% | **30%** | **35%** | 10% | 100% |
| 黑茶（散茶） | 20% | 15% | 25% | **30%** | 10% | 100% |
| **紧压茶**（饼/砖/沱/青柑等） | 20% | 10% | **30%** | **35%** | 5% | 100% |
| **花茶** | 20% | 5% | **35%** | **30%** | 10% | 100% |
| 袋泡茶 | 10% | 20% | **30%** | **30%** | 10% | 100% |
| 粉茶（抹茶等） | 10% | 20% | **35%** | **35%** | 0%（不参评） | 100% |

## 3. 常用地理标志与茶叶产品执行标准

- **武夷岩茶**：\`GB/T 18745-2006\`
- **安溪铁观音**：\`GB/T 19598-2025\`
- **凤凰单丛**：\`GB/T 30357.6\`
- **龙井茶**：\`GB/T 18650-2008\`
- **普洱茶**：\`GB/T 22111-2008\`
- **白茶**：\`GB/T 22291\`
- **工夫红茶**：\`GB/T 13738.2\`

## 4. 常用感官风味术语（GB/T 14487-2017 & T/CTSS 58-2022）

- **花香**：兰花香、栀子花、桂花香、蜜兰香、茉莉香、玫瑰香
- **果香**：蜜桃香、柑橘香、熟果香、枣香、葡萄香
- **甜香**：毫香、蜜香、焦糖甜、蔗糖甜、乳香
- **焙火/陈**：焙火香、炭焙香、木质香、陈香、药香、粽叶香、松烟香
- **清鲜/豆**：嫩栗香、豆香、清香、鲜爽、竹叶香、海苔香
- **质感**：醇厚、甘醇、顺滑、回甘生津、喉韵、岩韵、枞味、饱满
- **品质弊病**：青涩、苦涩、闷味、高火、水味、粗老、陈杂味
`;
}

/** 初始化 28-Tea 基础目录、Bases 视图与国标速查（已存在文件绝不覆盖） */
export async function ensureTeaBaseStructure(app: App, teaRootDir: string): Promise<{ createdFiles: string[] }> {
  const root = await ensureTeaFolders(app, teaRootDir);
  const createdFiles: string[] = [];

  const basePath = normalizeVaultPath(`${root}/Tea-Cabinet.base`);
  if (!app.vault.getAbstractFileByPath(basePath)) {
    await app.vault.create(basePath, buildTeaCabinetBaseContent(root));
    createdFiles.push(basePath);
  }

  const stdPath = normalizeVaultPath(`${root}/standards/GB-T-茶叶国标速查.md`);
  if (!app.vault.getAbstractFileByPath(stdPath)) {
    await app.vault.create(stdPath, buildStandardsNoteContent());
    createdFiles.push(stdPath);
  }

  return { createdFiles };
}

/**
 * 手动升级 Bases 视图与国标速查模板：
 * - 仅在用户主动点击设置页按钮时执行；
 * - 若目标文件已存在且内容不同，先创建带时间戳的同目录备份，再写入新版内容。
 */
export async function upgradeTeaBaseTemplates(
  app: App,
  teaRootDir: string,
  now: Date = new Date(),
): Promise<TemplateUpgradeResult> {
  const root = await ensureTeaFolders(app, teaRootDir);
  const stamp = formatBackupTimestamp(now);
  const targets: Array<{ path: string; backupPath: string; content: string }> = [
    {
      path: normalizeVaultPath(`${root}/Tea-Cabinet.base`),
      backupPath: normalizeVaultPath(`${root}/Tea-Cabinet.backup-${stamp}.base`),
      content: buildTeaCabinetBaseContent(root),
    },
    {
      path: normalizeVaultPath(`${root}/standards/GB-T-茶叶国标速查.md`),
      backupPath: normalizeVaultPath(`${root}/standards/GB-T-茶叶国标速查.backup-${stamp}.md`),
      content: buildStandardsNoteContent(),
    },
  ];

  const updatedFiles: string[] = [];
  const backupFiles: string[] = [];
  const skippedFiles: string[] = [];

  for (const target of targets) {
    const existing = app.vault.getAbstractFileByPath(target.path);
    if (isVaultFile(existing)) {
      const currentContent = await app.vault.read(existing);
      if (currentContent === target.content) {
        skippedFiles.push(target.path);
        continue;
      }
      const uniqueBackupPath = allocateBackupPath(app, target.backupPath);
      await app.vault.create(uniqueBackupPath, currentContent);
      backupFiles.push(uniqueBackupPath);
      await app.vault.modify(existing, target.content);
      updatedFiles.push(target.path);
    } else {
      await app.vault.create(target.path, target.content);
      updatedFiles.push(target.path);
    }
  }

  return { updatedFiles, backupFiles, skippedFiles };
}

async function ensureTeaFolders(app: App, teaRootDir: string): Promise<string> {
  const root = teaRootDir.replace(/^\/+|\/+$/g, "") || "28-Tea";
  const dirs = [root, `${root}/teas`, `${root}/assets`, `${root}/standards`];
  for (const dir of dirs) {
    const normalized = normalizeVaultPath(dir);
    if (!app.vault.getAbstractFileByPath(normalized)) {
      await app.vault.createFolder(normalized);
    }
  }
  return root;
}

function normalizeVaultPath(path: string): string {
  return path.replace(/\\/g, "/").replace(/\/+/g, "/").replace(/^\/+|\/+$/g, "");
}

function isVaultFile(entry: unknown): entry is TFile {
  return Boolean(
    entry &&
    typeof entry === "object" &&
    "path" in entry &&
    !("children" in entry),
  );
}

function allocateBackupPath(app: App, baseBackupPath: string): string {
  if (!app.vault.getAbstractFileByPath(baseBackupPath)) {
    return baseBackupPath;
  }
  const dotIdx = baseBackupPath.lastIndexOf(".");
  const stem = dotIdx >= 0 ? baseBackupPath.slice(0, dotIdx) : baseBackupPath;
  const ext = dotIdx >= 0 ? baseBackupPath.slice(dotIdx) : "";
  for (let i = 1; i <= 99; i++) {
    const candidate = `${stem}-${i}${ext}`;
    if (!app.vault.getAbstractFileByPath(candidate)) {
      return candidate;
    }
  }
  return `${stem}-${Date.now()}${ext}`;
}

function formatBackupTimestamp(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, "0");
  return (
    `${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}-` +
    `${pad(date.getHours())}${pad(date.getMinutes())}${pad(date.getSeconds())}`
  );
}
