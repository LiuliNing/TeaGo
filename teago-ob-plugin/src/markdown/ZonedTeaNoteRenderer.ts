import {
  AFTERTASTE_LABELS,
  BREW_VESSEL_LABELS,
  CAFFEINE_LABELS,
  ENDURANCE_LABELS,
  EVAL_MODE_LABELS,
  GB_EVAL_PROFILE_LABELS,
  GB_QUALITY_TIER_LABELS,
  REPURCHASE_LABELS,
  TEA_CATEGORY_LABELS,
  TEA_STATUS_LABELS,
  normalizeRepurchaseIntent,
  normalizeTeaStatus,
  type GbEvalProfile,
  type GbFactorSelectionDto,
  type GbFactorSelectionMapDto,
  type RepurchaseIntent,
  type SteepCurveRecordDto,
  type TastingEvalMode,
  type TastingSessionSyncDto,
  type TeaCategory,
  type TeaItemSyncDto,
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

/** 严格对齐 GB/T 23776-2018 表 4 全 11 类茶审评因子权数 */
const PROFILE_WEIGHTS: Record<GbEvalProfile, GbWeights> = {
  GREEN: { shape: 25, color: 10, aroma: 25, taste: 30, leaf: 10 },
  BLACK_CONGOU: { shape: 25, color: 10, aroma: 25, taste: 30, leaf: 10 },
  BLACK_BROKEN: { shape: 20, color: 10, aroma: 30, taste: 30, leaf: 10 },
  OOLONG: { shape: 20, color: 5, aroma: 30, taste: 35, leaf: 10 },
  DARK_LOOSE: { shape: 20, color: 15, aroma: 25, taste: 30, leaf: 10 },
  COMPRESSED: { shape: 20, color: 10, aroma: 30, taste: 35, leaf: 5 },
  WHITE: { shape: 25, color: 10, aroma: 25, taste: 30, leaf: 10 },
  YELLOW: { shape: 25, color: 10, aroma: 25, taste: 30, leaf: 10 },
  SCENTED: { shape: 20, color: 5, aroma: 35, taste: 30, leaf: 10 },
  TEABAG: { shape: 10, color: 20, aroma: 30, taste: 30, leaf: 10 },
  POWDER: { shape: 10, color: 20, aroma: 35, taste: 35, leaf: 0 },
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
  "channel",
  "craft",
  "price",
  "weight_g",
  "remaining_g",
  "price_per_gram",
  "gb_score",
  "personal_score",
  "repurchase",
  "best_brew",
  "flavor_tags",
  "updated_at",
]);

/** 各茶叶主分类对应的默认国标审评形态 */
export function defaultProfileForCategory(category: TeaCategory): GbEvalProfile {
  switch (category) {
    case "GREEN":
      return "GREEN";
    case "WHITE":
      return "WHITE";
    case "YELLOW":
      return "YELLOW";
    case "OOLONG":
      return "OOLONG";
    case "BLACK":
      return "BLACK_CONGOU";
    case "DARK":
    case "PUERH":
      return "DARK_LOOSE";
    default:
      return "GREEN";
  }
}

/** 按指定审评形态（或回退茶类默认形态）返回 GB/T 23776-2018 因子权数 */
export function getProfileWeights(
  profile: GbEvalProfile | null | undefined,
  category: TeaCategory,
): { profile: GbEvalProfile; weights: GbWeights } {
  const resolved = profile && PROFILE_WEIGHTS[profile] ? profile : defaultProfileForCategory(category);
  return {
    profile: resolved,
    weights: PROFILE_WEIGHTS[resolved],
  };
}

/** 按茶类默认形态返回 GB/T 23776-2018 因子权数 */
export function getCategoryWeights(category: TeaCategory): GbWeights {
  return getProfileWeights(null, category).weights;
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
          return {
            ...parsed,
            status: normalizeTeaStatus(parsed.status),
            repurchaseIntent: normalizeRepurchaseIntent(parsed.status, parsed.repurchaseIntent),
          };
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
  const normalizedTea: TeaItemSyncDto = {
    ...tea,
    status: normalizeTeaStatus(tea.status),
    repurchaseIntent: normalizeRepurchaseIntent(tea.status, tea.repurchaseIntent),
  };
  const managedYaml = buildManagedFrontmatterLines(normalizedTea);
  const autoBlock = buildAutoBlock(normalizedTea, normalizedRoot, codexLinkPath);

  if (!existingContent || existingContent.trim().length === 0) {
    return [
      "---",
      ...managedYaml,
      "---",
      "",
      `# ${normalizedTea.name}`,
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

  const updatedBody = replaceOrInsertAutoBlock(body, autoBlock, normalizedTea.name);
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

function resolveEvalMode(sess: TastingSessionSyncDto): TastingEvalMode {
  return sess.evalMode === "DAILY" ? "DAILY" : "GB_STANDARD";
}

function buildAutoBlock(tea: TeaItemSyncDto, teaRootDir: string, codexLinkPath?: string): string {
  const categoryLabel = TEA_CATEGORY_LABELS[tea.category] ?? tea.category;
  const normalizedStatus = normalizeTeaStatus(tea.status);
  const statusLabel = tea.isDeleted ? "已归档" : (TEA_STATUS_LABELS[normalizedStatus] ?? normalizedStatus);
  const normalizedIntent = normalizeRepurchaseIntent(tea.status, tea.repurchaseIntent);
  const repurchaseLabel = REPURCHASE_LABELS[normalizedIntent] ?? "未标";
  const costSummary = formatCostSummary(tea.purchasePrice, tea.netWeightG);
  const remainingPart =
    tea.remainingWeightG !== null && tea.remainingWeightG !== undefined
      ? ` ｜ **余量**：\`${formatNumber(tea.remainingWeightG)}g\``
      : "";

  const sortedTastings = [...tea.tastings].sort((a, b) => b.tastedAt.localeCompare(a.tastedAt));
  const latestTasting = sortedTastings[0] ?? null;
  const latestGbTasting = sortedTastings.find((s) => resolveEvalMode(s) === "GB_STANDARD") ?? null;
  const bestBrewTasting = sortedTastings.find((s) => s.isBestBrew === true) ?? null;

  const displayGbScore =
    latestGbTasting !== null
      ? (tea.latestGbScore ?? latestGbTasting.gbWeightedScore).toFixed(1)
      : (tea.latestGbScore !== null ? tea.latestGbScore.toFixed(1) : "待审评");

  const lines: string[] = [
    TEAGO_AUTO_START,
    "> [!info] TeaGo 同步档案（此区块由 TeaGo 自动维护，请勿在标记内手写内容）",
    `> **状态**：${statusLabel} ｜ **茶类**：${categoryLabel} ｜ **标准**：\`${tea.standardCode || "未填"}\`${tea.grade ? `（${tea.grade}）` : ""}`,
    `> **产地与年份**：${tea.brand || "未知品牌"} · ${tea.origin || "未知产区"} · ${tea.harvestYear ?? "年份未知"}`,
  ];

  const craft = tea.craftFeatures?.trim();
  const channel = tea.purchaseChannel?.trim();
  if (craft || channel) {
    const parts: string[] = [];
    if (craft) parts.push(`工艺/季别：${craft}`);
    if (channel) parts.push(`购入渠道：${channel}`);
    lines.push(`> **特色与来源**：${parts.join(" ｜ ")}`);
  }

  lines.push(`> **成本信息**：${costSummary}${remainingPart}`);
  lines.push(
    `> **双轨评分**：国标加权 **${displayGbScore}**（GB/T 23776）｜ 个人喜爱 **${tea.latestPersonalScore !== null ? tea.latestPersonalScore : "待评"}**（口碑：${repurchaseLabel}）`,
  );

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

  // ★ 最佳泡法区块（若已标记）
  if (bestBrewTasting) {
    lines.push("");
    lines.push("## ★ 最佳泡法");
    lines.push("");
    lines.push(`- **器具参数**：${formatBrewParams(bestBrewTasting)}`);
    const brewDetails = formatBrewDetailParts(bestBrewTasting);
    if (brewDetails) {
      lines.push(`- **水质与醒茶**：${brewDetails}`);
    }
    const curveSummary = formatSteepCurveSummary(bestBrewTasting.steepCurve);
    if (curveSummary) {
      lines.push(`- **出汤节奏**：${curveSummary}`);
    }
    if (bestBrewTasting.notes.trim().length > 0) {
      lines.push(`- **参考笔记**：${bestBrewTasting.notes.trim().replace(/\r?\n+/g, " ")}`);
    }
  }

  // 最新国标五因子表格（严格排除日常品饮记录，按 11 类表 4 权数渲染）
  if (latestGbTasting) {
    const { profile, weights } = getProfileWeights(latestGbTasting.gbEvalProfile, tea.category);
    const profileLabel = GB_EVAL_PROFILE_LABELS[profile] ?? profile;
    const sels = latestGbTasting.factorSelections;
    const hasSelectionDetails = hasAnyFactorSelection(sels);

    lines.push("");
    lines.push(`## 最新国标五因子审评（${profileLabel}）`);
    lines.push("");

    const rows: Array<{
      label: string;
      weight: number;
      score: number;
      sel?: GbFactorSelectionDto;
      skipForPowder?: boolean;
    }> = [
      { label: "外形", weight: weights.shape, score: latestGbTasting.scoreShape, sel: sels?.shape },
      { label: "汤色", weight: weights.color, score: latestGbTasting.scoreLiquorColor, sel: sels?.liquorColor },
      { label: "香气", weight: weights.aroma, score: latestGbTasting.scoreAroma, sel: sels?.aroma },
      { label: "滋味", weight: weights.taste, score: latestGbTasting.scoreTaste, sel: sels?.taste },
      {
        label: "叶底",
        weight: weights.leaf,
        score: latestGbTasting.scoreInfusedLeaf,
        sel: sels?.infusedLeaf,
        skipForPowder: weights.leaf === 0,
      },
    ];

    if (hasSelectionDetails) {
      lines.push("| 审评因子 | 权重 | 得分 | 分档与评语 |");
      lines.push("| :--- | :---: | :---: | :--- |");
      for (const row of rows) {
        const scoreCell = row.skipForPowder ? "不参评" : String(row.score);
        const commentCell = row.skipForPowder ? "粉茶叶底不参与审评" : formatFactorSelectionCell(row.sel);
        lines.push(`| ${row.label} | ${row.weight}% | ${scoreCell} | ${commentCell} |`);
      }
    } else {
      lines.push("| 审评因子 | 权重 | 得分 |");
      lines.push("| :--- | :---: | :---: |");
      for (const row of rows) {
        const scoreCell = row.skipForPowder ? "不参评" : String(row.score);
        lines.push(`| ${row.label} | ${row.weight}% | ${scoreCell} |`);
      }
    }
  }

  // 品饮时间线
  if (sortedTastings.length > 0) {
    lines.push("");
    lines.push("## 品饮记录时间线");
    for (const sess of sortedTastings) {
      lines.push("");
      lines.push(...formatTastingEntry(sess, teaRootDir));
    }
  }

  const snapshotB64 = Buffer.from(JSON.stringify(tea), "utf8").toString("base64");
  lines.push("");
  lines.push(`${TEAGO_DATA_PREFIX}${snapshotB64}${TEAGO_DATA_SUFFIX}`);
  lines.push(TEAGO_AUTO_END);
  return lines.join("\n");
}

function hasAnyFactorSelection(sels?: GbFactorSelectionMapDto): boolean {
  if (!sels) return false;
  return [sels.shape, sels.liquorColor, sels.aroma, sels.taste, sels.infusedLeaf].some(
    (s) => Boolean(s && (s.summary?.trim() || s.tier || (s.tags && s.tags.length > 0))),
  );
}

function formatFactorSelectionCell(sel?: GbFactorSelectionDto): string {
  if (!sel) return "—";
  if (sel.summary && sel.summary.trim().length > 0) {
    return sel.summary.trim().replace(/\|/g, "\\|").replace(/\r?\n+/g, " ");
  }
  const parts: string[] = [];
  if (sel.tier) {
    parts.push(`${GB_QUALITY_TIER_LABELS[sel.tier] ?? sel.tier}档`);
  }
  if (sel.tags && sel.tags.length > 0) {
    parts.push(sel.tags.join("、"));
  }
  if (typeof sel.offset === "number" && sel.offset !== 0) {
    parts.push(sel.offset > 0 ? `+${sel.offset}` : String(sel.offset));
  }
  return parts.length > 0 ? parts.join(" · ").replace(/\|/g, "\\|") : "—";
}

function formatBrewParams(sess: TastingSessionSyncDto): string {
  const vesselLabel = BREW_VESSEL_LABELS[sess.vessel] ?? sess.vessel;
  return [
    vesselLabel,
    sess.volumeMl !== null ? `${sess.volumeMl}ml` : null,
    sess.leafGrams !== null ? `${formatNumber(sess.leafGrams)}g` : null,
    sess.waterTempC !== null ? `${sess.waterTempC}℃` : null,
  ]
    .filter((v): v is string => v !== null)
    .join(" · ");
}

function formatBrewDetailParts(sess: TastingSessionSyncDto): string {
  const parts: string[] = [];
  if (sess.waterType && sess.waterType.trim().length > 0) {
    parts.push(`用水 ${sess.waterType.trim()}`);
  }
  if (sess.wakingState && sess.wakingState.trim().length > 0) {
    parts.push(`醒茶/润茶 ${sess.wakingState.trim()}`);
  }
  return parts.join(" ｜ ");
}

function formatSteepCurveSummary(curve?: SteepCurveRecordDto): string {
  if (!curve) return "";
  const parts: string[] = [];
  const pushStage = (label: string, sec?: string, notes?: string) => {
    const s = sec?.trim();
    const n = notes?.trim();
    if (s || n) {
      parts.push(`${label} ${[s, n].filter((x): x is string => Boolean(x)).join(" · ")}`);
    }
  };
  pushStage("前段", curve.earlySeconds, curve.earlyNotes);
  pushStage("中段", curve.midSeconds, curve.midNotes);
  pushStage("尾水", curve.lateSeconds, curve.lateNotes);
  return parts.join(" ｜ ");
}

function formatTastingEntry(sess: TastingSessionSyncDto, teaRootDir: string): string[] {
  const dateLabel = sess.tastedAt.slice(0, 10);
  const mode = resolveEvalMode(sess);
  const modeLabel = EVAL_MODE_LABELS[mode];
  const bestBadge = sess.isBestBrew ? " [★ 最佳泡法]" : "";
  const params = formatBrewParams(sess);

  const tagsText = sess.flavorTags.length > 0
    ? sess.flavorTags.map((t) => `#${t.replace(/\s+/g, "_")}`).join(" ")
    : "无";

  const scoreSegments: string[] = [];
  if (mode === "GB_STANDARD") {
    scoreSegments.push(`国标 \`${sess.gbWeightedScore.toFixed(1)}\``);
  }
  scoreSegments.push(`个人喜爱 \`${sess.personalScore}\``);
  if (sess.repurchaseIntent && sess.repurchaseIntent !== "UNDECIDED") {
    scoreSegments.push(`口碑 \`${REPURCHASE_LABELS[sess.repurchaseIntent] ?? sess.repurchaseIntent}\``);
  }
  scoreSegments.push(`耐泡 \`${ENDURANCE_LABELS[sess.endurance] ?? sess.endurance}\``);
  scoreSegments.push(`回甘 \`${AFTERTASTE_LABELS[sess.aftertaste] ?? sess.aftertaste}\``);
  scoreSegments.push(`咖啡因刺激 \`${CAFFEINE_LABELS[sess.caffeineLevel] ?? sess.caffeineLevel}\``);

  const lines = [
    `### ${dateLabel} · [${modeLabel}]${bestBadge} · ${params}`,
    `- **评分**：${scoreSegments.join(" ｜ ")}`,
    `- **风味**：${tagsText}`,
  ];

  const brewDetails = formatBrewDetailParts(sess);
  if (brewDetails) {
    lines.push(`- **冲泡细节**：${brewDetails}`);
  }
  const curveSummary = formatSteepCurveSummary(sess.steepCurve);
  if (curveSummary) {
    lines.push(`- **出汤变化**：${curveSummary}`);
  }
  if (sess.notes.trim().length > 0) {
    lines.push(`- **笔记**：${sess.notes.trim().replace(/\r?\n+/g, " ")}`);
  }

  const sessionPhotos = [
    { label: "干茶", path: mediaRefToVaultPath(sess.dryPhotoRef, teaRootDir) },
    { label: "汤色", path: mediaRefToVaultPath(sess.liquorPhotoRef, teaRootDir) },
    { label: "叶底", path: mediaRefToVaultPath(sess.leafPhotoRef, teaRootDir) },
  ].filter((p): p is { label: string; path: string } => p.path !== null);

  if (sessionPhotos.length > 0) {
    const embeds = sessionPhotos.map((p) => `![[${p.path}|140]]`).join(" ");
    lines.push(`- **本次留影**：${embeds}`);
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
  const perJin = perGram * 500;
  const perBrew = perGram * 5;
  return `购入 \`¥${formatNumber(price)}\` / \`${formatNumber(weightG)}g\`（\`¥${perGram.toFixed(2)}/g\` · 约 \`¥${perJin.toFixed(0)}/斤\` · 约 \`¥${perBrew.toFixed(2)}/泡\`）`;
}

function formatNumber(n: number): string {
  return Number.isInteger(n) ? String(n) : n.toFixed(2).replace(/\.?0+$/, "");
}

function buildManagedFrontmatterLines(tea: TeaItemSyncDto): string[] {
  const pricePerGram =
    tea.purchasePrice !== null && tea.netWeightG !== null && tea.netWeightG > 0
      ? Number((tea.purchasePrice / tea.netWeightG).toFixed(2))
      : null;
  const normalizedStatus = normalizeTeaStatus(tea.status);
  const normalizedIntent = normalizeRepurchaseIntent(tea.status, tea.repurchaseIntent);
  const hasBestBrew = tea.tastings.some((s) => s.isBestBrew === true);

  const lines: string[] = [
    `tea_id: ${yamlScalar(tea.teaId)}`,
    "type: tea",
    `name: ${yamlScalar(tea.name)}`,
    `category: ${yamlScalar(TEA_CATEGORY_LABELS[tea.category] ?? tea.category)}`,
    `status: ${yamlScalar(tea.isDeleted ? "已归档" : (TEA_STATUS_LABELS[normalizedStatus] ?? normalizedStatus))}`,
    `brand: ${yamlScalar(tea.brand)}`,
    `origin: ${yamlScalar(tea.origin)}`,
    `year: ${tea.harvestYear !== null ? tea.harvestYear : "null"}`,
    `standard: ${yamlScalar(tea.standardCode)}`,
    `grade: ${yamlScalar(tea.grade)}`,
    `channel: ${yamlScalar(tea.purchaseChannel ?? "")}`,
    `craft: ${yamlScalar(tea.craftFeatures ?? "")}`,
    `price: ${tea.purchasePrice !== null ? formatNumber(tea.purchasePrice) : "null"}`,
    `weight_g: ${tea.netWeightG !== null ? formatNumber(tea.netWeightG) : "null"}`,
  ];

  if (tea.remainingWeightG !== null && tea.remainingWeightG !== undefined) {
    lines.push(`remaining_g: ${formatNumber(tea.remainingWeightG)}`);
  }

  lines.push(
    `price_per_gram: ${pricePerGram !== null ? pricePerGram.toFixed(2) : "null"}`,
    `gb_score: ${tea.latestGbScore !== null ? tea.latestGbScore.toFixed(1) : "null"}`,
    `personal_score: ${tea.latestPersonalScore !== null ? tea.latestPersonalScore : "null"}`,
    `repurchase: ${yamlScalar(REPURCHASE_LABELS[normalizedIntent] ?? "未标")}`,
    `best_brew: ${hasBestBrew ? "true" : "false"}`,
  );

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
  const repurchaseLabel = readVal("repurchase") ?? "未标";
  const toNum = (v: string | null): number | null => {
    if (!v || v === "null") return null;
    const n = Number(v);
    return Number.isFinite(n) ? n : null;
  };

  const legacyStatusMap: Record<string, string> = {
    ...Object.fromEntries(Object.entries(TEA_STATUS_LABELS).map(([k, v]) => [v, k])),
    避雷: "FINISHED",
  };
  const legacyRepurchaseMap: Record<string, RepurchaseIntent> = {
    必囤: "MUST_BUY",
    强烈复购: "MUST_BUY",
    口粮: "DAILY",
    无感: "NEUTRAL",
    随缘: "NEUTRAL",
    避坑: "AVOID",
    避雷: "AVOID",
    未标: "UNDECIDED",
    未定: "UNDECIDED",
  };

  const resolvedStatus = (legacyStatusMap[statusLabel] ?? "DRINKING") as TeaItemSyncDto["status"];
  const resolvedIntent =
    statusLabel === "避雷" && !readVal("repurchase")
      ? "AVOID"
      : (legacyRepurchaseMap[repurchaseLabel] ?? "UNDECIDED");

  return {
    teaId,
    name,
    category: reverseLookup(TEA_CATEGORY_LABELS, categoryLabel, "GREEN") as TeaCategory,
    status: normalizeTeaStatus(resolvedStatus),
    brand: readVal("brand") ?? "",
    origin: readVal("origin") ?? "",
    harvestYear: toNum(readVal("year")),
    standardCode: readVal("standard") ?? "",
    grade: readVal("grade") ?? "",
    purchaseChannel: readVal("channel") ?? "",
    craftFeatures: readVal("craft") ?? "",
    purchasePrice: toNum(readVal("price")),
    netWeightG: toNum(readVal("weight_g")),
    remainingWeightG: toNum(readVal("remaining_g")),
    coverDryRef: null,
    coverLiquorRef: null,
    coverLeafRef: null,
    latestGbScore: toNum(readVal("gb_score")),
    latestPersonalScore: toNum(readVal("personal_score")),
    repurchaseIntent: resolvedIntent,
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
