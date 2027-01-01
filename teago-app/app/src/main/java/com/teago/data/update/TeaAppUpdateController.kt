package com.teago.data.update

import android.content.Context
import com.teago.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * TeaGo 应用内更新总控器（由 AppContainer 持有全生命周期单例）：
 * - 负责冷启动静默检查（24h 冷却弹窗 + 忽略版本拦截 + 齿轮/关于页轻红点）；
 * - 负责设置页手动检查（不受冷却和忽略限制）；
 * - 负责流式下载、SHA-256 校验、权限刷新与调起系统安装器。
 */
class TeaAppUpdateController(
    context: Context,
    private val service: TeaAppUpdateService = TeaAppUpdateService(context),
    private val prefsStore: TeaAppUpdatePrefsStore = TeaAppUpdatePrefsStore(context),
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(TeaAppUpdateUiState())
    val uiState: StateFlow<TeaAppUpdateUiState> = _uiState.asStateFlow()

    private var hasAttemptedLaunchCheck = false
    private var downloadJob: Job? = null

    init {
        restoreCachedManifest()
    }

    private fun restoreCachedManifest() {
        prefsStore.clearIgnoredIfOlderThan(BuildConfig.VERSION_CODE)
        val cachedRaw = prefsStore.getCachedManifestJson() ?: return
        val cached = runCatching { TeaUpdatePolicy.parseManifestJson(cachedRaw) }.getOrNull()
        if (cached != null && TeaUpdatePolicy.isNewerVersion(cached, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)) {
            _uiState.update { it.copy(availableManifest = cached) }
        } else {
            prefsStore.clearCachedManifest()
            scope.launch(Dispatchers.IO) {
                service.cleanupAllCachedUpdates()
            }
        }
    }

    /**
     * 每次应用冷启动调用一次：后台静默拉取最新清单；
     * 发现新版本时记录缓存并点亮红点，若满足 24h 冷却且未被用户忽略则自动弹出提示框。
     */
    fun checkOnAppLaunch() {
        if (hasAttemptedLaunchCheck) return
        hasAttemptedLaunchCheck = true

        scope.launch {
            val now = System.currentTimeMillis()
            prefsStore.recordAutoCheck(now)
            val result = service.fetchLatestManifest()
            result.onSuccess { fetched ->
                val manifest = fetched.manifest
                if (TeaUpdatePolicy.isNewerVersion(manifest, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)) {
                    prefsStore.saveCachedManifest(fetched.rawJson)
                    val shouldPrompt = TeaUpdatePolicy.shouldAutoPrompt(
                        remoteVersionCode = manifest.versionCode,
                        ignoredVersionCode = prefsStore.getIgnoredVersionCode(),
                        lastPromptAtMs = prefsStore.getLastPromptAtMs(),
                        nowMs = now,
                    )
                    if (shouldPrompt) {
                        prefsStore.recordAutoPrompt(now)
                    }
                    _uiState.update { state ->
                        state.copy(
                            availableManifest = manifest,
                            latestCheckSourceLabel = fetched.sourceLabel,
                            showDialog = state.showDialog || shouldPrompt,
                            lastStatusHint = "发现新版本 v${manifest.versionName}",
                        )
                    }
                } else {
                    prefsStore.clearCachedManifest()
                    _uiState.update { state ->
                        state.copy(
                            availableManifest = null,
                            latestCheckSourceLabel = fetched.sourceLabel,
                            downloadPhase = TeaUpdateDownloadPhase.Idle,
                        )
                    }
                    scope.launch(Dispatchers.IO) { service.cleanupAllCachedUpdates() }
                }
            }
            // 冷启动检查失败完全静默，不弹出错误打扰用户
        }
    }

    /**
     * 设置「关于 TeaGo」页面手动触发检查：不受 24h 冷却与「忽略此版本」限制。
     */
    fun checkManually() {
        if (_uiState.value.isChecking) return

        scope.launch {
            _uiState.update { it.copy(isChecking = true, lastStatusHint = null) }
            val result = service.fetchLatestManifest()
            result.onSuccess { fetched ->
                val manifest = fetched.manifest
                if (TeaUpdatePolicy.isNewerVersion(manifest, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)) {
                    prefsStore.saveCachedManifest(fetched.rawJson)
                    _uiState.update { state ->
                        state.copy(
                            isChecking = false,
                            availableManifest = manifest,
                            latestCheckSourceLabel = fetched.sourceLabel,
                            showDialog = true,
                            lastStatusHint = "发现新版本 v${manifest.versionName}（${fetched.sourceLabel}）",
                        )
                    }
                } else {
                    prefsStore.clearCachedManifest()
                    _uiState.update { state ->
                        state.copy(
                            isChecking = false,
                            availableManifest = null,
                            latestCheckSourceLabel = fetched.sourceLabel,
                            showDialog = false,
                            lastStatusHint = "当前已是最新版本（v${BuildConfig.VERSION_NAME}）",
                            downloadPhase = TeaUpdateDownloadPhase.Idle,
                        )
                    }
                    scope.launch(Dispatchers.IO) { service.cleanupAllCachedUpdates() }
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isChecking = false,
                        lastStatusHint = err.message ?: "检查更新失败，请稍后重试",
                    )
                }
            }
        }
    }

    /** 从设置页或已发现的更新入口直接打开更新弹窗。 */
    fun openUpdateDialog() {
        if (_uiState.value.availableManifest != null) {
            _uiState.update { it.copy(showDialog = true) }
        }
    }

    /** 关闭弹窗（「稍后再说」或下载过程中「后台继续」）。 */
    fun dismissDialog() {
        _uiState.update { it.copy(showDialog = false) }
    }

    /** 忽略当前远端版本号：仅抑制冷启动自动弹窗，仍保留红点与手动检查能力。 */
    fun ignoreCurrentVersion() {
        val manifest = _uiState.value.availableManifest ?: return
        prefsStore.ignoreVersion(manifest.versionCode)
        _uiState.update { it.copy(showDialog = false) }
    }

    /** 启动或重试应用内流式下载，并在 SHA-256 校验通过后自动准备安装。 */
    fun startDownload() {
        val manifest = _uiState.value.availableManifest ?: return
        if (downloadJob?.isActive == true) return

        downloadJob = scope.launch {
            val firstSourceLabel = manifest.downloadUrls.firstOrNull()?.label ?: "CNB 国内高速通道"
            _uiState.update {
                it.copy(
                    downloadPhase = TeaUpdateDownloadPhase.Downloading(
                        sourceLabel = firstSourceLabel,
                        downloadedBytes = 0L,
                        totalBytes = manifest.sizeBytes,
                    ),
                )
            }

            try {
                val downloadResult = service.downloadAndVerifyApk(
                    manifest = manifest,
                    onProgress = { sourceLabel, downloaded, total ->
                        _uiState.update { state ->
                            if (state.downloadPhase is TeaUpdateDownloadPhase.Downloading) {
                                state.copy(
                                    downloadPhase = TeaUpdateDownloadPhase.Downloading(
                                        sourceLabel = sourceLabel,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                    ),
                                )
                            } else {
                                state
                            }
                        }
                    },
                    onVerifying = { sourceLabel ->
                        _uiState.update { state ->
                            state.copy(downloadPhase = TeaUpdateDownloadPhase.Verifying(sourceLabel))
                        }
                    },
                )

                downloadResult.onSuccess { apkFile ->
                    val canInstall = TeaApkInstaller.canRequestPackageInstalls(appContext)
                    _uiState.update { state ->
                        state.copy(
                            downloadPhase = TeaUpdateDownloadPhase.ReadyToInstall(
                                apkFile = apkFile,
                                needsUnknownSourcesPermission = !canInstall,
                            ),
                        )
                    }
                    if (canInstall) {
                        TeaApkInstaller.launchInstallApk(appContext, apkFile).onFailure { err ->
                            _uiState.update { state ->
                                state.copy(
                                    downloadPhase = TeaUpdateDownloadPhase.Failed(
                                        err.message ?: "无法呼起系统安装器，请尝试用浏览器打开下载页",
                                    ),
                                )
                            }
                        }
                    }
                }.onFailure { err ->
                    _uiState.update { state ->
                        state.copy(
                            downloadPhase = TeaUpdateDownloadPhase.Failed(
                                err.message ?: "安装包下载失败，请重试或使用浏览器打开",
                            ),
                        )
                    }
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(downloadPhase = TeaUpdateDownloadPhase.Idle) }
            }
        }
    }

    /** 取消正在进行的 APK 下载任务。 */
    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update { it.copy(downloadPhase = TeaUpdateDownloadPhase.Idle) }
    }

    /**
     * 刷新未知来源安装权限状态；若已授权且文件就绪，立即呼起系统安装器。
     */
    fun refreshInstallPermissionAndInstall(): Boolean {
        val phase = _uiState.value.downloadPhase as? TeaUpdateDownloadPhase.ReadyToInstall ?: return false
        val canInstall = TeaApkInstaller.canRequestPackageInstalls(appContext)
        _uiState.update {
            it.copy(
                downloadPhase = phase.copy(needsUnknownSourcesPermission = !canInstall),
            )
        }
        if (!canInstall) return false

        TeaApkInstaller.launchInstallApk(appContext, phase.apkFile).onFailure { err ->
            _uiState.update {
                it.copy(
                    downloadPhase = TeaUpdateDownloadPhase.Failed(
                        err.message ?: "调起系统安装器失败，请稍后重试",
                    ),
                )
            }
            return false
        }
        return true
    }
}
