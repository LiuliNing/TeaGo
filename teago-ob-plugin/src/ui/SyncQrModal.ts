import { Modal, type App } from "obsidian";
import QRCode from "qrcode";
import type { TeaVaultStore } from "../markdown/TeaVaultStore";
import { LanSyncServer, type SyncServerState } from "../server/LanSyncServer";
import type { TeaGoPluginSettings } from "../settings";

/**
 * 接收手机扫码同步弹窗：
 * 打开时按需拉起局域网 HTTP 接收器并生成配对二维码；支持过期倒计时与刷新二维码；关闭时立即销毁服务释放端口。
 */
export class SyncQrModal extends Modal {
  private server: LanSyncServer | null = null;
  private statusBadgeEl: HTMLElement | null = null;
  private stageTextEl: HTMLElement | null = null;
  private progressFillEl: HTMLElement | null = null;
  private progressPctEl: HTMLElement | null = null;
  private summaryBoxEl: HTMLElement | null = null;
  private qrImgEl: HTMLImageElement | null = null;
  private hintEl: HTMLElement | null = null;
  private urlListEl: HTMLElement | null = null;
  private countdownEl: HTMLElement | null = null;
  private refreshBtnEl: HTMLButtonElement | null = null;
  private countdownTimer: number | null = null;
  private expiresAtMs: number | null = null;

  constructor(
    app: App,
    private readonly vaultStore: TeaVaultStore,
    private readonly settings: TeaGoPluginSettings,
  ) {
    super(app);
  }

  async onOpen(): Promise<void> {
    const { contentEl } = this;
    contentEl.empty();
    contentEl.addClass("teago-sync-modal");

    const header = contentEl.createDiv({ cls: "teago-modal-header" });
    header.createEl("h2", { text: "TeaGo 扫码同步（手机 → Obsidian）", cls: "teago-modal-title" });
    this.statusBadgeEl = header.createSpan({ text: "启动中…", cls: "teago-status-badge is-waiting" });

    const qrCard = contentEl.createDiv({ cls: "teago-qr-card" });
    this.qrImgEl = qrCard.createEl("img", { cls: "teago-qr-image" });
    this.qrImgEl.alt = "TeaGo 同步二维码";
    this.hintEl = qrCard.createEl("p", {
      text: "打开手机 TeaGo App 右上角「扫码同步」，扫描此二维码即可局域网直连同步。",
      cls: "teago-hint-text",
    });
    this.urlListEl = qrCard.createDiv({ cls: "teago-url-list" });

    const actionRow = qrCard.createDiv({ cls: "teago-qr-actions" });
    this.countdownEl = actionRow.createSpan({ text: "有效期 --:--", cls: "teago-mono-pill" });
    this.refreshBtnEl = actionRow.createEl("button", {
      text: "刷新二维码",
      cls: "teago-refresh-btn",
    });
    this.refreshBtnEl.type = "button";
    this.refreshBtnEl.addEventListener("click", () => {
      void this.issueNewPushQr();
    });

    qrCard.createEl("p", {
      text: "提示：请确保手机与电脑连在同一 Wi-Fi；首次使用如连接超时请放行 Windows 防火墙。",
      cls: "teago-troubleshoot-text",
    });

    const progressBox = contentEl.createDiv({ cls: "teago-progress-box" });
    const meta = progressBox.createDiv({ cls: "teago-progress-meta" });
    this.stageTextEl = meta.createSpan({ text: "正在监听局域网端口…" });
    this.progressPctEl = meta.createSpan({ text: "0%" });
    const track = progressBox.createDiv({ cls: "teago-progress-track" });
    this.progressFillEl = track.createDiv({ cls: "teago-progress-fill" });
    this.progressFillEl.style.width = "0%";
    this.summaryBoxEl = progressBox.createDiv({ cls: "teago-summary-grid" });

    try {
      this.server = new LanSyncServer(this.vaultStore, (state) => {
        this.renderState(state);
      });
      await this.server.start(this.settings.preferredPort);
      await this.issueNewPushQr();
      this.startCountdownTimer();
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      this.statusBadgeEl?.setText("启动失败");
      this.statusBadgeEl?.removeClass("is-waiting");
      this.statusBadgeEl?.addClass("is-error");
      this.stageTextEl?.setText(`无法启动局域网服务：${msg}`);
    }
  }

  onClose(): void {
    if (this.countdownTimer !== null) {
      window.clearInterval(this.countdownTimer);
      this.countdownTimer = null;
    }
    const srv = this.server;
    this.server = null;
    if (srv) {
      void srv.stop();
    }
    this.contentEl.empty();
  }

  private async issueNewPushQr(): Promise<void> {
    if (!this.server || !this.qrImgEl || !this.urlListEl || !this.hintEl) return;
    if (this.refreshBtnEl) this.refreshBtnEl.disabled = true;
    try {
      const qrPayload = this.server.createPushSession(this.settings.sessionTtlMinutes);
      this.expiresAtMs = this.server.currentState.expiresAtMs;
      const dataUrl = await QRCode.toDataURL(JSON.stringify(qrPayload), {
        width: 240,
        margin: 1,
        color: { dark: "#134e37", light: "#ffffff" },
      });
      this.qrImgEl.src = dataUrl;

      this.urlListEl.empty();
      if (qrPayload.candidateBaseUrls.length === 0) {
        this.hintEl.setText("未检测到局域网 IPv4 地址，请检查电脑是否连接 Wi-Fi 或同一路由器。");
      } else {
        this.hintEl.setText("打开手机 TeaGo App 右上角「扫码同步」，扫描此二维码即可局域网直连同步。");
        for (const base of qrPayload.candidateBaseUrls) {
          this.urlListEl.createSpan({ text: base, cls: "teago-mono-pill" });
        }
      }
      this.summaryBoxEl?.empty();
      this.renderState(this.server.currentState);
      this.updateCountdownText();
    } finally {
      if (this.refreshBtnEl) this.refreshBtnEl.disabled = false;
    }
  }

  private startCountdownTimer(): void {
    if (this.countdownTimer !== null) {
      window.clearInterval(this.countdownTimer);
    }
    this.updateCountdownText();
    this.countdownTimer = window.setInterval(() => {
      this.updateCountdownText();
    }, 1000);
  }

  private updateCountdownText(): void {
    if (!this.countdownEl) return;
    const state = this.server?.currentState;
    if (state && (state.status === "COMPLETED" || state.status === "FAILED")) {
      this.countdownEl.setText(state.status === "COMPLETED" ? "会话已完成" : "会话已结束");
      return;
    }
    if (!this.expiresAtMs) {
      this.countdownEl.setText("有效期 --:--");
      return;
    }
    const remainSec = Math.max(0, Math.floor((this.expiresAtMs - Date.now()) / 1000));
    if (remainSec === 0) {
      this.countdownEl.setText("二维码已过期");
      if (state && state.status === "WAITING_SCAN") {
        this.statusBadgeEl?.removeClass("is-waiting");
        this.statusBadgeEl?.addClass("is-error");
        this.statusBadgeEl?.setText("已过期");
        this.stageTextEl?.setText("二维码已过期，请点击「刷新二维码」重新生成。");
      }
      return;
    }
    const mm = String(Math.floor(remainSec / 60)).padStart(2, "0");
    const ss = String(remainSec % 60).padStart(2, "0");
    this.countdownEl.setText(`剩余 ${mm}:${ss}`);
  }

  private renderState(state: SyncServerState): void {
    if (!this.statusBadgeEl || !this.stageTextEl || !this.progressFillEl || !this.progressPctEl) return;

    this.statusBadgeEl.removeClass("is-waiting", "is-error");
    if (state.status === "WAITING_SCAN") {
      this.statusBadgeEl.setText("等待扫码");
      this.statusBadgeEl.addClass("is-waiting");
    } else if (state.status === "FAILED" || state.status === "EXPIRED") {
      this.statusBadgeEl.setText(state.status === "EXPIRED" ? "已过期" : "同步失败");
      this.statusBadgeEl.addClass("is-error");
    } else if (state.status === "COMPLETED") {
      this.statusBadgeEl.setText("同步完成");
    } else {
      this.statusBadgeEl.setText(state.deviceName ? `已连接 · ${state.deviceName}` : "传输中");
    }

    this.stageTextEl.setText(state.stageMessage);
    this.progressPctEl.setText(`${state.progressPercent}%`);
    this.progressFillEl.style.width = `${state.progressPercent}%`;

    if (this.summaryBoxEl && state.summary) {
      this.summaryBoxEl.empty();
      this.summaryBoxEl.createSpan({ text: `新建 ${state.summary.createdNotes} 篇`, cls: "teago-mono-pill" });
      this.summaryBoxEl.createSpan({ text: `更新 ${state.summary.updatedNotes} 篇`, cls: "teago-mono-pill" });
      this.summaryBoxEl.createSpan({ text: `评测 ${state.summary.syncedTastingCount} 条`, cls: "teago-mono-pill" });
    }
    this.updateCountdownText();
  }
}
