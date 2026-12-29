package com.teago.ui.identify

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.ai.TeaAiChatMessage
import com.teago.data.ai.TeaAiSettingsStore
import com.teago.data.ai.TeaQuickIdentifyResult
import com.teago.data.ai.TeaQuickIdentifyService
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus
import com.teago.platform.TeaPhotoEncoder
import com.teago.ui.form.TeaFormPrefillDraft
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 桌面快捷「快速识茶」页面 UI 状态（临时照片阅后即焚，不写入数据库）。
 */
data class QuickIdentifyUiState(
    val tempPhotoFiles: List<File> = emptyList(),
    val isLoadingPhoto: Boolean = false,
    val isIdentifying: Boolean = false,
    val result: TeaQuickIdentifyResult? = null,
    val matchedCodex: CodexTeaEntry? = null,
    val errorMessage: String? = null,
    val chatMessages: List<TeaAiChatMessage> = emptyList(),
    val isChatSending: Boolean = false,
    val chatErrorMessage: String? = null,
    val isPreparingCabinetTransfer: Boolean = false,
)

/**
 * 「快速识茶」ViewModel：
 * - 管理 `cacheDir/camera/quick_id/` 下的临时拍照/相册图片（最多 2 张）；
 * - 调起 `TeaQuickIdentifyService` 执行包装/干茶/茶汤通用识茶，并匹配本地《中国茶图鉴》词条；
 * - 支持基于识茶上下文继续向 AI 追问；
 * - 仅在用户点击「收入茶柜 / 收入种草」时通过 `TeaPhotoEncoder` 压缩持久化为 `media:<sha256>`，退出页面即清理临时文件。
 */
class QuickIdentifyViewModel(
    context: Context,
    private val quickIdentifyService: TeaQuickIdentifyService,
    private val aiSettingsStore: TeaAiSettingsStore,
    private val photoEncoder: TeaPhotoEncoder,
    private val codexRepository: TeaCodexRepository,
) : ViewModel() {

    private val appContext = context.applicationContext
    private val _uiState = MutableStateFlow(QuickIdentifyUiState())
    val uiState: StateFlow<QuickIdentifyUiState> = _uiState.asStateFlow()

    private var autoCameraConsumed = false
    private var identifyJob: Job? = null

    /** 消费一次性的自动拉起相机标记，避免屏幕旋转等配置变更重复弹出相机。 */
    fun consumeAutoCameraTrigger(): Boolean {
        if (autoCameraConsumed) return false
        autoCameraConsumed = true
        return true
    }

    /** 在 FileProvider 允许的 `cacheDir/camera/quick_id/` 目录下生成临时拍照文件。 */
    fun createTempCameraFile(): File {
        val dir = File(appContext.cacheDir, QUICK_ID_DIR_PATH).apply { mkdirs() }
        return File(dir, "qid_${System.currentTimeMillis()}.jpg")
    }

    /** 处理系统相机拍照回调：校验文件有效后加入临时列表并自动开始识茶。 */
    fun onPhotoCaptured(file: File) {
        if (!file.exists() || file.length() <= 0L) {
            runCatching { file.delete() }
            _uiState.update { it.copy(errorMessage = "未获取到拍摄照片，请重试") }
            return
        }
        appendTempPhotoAndIdentify(file)
    }

    /** 处理相册选图回调：先拷贝到私有缓存目录避免 URI 临时权限失效，再自动开始识茶。 */
    fun onPhotoPickedFromGallery(uri: Uri) {
        if (_uiState.value.tempPhotoFiles.size >= 2 || _uiState.value.isLoadingPhoto) return
        _uiState.update { it.copy(isLoadingPhoto = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val dir = File(appContext.cacheDir, QUICK_ID_DIR_PATH).apply { mkdirs() }
                    val target = File(dir, "qid_pick_${System.currentTimeMillis()}.jpg")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("无法读取所选图片")
                    check(target.exists() && target.length() > 0L) { "所选图片为空，请重选" }
                    target
                }
            }.onSuccess { copied ->
                _uiState.update { it.copy(isLoadingPhoto = false) }
                appendTempPhotoAndIdentify(copied)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingPhoto = false,
                        errorMessage = err.message ?: "读取相册图片失败，请重试",
                    )
                }
            }
        }
    }

    /** 移除指定临时照片；若仍有照片则保留页面由用户按需重识，清空则重置为初始态。 */
    fun removePhoto(file: File) {
        identifyJob?.cancel()
        runCatching { file.delete() }
        _uiState.update { cur ->
            val remaining = cur.tempPhotoFiles.filterNot { it.absolutePath == file.absolutePath }
            if (remaining.isEmpty()) {
                QuickIdentifyUiState()
            } else {
                cur.copy(
                    tempPhotoFiles = remaining,
                    isIdentifying = false,
                    result = null,
                    matchedCodex = null,
                    errorMessage = null,
                    chatMessages = emptyList(),
                    chatErrorMessage = null,
                )
            }
        }
    }

    /** 清空当前所有临时图片并准备重新拍摄。 */
    fun resetForRetake() {
        identifyJob?.cancel()
        deleteFiles(_uiState.value.tempPhotoFiles)
        _uiState.value = QuickIdentifyUiState()
    }

    /** 退出识茶页时立即清理本次会话的临时照片与状态（确保阅后即焚）。 */
    fun cleanupSessionTempFiles() {
        identifyJob?.cancel()
        deleteFiles(_uiState.value.tempPhotoFiles)
        cleanupExpiredTempFiles()
        _uiState.value = QuickIdentifyUiState()
    }

    /** 对当前已拍的 1~2 张照片发起通用识茶请求。 */
    fun identifyCurrentPhotos() {
        val files = _uiState.value.tempPhotoFiles.filter { it.exists() && it.length() > 0L }
        if (files.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "请先拍照或从相册选择茶叶照片") }
            return
        }
        if (!aiSettingsStore.settings.value.isConfigured) {
            _uiState.update {
                it.copy(
                    isIdentifying = false,
                    errorMessage = "尚未配置 AI 视觉模型，请先点右上角「AI 设置」填写 API Key 与多模态模型后重试",
                )
            }
            return
        }

        identifyJob?.cancel()
        _uiState.update {
            it.copy(
                isIdentifying = true,
                errorMessage = null,
                chatErrorMessage = null,
            )
        }
        identifyJob = viewModelScope.launch {
            quickIdentifyService.identifyFromFiles(files)
                .onSuccess { identified ->
                    val matched = if (identified.isTeaRelated) {
                        TeaCodexMatcher.matchBest(
                            teaName = identified.teaName,
                            category = identified.category ?: TeaCategory.OOLONG,
                            origin = identified.origin.orEmpty(),
                            entries = codexRepository.allTeas,
                        )?.entry
                    } else {
                        null
                    }
                    _uiState.update {
                        it.copy(
                            isIdentifying = false,
                            result = identified,
                            matchedCodex = matched,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isIdentifying = false,
                            errorMessage = err.message ?: "识茶失败，请检查网络或重试",
                        )
                    }
                }
        }
    }

    /** 基于本次识茶结果继续向 AI 提问。 */
    fun askFollowUp(question: String) {
        val cur = _uiState.value
        val identified = cur.result ?: return
        val clean = question.trim()
        if (clean.isEmpty() || cur.isChatSending) return

        val historyBefore = cur.chatMessages
        val userMsg = TeaAiChatMessage(
            role = "user",
            content = clean,
            createdAt = Instant.now().toString(),
        )
        _uiState.update {
            it.copy(
                chatMessages = historyBefore + userMsg,
                isChatSending = true,
                chatErrorMessage = null,
            )
        }

        viewModelScope.launch {
            quickIdentifyService.askFollowUp(
                result = identified,
                referenceCodex = cur.matchedCodex,
                history = historyBefore,
                question = clean,
            ).onSuccess { answer ->
                val aiMsg = TeaAiChatMessage(
                    role = "assistant",
                    content = answer,
                    createdAt = Instant.now().toString(),
                )
                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages + aiMsg,
                        isChatSending = false,
                        chatErrorMessage = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isChatSending = false,
                        chatErrorMessage = err.message ?: "AI 追问失败，请重试",
                    )
                }
            }
        }
    }

    fun clearChat() {
        _uiState.update { it.copy(chatMessages = emptyList(), chatErrorMessage = null) }
    }

    /**
     * 将当前临时照片正式压缩持久化为 `media:<sha256>`，并构建预填草稿跳转新建茶卡。
     * 必须先完成压缩持久化再退出当前页，避免 `onCleared` 提前清理临时文件。
     */
    fun transferToTeaForm(
        targetStatus: TeaStatus,
        onReady: (TeaFormPrefillDraft) -> Unit,
    ) {
        val cur = _uiState.value
        if (cur.isPreparingCabinetTransfer) return
        val files = cur.tempPhotoFiles.filter { it.exists() && it.length() > 0L }.take(2)
        if (files.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "暂无可收入茶柜的照片") }
            return
        }

        _uiState.update { it.copy(isPreparingCabinetTransfer = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val refs = ArrayList<String>(files.size)
                for (file in files) {
                    refs += photoEncoder.importAndCompress(Uri.fromFile(file))
                }
                val res = cur.result
                val codex = cur.matchedCodex
                val cleanName = res?.takeIf { it.isTeaRelated }?.teaName
                    ?.removePrefix("疑似")
                    ?.trim()
                    .orEmpty()
                TeaFormPrefillDraft(
                    status = targetStatus,
                    name = cleanName,
                    category = res?.category ?: codex?.teaCategory,
                    brand = res?.brand.orEmpty(),
                    origin = res?.origin?.takeIf { it.isNotBlank() } ?: codex?.origin.orEmpty(),
                    harvestYear = res?.harvestYear,
                    standardCode = res?.standardCode.orEmpty(),
                    grade = res?.grade.orEmpty(),
                    netWeightG = res?.netWeightG,
                    ingredients = res?.ingredients.orEmpty(),
                    productionLicense = res?.productionLicense.orEmpty(),
                    manufacturer = res?.manufacturer.orEmpty(),
                    manufacturerAddress = res?.manufacturerAddress.orEmpty(),
                    rawMaterialDate = res?.rawMaterialDate.orEmpty(),
                    productionDate = res?.productionDate.orEmpty(),
                    shelfLife = res?.shelfLife.orEmpty(),
                    storageCondition = res?.storageCondition.orEmpty(),
                    codexEntryId = codex?.id.orEmpty(),
                    codexEntryName = codex?.name.orEmpty(),
                    packagingPhotoRefs = refs,
                )
            }.onSuccess { draft ->
                _uiState.update { it.copy(isPreparingCabinetTransfer = false) }
                onReady(draft)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPreparingCabinetTransfer = false,
                        errorMessage = err.message ?: "导入茶卡照片失败，请重试",
                    )
                }
            }
        }
    }

    private fun appendTempPhotoAndIdentify(file: File) {
        _uiState.update { cur ->
            val updated = (cur.tempPhotoFiles + file).distinctBy { it.absolutePath }.take(2)
            cur.copy(
                tempPhotoFiles = updated,
                result = null,
                matchedCodex = null,
                errorMessage = null,
                chatMessages = emptyList(),
                chatErrorMessage = null,
            )
        }
        identifyCurrentPhotos()
    }

    override fun onCleared() {
        super.onCleared()
        identifyJob?.cancel()
        deleteFiles(_uiState.value.tempPhotoFiles)
        cleanupExpiredTempFiles()
    }

    private fun deleteFiles(files: List<File>) {
        files.forEach { f ->
            runCatching {
                if (f.exists()) f.delete()
            }
        }
    }

    private fun cleanupExpiredTempFiles() {
        val dir = File(appContext.cacheDir, QUICK_ID_DIR_PATH)
        if (!dir.exists()) return
        val cutoff = System.currentTimeMillis() - STALE_TEMP_AGE_MS
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) {
                runCatching { f.delete() }
            }
        }
    }

    companion object {
        private const val QUICK_ID_DIR_PATH = "camera/quick_id"
        private const val STALE_TEMP_AGE_MS = 60L * 60L * 1000L

        fun factory(
            context: Context,
            quickIdentifyService: TeaQuickIdentifyService,
            aiSettingsStore: TeaAiSettingsStore,
            photoEncoder: TeaPhotoEncoder,
            codexRepository: TeaCodexRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                QuickIdentifyViewModel(
                    context = context,
                    quickIdentifyService = quickIdentifyService,
                    aiSettingsStore = aiSettingsStore,
                    photoEncoder = photoEncoder,
                    codexRepository = codexRepository,
                ) as T
        }
    }
}
