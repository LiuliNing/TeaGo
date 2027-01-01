import { describe, expect, it } from "vitest";
import {
  TEAGO_AUTO_END,
  TEAGO_AUTO_START,
  collectMediaHashes,
  extractSnapshotFromContent,
  extractTeaIdFromContent,
  getProfileWeights,
  renderTeaNote,
} from "../src/markdown/ZonedTeaNoteRenderer";
import type { TeaItemSyncDto } from "../src/types";

const sampleTea: TeaItemSyncDto = {
  teaId: "tea_1798438800000_a3f9",
  name: "武夷山正岩老枞水仙",
  category: "OOLONG",
  status: "DRINKING",
  brand: "海堤",
  origin: "武夷山",
  harvestYear: 2025,
  standardCode: "GB/T 18745-2006",
  grade: "一级",
  purchaseChannel: "线上官旗",
  craftFeatures: "春茶 足火",
  purchasePrice: 165,
  netWeightG: 100,
  remainingWeightG: null,
  coverDryRef: "media:" + "a".repeat(64),
  coverLiquorRef: "media:" + "b".repeat(64),
  coverLeafRef: null,
  latestGbScore: 89.5,
  latestPersonalScore: 92,
  repurchaseIntent: "MUST_BUY",
  flavorTags: ["兰花香", "焙火香", "岩韵"],
  createdAt: "2026-12-28T06:00:00Z",
  updatedAt: "2026-12-28T14:20:00Z",
  isDeleted: false,
  tastings: [
    {
      sessionId: "sess_1798439000000_11aa",
      tastedAt: "2026-12-28T14:15:00+08:00",
      vessel: "GAIWAN",
      leafGrams: 7,
      waterTempC: 100,
      volumeMl: 110,
      scoreShape: 88,
      scoreLiquorColor: 90,
      scoreAroma: 91,
      scoreTaste: 90,
      scoreInfusedLeaf: 86,
      gbWeightedScore: 89.5,
      personalScore: 92,
      endurance: "EIGHT_PLUS",
      aftertaste: "STRONG",
      caffeineLevel: "LOW",
      repurchaseIntent: "MUST_BUY",
      flavorTags: ["兰花香", "焙火香", "岩韵"],
      notes: "前三泡兰花香显，四泡后木质枞味出。",
      dryPhotoRef: "media:" + "a".repeat(64),
      liquorPhotoRef: "media:" + "b".repeat(64),
      leafPhotoRef: null,
      updatedAt: "2026-12-28T14:20:00Z",
      evalMode: "GB_STANDARD",
      gbEvalProfile: "OOLONG",
      factorSelections: {
        aroma: {
          tier: "GRADE_A",
          tags: ["兰花/果香高扬"],
          summary: "甲 · 品种花果香·浓郁优雅（兰花/果香高扬）",
        },
      },
      waterType: "山泉水",
      wakingState: "温润泡1次",
      steepCurve: {
        earlySeconds: "5s/8s",
        earlyNotes: "兰花高扬",
        midSeconds: "12s/15s",
        midNotes: "汤感醇厚",
      },
      isBestBrew: true,
    },
  ],
};

describe("ZonedTeaNoteRenderer", () => {
  it("renders v1.1 frontmatter, 11-profile weights, best brew section, and lossless snapshot", () => {
    const md = renderTeaNote(sampleTea, "28-Tea");
    expect(extractTeaIdFromContent(md)).toBe(sampleTea.teaId);
    expect(md).toContain(TEAGO_AUTO_START);
    expect(md).toContain(TEAGO_AUTO_END);
    expect(md).toContain("channel: 线上官旗");
    expect(md).toContain("craft: 春茶 足火");
    expect(md).toContain("best_brew: true");
    expect(md).toContain("repurchase: 必囤");
    expect(md).not.toContain("remaining_g:");
    expect(md).toContain("![[28-Tea/assets/" + "a".repeat(64) + ".webp\\|220]]");
    expect(md).toContain("## ★ 最佳泡法");
    expect(md).toContain("用水 山泉水 ｜ 醒茶/润茶 温润泡1次");
    expect(md).toContain("前段 5s/8s · 兰花高扬 ｜ 中段 12s/15s · 汤感醇厚");
    expect(md).toContain("## 最新国标五因子审评（乌龙茶）");
    expect(md).toContain("| 汤色 | 5% | 90 |");
    expect(md).toContain("| 滋味 | 35% | 90 |");
    expect(md).toContain("甲 · 品种花果香·浓郁优雅（兰花/果香高扬）");
    expect(md).toContain("### 2026-12-28 · [国标审评] [★ 最佳泡法]");
    expect(md).toContain("## 个人随笔与外部评测");

    const restored = extractSnapshotFromContent(md);
    expect(restored).not.toBeNull();
    expect(restored?.teaId).toBe(sampleTea.teaId);
    expect(restored?.tastings).toHaveLength(1);
    expect(restored?.tastings[0].gbWeightedScore).toBe(89.5);
    expect(restored?.tastings[0].isBestBrew).toBe(true);
  });

  it("isolates DAILY tasting mode without polluting GB score or rendering GB factor table", () => {
    const dailySha = "e".repeat(64);
    const puerhDailyTea: TeaItemSyncDto = {
      teaId: "tea_puerh_daily_1",
      name: "冰岛五寨古树生普",
      category: "PUERH",
      status: "AGING",
      brand: "滇南小作坊",
      origin: "临沧勐库",
      harvestYear: 2024,
      standardCode: "GB/T 22111-2008",
      grade: "",
      purchasePrice: 480,
      netWeightG: 357,
      remainingWeightG: null,
      coverDryRef: null,
      coverLiquorRef: null,
      coverLeafRef: null,
      latestGbScore: null,
      latestPersonalScore: 90,
      repurchaseIntent: "DAILY",
      flavorTags: ["冰糖甜", "山野气韵"],
      createdAt: "2027-01-01T00:00:00Z",
      updatedAt: "2027-01-01T01:00:00Z",
      isDeleted: false,
      tastings: [
        {
          sessionId: "sess_daily_1",
          tastedAt: "2027-01-01T12:00:00+08:00",
          vessel: "GAIWAN",
          leafGrams: 8,
          waterTempC: 98,
          volumeMl: 120,
          scoreShape: 85,
          scoreLiquorColor: 85,
          scoreAroma: 85,
          scoreTaste: 85,
          scoreInfusedLeaf: 85,
          gbWeightedScore: 85,
          personalScore: 90,
          endurance: "THREE_PLUS",
          aftertaste: "NONE",
          caffeineLevel: "MEDIUM",
          repurchaseIntent: "UNDECIDED",
          flavorTags: ["冰糖甜"],
          notes: "日常顺饮。",
          dryPhotoRef: null,
          liquorPhotoRef: `media:${dailySha}`,
          leafPhotoRef: null,
          updatedAt: "2027-01-01T12:00:00Z",
          evalMode: "DAILY",
        },
      ],
    };

    const md = renderTeaNote(puerhDailyTea, "28-Tea");
    expect(md).toContain("category: 普洱茶");
    expect(md).toContain("status: 存茶");
    expect(md).toContain("repurchase: 口粮");
    expect(md).toContain("gb_score: null");
    expect(md).toContain("国标加权 **待审评**");
    expect(md).not.toContain("## 最新国标五因子审评");
    expect(md).toContain("### 2027-01-01 · [日常品饮]");
    expect(md).not.toContain("国标 `85.0`");
    expect(md).toContain("耐泡 `3泡+`");
    expect(md).toContain("回甘 `无`");
    expect(md).toContain(`![[28-Tea/assets/${dailySha}.webp|140]]`);
  });

  it("supports all 11 GB/T 23776-2018 profiles including COMPRESSED and POWDER", () => {
    expect(getProfileWeights("COMPRESSED", "PUERH").weights).toEqual({
      shape: 20,
      color: 10,
      aroma: 30,
      taste: 35,
      leaf: 5,
    });
    expect(getProfileWeights("POWDER", "GREEN").weights).toEqual({
      shape: 10,
      color: 20,
      aroma: 35,
      taste: 35,
      leaf: 0,
    });

    const powderTea: TeaItemSyncDto = {
      ...sampleTea,
      teaId: "tea_powder_1",
      name: "宇治风味抹茶粉",
      category: "GREEN",
      tastings: [
        {
          ...sampleTea.tastings[0],
          gbEvalProfile: "POWDER",
          factorSelections: {
            taste: { tier: "GRADE_A", summary: "甲 · 鲜醇回甘" },
          },
          isBestBrew: false,
        },
      ],
    };
    const md = renderTeaNote(powderTea, "28-Tea");
    expect(md).toContain("## 最新国标五因子审评（粉茶）");
    expect(md).toContain("| 叶底 | 0% | 不参评 | 粉茶叶底不参与审评 |");
  });

  it("normalizes legacy AVOID status into FINISHED with AVOID intent", () => {
    const legacyTea: TeaItemSyncDto = {
      ...sampleTea,
      teaId: "tea_legacy_avoid",
      status: "AVOID",
      repurchaseIntent: "UNDECIDED",
      tastings: [],
    };
    const md = renderTeaNote(legacyTea, "28-Tea");
    expect(md).toContain("status: 已喝完");
    expect(md).toContain("repurchase: 避坑");
    const restored = extractSnapshotFromContent(md);
    expect(restored?.status).toBe("FINISHED");
    expect(restored?.repurchaseIntent).toBe("AVOID");
  });

  it("preserves user custom frontmatter, free-writing notes, and wikilinks on update", () => {
    const initial = renderTeaNote(sampleTea, "28-Tea");
    const userEdited = initial
      .replace(
        "updated_at: \"2026-12-28T14:20:00Z\"\n---",
        "updated_at: \"2026-12-28T14:20:00Z\"\naliases:\n  - 老枞水仙\ncssclasses:\n  - tea-card\n---",
      )
      .replace(
        "<!-- 此标题及以下区域归用户自由编辑，TeaGo 同步时绝不修改 -->",
        "下午配 [[25-Health/睡眠记录]] 喝了两道，晚上不失眠。\n外部评测参考：[茶语网](https://example.com)",
      );

    const updatedTea: TeaItemSyncDto = {
      ...sampleTea,
      latestPersonalScore: 95,
      updatedAt: "2026-12-29T10:00:00Z",
    };

    const nextMd = renderTeaNote(updatedTea, "28-Tea", userEdited);
    expect(nextMd).toContain("personal_score: 95");
    expect(nextMd).toContain("aliases:\n  - 老枞水仙");
    expect(nextMd).toContain("cssclasses:\n  - tea-card");
    expect(nextMd).toContain("下午配 [[25-Health/睡眠记录]] 喝了两道，晚上不失眠。");
    expect(nextMd).toContain("外部评测参考：[茶语网](https://example.com)");
  });

  it("renders packaging photos and detailed label fields while collecting packaging hashes", () => {
    const pkgFront = "c".repeat(64);
    const pkgBack = "d".repeat(64);
    const richTea: TeaItemSyncDto = {
      ...sampleTea,
      packagingPhotoRefs: [`media:${pkgFront}`, `media:${pkgBack}`],
      ingredients: "云南大叶种晒青毛茶",
      productionLicense: "SC11453092500033",
      manufacturer: "双江鼎亿茶业有限公司",
      manufacturerAddress: "云南省临沧市双江县勐库镇城子办事处1-3幢",
      rawMaterialDate: "2018年9月18日",
      productionDate: "2022年9月24日",
      shelfLife: "在符合贮存条件下，适宜长期保存。",
      storageCondition: "清洁、通风、避光、干燥、无异味",
      codexEntryId: "codex_part0243",
      codexEntryName: "班章茶",
    };

    const hashes = collectMediaHashes([richTea]);
    expect(hashes).toContain(pkgFront);
    expect(hashes).toContain(pkgBack);

    const md = renderTeaNote(richTea, "28-Tea");
    expect(md).toContain(`![[28-Tea/assets/${pkgFront}.webp\\|220]]`);
    expect(md).toContain(`![[28-Tea/assets/${pkgBack}.webp\\|220]]`);
    expect(md).toContain("## 包装标签信息");
    expect(md).toContain("| 配料 | 云南大叶种晒青毛茶 |");
    expect(md).toContain("| 食品生产许可证号 | SC11453092500033 |");
    expect(md).toContain("[[28-Tea/codex/班章茶|班章茶]]");

    const restored = extractSnapshotFromContent(md);
    expect(restored?.packagingPhotoRefs).toEqual([`media:${pkgFront}`, `media:${pkgBack}`]);
    expect(restored?.manufacturer).toBe("双江鼎亿茶业有限公司");
    expect(restored?.rawMaterialDate).toBe("2018年9月18日");
    expect(restored?.codexEntryId).toBe("codex_part0243");
    expect(restored?.codexEntryName).toBe("班章茶");

    const nestedMd = renderTeaNote(
      richTea,
      "28-Tea",
      undefined,
      "28-Tea/codex/02-中国茶图鉴/07-普洱茶/班章茶",
    );
    expect(nestedMd).toContain("[[28-Tea/codex/02-中国茶图鉴/07-普洱茶/班章茶|班章茶]]");
  });
});
