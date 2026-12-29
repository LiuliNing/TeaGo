/**
 * TeaGo 跨端同步 DTO 与国标枚举定义，严格对齐 docs/contracts/v0.1-sync-contract.md。
 */

/** GB/T 30766-2014 六大基本茶类枚举 */
export type TeaCategory = "GREEN" | "WHITE" | "YELLOW" | "OOLONG" | "BLACK" | "DARK";

/** 茶柜生命周期状态 */
export type TeaStatus = "WISHLIST" | "DRINKING" | "AGING" | "FINISHED" | "AVOID";

/** 冲泡器具类型 */
export type BrewVessel = "EVAL_CUP" | "GAIWAN" | "ZISHA" | "MUG";

/** 耐泡度枚举 */
export type EnduranceLevel = "FIVE_PLUS" | "EIGHT_PLUS" | "TEN_PLUS";

/** 回甘生津强度 */
export type AftertasteLevel = "WEAK" | "MEDIUM" | "STRONG";

/** 咖啡因体感刺激度 */
export type CaffeineLevel = "LOW" | "MEDIUM" | "HIGH";

/** 复购意愿 */
export type RepurchaseIntent = "MUST_BUY" | "NEUTRAL" | "AVOID" | "UNDECIDED";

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
  repurchaseIntent: Exclude<RepurchaseIntent, "UNDECIDED">;
  flavorTags: string[];
  notes: string;
  dryPhotoRef: string | null;
  liquorPhotoRef: string | null;
  leafPhotoRef: string | null;
  updatedAt: string;
}

/** 茶品主卡同步 DTO */
export interface TeaItemSyncDto {
  teaId: string;
  name: string;
  category: TeaCategory;
  status: TeaStatus;
  brand: string;
  origin: string;
  harvestYear: number | null;
  standardCode: string;
  grade: string;
  purchasePrice: number | null;
  netWeightG: number | null;
  remainingWeightG: number | null;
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
};

export const TEA_STATUS_LABELS: Record<TeaStatus, string> = {
  WISHLIST: "种草",
  DRINKING: "在喝",
  AGING: "存茶",
  FINISHED: "已喝完",
  AVOID: "避雷",
};

export const BREW_VESSEL_LABELS: Record<BrewVessel, string> = {
  EVAL_CUP: "审评杯",
  GAIWAN: "盖碗",
  ZISHA: "紫砂壶",
  MUG: "大杯",
};

export const ENDURANCE_LABELS: Record<EnduranceLevel, string> = {
  FIVE_PLUS: "5泡+",
  EIGHT_PLUS: "8泡+",
  TEN_PLUS: "10泡+",
};

export const AFTERTASTE_LABELS: Record<AftertasteLevel, string> = {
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
  MUST_BUY: "强烈复购",
  NEUTRAL: "随缘",
  AVOID: "避雷",
  UNDECIDED: "未定",
};
