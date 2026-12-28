import { Modal, type App } from "obsidian";
import QRCode from "qrcode";
import type { TeaVaultStore } from "../markdown/TeaVaultStore";
import { LanSyncServer, type SyncServerState } from "../server/LanSyncServer";
import type { TeaGoPluginSettings } from "../settings";

/**
 * 恢复到手机弹窗：
 * 扫描当前库内 28-Tea 茶卡笔记与 WebP 附件生成一次性恢复包并展示二维码。
 */
export class RestoreQrModal extends Modal {
  private server: LanSyncServer | null = null;
  private statusBadgeEl: HTMLElement | null = null;
  private stageTextEl: HTMLElement | null = null;
  private progressFillEl: HTMLElement | null = null;
  private progressPctEl: HTMLElement | null = null;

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
    header.createEl("h2", { text: "TeaGo 恢复到手机（Obsidian → 手机）", cls: "teago-modal-title" });
    this.statusBadgeEl = header.createSpan({ text: "打包中…", cls: "teago-status-badge is-waiting" });

    const qrCard = contentEl.createDiv({ cls: "teago-qr-card" });
    const qrImg = qrCard.createEl("img", { cls: "teago-qr-image" });
    qrImg.alt = "TeaGo 恢复二维码";
    qrCard.createEl("p", {
      text: "使用手机 TeaGo App「扫码同步」扫描此码，将库内茶叶、评测与照片按 tea_id 还原至手机（不会误删手机端其他茶卡）。",
      cls: "teago-hint-text",
    });
    const urlList = qrCard.createDiv({ cls: "teago-url-list" });
    const summaryGrid = qrCard.createDiv({ cls: "teago-summary-grid" });

    const progressBox = contentEl.createDiv({ cls: "teago-progress-box" });
    const meta = progressBox.createDiv({ cls: "teago-progress-meta" });
    this.stageTextEl = meta.createSpan({ text: "正在构建恢复清单…" });
    this.progressPctEl = meta.createSpan({ text: "0%" });
    const track = progressBox.createDiv({ cls: "teago-progress-track" });
    this.progressFillEl = track.createDiv({ cls: "teago-progress-fill" });
    this.progressFillEl.style.width = "0%";

    try {
      this.server = new LanSyncServer(this.vaultStore, (state) => {
        this.renderState(state);
      });
      await this.server.start(this.settings.preferredPort);
      const { qrPayload, manifest } = await this.server.createRestoreBundle(this.settings.sessionTtlMinutes);
      const dataUrl = await QRCode.toDataURL(JSON.stringify(qrPayload), {
        width: 240,
        margin: 1,
        color: { dark: "#134e37", light: "#ffffff" },
      });
      qrImg.src = dataUrl;

      summaryGrid.createSpan({ text: `${manifest.teaCount} 款茶`, cls: "teago-mono-pill" });
      summaryGrid.createSpan({ text: `${manifest.tastingCount} 条评测`, cls: "teago-mono-pill" });
      summaryGrid.createSpan({ text: `${manifest.mediaCount} 张压缩图`, cls: "teago-mono-pill" });

      for (const base of qrPayload.candidateBaseUrls) {
        urlList.createSpan({ text: base, cls: "teago-mono-pill" });
      }
      this.renderState(this.server.currentState);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      this.statusBadgeEl?.setText("启动失败");
      this.statusBadgeEl?.removeClass("is-waiting");
      this.statusBadgeEl?.addClass("is-error");
      this.stageTextEl?.setText(`恢复包准备失败：${msg}`);
    }
  }

  onClose(): void {
    const srv = this.server;
    this.server = null;
    if (srv) {
      void srv.stop();
    }
    this.contentEl.empty();
  }

  private renderState(state: SyncServerState): void {
    if (!this.statusBadgeEl || !this.stageTextEl || !this.progressFillEl || !this.progressPctEl) return;
    this.statusBadgeEl.removeClass("is-waiting", "is-error");
    if (state.status === "WAITING_SCAN") {
      this.statusBadgeEl.setText("等待扫码");
      this.statusBadgeEl.addClass("is-waiting");
    } else if (state.status === "FAILED" || state.status === "EXPIRED") {
      this.statusBadgeEl.setText("异常");
      this.statusBadgeEl.addClass("is-error");
    } else {
      this.statusBadgeEl.setText("传输中");
    }
    this.stageTextEl.setText(state.stageMessage);
    this.progressPctEl.setText(`${state.progressPercent}%`);
    this.progressFillEl.style.width = `${state.progressPercent}%`;
  }
}
