import { describe, expect, it } from "vitest";
import {
  TEAGO_AUTO_END,
  TEAGO_AUTO_START,
  collectMediaHashes,
  extractSnapshotFromContent,
  extractTeaIdFromContent,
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
  purchasePrice: 165,
  netWeightG: 100,
  remainingWeightG: 35,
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
    },
  ],
};

describe("ZonedTeaNoteRenderer", () => {
  it("creates a full note with frontmatter, AUTO block, and lossless snapshot", () => {
    const md = renderTeaNote(sampleTea, "28-Tea");
    expect(extractTeaIdFromContent(md)).toBe(sampleTea.teaId);
    expect(md).toContain(TEAGO_AUTO_START);
    expect(md).toContain(TEAGO_AUTO_END);
    expect(md).toContain("![[28-Tea/assets/" + "a".repeat(64) + ".webp\\|220]]");
    expect(md).toContain("| 香气 | 30% | 91 |");
    expect(md).toContain("## 个人随笔与外部评测");

    const restored = extractSnapshotFromContent(md);
    expect(restored).not.toBeNull();
    expect(restored?.teaId).toBe(sampleTea.teaId);
    expect(restored?.tastings).toHaveLength(1);
    expect(restored?.tastings[0].gbWeightedScore).toBe(89.5);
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
      remainingWeightG: 28,
      updatedAt: "2026-12-29T10:00:00Z",
    };

    const nextMd = renderTeaNote(updatedTea, "28-Tea", userEdited);
    expect(nextMd).toContain("personal_score: 95");
    expect(nextMd).toContain("remaining_g: 28");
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
