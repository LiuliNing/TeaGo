import crypto from "node:crypto";
import type { IncomingMessage, ServerResponse } from "node:http";
import { Readable } from "node:stream";
import type { App } from "obsidian";
import { describe, expect, it } from "vitest";
import {
  buildStandardsNoteContent,
  buildTeaCabinetBaseContent,
  upgradeTeaBaseTemplates,
} from "../src/markdown/BasesTemplateGenerator";
import { selectCandidateLanUrls } from "../src/server/LanAddressDetector";
import { LanSyncServer, type SyncStoragePort } from "../src/server/LanSyncServer";
import { normalizeTeaStatus, type CommitResponse, type TeaItemSyncDto } from "../src/types";

class InMemoryStorage implements SyncStoragePort {
  vaultName = "TestVault";
  media = new Map<string, Buffer>();
  teas = new Map<string, TeaItemSyncDto>();

  hasMedia(sha256: string): boolean {
    return this.media.has(sha256);
  }

  async writeMedia(sha256: string, bytes: Buffer): Promise<void> {
    this.media.set(sha256, bytes);
  }

  async readMedia(sha256: string): Promise<Buffer | null> {
    return this.media.get(sha256) ?? null;
  }

  async upsertTeas(items: TeaItemSyncDto[]): Promise<CommitResponse> {
    let createdNotes = 0;
    let updatedNotes = 0;
    let syncedTastingCount = 0;
    for (const item of items) {
      if (this.teas.has(item.teaId)) updatedNotes++;
      else createdNotes++;
      this.teas.set(item.teaId, item);
      syncedTastingCount += item.tastings.length;
    }
    return {
      committed: true,
      createdNotes,
      updatedNotes,
      skippedDeleted: 0,
      syncedTastingCount,
    };
  }

  async buildRestoreBundle(bundleId: string) {
    const teas = Array.from(this.teas.values());
    const mediaRefs = Array.from(this.media.keys()).map((s) => `media:${s}`);
    return {
      manifest: {
        bundleId,
        vaultName: this.vaultName,
        createdAt: new Date().toISOString(),
        teaCount: teas.length,
        tastingCount: teas.reduce((acc, t) => acc + t.tastings.length, 0),
        mediaCount: mediaRefs.length,
        teaPreviews: teas.map((t) => ({
          teaId: t.teaId,
          name: t.name,
          category: t.category,
          status: normalizeTeaStatus(t.status),
        })),
      },
      payload: { teas, mediaRefs },
    };
  }
}

async function invokeServer(
  server: LanSyncServer,
  method: string,
  url: string,
  headers: Record<string, string> = {},
  body?: Buffer | string,
): Promise<{ status: number; body: Buffer }> {
  const req = new Readable({
    read() {
      if (body !== undefined) {
        this.push(typeof body === "string" ? Buffer.from(body, "utf8") : body);
      }
      this.push(null);
    },
  }) as unknown as IncomingMessage;
  req.method = method;
  req.url = url;
  req.headers = Object.fromEntries(Object.entries(headers).map(([k, v]) => [k.toLowerCase(), v]));

  let statusCode = 200;
  const chunks: Buffer[] = [];
  const res = {
    writeHead(status: number) {
      statusCode = status;
      return this;
    },
    end(chunk?: Buffer | string) {
      if (chunk !== undefined) {
        chunks.push(typeof chunk === "string" ? Buffer.from(chunk, "utf8") : chunk);
      }
    },
  } as unknown as ServerResponse;

  await server.handleRequest(req, res);
  return { status: statusCode, body: Buffer.concat(chunks) };
}

describe("LanSyncServer", () => {
  it("handles push sync, SHA-256 verification, and restore bundle with progress callbacks", async () => {
    const storage = new InMemoryStorage();
    const states: string[] = [];
    const server = new LanSyncServer(storage, (s) => {
      states.push(`${s.status}:${s.progressPercent}`);
    });

    // 1. Ping without token
    const pingRes = await invokeServer(server, "GET", "/api/v1/sync/ping");
    expect(pingRes.status).toBe(200);
    const pingJson = JSON.parse(pingRes.body.toString("utf8")) as {
      ok: boolean;
      service: string;
      protocolVersion: string;
      pluginVersion: string;
    };
    expect(pingJson.ok).toBe(true);
    expect(pingJson.service).toBe("teago-ob-plugin");
    expect(pingJson.protocolVersion).toBe("1.1");
    expect(pingJson.pluginVersion).toBe("1.1.0");

    // 2. Push session & token guard
    const pushQr = server.createPushSession(10, true);
    const unauthRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/sessions/${pushQr.sessionId}/handshake`,
      { "Content-Type": "application/json" },
      "{}",
    );
    expect(unauthRes.status).toBe(401);

    // 3. Handshake
    const headers = { "X-Sync-Token": pushQr.token, "Content-Type": "application/json" };
    const hsRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/sessions/${pushQr.sessionId}/handshake`,
      headers,
      JSON.stringify({
        deviceName: "Redmi K60",
        appVersion: "1.3.3",
        teaCount: 1,
        sessionCount: 0,
        mediaCount: 1,
      }),
    );
    expect(hsRes.status).toBe(200);

    // 4. Media check & upload
    const imgBytes = Buffer.from("fake-webp-bytes");
    const sha = crypto.createHash("sha256").update(imgBytes).digest("hex");
    const checkRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/sessions/${pushQr.sessionId}/media/check`,
      headers,
      JSON.stringify({ sha256List: [sha] }),
    );
    expect(JSON.parse(checkRes.body.toString("utf8"))).toEqual({ existing: [], missing: [sha] });

    const badPut = await invokeServer(
      server,
      "PUT",
      `/api/v1/sync/sessions/${pushQr.sessionId}/media/${sha}`,
      { "X-Sync-Token": pushQr.token, "Content-Type": "image/webp" },
      Buffer.from("tampered"),
    );
    expect(badPut.status).toBe(400);

    const goodPut = await invokeServer(
      server,
      "PUT",
      `/api/v1/sync/sessions/${pushQr.sessionId}/media/${sha}`,
      { "X-Sync-Token": pushQr.token, "Content-Type": "image/webp" },
      imgBytes,
    );
    expect(goodPut.status).toBe(200);

    // 5. Commit tea (PUERH + DAILY)
    const commitRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/sessions/${pushQr.sessionId}/commit`,
      headers,
      JSON.stringify({
        teas: [
          {
            teaId: "tea_1_abcd",
            name: "冰岛古树生普",
            category: "PUERH",
            status: "DRINKING",
            brand: "示例茶厂",
            origin: "云南临沧",
            harvestYear: 2025,
            standardCode: "GB/T 22111-2008",
            grade: "一级",
            purchasePrice: 320,
            netWeightG: 357,
            remainingWeightG: null,
            coverDryRef: `media:${sha}`,
            coverLiquorRef: null,
            coverLeafRef: null,
            latestGbScore: null,
            latestPersonalScore: 92,
            repurchaseIntent: "DAILY",
            flavorTags: ["冰糖甜"],
            createdAt: "2026-12-28T00:00:00Z",
            updatedAt: "2026-12-28T00:00:00Z",
            isDeleted: false,
            tastings: [],
          },
        ],
      }),
    );
    expect(commitRes.status).toBe(200);
    expect(JSON.parse(commitRes.body.toString("utf8"))).toEqual({
      committed: true,
      createdNotes: 1,
      updatedNotes: 0,
      skippedDeleted: 0,
      syncedTastingCount: 0,
    });

    // 6. Restore bundle, media GET auto-progress, and explicit progress endpoint
    const { qrPayload } = await server.createRestoreBundle(10, true);
    const manRes = await invokeServer(
      server,
      "GET",
      `/api/v1/sync/restore-bundles/${qrPayload.bundleId}/manifest`,
      { "X-Sync-Token": qrPayload.token },
    );
    expect(manRes.status).toBe(200);
    const manJson = JSON.parse(manRes.body.toString("utf8")) as { teaCount: number; mediaCount: number };
    expect(manJson.teaCount).toBe(1);
    expect(manJson.mediaCount).toBe(1);

    const mediaRes = await invokeServer(server, "GET", `/api/v1/media/${sha}`, {
      "X-Sync-Token": qrPayload.token,
    });
    expect(mediaRes.status).toBe(200);
    expect(mediaRes.body).toEqual(imgBytes);
    expect(server.currentState.progressPercent).toBe(88);
    expect(server.currentState.uploadedMediaCount).toBe(1);

    const progRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/restore-bundles/${qrPayload.bundleId}/progress`,
      { "X-Sync-Token": qrPayload.token, "Content-Type": "application/json" },
      JSON.stringify({
        status: "COMPLETED",
        progressPercent: 100,
        stageMessage: "已恢复 1 款茶卡到本地",
        uploadedMediaCount: 1,
        totalMediaCount: 1,
      }),
    );
    expect(progRes.status).toBe(200);
    expect(server.currentState.status).toBe("COMPLETED");
    expect(server.currentState.progressPercent).toBe(100);
    expect(states).toContain("COMPLETED:100");
  });
});

describe("LanAddressDetector", () => {
  it("filters fake-ip 198.18.x.x / link-local and prioritizes physical LAN over proxy/VPN interfaces", () => {
    const urls = selectCandidateLanUrls(
      {
        "Clash": [
          { family: "IPv4", address: "198.18.0.1", internal: false },
          { family: "IPv4", address: "172.20.10.5", internal: false },
        ],
        "Tailscale": [{ family: "IPv4", address: "100.64.1.2", internal: false }],
        "vEthernet (WSL)": [{ family: "IPv4", address: "172.25.112.1", internal: false }],
        "以太网": [{ family: "IPv4", address: "169.254.12.3", internal: false }],
        "WLAN": [{ family: "IPv4", address: "192.168.1.96", internal: false }],
        "VPN-Internal": [{ family: "IPv4", address: "10.0.0.8", internal: false }],
        "Loopback": [{ family: "IPv4", address: "127.0.0.1", internal: true }],
      },
      18765,
    );

    expect(urls).toEqual([
      "http://192.168.1.96:18765",
      "http://10.0.0.8:18765",
      "http://172.20.10.5:18765",
      "http://172.25.112.1:18765",
    ]);
  });
});

describe("BasesTemplateGenerator", () => {
  it("generates v1.1 base views & standards and backs up old templates on manual upgrade", async () => {
    const files = new Map<string, string>();
    const folders = new Set<string>();
    const fakeApp = {
      vault: {
        getAbstractFileByPath: (p: string) => {
          if (folders.has(p)) return { path: p, children: [] };
          if (files.has(p)) return { path: p };
          return null;
        },
        createFolder: async (p: string) => {
          folders.add(p);
        },
        read: async (file: { path: string }) => files.get(file.path) ?? "",
        create: async (p: string, content: string) => {
          files.set(p, content);
          return { path: p };
        },
        modify: async (file: { path: string }, content: string) => {
          files.set(file.path, content);
        },
      },
    } as unknown as App;

    // Seed old files
    folders.add("28-Tea");
    folders.add("28-Tea/teas");
    folders.add("28-Tea/assets");
    folders.add("28-Tea/standards");
    files.set("28-Tea/Tea-Cabinet.base", "old-base-content");
    files.set("28-Tea/standards/GB-T-茶叶国标速查.md", "old-standards-content");

    const res = await upgradeTeaBaseTemplates(fakeApp, "28-Tea", new Date(2027, 0, 1, 12, 30, 0));
    expect(res.updatedFiles).toEqual([
      "28-Tea/Tea-Cabinet.base",
      "28-Tea/standards/GB-T-茶叶国标速查.md",
    ]);
    expect(res.backupFiles).toEqual([
      "28-Tea/Tea-Cabinet.backup-20270101-123000.base",
      "28-Tea/standards/GB-T-茶叶国标速查.backup-20270101-123000.md",
    ]);
    expect(files.get("28-Tea/Tea-Cabinet.backup-20270101-123000.base")).toBe("old-base-content");
    expect(files.get("28-Tea/Tea-Cabinet.base")).toBe(buildTeaCabinetBaseContent("28-Tea"));
    expect(files.get("28-Tea/standards/GB-T-茶叶国标速查.md")).toBe(buildStandardsNoteContent());
    expect(files.get("28-Tea/Tea-Cabinet.base")).toContain("必囤与口粮榜");
    expect(files.get("28-Tea/Tea-Cabinet.base")).not.toContain("remaining_g");
    expect(files.get("28-Tea/standards/GB-T-茶叶国标速查.md")).toContain("粉茶（抹茶等）");

    // Re-running upgrade when already latest skips both files
    const secondRes = await upgradeTeaBaseTemplates(fakeApp, "28-Tea", new Date(2027, 0, 1, 12, 31, 0));
    expect(secondRes.updatedFiles).toEqual([]);
    expect(secondRes.backupFiles).toEqual([]);
    expect(secondRes.skippedFiles).toEqual([
      "28-Tea/Tea-Cabinet.base",
      "28-Tea/standards/GB-T-茶叶国标速查.md",
    ]);
  });
});
