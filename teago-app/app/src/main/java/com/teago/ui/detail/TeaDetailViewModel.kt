package com.teago.ui.detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiChatMessage
import com.teago.data.ai.TeaAiKnowledgeStore
import com.teago.data.ai.TeaAiQuickCard
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.repository.TeaRepository
import com.teago.domain.GbCategoryWeights
import com.teago.domain.GbScoringEngine
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaCostSummary
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import com.teago.platform.TeaPhotoEncoder
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 详情页可单独替换或删除的照片槽位。 */
enum class DetailPhotoSlot(val label: String) {
    PACKAGING_FRONT("包装正面"),
    PACKAGING_BACK("包装背面"),
    DRY("干茶"),
    LIQUOR("汤色"),
    LEAF("茶底"),
}

/** 茶品详情页 UI 状态。 */
data class TeaDetailUiState(
    val tea: TeaItem? = null,
    val tastings: List<TastingSession> = emptyList(),
    val latestGbSession: TastingSession? = null,
    val bestBrewSession: TastingSession? = null,
    val weights: GbCategoryWeights? = null,
    val costSummary: TeaCostSummary? = null,
    val boundCodex: CodexTeaEntry? = null,
    val suggestedCodex: CodexTeaEntry? = null,
    val isUpdatingPhoto: Boolean = false,
    val photoError: String? = null,
    val aiQuickCard: TeaAiQuickCard? = null,
    val isGeneratingAiCard: Boolean = false,
    val aiCardError: String? = null,
    val aiMessages: List<TeaAiChatMessage> = emptyList(),
    val isSendingAiMessage: Boolean = false,
    val aiChatError: String? = null,
)

/**
 * 茶品详情页 ViewModel：
 * 聚合主卡信息、国标权数、品饮时间线、单图独立替换/删除、《中国茶图鉴》智能联动与 AI 问茶。
 */
class TeaDetailViewModel(
    private val repository: TeaRepository,
    private val photoEncoder: TeaPhotoEncoder,
    private val codexRepository: TeaCodexRepository,
    private val aiKnowledgeStore: TeaAiKnowledgeStore,
    private val aiAdvisorService: TeaAiAdvisorService,
    private val teaId: String,
) : ViewModel() {

    private data class PhotoActionState(
        val isUpdating: Boolean = false,
        val error: String? = null,
    )

    private data class AiState(
        val quickCard: TeaAiQuickCard? = null,
        val isGeneratingCard: Boolean = false,
        val cardError: String? = null,
        val messages: List<TeaAiChatMessage> = emptyList(),
        val isSendingMessage: Boolean = false,
        val chatError: String? = null,
    )

    private val photoActionState = MutableStateFlow(PhotoActionState())
    private val aiState = MutableStateFlow(AiState())

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { aiKnowledgeStore.load(teaId) }
            aiState.update {
                it.copy(
                    quickCard = cached.quickCard,
                    messages = cached.messages,
                )
            }
        }
    }

    val uiState: StateFlow<TeaDetailUiState> = combine(
        repository.observeTeaById(teaId),
        repository.observeTastingsForTea(teaId),
        photoActionState,
        aiState,
    ) { tea, tastings, photoState, ai ->
        val bound = tea?.let { codexRepository.findById(it.codexEntryId) }
        val suggested = if (tea != null && bound == null) {
            TeaCodexMatcher.matchBest(tea.name, tea.category, tea.origin, codexRepository.allTeas)?.entry
        } else {
            null
        }
        val refCodex = bound ?: suggested
        val latestGbSession = tastings.firstOrNull { it.evalMode == TastingEvalMode.GB_STANDARD }
        val bestBrewSession = tastings.firstOrNull { it.isBestBrew }
        val activeProfile = latestGbSession?.gbEvalProfile
            ?: tea?.let {
                GbScoringEngine.inferProfile(
                    category = it.category,
                    teaName = it.name,
                    codexGroup = refCodex?.group.orEmpty(),
                    codexSubCategory = refCodex?.subCategory.orEmpty(),
                )
            }
        TeaDetailUiState(
            tea = tea,
            tastings = tastings,
            latestGbSession = latestGbSession,
            bestBrewSession = bestBrewSession,
            weights = activeProfile?.let { GbScoringEngine.weightsFor(it) },
            costSummary = tea?.let { TeaCostCalculator.calculate(it.purchasePrice, it.netWeightG) },
            boundCodex = bound,
            suggestedCodex = suggested,
            isUpdatingPhoto = photoState.isUpdating,
            photoError = photoState.error,
            aiQuickCard = ai.quickCard,
            isGeneratingAiCard = ai.isGeneratingCard,
            aiCardError = ai.cardError,
            aiMessages = ai.messages,
            isSendingAiMessage = ai.isSendingMessage,
            aiChatError = ai.chatError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeaDetailUiState(),
    )

    fun updateStatus(status: TeaStatus) {
        viewModelScope.launch {
            repository.updateTeaStatus(teaId, status)
        }
    }

    /** 调用大模型生成或刷新当前茶品的结构化茶情速查卡并持久化。 */
    fun generateAiQuickCard() {
        val currentState = uiState.value
        val tea = currentState.tea ?: return
        if (currentState.isGeneratingAiCard) return
        val refCodex = currentState.boundCodex ?: currentState.suggestedCodex
        aiState.update { it.copy(isGeneratingCard = true, cardError = null) }
        viewModelScope.launch {
            aiAdvisorService.generateQuickCard(tea, refCodex)
                .onSuccess { card ->
                    withContext(Dispatchers.IO) {
                        aiKnowledgeStore.saveQuickCard(teaId, card)
                    }
                    aiState.update {
                        it.copy(
                            quickCard = card,
                            isGeneratingCard = false,
                            cardError = null,
                        )
                    }
                }
                .onFailure { err ->
                    aiState.update {
                        it.copy(
                            isGeneratingCard = false,
                            cardError = err.message ?: "AI 查询失败，请重试",
                        )
                    }
                }
        }
    }

    /** 发送多轮追问并按茶品持久化历史消息。 */
    fun sendAiQuestion(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val currentState = uiState.value
        val tea = currentState.tea ?: return
        if (currentState.isSendingAiMessage) return

        val refCodex = currentState.boundCodex ?: currentState.suggestedCodex
        val priorHistory = currentState.aiMessages
        val userMsg = TeaAiChatMessage(
            role = "user",
            content = clean,
            createdAt = Instant.now().toString(),
        )
        val withUser = priorHistory + userMsg
        aiState.update {
            it.copy(
                messages = withUser,
                isSendingMessage = true,
                chatError = null,
            )
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                aiKnowledgeStore.saveMessages(teaId, withUser)
            }
            aiAdvisorService.askQuestion(
                tea = tea,
                referenceCodex = refCodex,
                quickCard = aiState.value.quickCard,
                history = priorHistory,
                question = clean,
            )
                .onSuccess { reply ->
                    val assistantMsg = TeaAiChatMessage(
                        role = "assistant",
                        content = reply,
                        createdAt = Instant.now().toString(),
                    )
                    val full = aiState.value.messages + assistantMsg
                    withContext(Dispatchers.IO) {
                        aiKnowledgeStore.saveMessages(teaId, full)
                    }
                    aiState.update {
                        it.copy(
                            messages = full,
                            isSendingMessage = false,
                            chatError = null,
                        )
                    }
                }
                .onFailure { err ->
                    aiState.update {
                        it.copy(
                            isSendingMessage = false,
                            chatError = err.message ?: "AI 问答失败，请重试",
                        )
                    }
                }
        }
    }

    /** 清空当前茶品缓存的多轮对话记录（保留 AI 速查卡）。 */
    fun clearAiChatHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                aiKnowledgeStore.clearMessages(teaId)
            }
            aiState.update {
                it.copy(messages = emptyList(), chatError = null)
            }
        }
    }

    /** 在详情页直接拍照或从相册替换/补全指定槽位图片。 */
    fun replacePhoto(slot: DetailPhotoSlot, uri: Uri) {
        val currentTea = uiState.value.tea ?: return
        photoActionState.update { it.copy(isUpdating = true, error = null) }
        viewModelScope.launch {
            runCatching { photoEncoder.importAndCompress(uri) }
                .onSuccess { ref ->
                    val updated = applySlotChange(currentTea, slot, ref)
                    repository.saveTea(updated)
                    photoActionState.update { it.copy(isUpdating = false, error = null) }
                }
                .onFailure { err ->
                    photoActionState.update {
                        it.copy(isUpdating = false, error = err.message ?: "图片处理失败")
                    }
                }
        }
    }

    /** 在详情页删除指定槽位图片（同步清理首图引用并保存）。 */
    fun deletePhoto(slot: DetailPhotoSlot) {
        val currentTea = uiState.value.tea ?: return
        viewModelScope.launch {
            val updated = applySlotChange(currentTea, slot, null)
            repository.saveTea(updated)
        }
    }

    fun bindCodex(entry: CodexTeaEntry) {
        val currentTea = uiState.value.tea ?: return
        viewModelScope.launch {
            repository.saveTea(
                currentTea.copy(
                    codexEntryId = entry.id,
                    codexEntryName = entry.name,
                ),
            )
        }
    }

    fun unbindCodex() {
        val currentTea = uiState.value.tea ?: return
        viewModelScope.launch {
            repository.saveTea(
                currentTea.copy(
                    codexEntryId = "",
                    codexEntryName = "",
                ),
            )
        }
    }

    fun deleteTasting(sessionId: String) {
        viewModelScope.launch {
            repository.deleteTastingSession(sessionId, teaId)
        }
    }

    fun deleteTea(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.softDeleteTea(teaId)
            withContext(Dispatchers.IO) {
                aiKnowledgeStore.deleteForTea(teaId)
            }
            onDeleted()
        }
    }

    private fun applySlotChange(tea: TeaItem, slot: DetailPhotoSlot, newRef: String?): TeaItem {
        val pkgList = tea.packagingPhotoRefs.toMutableList()
        return when (slot) {
            DetailPhotoSlot.PACKAGING_FRONT -> {
                if (newRef == null) {
                    if (pkgList.isNotEmpty()) pkgList.removeAt(0)
                } else {
                    if (pkgList.isEmpty()) pkgList.add(newRef) else pkgList[0] = newRef
                }
                tea.copy(packagingPhotoRefs = pkgList.take(2))
            }
            DetailPhotoSlot.PACKAGING_BACK -> {
                if (newRef == null) {
                    if (pkgList.size > 1) pkgList.removeAt(1)
                } else {
                    when (pkgList.size) {
                        0 -> pkgList.add(newRef)
                        1 -> pkgList.add(newRef)
                        else -> pkgList[1] = newRef
                    }
                }
                tea.copy(packagingPhotoRefs = pkgList.take(2))
            }
            DetailPhotoSlot.DRY -> tea.copy(coverDryRef = newRef)
            DetailPhotoSlot.LIQUOR -> tea.copy(coverLiquorRef = newRef)
            DetailPhotoSlot.LEAF -> tea.copy(coverLeafRef = newRef)
        }
    }

    companion object {
        fun factory(
            repository: TeaRepository,
            photoEncoder: TeaPhotoEncoder,
            codexRepository: TeaCodexRepository,
            aiKnowledgeStore: TeaAiKnowledgeStore,
            aiAdvisorService: TeaAiAdvisorService,
            teaId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TeaDetailViewModel(
                    repository = repository,
                    photoEncoder = photoEncoder,
                    codexRepository = codexRepository,
                    aiKnowledgeStore = aiKnowledgeStore,
                    aiAdvisorService = aiAdvisorService,
                    teaId = teaId,
                ) as T
        }
    }
}
