import { Notice, Plugin } from "obsidian";
import { ensureTeaBaseStructure } from "./markdown/BasesTemplateGenerator";
import { TeaVaultStore } from "./markdown/TeaVaultStore";
import {
  DEFAULT_SETTINGS,
  TeaGoSettingTab,
  type TeaGoPluginSettings,
} from "./settings";
import { RestoreQrModal } from "./ui/RestoreQrModal";
import { SyncQrModal } from "./ui/SyncQrModal";

/**
 * TeaGo Obsidian 桌面端插件主入口：
 * 注册 Ribbon 快捷图标、命令面板操作与设置页；仅在弹窗打开时按需启停局域网 HTTP 服务。
 */
export default class TeaGoSyncPlugin extends Plugin {
  settings: TeaGoPluginSettings = DEFAULT_SETTINGS;
  private vaultStore!: TeaVaultStore;

  async onload(): Promise<void> {
    await this.loadSettings();
    this.vaultStore = new TeaVaultStore(this.app, () => this.settings.teaRootDir);

    this.addRibbonIcon("qr-code", "TeaGo：接收手机扫码同步", () => {
      new SyncQrModal(this.app, this.vaultStore, this.settings).open();
    });

    this.addCommand({
      id: "teago-open-push-sync",
      name: "TeaGo：接收手机扫码同步",
      callback: () => {
        new SyncQrModal(this.app, this.vaultStore, this.settings).open();
      },
    });

    this.addCommand({
      id: "teago-open-restore-bundle",
      name: "TeaGo：生成恢复二维码到手机",
      callback: () => {
        new RestoreQrModal(this.app, this.vaultStore, this.settings).open();
      },
    });

    this.addCommand({
      id: "teago-init-tea-base",
      name: "TeaGo：初始化 28-Tea 目录与 Bases 视图",
      callback: async () => {
        const res = await ensureTeaBaseStructure(this.app, this.settings.teaRootDir);
        new Notice(
          res.createdFiles.length > 0
            ? `TeaGo 初始化完成：${res.createdFiles.join("、")}`
            : "28-Tea 目录与 Bases 视图已就绪。",
        );
      },
    });

    this.addSettingTab(new TeaGoSettingTab(this.app, this));
  }

  async loadSettings(): Promise<void> {
    const saved = (await this.loadData()) as Partial<TeaGoPluginSettings> | null;
    this.settings = { ...DEFAULT_SETTINGS, ...(saved ?? {}) };
  }

  async saveSettings(): Promise<void> {
    await this.saveData(this.settings);
  }
}
