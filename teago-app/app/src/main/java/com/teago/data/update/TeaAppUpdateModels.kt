package com.teago.data.update

import com.teago.BuildConfig
import java.io.File

/**
 * 单个更新下载源定义。
 *
 * @property label 通道展示名称（如 CNB 国内高速通道 / GitHub 官方源）。
 * @property url 必须为 https:// 的下载或清单直链。
 */
data class TeaUpdateDownloadSource(
    val label: String,
    val url: String,
)

/**
 * 远端应用更新清单模型（对应 CI 生成的 update-manifest.json）。
 *
 * @property schemaVersion 清单结构版本号。
 * @property tag Git 发布标签（如 v1.3.1）。
 * @property versionCode Android 递增版本号，优先用于新版本判定。
 * @property versionName 展示版本号（如 1.3.1）。
 * @property publishedAt 发布时间 ISO-8601 字符串。
 * @property apkName 单层 APK 文件名，用于缓存路径安全校验。
 * @property sizeBytes APK 文件总字节数。
 * @property sha256 小写 64 位 SHA-256 完整性校验摘要。
 * @property releaseNotes 面向用户的精简更新说明文本。
 * @property releasePageUrl 首选网页端 Release 页面（用于浏览器兜底）。
 * @property fallbackReleasePageUrl 备用网页端 Release 页面。
 * @property downloadUrls 按优先级排序的 HTTPS 下载通道列表。
 */
data class TeaUpdateManifest(
    val schemaVersion: Int,
    val tag: String,
    val versionCode: Int,
    val versionName: String,
    val publishedAt: String,
    val apkName: String,
    val sizeBytes: Long,
    val sha256: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val fallbackReleasePageUrl: String,
    val downloadUrls: List<TeaUpdateDownloadSource>,
)

/**
 * 版本检查结果密封接口。
 */
sealed interface TeaUpdateCheckResult {
    data class UpdateAvailable(
        val manifest: TeaUpdateManifest,
        val sourceLabel: String,
    ) : TeaUpdateCheckResult

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val latestManifest: TeaUpdateManifest? = null,
    ) : TeaUpdateCheckResult

    data class Error(
        val message: String,
        val fallbackPageUrl: String,
    ) : TeaUpdateCheckResult
}

/**
 * APK 下载、校验与安装准备阶段状态。
 */
sealed interface TeaUpdateDownloadPhase {
    data object Idle : TeaUpdateDownloadPhase

    data class Downloading(
        val sourceLabel: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : TeaUpdateDownloadPhase

    data class Verifying(
        val sourceLabel: String,
    ) : TeaUpdateDownloadPhase

    data class ReadyToInstall(
        val apkFile: File,
        val needsUnknownSourcesPermission: Boolean,
    ) : TeaUpdateDownloadPhase

    data class Failed(
        val message: String,
    ) : TeaUpdateDownloadPhase
}

/**
 * 全应用共享的更新中心 UI 状态快照。
 */
data class TeaAppUpdateUiState(
    val isChecking: Boolean = false,
    val availableManifest: TeaUpdateManifest? = null,
    val latestCheckSourceLabel: String? = null,
    val showDialog: Boolean = false,
    val lastStatusHint: String? = null,
    val downloadPhase: TeaUpdateDownloadPhase = TeaUpdateDownloadPhase.Idle,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
) {
    /** 当前是否存在高于本机安装版本的远端更新。 */
    val hasAvailableUpdate: Boolean
        get() {
            val manifest = availableManifest ?: return false
            return TeaUpdatePolicy.isNewerVersion(
                manifest = manifest,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
            )
        }
}
