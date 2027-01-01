import { Notice, PluginSettingTab, Setting, type App } from "obsidian";
import { ensureTeaBaseStructure, upgradeTeaBaseTemplates } from "./markdown/BasesTemplateGenerator";
import type TeaGoSyncPlugin from "./main";

/** TeaGo Obsidian 插件配置项 */
export interface TeaGoPluginSettings {
  teaRootDir: string;
  preferredPort: number;
  sessionTtlMinutes: number;
}

export const DEFAULT_SETTINGS: TeaGoPluginSettings = {
  teaRootDir: "28-Tea",
  preferredPort: 18765,
  sessionTtlMinutes: 15,
};

/** TeaGo 设置页：配置 28-Tea 目录、首选端口与手动初始化 Bases 入口 */
export class TeaGoSettingTab extends PluginSettingTab {
  constructor(
    app: App,
    private readonly plugin: TeaGoSyncPlugin,
  ) {
    super(app, plugin);
  }

  display(): void {
    const { containerEl } = this;
    containerEl.empty();

    containerEl.createEl("h2", { text: "TeaGo 局域网同步设置" });

    new Setting(containerEl)
      .setName("茶叶库根目录")
      .setDesc("同步后写入茶卡 Markdown、WebP 附件与 Bases 视图的库内相对目录。")
      .addText((text) =>
        text
          .setPlaceholder("28-Tea")
          .setValue(this.plugin.settings.teaRootDir)
          .onChange(async (value) => {
            this.plugin.settings.teaRootDir = value.trim() || "28-Tea";
            await this.plugin.saveSettings();
          }),
      );

    new Setting(containerEl)
      .setName("局域网首选监听端口")
      .setDesc("仅在打开同步/恢复弹窗时按需监听；若端口被占用将自动分配可用端口。")
      .addText((text) =>
        text
          .setPlaceholder("18765")
          .setValue(String(this.plugin.settings.preferredPort))
          .onChange(async (value) => {
            const parsed = Number(value);
            if (Number.isInteger(parsed) && parsed >= 1024 && parsed <= 65535) {
              this.plugin.settings.preferredPort = parsed;
              await this.plugin.saveSettings();
            }
          }),
      );

    new Setting(containerEl)
      .setName("二维码有效时长（分钟）")
      .setDesc("单次局域网配对与恢复二维码的过期时间。")
      .addText((text) =>
        text
          .setPlaceholder("15")
          .setValue(String(this.plugin.settings.sessionTtlMinutes))
          .onChange(async (value) => {
            const parsed = Number(value);
            if (Number.isInteger(parsed) && parsed >= 1 && parsed <= 120) {
              this.plugin.settings.sessionTtlMinutes = parsed;
              await this.plugin.saveSettings();
            }
          }),
      );

    new Setting(containerEl)
      .setName("初始化茶叶库目录与 Bases 视图")
      .setDesc("在目标目录创建 teas/、assets/、standards/、Tea-Cabinet.base 与国标速查（不会覆盖已有文件）。")
      .addButton((btn) =>
        btn
          .setButtonText("立即初始化")
          .setCta()
          .onClick(async () => {
            const res = await ensureTeaBaseStructure(this.app, this.plugin.settings.teaRootDir);
            new Notice(
              res.createdFiles.length > 0
                ? `已初始化：${res.createdFiles.join("、")}`
                : "目录与基础文件已就绪，未覆盖任何现有文件。",
            );
          }),
      );

    new Setting(containerEl)
      .setName("更新 Bases 视图与国标速查（自动备份旧版）")
      .setDesc("将 Tea-Cabinet.base 与国标速查更新至 v1.1 模板（同步普洱茶/4 档口碑/11 类权数）；若已有旧版且内容不同，会先同目录生成带时间戳的备份文件。")
      .addButton((btn) =>
        btn
          .setButtonText("更新模板")
          .onClick(async () => {
            const res = await upgradeTeaBaseTemplates(this.app, this.plugin.settings.teaRootDir);
            if (res.updatedFiles.length === 0) {
              new Notice("Bases 视图与国标速查已是最新版本，无需更新。");
              return;
            }
            const backupHint = res.backupFiles.length > 0
              ? `；已备份旧版：${res.backupFiles.join("、")}`
              : "";
            new Notice(`模板已更新：${res.updatedFiles.join("、")}${backupHint}`);
          }),
      );
  }
}
