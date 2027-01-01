package com.teago.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.sync.CommitResult
import com.teago.data.sync.QrPayload
import com.teago.data.sync.RestoreManifest
import com.teago.data.sync.SyncJsonMapper
import com.teago.data.sync.SyncProgressSnapshot
import com.teago.data.sync.TeaGoLanSyncClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 扫码同步阶段状态机。 */
sealed interface SyncPhase {
    data object Scanning : SyncPhase
    data object Connecting : SyncPhase
    data class Syncing(val snapshot: SyncProgressSnapshot) : SyncPhase
    data class RestoreConfirm(
        val payload: QrPayload.RestoreBundle,
        val baseUrl: String,
        val manifest: RestoreManifest,
    ) : SyncPhase
    data class Completed(val summaryText: String, val snapshot: SyncProgressSnapshot) : SyncPhase
    data class Failed(val message: String) : SyncPhase
}

/** 扫码同步 ViewModel：分流 teago-push-session 与 teago-restore-bundle。 */
class TeaGoSyncViewModel(
    private val syncClient: TeaGoLanSyncClient,
) : ViewModel() {

    private val _phase = MutableStateFlow<SyncPhase>(SyncPhase.Scanning)
    val phase: StateFlow<SyncPhase> = _phase.asStateFlow()

    fun onQrScanned(raw: String) {
        if (_phase.value !is SyncPhase.Scanning) return
        val payload = SyncJsonMapper.parseQrPayload(raw)
        if (payload == null) {
            _phase.value = SyncPhase.Failed("未能识别有效的 TeaGo 同步或恢复二维码")
            return
        }

        _phase.value = SyncPhase.Connecting
        viewModelScope.launch {
            runCatching {
                val (baseUrl, vaultName) = syncClient.probeFastestBaseUrl(payload.candidateBaseUrls)
                when (payload) {
                    is QrPayload.PushSession -> {
                        var lastSnapshot = SyncProgressSnapshot(vaultName = vaultName)
                        val result: CommitResult = syncClient.pushAllToObsidian(
                            payload = payload,
                            baseUrl = baseUrl,
                            vaultName = vaultName,
                            onProgress = { snap ->
                                lastSnapshot = snap
                                _phase.value = SyncPhase.Syncing(snap)
                            },
                        )
                        val missingSuffix = if (lastSnapshot.missingLocalMediaCount > 0) {
                            "，跳过 ${lastSnapshot.missingLocalMediaCount} 张本地缺失图"
                        } else {
                            ""
                        }
                        _phase.value = SyncPhase.Completed(
                            summaryText = "已同步至 $vaultName：新建 ${result.createdNotes} 篇，更新 ${result.updatedNotes} 篇，评测 ${result.syncedTastingCount} 条$missingSuffix",
                            snapshot = lastSnapshot,
                        )
                    }
                    is QrPayload.RestoreBundle -> {
                        val manifest = syncClient.fetchRestoreManifest(payload, baseUrl)
                        _phase.value = SyncPhase.RestoreConfirm(payload, baseUrl, manifest)
                    }
                }
            }.onFailure { err ->
                _phase.value = SyncPhase.Failed(err.message ?: "局域网同步失败")
            }
        }
    }

    fun confirmRestore() {
        val current = _phase.value as? SyncPhase.RestoreConfirm ?: return
        viewModelScope.launch {
            runCatching {
                var lastSnapshot = SyncProgressSnapshot(vaultName = current.manifest.vaultName)
                val restoredCount = syncClient.executeRestore(
                    payload = current.payload,
                    baseUrl = current.baseUrl,
                    manifest = current.manifest,
                    onProgress = { snap ->
                        lastSnapshot = snap
                        _phase.value = SyncPhase.Syncing(snap)
                    },
                )
                _phase.value = SyncPhase.Completed(
                    summaryText = "已从 ${current.manifest.vaultName} 恢复 $restoredCount 款茶卡到本地",
                    snapshot = lastSnapshot,
                )
            }.onFailure { err ->
                _phase.value = SyncPhase.Failed(err.message ?: "恢复失败")
            }
        }
    }

    fun retryScan() {
        _phase.update { SyncPhase.Scanning }
    }

    companion object {
        fun factory(syncClient: TeaGoLanSyncClient): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TeaGoSyncViewModel(syncClient) as T
            }
    }
}
