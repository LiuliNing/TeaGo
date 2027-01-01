import crypto from "node:crypto";
import http, { type IncomingMessage, type ServerResponse } from "node:http";
import type {
  CommitRequest,
  CommitResponse,
  HandshakeRequest,
  MediaCheckRequest,
  PushSessionQrPayload,
  RestoreBundleQrPayload,
  RestoreManifestDto,
  RestorePayloadDto,
  SyncProgressDto,
  SyncProgressStatus,
  TeaItemSyncDto,
} from "../types";
import { detectCandidateLanUrls } from "./LanAddressDetector";

const MAX_MEDIA_BYTES = 10 * 1024 * 1024;
const MAX_JSON_BYTES = 20 * 1024 * 1024;

/** 局域网同步服务端依赖的 Vault 存储抽象（便于在单元测试中替换内存实现） */
export interface SyncStoragePort {
  vaultName: string;
  hasMedia(sha256: string): boolean;
  writeMedia(sha256: string, bytes: Buffer): Promise<void>;
  readMedia(sha256: string): Promise<Buffer | null>;
  upsertTeas(teas: TeaItemSyncDto[]): Promise<CommitResponse>;
  buildRestoreBundle(bundleId: string): Promise<{
    manifest: RestoreManifestDto;
    payload: RestorePayloadDto;
  }>;
}

/** 同步状态快照，用于驱动 Obsidian 弹窗 UI 实时刷新 */
export interface SyncServerState {
  mode: "push" | "restore";
  status: SyncProgressStatus;
  deviceName: string | null;
  appVersion: string | null;
  progressPercent: number;
  stageMessage: string;
  uploadedMediaCount: number;
  totalMediaCount: number;
  expiresAtMs: number | null;
  summary: CommitResponse | null;
  errorMessage: string | null;
}

interface ActivePushSession {
  kind: "push";
  sessionId: string;
  token: string;
  expiresAtMs: number;
}

interface ActiveRestoreBundle {
  kind: "restore";
  bundleId: string;
  token: string;
  expiresAtMs: number;
  manifest: RestoreManifestDto;
  payload: RestorePayloadDto;
  downloadedMedia: Set<string>;
}

/**
 * 按需启停的局域网 HTTP 同步接收器：
 * 严格实现 docs/contracts/v0.1-sync-contract.md 的 9 个 /api/v1/ 端点与 X-Sync-Token 鉴权。
 */
export class LanSyncServer {
  private server: http.Server | null = null;
  private boundPort = 0;
  private activeSession: ActivePushSession | ActiveRestoreBundle | null = null;
  private state: SyncServerState = {
    mode: "push",
    status: "WAITING_SCAN",
    deviceName: null,
    appVersion: null,
    progressPercent: 0,
    stageMessage: "等待手机 TeaGo 扫码连接…",
    uploadedMediaCount: 0,
    totalMediaCount: 0,
    expiresAtMs: null,
    summary: null,
    errorMessage: null,
  };

  constructor(
    private readonly storage: SyncStoragePort,
    private readonly onStateChange?: (state: SyncServerState) => void,
  ) {}

  get port(): number {
    return this.boundPort;
  }

  get currentState(): SyncServerState {
    return { ...this.state };
  }

  /** 启动 HTTP 服务（首选 preferredPort，占用时自动回退系统分配端口） */
  async start(preferredPort = 18765): Promise<number> {
    if (this.server) return this.boundPort;

    const tryListen = (port: number) =>
      new Promise<number>((resolve, reject) => {
        const srv = http.createServer((req, res) => {
          void this.handleRequest(req, res);
        });
        srv.once("error", (err) => {
          reject(err);
        });
        srv.listen(port, "0.0.0.0", () => {
          const addr = srv.address();
          const actualPort = typeof addr === "object" && addr ? addr.port : port;
          this.server = srv;
          this.boundPort = actualPort;
          resolve(actualPort);
        });
      });

    try {
      return await tryListen(preferredPort);
    } catch (err) {
      const code = (err as NodeJS.ErrnoException).code;
      if (code === "EADDRINUSE" && preferredPort !== 0) {
        return await tryListen(0);
      }
      throw err;
    }
  }

  /** 关闭 HTTP 服务并清理活跃会话，确保零端口残留 */
  async stop(): Promise<void> {
    this.activeSession = null;
    const srv = this.server;
    this.server = null;
    this.boundPort = 0;
    if (!srv) return;
    await new Promise<void>((resolve) => {
      srv.closeAllConnections?.();
      srv.close(() => resolve());
    });
  }

  /** 创建 App -> Obsidian 推送配对会话与二维码载荷 */
  createPushSession(ttlMinutes = 15, skipServerCheck = false): PushSessionQrPayload {
    if (!this.server && !skipServerCheck) {
      throw new Error("LanSyncServer 未启动");
    }
    const sessionId = crypto.randomUUID();
    const token = crypto.randomBytes(12).toString("hex");
    const expiresAtMs = Date.now() + ttlMinutes * 60_000;
    this.activeSession = { kind: "push", sessionId, token, expiresAtMs };

    this.updateState({
      mode: "push",
      status: "WAITING_SCAN",
      deviceName: null,
      appVersion: null,
      progressPercent: 0,
      stageMessage: "等待手机 TeaGo 扫码连接…",
      uploadedMediaCount: 0,
      totalMediaCount: 0,
      expiresAtMs,
      summary: null,
      errorMessage: null,
    });

    return {
      type: "teago-push-session",
      version: 1,
      sessionId,
      token,
      candidateBaseUrls: detectCandidateLanUrls(this.boundPort),
      expiresAt: new Date(expiresAtMs).toISOString(),
    };
  }

  /** 创建 Obsidian -> App 全量恢复会话与二维码载荷 */
  async createRestoreBundle(
    ttlMinutes = 15,
    skipServerCheck = false,
  ): Promise<{
    qrPayload: RestoreBundleQrPayload;
    manifest: RestoreManifestDto;
  }> {
    if (!this.server && !skipServerCheck) {
      throw new Error("LanSyncServer 未启动");
    }
    const bundleId = crypto.randomUUID();
    const token = crypto.randomBytes(12).toString("hex");
    const expiresAtMs = Date.now() + ttlMinutes * 60_000;
    const { manifest, payload } = await this.storage.buildRestoreBundle(bundleId);

    this.activeSession = {
      kind: "restore",
      bundleId,
      token,
      expiresAtMs,
      manifest,
      payload,
      downloadedMedia: new Set<string>(),
    };

    this.updateState({
      mode: "restore",
      status: "WAITING_SCAN",
      deviceName: null,
      appVersion: null,
      progressPercent: 0,
      stageMessage: `已打包 ${manifest.teaCount} 款茶、${manifest.tastingCount} 条评测，等待手机扫码…`,
      uploadedMediaCount: 0,
      totalMediaCount: manifest.mediaCount,
      expiresAtMs,
      summary: null,
      errorMessage: null,
    });

    return {
      manifest,
      qrPayload: {
        type: "teago-restore-bundle",
        version: 1,
        bundleId,
        token,
        candidateBaseUrls: detectCandidateLanUrls(this.boundPort),
        expiresAt: new Date(expiresAtMs).toISOString(),
      },
    };
  }

  async handleRequest(req: IncomingMessage, res: ServerResponse): Promise<void> {
    try {
      const method = (req.method ?? "GET").toUpperCase();
      const url = new URL(req.url ?? "/", "http://127.0.0.1");
      const path = url.pathname;

      // 1. GET /api/v1/sync/ping（无需 Token）
      if (method === "GET" && path === "/api/v1/sync/ping") {
        this.sendJson(res, 200, {
          ok: true,
          service: "teago-ob-plugin",
          apiVersion: 1,
          protocolVersion: "1.1",
          pluginVersion: "1.1.0",
          vaultName: this.storage.vaultName,
          serverTime: new Date().toISOString(),
        });
        return;
      }

      // 其余所有端点必须校验 X-Sync-Token 与活跃会话
      const tokenHeader = this.readHeader(req, "x-sync-token");
      const session = this.activeSession;
      if (!session) {
        this.sendError(res, 404, "SYNC_SESSION_NOT_FOUND", "当前无活跃同步会话");
        return;
      }
      if (Date.now() > session.expiresAtMs) {
        this.updateState({ status: "EXPIRED", stageMessage: "同步会话已过期，请关闭后重新生成二维码" });
        this.sendError(res, 410, "SYNC_SESSION_EXPIRED", "同步会话已过期");
        return;
      }
      if (!tokenHeader || tokenHeader !== session.token) {
        this.sendError(res, 401, "SYNC_TOKEN_INVALID", "同步令牌无效");
        return;
      }

      // 推送会话路由
      if (session.kind === "push" && path.startsWith(`/api/v1/sync/sessions/${session.sessionId}`)) {
        const sub = path.slice(`/api/v1/sync/sessions/${session.sessionId}`.length);
        if (method === "POST" && sub === "/handshake") {
          const body = await this.readJsonBody<HandshakeRequest>(req);
          this.updateState({
            status: "CONNECTED",
            deviceName: body.deviceName || "Android 设备",
            appVersion: body.appVersion || "",
            totalMediaCount: body.mediaCount ?? 0,
            stageMessage: `已连接 ${body.deviceName || "手机"}（${body.teaCount} 款茶 · ${body.sessionCount} 次评测）`,
          });
          this.sendJson(res, 200, { accepted: true, sessionId: session.sessionId });
          return;
        }

        if (method === "POST" && sub === "/media/check") {
          const body = await this.readJsonBody<MediaCheckRequest>(req);
          const existing: string[] = [];
          const missing: string[] = [];
          for (const rawSha of body.sha256List ?? []) {
            const sha = rawSha.trim().toLowerCase();
            if (!/^[0-9a-f]{64}$/.test(sha)) continue;
            if (this.storage.hasMedia(sha)) {
              existing.push(sha);
            } else {
              missing.push(sha);
            }
          }
          this.sendJson(res, 200, { existing, missing });
          return;
        }

        const mediaMatch = sub.match(/^\/media\/([0-9a-fA-F]{64})$/);
        if (method === "PUT" && mediaMatch) {
          const expectedSha = mediaMatch[1].toLowerCase();
          const bytes = await this.readRawBody(req, MAX_MEDIA_BYTES);
          const actualSha = crypto.createHash("sha256").update(bytes).digest("hex").toLowerCase();
          if (actualSha !== expectedSha) {
            this.sendError(res, 400, "MEDIA_SHA256_MISMATCH", "图片 SHA-256 校验失败");
            return;
          }
          await this.storage.writeMedia(expectedSha, bytes);
          this.sendJson(res, 200, { sha256: expectedSha, byteSize: bytes.length, stored: true });
          return;
        }

        if (method === "POST" && sub === "/progress") {
          const body = await this.readJsonBody<SyncProgressDto>(req);
          this.updateState({
            status: body.status,
            progressPercent: Math.max(0, Math.min(100, body.progressPercent ?? 0)),
            stageMessage: body.stageMessage || "",
            uploadedMediaCount: body.uploadedMediaCount ?? 0,
            totalMediaCount: body.totalMediaCount ?? this.state.totalMediaCount,
            errorMessage: body.status === "FAILED" ? (body.stageMessage || "手机端同步失败") : null,
          });
          this.sendJson(res, 200, { ok: true });
          return;
        }

        if (method === "POST" && sub === "/commit") {
          this.updateState({
            status: "COMMITTING",
            progressPercent: 92,
            stageMessage: "正在写入 Markdown 茶叶档案…",
          });
          const body = await this.readJsonBody<CommitRequest>(req);
          const summary = await this.storage.upsertTeas(body.teas ?? []);
          this.updateState({
            status: "COMPLETED",
            progressPercent: 100,
            summary,
            stageMessage: `同步完成：新建 ${summary.createdNotes} 篇，更新 ${summary.updatedNotes} 篇`,
          });
          this.sendJson(res, 200, summary);
          return;
        }
      }

      // 恢复会话路由
      if (session.kind === "restore") {
        const restorePrefix = `/api/v1/sync/restore-bundles/${session.bundleId}`;
        if (method === "GET" && path === `${restorePrefix}/manifest`) {
          this.updateState({
            status: "CONNECTED",
            stageMessage: "手机已读取恢复清单，等待确认还原…",
          });
          this.sendJson(res, 200, session.manifest);
          return;
        }
        if (method === "GET" && path === `${restorePrefix}/payload`) {
          this.updateState({
            status: "UPLOADING",
            progressPercent: 40,
            stageMessage: "正在向手机传输茶卡与评测数据…",
          });
          this.sendJson(res, 200, session.payload);
          return;
        }
        if (method === "POST" && path === `${restorePrefix}/progress`) {
          const body = await this.readJsonBody<SyncProgressDto>(req);
          this.updateState({
            status: body.status,
            progressPercent: Math.max(0, Math.min(100, body.progressPercent ?? 0)),
            stageMessage: body.stageMessage || "",
            uploadedMediaCount: body.uploadedMediaCount ?? 0,
            totalMediaCount: body.totalMediaCount ?? this.state.totalMediaCount,
            errorMessage: body.status === "FAILED" ? (body.stageMessage || "手机端恢复失败") : null,
          });
          this.sendJson(res, 200, { ok: true });
          return;
        }
      }

      // 媒体下载端点 GET /api/v1/media/{sha256}
      const getMediaMatch = path.match(/^\/api\/v1\/media\/([0-9a-fA-F]{64})$/);
      if (method === "GET" && getMediaMatch) {
        const sha = getMediaMatch[1].toLowerCase();
        const bytes = await this.storage.readMedia(sha);
        if (!bytes) {
          this.sendError(res, 404, "MEDIA_NOT_FOUND", "图片不存在");
          return;
        }
        if (session.kind === "restore" && this.state.status !== "COMPLETED") {
          session.downloadedMedia.add(sha);
          const total = Math.max(1, session.manifest.mediaCount);
          const downloaded = session.downloadedMedia.size;
          const pct = Math.min(88, 40 + Math.round((downloaded * 48) / total));
          this.updateState({
            status: "UPLOADING",
            progressPercent: pct,
            uploadedMediaCount: downloaded,
            totalMediaCount: session.manifest.mediaCount,
            stageMessage: `正在向手机传输茶照 ${downloaded} / ${session.manifest.mediaCount}`,
          });
        }
        res.writeHead(200, {
          "Content-Type": "image/webp",
          "Content-Length": String(bytes.length),
          "Cache-Control": "no-store",
        });
        res.end(bytes);
        return;
      }

      this.sendError(res, 404, "ENDPOINT_NOT_FOUND", `未知路径: ${method} ${path}`);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      if (msg === "PAYLOAD_TOO_LARGE") {
        this.sendError(res, 413, "PAYLOAD_TOO_LARGE", "请求体超出限制");
        return;
      }
      this.updateState({ status: "FAILED", errorMessage: msg, stageMessage: `同步出错：${msg}` });
      this.sendError(res, 500, "INTERNAL_ERROR", msg);
    }
  }

  private readHeader(req: IncomingMessage, name: string): string | null {
    const val = req.headers[name];
    if (Array.isArray(val)) return val[0] ?? null;
    return typeof val === "string" ? val : null;
  }

  private async readJsonBody<T>(req: IncomingMessage): Promise<T> {
    const raw = await this.readRawBody(req, MAX_JSON_BYTES);
    const text = raw.toString("utf8").trim();
    return (text.length === 0 ? {} : JSON.parse(text)) as T;
  }

  private readRawBody(req: IncomingMessage, maxBytes: number): Promise<Buffer> {
    return new Promise((resolve, reject) => {
      const chunks: Buffer[] = [];
      let total = 0;
      let aborted = false;
      req.on("data", (chunk: Buffer) => {
        if (aborted) return;
        total += chunk.length;
        if (total > maxBytes) {
          aborted = true;
          reject(new Error("PAYLOAD_TOO_LARGE"));
          return;
        }
        chunks.push(chunk);
      });
      req.on("end", () => {
        if (!aborted) resolve(Buffer.concat(chunks));
      });
      req.on("error", (err) => {
        if (!aborted) reject(err);
      });
    });
  }

  private sendJson(res: ServerResponse, status: number, payload: unknown): void {
    const body = Buffer.from(JSON.stringify(payload), "utf8");
    res.writeHead(status, {
      "Content-Type": "application/json; charset=utf-8",
      "Content-Length": String(body.length),
      "Cache-Control": "no-store",
    });
    res.end(body);
  }

  private sendError(res: ServerResponse, status: number, code: string, message: string): void {
    this.sendJson(res, status, {
      code,
      message,
      timestamp: new Date().toISOString(),
    });
  }

  private updateState(patch: Partial<SyncServerState>): void {
    this.state = { ...this.state, ...patch };
    this.onStateChange?.(this.currentState);
  }
}
