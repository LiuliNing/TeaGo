import {
  AFTERTASTE_LABELS,
  BREW_VESSEL_LABELS,
  CAFFEINE_LABELS,
  ENDURANCE_LABELS,
  REPURCHASE_LABELS,
  TEA_CATEGORY_LABELS,
  TEA_STATUS_LABELS,
  type AftertasteLevel,
  type BrewVessel,
  type CaffeineLevel,
  type EnduranceLevel,
  type RepurchaseIntent,
  type TastingSessionSyncDto,
  type TeaCategory,
  type TeaItemSyncDto,
  type TeaStatus,
} from "../types";

export const TEAGO_AUTO_START = "<!-- TEAGO:AUTO:START -->";
export const TEAGO_AUTO_END = "<!-- TEAGO:AUTO:END -->";
const TEAGO_DATA_PREFIX = "<!-- TEAGO:DATA:v1 ";
const TEAGO_DATA_SUFFIX = " -->";

/** GB/T 23776-2018 五因子权数配置 */
export interface GbWeights {
  shape: number;
  color: number;
  aroma: number;
  taste: number;
  leaf: number;
}

const DEFAULT_WEIGHTS: GbWeights = {
  shape: 25,
  color: 10,
  aroma: 25,
  taste: 30,
  leaf: 10,
};

const OOLONG_WEIGHTS: GbWeights = {
  shape: 20,
  color: 10,
  aroma: 30,
  taste: 30,
  leaf: 10,
};

const MANAGED_FRONTMATTER_KEYS = new Set([
  "tea_id",
  "type",
  "name",
  "category",
  "status",
  "brand",
  "origin",
  "year",
  "standard",
  "grade",
  "price",
  "weight_g",
  "remaining_g",
  "price_per_gram",
  "gb_score",
  "personal_score",
  "repurchase",
  "flavor_tags",
  "updated_at",
]);

/** 按茶类返回 GB/T 23776-2018 因子权数 */
export function getCategoryWeights(category: TeaCategory): GbWeights {
  return category === "OOLONG" ? OOLONG_WEIGHTS : DEFAULT_WEIGHTS;
}

/** 清洗合法的 Markdown 文件名，避免 Windows 路径非法字符 */
export function sanitizeFileName(name: string, teaId: string): string {
  const cleaned = name
    .replace(/[<>:"/\\|?*\u0000-\u001F]/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  return cleaned.length > 0 ? cleaned : teaId;
}

/** 从 Markdown 内容中提取 Frontmatter `tea_id` */
export function extractTeaIdFromContent(content: string): string | null {
  const split = splitFrontmatter(content);
  if (!split) return null;
  const match = split.yaml.match(/^tea_id:\s*(.+?)\s*$/m);
  if (!match) return null;
  return unquoteYamlScalar(match[1]);
}

/**
 * 从笔记正文的 `TEAGO:DATA:v1` 无损快照注释恢复完整 `TeaItemSyncDto`；
 * 若笔记被手动裁剪过数据注释，则回退从 Frontmatter 解析基础档案。
 */
export function extractSnapshotFromContent(content: string): TeaItemSyncDto | null {
  const startIdx = content.indexOf(TEAGO_DATA_PREFIX);
  if (startIdx >= 0) {
    const payloadStart = startIdx + TEAGO_DATA_PREFIX.length;
    const endIdx = content.indexOf(TEAGO_DATA_SUFFIX, payloadStart);
    if (endIdx > payloadStart) {
      try {
        const b64 = content.slice(payloadStart, endIdx).trim();
        const json = Buffer.from(b64, "base64").toString("utf8");
        const parsed = JSON.parse(json) as TeaItemSyncDto;
        if (parsed && typeof parsed.teaId === "string" && parsed.teaId.length > 0) {
          return parsed;
        }
      } catch {
        // 注释损坏时降级至 Frontmatter 解析
      }
    }
  }
  return reconstructFromFrontmatter(content);
}

/**
 * 按 TeaGo 分区所有权（Zoned Ownership）渲染或增量更新茶叶 Markdown 笔记：
 * - 仅更新 YAML Frontmatter 托管字段（保留用户自定义的 `aliases`、`cssclasses` 等字段）
 * - 仅替换 `TEAGO:AUTO:START` 与 `TEAGO:AUTO:END` 之间的自动区，绝不改写自由随笔与双链。
 */
export function renderTeaNote(
  tea: TeaItemSyncDto,
  teaRootDir: string,
  existingContent?: string,
  codexLinkPath?: string,
): string {
  const normalizedRoot = teaRootDir.replace(/^\/+|\/+$/g, "") || "28-Tea";
  const managedYaml = buildManagedFrontmatterLines(tea);
  const autoBlock = buildAutoBlock(tea, normalizedRoot, codexLinkPath);

  if (!existingContent || existingContent.trim().length === 0) {
    return [
      "---",
      ...managedYaml,
      "---",
      "",
      `# ${tea.name}`,
      "",
      autoBlock,
      "",
      "## 个人随笔与外部评测",
      "",
      "<!-- 此标题及以下区域归用户自由编辑，TeaGo 同步时绝不修改 -->",
      "",
    ].join("\n");
  }

  const normalizedExisting = existingContent.replace(/\r\n/g, "\n");
  const split = splitFrontmatter(normalizedExisting);
  const customYamlLines = split ? extractCustomFrontmatterLines(split.yaml) : [];
  const body = split ? split.body : normalizedExisting;

  const frontmatterBlock = [
    "---",
    ...managedYaml,
    ...customYamlLines,
    "---",
  ].join("\n");

  const updatedBody = replaceOrInsertAutoBlock(body, autoBlock, tea.name);
  const separator = updatedBody.startsWith("\n") ? "" : "\n\n";
  return `${frontmatterBlock}${separator}${updatedBody}`;
}

/** 将 `media:<sha256>` 转换为 Obsidian 相对资源路径 */
export function mediaRefToVaultPath(mediaRef: string | null | undefined, teaRootDir: string): string | null {
  if (!mediaRef) return null;
  const trimmed = mediaRef.trim();
  if (trimmed.startsWith("media:")) {
    const sha = trimmed.slice("media:".length).toLowerCase();
    if (/^[0-9a-f]{64}$/.test(sha)) {
      const normalizedRoot = teaRootDir.replace(/^\/+|\/+$/g, "") || "28-Tea";
      return `${normalizedRoot}/assets/${sha}.webp`;
    }
  }
  return null;
}

/** 从一组茶卡同步数据中收集去重后的 SHA-256 哈希集合 */
export function collectMediaHashes(teas: TeaItemSyncDto[]): string[] {
  const set = new Set<string>();
  const addRef = (ref: string | null | undefined) => {
    if (!ref || !ref.startsWith("media:")) return;
    const sha = ref.slice("media:".length).trim().toLowerCase();
    if (/^[0-9a-f]{64}$/.test(sha)) {
      set.add(sha);
    }
  };
  for (const tea of teas) {
    addRef(tea.coverDryRef);
    addRef(tea.coverLiquorRef);
    addRef(tea.coverLeafRef);
    for (const pkgRef of tea.packagingPhotoRefs ?? []) {
      addRef(pkgRef);
    }
    for (const sess of tea.tastings) {
      addRef(sess.dryPhotoRef);
      addRef(sess.liquorPhotoRef);
      addRef(sess.leafPhotoRef);
    }
  }
  return Array.from(set);
}

function buildAutoBlock(tea: TeaItemSyncDto, teaRootDir: string, codexLinkPath?: string): string {
  const categoryLabel = TEA_CATEGORY_LABELS[tea.category] ?? tea.category;
  const statusLabel = tea.isDeleted ? "已归档" : (TEA_STATUS_LABELS[tea.status] ?? tea.status);
  const repurchaseLabel = REPURCHASE_LABELS[tea.repurchaseIntent] ?? "未定";
  const costSummary = formatCostSummary(tea.purchasePrice, tea.netWeightG);
  const sortedTastings = [...tea.tastings].sort((a, b) => b.tastedAt.localeCompare(a.tastedAt));
  const latestTasting = sortedTastings[0] ?? null;
  const weights = getCategoryWeights(tea.category);

  const lines: string[] = [
    TEAGO_AUTO_START,
    "> [!info] TeaGo 同步档案（此区块由 TeaGo 自动维护，请勿在标记内手写内容）",
    `> **状态**：${statusLabel} ｜ **茶类**：${categoryLabel} ｜ **标准**：\`${tea.standardCode || "未填"}\`${tea.grade ? `（${tea.grade}）` : ""}`,
    `> **产地与年份**：${tea.brand || "未知品牌"} · ${tea.origin || "未知产区"} · ${tea.harvestYear ?? "年份未知"}`,
    `> **成本与余量**：${costSummary} ｜ **余量**：\`${tea.remainingWeightG !== null ? `${formatNumber(tea.remainingWeightG)}g` : "—"}\``,
    `> **双轨评分**：国标加权 **${tea.latestGbScore !== null ? tea.latestGbScore.toFixed(1) : "待评"}**（GB/T 23776）｜ 个人喜爱 **${tea.latestPersonalScore !== null ? tea.latestPersonalScore : "待评"}**（${repurchaseLabel}）`,
  ];

  if (tea.codexEntryName && tea.codexEntryName.trim().length > 0) {
    const cleanCodex = tea.codexEntryName.trim();
    const codexFile = sanitizeFileName(cleanCodex, tea.codexEntryId || cleanCodex);
    const linkTarget = codexLinkPath && codexLinkPath.trim().length > 0
      ? codexLinkPath.trim()
      : `${teaRootDir}/codex/${codexFile}`;
    lines.push(`> **图鉴关联**：[[${linkTarget}|${cleanCodex}]]`);
  }

  // 茶样与包装留影
  const packagingPaths = (tea.packagingPhotoRefs ?? [])
    .map((ref) => mediaRefToVaultPath(ref, teaRootDir))
    .filter((p): p is string => p !== null);
  const dryPath = mediaRefToVaultPath(tea.coverDryRef ?? latestTasting?.dryPhotoRef, teaRootDir);
  const liquorPath = mediaRefToVaultPath(tea.coverLiquorRef ?? latestTasting?.liquorPhotoRef, teaRootDir);
  const leafPath = mediaRefToVaultPath(tea.coverLeafRef ?? latestTasting?.leafPhotoRef, teaRootDir);
  if (packagingPaths.length > 0 || dryPath || liquorPath || leafPath) {
    lines.push("");
    lines.push("## 茶样留影");
    if (dryPath || liquorPath || leafPath) {
      lines.push("");
      lines.push("| 干茶 | 汤色 | 叶底 |");
      lines.push("| :---: | :---: | :---: |");
      lines.push(
        `| ${dryPath ? `![[${dryPath}\\|220]]` : "—"} | ${liquorPath ? `![[${liquorPath}\\|220]]` : "—"} | ${leafPath ? `![[${leafPath}\\|220]]` : "—"} |`,
      );
    }
    if (packagingPaths.length > 0) {
      lines.push("");
      if (packagingPaths.length === 1) {
        lines.push("| 包装正面 |");
        lines.push("| :---: |");
        lines.push(`| ![[${packagingPaths[0]}\\|220]] |`);
      } else {
        lines.push("| 包装正面 | 包装背面 |");
        lines.push("| :---: | :---: |");
        lines.push(`| ![[${packagingPaths[0]}\\|220]] | ![[${packagingPaths[1]}\\|220]] |`);
      }
    }
  }

  // 包装详细标签（仅非空项渲染）
  const detailRows: Array<[string, string]> = [];
  const pushDetail = (label: string, val: string | undefined) => {
    const clean = val?.trim();
    if (clean) detailRows.push([label, clean.replace(/\|/g, "\\|").replace(/\r?\n+/g, " ")]);
  };
  pushDetail("配料", tea.ingredients);
  pushDetail("原料日期", tea.rawMaterialDate);
  pushDetail("生产日期", tea.productionDate);
  pushDetail("食品生产许可证号", tea.productionLicense);
  pushDetail("生产厂名", tea.manufacturer);
  pushDetail("生产地址", tea.manufacturerAddress);
  pushDetail("保质期", tea.shelfLife);
  pushDetail("贮存条件", tea.storageCondition);
  if (detailRows.length > 0) {
    lines.push("");
    lines.push("## 包装标签信息");
    lines.push("");
    lines.push("| 标签项 | 内容 |");
    lines.push("| :--- | :--- |");
    for (const [k, v] of detailRows) {
      lines.push(`| ${k} | ${v} |`);
    }
  }

  // 最新国标五因子表格
  if (latestTasting) {
    lines.push("");
    lines.push("## 最新国标五因子审评");
    lines.push("");
    lines.push("| 审评因子 | 权重 | 得分 |");
    lines.push("| :--- | :---: | :---: |");
    lines.push(`| 外形 | ${weights.shape}% | ${latestTasting.scoreShape} |`);
    lines.push(`| 汤色 | ${weights.color}% | ${latestTasting.scoreLiquorColor} |`);
    lines.push(`| 香气 | ${weights.aroma}% | ${latestTasting.scoreAroma} |`);
    lines.push(`| 滋味 | ${weights.taste}% | ${latestTasting.scoreTaste} |`);
    lines.push(`| 叶底 | ${weights.leaf}% | ${latestTasting.scoreInfusedLeaf} |`);
  }

  // 品饮时间线
  if (sortedTastings.length > 0) {
    lines.push("");
    lines.push("## 品饮记录时间线");
    for (const sess of sortedTastings) {
      lines.push("");
      lines.push(...formatTastingEntry(sess));
    }
  }

  const snapshotB64 = Buffer.from(JSON.stringify(tea), "utf8").toString("base64");
  lines.push("");
  lines.push(`${TEAGO_DATA_PREFIX}${snapshotB64}${TEAGO_DATA_SUFFIX}`);
  lines.push(TEAGO_AUTO_END);
  return lines.join("\n");
}

function formatTastingEntry(sess: TastingSessionSyncDto): string[] {
  const dateLabel = sess.tastedAt.slice(0, 10);
  const vesselLabel = BREW_VESSEL_LABELS[sess.vessel] ?? sess.vessel;
  const params = [
    vesselLabel,
    sess.volumeMl !== null ? `${sess.volumeMl}ml` : null,
    sess.leafGrams !== null ? `${formatNumber(sess.leafGrams)}g` : null,
    sess.waterTempC !== null ? `${sess.waterTempC}℃` : null,
  ]
    .filter((v): v is string => v !== null)
    .join(" · ");

  const tagsText = sess.flavorTags.length > 0
    ? sess.flavorTags.map((t) => `#${t.replace(/\s+/g, "_")}`).join(" ")
    : "无";

  const lines = [
    `### ${dateLabel} · ${params}`,
    `- **评分**：国标 \`${sess.gbWeightedScore.toFixed(1)}\` ｜ 个人喜爱 \`${sess.personalScore}\` ｜ 耐泡 \`${ENDURANCE_LABELS[sess.endurance] ?? sess.endurance}\` ｜ 回甘 \`${AFTERTASTE_LABELS[sess.aftertaste] ?? sess.aftertaste}\` ｜ 咖啡因刺激 \`${CAFFEINE_LABELS[sess.caffeineLevel] ?? sess.caffeineLevel}\``,
    `- **风味**：${tagsText}`,
  ];
  if (sess.notes.trim().length > 0) {
    lines.push(`- **笔记**：${sess.notes.trim().replace(/\r?\n+/g, " ")}`);
  }
  return lines;
}

function formatCostSummary(price: number | null, weightG: number | null): string {
  if (price === null || weightG === null || weightG <= 0) {
    if (price !== null) return `购入 \`¥${formatNumber(price)}\``;
    if (weightG !== null) return `净重 \`${formatNumber(weightG)}g\``;
    return "未记录成本";
  }
  const perGram = price / weightG;
  const perBrew = perGram * 5;
  return `购入 \`¥${formatNumber(price)}\` / \`${formatNumber(weightG)}g\`（\`¥${perGram.toFixed(2)}/g\` · 约 \`¥${perBrew.toFixed(2)}/泡\`）`;
}

function formatNumber(n: number): string {
  return Number.isInteger(n) ? String(n) : n.toFixed(2).replace(/\.?0+$/, "");
}

function buildManagedFrontmatterLines(tea: TeaItemSyncDto): string[] {
  const pricePerGram =
    tea.purchasePrice !== null && tea.netWeightG !== null && tea.netWeightG > 0
      ? Number((tea.purchasePrice / tea.netWeightG).toFixed(2))
      : null;

  const lines: string[] = [
    `tea_id: ${yamlScalar(tea.teaId)}`,
    "type: tea",
    `name: ${yamlScalar(tea.name)}`,
    `category: ${yamlScalar(TEA_CATEGORY_LABELS[tea.category] ?? tea.category)}`,
    `status: ${yamlScalar(tea.isDeleted ? "已归档" : (TEA_STATUS_LABELS[tea.status] ?? tea.status))}`,
    `brand: ${yamlScalar(tea.brand)}`,
    `origin: ${yamlScalar(tea.origin)}`,
    `year: ${tea.harvestYear !== null ? tea.harvestYear : "null"}`,
    `standard: ${yamlScalar(tea.standardCode)}`,
    `grade: ${yamlScalar(tea.grade)}`,
    `price: ${tea.purchasePrice !== null ? formatNumber(tea.purchasePrice) : "null"}`,
    `weight_g: ${tea.netWeightG !== null ? formatNumber(tea.netWeightG) : "null"}`,
    `remaining_g: ${tea.remainingWeightG !== null ? formatNumber(tea.remainingWeightG) : "null"}`,
    `price_per_gram: ${pricePerGram !== null ? pricePerGram.toFixed(2) : "null"}`,
    `gb_score: ${tea.latestGbScore !== null ? tea.latestGbScore.toFixed(1) : "null"}`,
    `personal_score: ${tea.latestPersonalScore !== null ? tea.latestPersonalScore : "null"}`,
    `repurchase: ${yamlScalar(REPURCHASE_LABELS[tea.repurchaseIntent] ?? "未定")}`,
  ];

  if (tea.flavorTags.length === 0) {
    lines.push("flavor_tags: []");
  } else {
    lines.push("flavor_tags:");
    for (const tag of tea.flavorTags) {
      lines.push(`  - ${yamlScalar(tag)}`);
    }
  }
  lines.push(`updated_at: ${yamlScalar(tea.updatedAt)}`);
  return lines;
}

function yamlScalar(value: string): string {
  if (value === "") return "\"\"";
  if (/[:#\[\]{}&*!|>'"%@`]|^\s|\s$/.test(value) || /^(true|false|null|yes|no)$/i.test(value)) {
    return JSON.stringify(value);
  }
  return value;
}

function unquoteYamlScalar(raw: string): string {
  const trimmed = raw.trim();
  if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
    return trimmed.slice(1, -1);
  }
  return trimmed;
}

function splitFrontmatter(content: string): { yaml: string; body: string } | null {
  const match = content.match(/^---\n([\s\S]*?)\n---(?:\n|$)/);
  if (!match) return null;
  return {
    yaml: match[1],
    body: content.slice(match[0].length),
  };
}

function extractCustomFrontmatterLines(yaml: string): string[] {
  const lines = yaml.split("\n");
  const kept: string[] = [];
  let skippingBlock = false;
  for (const line of lines) {
    const topKeyMatch = line.match(/^([A-Za-z0-9_-]+)\s*:/);
    if (topKeyMatch) {
      const key = topKeyMatch[1];
      skippingBlock = MANAGED_FRONTMATTER_KEYS.has(key);
      if (!skippingBlock) {
        kept.push(line);
      }
    } else if (!skippingBlock && line.trim().length > 0) {
      kept.push(line);
    }
  }
  return kept;
}

function replaceOrInsertAutoBlock(body: string, autoBlock: string, teaName: string): string {
  const startIdx = body.indexOf(TEAGO_AUTO_START);
  const endIdx = body.indexOf(TEAGO_AUTO_END);
  if (startIdx >= 0 && endIdx > startIdx) {
    const before = body.slice(0, startIdx);
    const after = body.slice(endIdx + TEAGO_AUTO_END.length);
    return `${before}${autoBlock}${after}`;
  }
  const trimmedBody = body.replace(/^\n+/, "");
  if (trimmedBody.length === 0) {
    return `# ${teaName}\n\n${autoBlock}\n`;
  }
  return `${autoBlock}\n\n${trimmedBody}`;
}

function reconstructFromFrontmatter(content: string): TeaItemSyncDto | null {
  const split = splitFrontmatter(content.replace(/\r\n/g, "\n"));
  if (!split) return null;
  const readVal = (key: string): string | null => {
    const m = split.yaml.match(new RegExp(`^${key}:\\s*(.+?)\\s*$`, "m"));
    return m ? unquoteYamlScalar(m[1]) : null;
  };
  const teaId = readVal("tea_id");
  const name = readVal("name");
  if (!teaId || !name) return null;

  const categoryLabel = readVal("category") ?? "绿茶";
  const statusLabel = readVal("status") ?? "在喝";
  const repurchaseLabel = readVal("repurchase") ?? "未定";
  const toNum = (v: string | null): number | null => {
    if (!v || v === "null") return null;
    const n = Number(v);
    return Number.isFinite(n) ? n : null;
  };

  return {
    teaId,
    name,
    category: reverseLookup(TEA_CATEGORY_LABELS, categoryLabel, "GREEN") as TeaCategory,
    status: reverseLookup(TEA_STATUS_LABELS, statusLabel, "DRINKING") as TeaStatus,
    brand: readVal("brand") ?? "",
    origin: readVal("origin") ?? "",
    harvestYear: toNum(readVal("year")),
    standardCode: readVal("standard") ?? "",
    grade: readVal("grade") ?? "",
    purchasePrice: toNum(readVal("price")),
    netWeightG: toNum(readVal("weight_g")),
    remainingWeightG: toNum(readVal("remaining_g")),
    coverDryRef: null,
    coverLiquorRef: null,
    coverLeafRef: null,
    latestGbScore: toNum(readVal("gb_score")),
    latestPersonalScore: toNum(readVal("personal_score")),
    repurchaseIntent: reverseLookup(REPURCHASE_LABELS, repurchaseLabel, "UNDECIDED") as RepurchaseIntent,
    flavorTags: [],
    createdAt: readVal("updated_at") ?? new Date().toISOString(),
    updatedAt: readVal("updated_at") ?? new Date().toISOString(),
    isDeleted: statusLabel === "已归档",
    tastings: [],
  };
}

function reverseLookup(map: Record<string, string>, label: string, fallback: string): string {
  for (const [k, v] of Object.entries(map)) {
    if (v === label) return k;
  }
  return fallback;
}
