import type { App } from "obsidian";

/** 生成 Obsidian Bases 多维茶柜配置文件内容（YAML .base 格式） */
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
  price_per_gram:
    displayName: 元/克
  remaining_g:
    displayName: 余量(g)
  gb_score:
    displayName: 国标分
  personal_score:
    displayName: 喜爱分
  repurchase:
    displayName: 复购意愿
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
      - price_per_gram
      - remaining_g
      - gb_score
      - personal_score
      - repurchase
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
    name: 性价比口粮茶
    filters:
      and:
        - price_per_gram > 0
    order:
      - name
      - category
      - price_per_gram
      - personal_score
      - gb_score
      - repurchase
  - type: cards
    name: 茶类图鉴卡片
    order:
      - name
      - category
      - status
      - gb_score
      - personal_score
      - flavor_tags
  - type: table
    name: 种草与避雷池
    filters:
      or:
        - status == "种草"
        - status == "避雷"
    order:
      - status
      - name
      - category
      - origin
      - price_per_gram
      - personal_score
`;
}

/** 生成国家标准茶叶审评与分类速查笔记 */
export function buildStandardsNoteContent(): string {
  return `---
type: tea-reference
updated_at: 2026-12-28
---

# 茶叶国家标准感官审评与分类速查

> 本文件由 TeaGo 自动初始化，供 Obsidian 内横向对照国标体系。

## 1. 六大基本茶类（GB/T 30766-2014）

| 茶类 | 加工核心工艺 | 典型代表 |
| :--- | :--- | :--- |
| **绿茶** | 杀青（不发酵） | 西湖龙井、黄山毛峰、洞庭碧螺春 |
| **白茶** | 萎凋、干燥（微发酵） | 白毫银针、白牡丹、福鼎寿眉 |
| **黄茶** | 闷黄（轻发酵） | 君山银针、蒙顶黄芽、霍山黄芽 |
| **乌龙茶** | 做青（半发酵） | 武夷岩茶、安溪铁观音、凤凰单丛 |
| **红茶** | 发酵（全发酵） | 祁门红茶、滇红工夫、正山小种 |
| **黑茶** | 渥堆（后发酵） | 云南普洱茶、安化黑茶、六堡茶 |

## 2. GB/T 23776-2018 感官审评五项因子权数（百分制）

| 茶类 | 外形 | 汤色 | 香气 | 滋味 | 叶底 | 合计 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| 绿茶 / 白茶 / 黄茶 / 红茶 / 黑茶 | 25% | 10% | 25% | **30%** | 10% | 100% |
| 乌龙茶 | 20% | 10% | **30%** | **30%** | 10% | 100% |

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
  const root = teaRootDir.replace(/^\/+|\/+$/g, "") || "28-Tea";
  const dirs = [root, `${root}/teas`, `${root}/assets`, `${root}/standards`];
  for (const dir of dirs) {
    if (!app.vault.getAbstractFileByPath(dir)) {
      await app.vault.createFolder(dir);
    }
  }

  const createdFiles: string[] = [];
  const basePath = `${root}/Tea-Cabinet.base`;
  if (!app.vault.getAbstractFileByPath(basePath)) {
    await app.vault.create(basePath, buildTeaCabinetBaseContent(root));
    createdFiles.push(basePath);
  }

  const stdPath = `${root}/standards/GB-T-茶叶国标速查.md`;
  if (!app.vault.getAbstractFileByPath(stdPath)) {
    await app.vault.create(stdPath, buildStandardsNoteContent());
    createdFiles.push(stdPath);
  }

  return { createdFiles };
}
