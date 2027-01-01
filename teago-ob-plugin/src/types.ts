/**
 * TeaGo 跨端同步 DTO 与国标枚举定义，严格对齐 docs/contracts/v0.1-sync-contract.md（v1.1）。
 */

/** GB/T 30766-2014 六大基本茶类 + 独立地理标志茶类「普洱茶」（GB/T 22111） */
export type TeaCategory = "GREEN" | "WHITE" | "YELLOW" | "OOLONG" | "BLACK" | "DARK" | "PUERH";

/** 茶柜纯物理生命周期状态（v1.1 精简为 4 档；历史 AVOID 兼容归口为 FINISHED + 避坑口碑） */
export type TeaStatus = "WISHLIST" | "DRINKING" | "AGING" | "FINISHED";

/** 兼容输入端可能携带的历史状态编码 */
export type LegacyTeaStatus = TeaStatus | "AVOID";

/** 冲泡器具类型 */
export type BrewVessel = "EVAL_CUP" | "GAIWAN" | "ZISHA" | "MUG";

/** 耐泡度枚举 */
export type EnduranceLevel = "THREE_PLUS" | "FIVE_PLUS" | "EIGHT_PLUS" | "TEN_PLUS";

/** 回甘生津强度 */
export type AftertasteLevel = "NONE" | "WEAK" | "MEDIUM" | "STRONG";

/** 咖啡因体感刺激度 */
export type CaffeineLevel = "LOW" | "MEDIUM" | "HIGH";

/** 4 档主观口碑 + 未标 */
export type RepurchaseIntent = "MUST_BUY" | "DAILY" | "NEUTRAL" | "AVOID" | "UNDECIDED";

/** 评茶记录模式：日常品饮（轻记，不污染国标分）或国标审评（GB/T 23776-2018） */
export type TastingEvalMode = "DAILY" | "GB_STANDARD";

/** GB/T 23776-2018 表 4 全 11 类茶叶品质审评形态 */
export type GbEvalProfile =
  | "GREEN"
  | "BLACK_CONGOU"
  | "BLACK_BROKEN"
  | "OOLONG"
  | "DARK_LOOSE"
  | "COMPRESSED"
  | "WHITE"
  | "YELLOW"
  | "SCENTED"
  | "TEABAG"
  | "POWDER";

/** GB/T 23776-2018 附录 B 品质分档 */
export type GbQualityTier = "GRADE_A" | "GRADE_B" | "GRADE_C" | "BELOW";

/** 单个国标因子的点选摘要结构 */
export interface GbFactorSelectionDto {
  tier?: GbQualityTier;
  tags?: string[];
  offset?: number;
  summary?: string;
}

/** 国标五因子评审选项记录 */
export interface GbFactorSelectionMapDto {
  shape?: GbFactorSelectionDto;
  liquorColor?: GbFactorSelectionDto;
  aroma?: GbFactorSelectionDto;
  taste?: GbFactorSelectionDto;
  infusedLeaf?: GbFactorSelectionDto;
}

/** 功夫茶前中后段出汤节奏与风味演变 */
export interface SteepCurveRecordDto {
  earlySeconds?: string;
  earlyNotes?: string;
  midSeconds?: string;
  midNotes?: string;
  lateSeconds?: string;
  lateNotes?: string;
}

/** 单次品饮评测同步 DTO */
export interface TastingSessionSyncDto {
  sessionId: string;
  tastedAt: string;
  vessel: BrewVessel;
  leafGrams: number | null;
  waterTempC: number | null;
  volumeMl: number | null;
  scoreShape: number;
  scoreLiquorColor: number;
  scoreAroma: number;
  scoreTaste: number;
  scoreInfusedLeaf: number;
  gbWeightedScore: number;
  personalScore: number;
  endurance: EnduranceLevel;
  aftertaste: AftertasteLevel;
  caffeineLevel: CaffeineLevel;
  repurchaseIntent: RepurchaseIntent;
  flavorTags: string[];
  notes: string;
  dryPhotoRef: string | null;
  liquorPhotoRef: string | null;
  leafPhotoRef: string | null;
  updatedAt: string;
  gbEvalProfile?: GbEvalProfile | null;
  factorSelections?: GbFactorSelectionMapDto;
  evalMode?: TastingEvalMode;
  waterType?: string;
  wakingState?: string;
  steepCurve?: SteepCurveRecordDto;
  isBestBrew?: boolean;
}

/** 茶品主卡同步 DTO */
export interface TeaItemSyncDto {
  teaId: string;
  name: string;
  category: TeaCategory;
  status: LegacyTeaStatus;
  brand: string;
  origin: string;
  harvestYear: number | null;
  standardCode: string;
  grade: string;
  purchasePrice: number | null;
  netWeightG: number | null;
  remainingWeightG?: number | null;
  coverDryRef: string | null;
  coverLiquorRef: string | null;
  coverLeafRef: string | null;
  packagingPhotoRefs?: string[];
  ingredients?: string;
  productionLicense?: string;
  manufacturer?: string;
  manufacturerAddress?: string;
  rawMaterialDate?: string;
  productionDate?: string;
  shelfLife?: string;
  storageCondition?: string;
  codexEntryId?: string;
  codexEntryName?: string;
  purchaseChannel?: string;
  craftFeatures?: string;
  latestGbScore: number | null;
  latestPersonalScore: number | null;
  repurchaseIntent: RepurchaseIntent;
  flavorTags: string[];
  createdAt: string;
  updatedAt: string;
  isDeleted: boolean;
  tastings: TastingSessionSyncDto[];
}

/** App -> Obsidian 推送配对二维码载荷 */
export interface PushSessionQrPayload {
  type: "teago-push-session";
  version: 1;
  sessionId: string;
  token: string;
  candidateBaseUrls: string[];
  expiresAt: string;
}

/** Obsidian -> App 恢复备份二维码载荷 */
export interface RestoreBundleQrPayload {
  type: "teago-restore-bundle";
  version: 1;
  bundleId: string;
  token: string;
  candidateBaseUrls: string[];
  expiresAt: string;
}

/** 同步状态枚举 */
export type SyncProgressStatus =
  | "WAITING_SCAN"
  | "CONNECTED"
  | "UPLOADING"
  | "COMMITTING"
  | "COMPLETED"
  | "FAILED"
  | "EXPIRED";

/** 握手请求体 */
export interface HandshakeRequest {
  deviceName: string;
  appVersion: string;
  teaCount: number;
  sessionCount: number;
  mediaCount: number;
}

/** 媒体去重检查请求体与响应 */
export interface MediaCheckRequest {
  sha256List: string[];
}

export interface MediaCheckResponse {
  existing: string[];
  missing: string[];
}

/** 进度上报请求体 */
export interface SyncProgressDto {
  status: Exclude<SyncProgressStatus, "WAITING_SCAN" | "EXPIRED">;
  progressPercent: number;
  stageMessage: string;
  uploadedMediaCount: number;
  totalMediaCount: number;
}

/** 提交请求体与响应 */
export interface CommitRequest {
  teas: TeaItemSyncDto[];
}

export interface CommitResponse {
  committed: boolean;
  createdNotes: number;
  updatedNotes: number;
  skippedDeleted: number;
  syncedTastingCount: number;
}

/** 恢复清单预览项与清单响应 */
export interface RestoreTeaPreviewDto {
  teaId: string;
  name: string;
  category: TeaCategory;
  status: TeaStatus;
}

export interface RestoreManifestDto {
  bundleId: string;
  vaultName: string;
  createdAt: string;
  teaCount: number;
  tastingCount: number;
  mediaCount: number;
  teaPreviews: RestoreTeaPreviewDto[];
}

/** 恢复全量载荷 */
export interface RestorePayloadDto {
  teas: TeaItemSyncDto[];
  mediaRefs: string[];
}

export const TEA_CATEGORY_LABELS: Record<TeaCategory, string> = {
  GREEN: "绿茶",
  WHITE: "白茶",
  YELLOW: "黄茶",
  OOLONG: "乌龙茶",
  BLACK: "红茶",
  DARK: "黑茶",
  PUERH: "普洱茶",
};

export const TEA_STATUS_LABELS: Record<TeaStatus, string> = {
  WISHLIST: "种草",
  DRINKING: "在喝",
  AGING: "存茶",
  FINISHED: "已喝完",
};

export const BREW_VESSEL_LABELS: Record<BrewVessel, string> = {
  EVAL_CUP: "审评杯",
  GAIWAN: "盖碗",
  ZISHA: "紫砂壶",
  MUG: "大杯",
};

export const ENDURANCE_LABELS: Record<EnduranceLevel, string> = {
  THREE_PLUS: "3泡+",
  FIVE_PLUS: "5泡+",
  EIGHT_PLUS: "8泡+",
  TEN_PLUS: "10泡+",
};

export const AFTERTASTE_LABELS: Record<AftertasteLevel, string> = {
  NONE: "无",
  WEAK: "弱",
  MEDIUM: "中",
  STRONG: "强",
};

export const CAFFEINE_LABELS: Record<CaffeineLevel, string> = {
  LOW: "低",
  MEDIUM: "中",
  HIGH: "高",
};

export const REPURCHASE_LABELS: Record<RepurchaseIntent, string> = {
  MUST_BUY: "必囤",
  DAILY: "口粮",
  NEUTRAL: "无感",
  AVOID: "避坑",
  UNDECIDED: "未标",
};

export const EVAL_MODE_LABELS: Record<TastingEvalMode, string> = {
  DAILY: "日常品饮",
  GB_STANDARD: "国标审评",
};

export const GB_EVAL_PROFILE_LABELS: Record<GbEvalProfile, string> = {
  GREEN: "绿茶",
  BLACK_CONGOU: "工夫/小种红茶",
  BLACK_BROKEN: "红碎茶",
  OOLONG: "乌龙茶",
  DARK_LOOSE: "黑茶(散茶)",
  COMPRESSED: "紧压茶",
  WHITE: "白茶",
  YELLOW: "黄茶",
  SCENTED: "花茶",
  TEABAG: "袋泡茶",
  POWDER: "粉茶",
};

export const GB_QUALITY_TIER_LABELS: Record<GbQualityTier, string> = {
  GRADE_A: "甲",
  GRADE_B: "乙",
  GRADE_C: "丙",
  BELOW: "欠佳",
};

/** 兼容归一化茶柜状态（历史 AVOID 统一迁移为 FINISHED） */
export function normalizeTeaStatus(rawStatus: string | null | undefined): TeaStatus {
  switch (rawStatus) {
    case "WISHLIST":
    case "DRINKING":
    case "AGING":
    case "FINISHED":
      return rawStatus;
    case "AVOID":
      return "FINISHED";
    default:
      return "DRINKING";
  }
}

/** 兼容归一化主观口碑（历史 AVOID 状态且未标口碑时自动归口为 AVOID） */
export function normalizeRepurchaseIntent(
  rawStatus: string | null | undefined,
  rawIntent: string | null | undefined,
): RepurchaseIntent {
  if (
    rawIntent === "MUST_BUY" ||
    rawIntent === "DAILY" ||
    rawIntent === "NEUTRAL" ||
    rawIntent === "AVOID" ||
    rawIntent === "UNDECIDED"
  ) {
    if (rawStatus === "AVOID" && rawIntent === "UNDECIDED") {
      return "AVOID";
    }
    return rawIntent;
  }
  return rawStatus === "AVOID" ? "AVOID" : "UNDECIDED";
}
