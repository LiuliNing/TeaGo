import crypto from "node:crypto";
import type { IncomingMessage, ServerResponse } from "node:http";
import { Readable } from "node:stream";
import { describe, expect, it } from "vitest";
import { LanSyncServer, type SyncStoragePort } from "../src/server/LanSyncServer";
import type { CommitResponse, TeaItemSyncDto } from "../src/types";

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
          status: t.status,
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
  it("handles push sync, SHA-256 verification, and restore bundle protocol", async () => {
    const storage = new InMemoryStorage();
    const server = new LanSyncServer(storage);

    // 1. Ping without token
    const pingRes = await invokeServer(server, "GET", "/api/v1/sync/ping");
    expect(pingRes.status).toBe(200);
    const pingJson = JSON.parse(pingRes.body.toString("utf8")) as { ok: boolean; service: string };
    expect(pingJson.ok).toBe(true);
    expect(pingJson.service).toBe("teago-ob-plugin");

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
        appVersion: "0.1.0",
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

    // 5. Commit tea
    const commitRes = await invokeServer(
      server,
      "POST",
      `/api/v1/sync/sessions/${pushQr.sessionId}/commit`,
      headers,
      JSON.stringify({
        teas: [
          {
            teaId: "tea_1_abcd",
            name: "西湖明前龙井",
            category: "GREEN",
            status: "DRINKING",
            brand: "贡牌",
            origin: "杭州西湖",
            harvestYear: 2025,
            standardCode: "GB/T 18650",
            grade: "特级",
            purchasePrice: 320,
            netWeightG: 100,
            remainingWeightG: 50,
            coverDryRef: `media:${sha}`,
            coverLiquorRef: null,
            coverLeafRef: null,
            latestGbScore: null,
            latestPersonalScore: null,
            repurchaseIntent: "UNDECIDED",
            flavorTags: ["豆香"],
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

    // 6. Restore bundle & media GET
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
  });
});
