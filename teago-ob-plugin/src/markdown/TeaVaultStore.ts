import { TFile, normalizePath, type App } from "obsidian";
import {
  normalizeTeaStatus,
  type CommitResponse,
  type RestoreManifestDto,
  type RestorePayloadDto,
  type TeaItemSyncDto,
} from "../types";
import { ensureTeaBaseStructure } from "./BasesTemplateGenerator";
import {
  collectMediaHashes,
  extractSnapshotFromContent,
  extractTeaIdFromContent,
  renderTeaNote,
  sanitizeFileName,
} from "./ZonedTeaNoteRenderer";

/**
 * Obsidian Vault 茶叶档案仓储：
 * 负责扫描 28-Tea 索引（以不可变 tea_id 映射文件）、写入分区笔记、存储 WebP 图片及构建恢复包。
 */
export class TeaVaultStore {
  constructor(
    private readonly app: App,
    private readonly getTeaRootDir: () => string,
  ) {}

  get teaRootDir(): string {
    return this.getTeaRootDir().replace(/^\/+|\/+$/g, "") || "28-Tea";
  }

  get vaultName(): string {
    return this.app.vault.getName();
  }

  /** 判断指定 SHA-256 图片是否已存在于 28-Tea/assets/ */
  hasMedia(sha256: string): boolean {
    const path = this.mediaAssetPath(sha256);
    return this.app.vault.getAbstractFileByPath(path) instanceof TFile;
  }

  /** 将校验通过的 WebP 字节流写入 28-Tea/assets/<sha256>.webp */
  async writeMedia(sha256: string, bytes: Buffer): Promise<void> {
    await ensureTeaBaseStructure(this.app, this.teaRootDir);
    const path = this.mediaAssetPath(sha256);
    const ab = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer;
    const existing = this.app.vault.getAbstractFileByPath(path);
    if (existing instanceof TFile) {
      await this.app.vault.modifyBinary(existing, ab);
    } else {
      await this.app.vault.createBinary(path, ab);
    }
  }

  /** 读取 28-Tea/assets/<sha256>.webp 原字节流供恢复下载 */
  async readMedia(sha256: string): Promise<Buffer | null> {
    const path = this.mediaAssetPath(sha256);
    const file = this.app.vault.getAbstractFileByPath(path);
    if (!(file instanceof TFile)) return null;
    const ab = await this.app.vault.readBinary(file);
    return Buffer.from(ab);
  }

  /**
   * 批量写入/更新茶卡笔记：
   * - 严格以 frontmatter `tea_id` 定位已有文件，即使文件被重命名或移动子目录也不产生幽灵副本；
   * - 遇到软删除 (`isDeleted === true`) 时不删除用户手写文件，已有笔记更新状态为 `已归档`，未同步过的跳过。
   */
  async upsertTeas(teas: TeaItemSyncDto[]): Promise<CommitResponse> {
    await ensureTeaBaseStructure(this.app, this.teaRootDir);
    const index = await this.buildTeaIdIndex();
    const codexIndex = this.buildCodexIndex();

    let createdNotes = 0;
    let updatedNotes = 0;
    let skippedDeleted = 0;
    let syncedTastingCount = 0;

    for (const tea of teas) {
      const existingFile = index.get(tea.teaId);
      if (tea.isDeleted && !existingFile) {
        skippedDeleted++;
        continue;
      }

      const codexLinkPath = this.resolveCodexLinkPath(tea, codexIndex);

      if (existingFile) {
        const oldContent = await this.app.vault.read(existingFile);
        const rendered = renderTeaNote(tea, this.teaRootDir, oldContent, codexLinkPath);
        await this.app.vault.modify(existingFile, rendered);
        updatedNotes++;
      } else {
        const targetPath = this.allocateUniqueTeaPath(tea.name, tea.teaId);
        const rendered = renderTeaNote(tea, this.teaRootDir, undefined, codexLinkPath);
        const created = await this.app.vault.create(targetPath, rendered);
        index.set(tea.teaId, created);
        createdNotes++;
      }
      syncedTastingCount += tea.tastings.length;
    }

    return {
      committed: true,
      createdNotes,
      updatedNotes,
      skippedDeleted,
      syncedTastingCount,
    };
  }

  /** 扫描 28-Tea/ 下所有茶叶笔记，构建恢复清单与完整载荷 */
  async buildRestoreBundle(bundleId: string): Promise<{
    manifest: RestoreManifestDto;
    payload: RestorePayloadDto;
  }> {
    const index = await this.buildTeaIdIndex();
    const teas: TeaItemSyncDto[] = [];

    for (const file of index.values()) {
      const content = await this.app.vault.read(file);
      const snapshot = extractSnapshotFromContent(content);
      if (snapshot && !snapshot.isDeleted) {
        teas.push(snapshot);
      }
    }

    const mediaHashes = collectMediaHashes(teas).filter((sha) => this.hasMedia(sha));
    const mediaRefs = mediaHashes.map((sha) => `media:${sha}`);
    const tastingCount = teas.reduce((acc, t) => acc + t.tastings.length, 0);

    const manifest: RestoreManifestDto = {
      bundleId,
      vaultName: this.vaultName,
      createdAt: new Date().toISOString(),
      teaCount: teas.length,
      tastingCount,
      mediaCount: mediaRefs.length,
      teaPreviews: teas.map((t) => ({
        teaId: t.teaId,
        name: t.name,
        category: t.category,
        status: normalizeTeaStatus(t.status),
      })),
    };

    return {
      manifest,
      payload: { teas, mediaRefs },
    };
  }

  private async buildTeaIdIndex(): Promise<Map<string, TFile>> {
    const map = new Map<string, TFile>();
    const prefix = `${this.teaRootDir}/`;
    const mdFiles = this.app.vault.getMarkdownFiles().filter((f) => f.path.startsWith(prefix));
    for (const file of mdFiles) {
      if (
        file.path.startsWith(`${this.teaRootDir}/standards/`) ||
        file.path.startsWith(`${this.teaRootDir}/codex/`)
      ) {
        continue;
      }
      const cacheId = this.app.metadataCache.getFileCache(file)?.frontmatter?.tea_id;
      if (typeof cacheId === "string" && cacheId.trim().length > 0) {
        map.set(cacheId.trim(), file);
        continue;
      }
      const content = await this.app.vault.cachedRead(file);
      const parsedId = extractTeaIdFromContent(content);
      if (parsedId) {
        map.set(parsedId, file);
      }
    }
    return map;
  }

  private buildCodexIndex(): Map<string, string> {
    const map = new Map<string, string>();
    const codexPrefix = `${this.teaRootDir}/codex/`;
    const mdFiles = this.app.vault.getMarkdownFiles().filter((f) => f.path.startsWith(codexPrefix));
    for (const file of mdFiles) {
      const noExt = file.path.replace(/\.md$/i, "");
      const codexId = this.app.metadataCache.getFileCache(file)?.frontmatter?.codex_id;
      if (typeof codexId === "string" && codexId.trim().length > 0) {
        map.set(codexId.trim(), noExt);
      }
      if (!map.has(file.basename)) {
        map.set(file.basename, noExt);
      }
    }
    return map;
  }

  private resolveCodexLinkPath(tea: TeaItemSyncDto, codexIndex: Map<string, string>): string | undefined {
    if (tea.codexEntryId && codexIndex.has(tea.codexEntryId)) {
      return codexIndex.get(tea.codexEntryId);
    }
    if (tea.codexEntryName) {
      const safe = sanitizeFileName(tea.codexEntryName, tea.codexEntryId || tea.codexEntryName);
      return codexIndex.get(safe) ?? codexIndex.get(tea.codexEntryName);
    }
    return undefined;
  }

  private allocateUniqueTeaPath(name: string, teaId: string): string {
    const baseName = sanitizeFileName(name, teaId);
    const primary = normalizePath(`${this.teaRootDir}/teas/${baseName}.md`);
    if (!this.app.vault.getAbstractFileByPath(primary)) {
      return primary;
    }
    const suffix = teaId.slice(-4);
    return normalizePath(`${this.teaRootDir}/teas/${baseName}-${suffix}.md`);
  }

  private mediaAssetPath(sha256: string): string {
    return normalizePath(`${this.teaRootDir}/assets/${sha256.toLowerCase()}.webp`);
  }
}
