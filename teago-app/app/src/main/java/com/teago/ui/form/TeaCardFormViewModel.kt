package com.teago.ui.form

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.teago.data.ai.TeaAiSettingsStore
import com.teago.data.ai.TeaPackagingExtract
import com.teago.data.ai.TeaPackagingVisionService
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.repository.TeaRepository
import com.teago.domain.StandardPreset
import com.teago.domain.TeaCategory
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaCostSummary
import com.teago.domain.TeaDictionaries
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import com.teago.platform.TeaPhotoEncoder
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 从「快速识茶」一键收入茶柜时携带的表单预填草稿（照片已压缩持久化为 `media:<sha256>`）。 */
data class TeaFormPrefillDraft(
    val status: TeaStatus = TeaStatus.DRINKING,
    val name: String = "",
    val category: TeaCategory? = null,
    val brand: String = "",
    val origin: String = "",
    val harvestYear: Int? = null,
    val standardCode: String = "",
    val grade: String = "",
    val netWeightG: Double? = null,
    val ingredients: String = "",
    val productionLicense: String = "",
    val manufacturer: String = "",
    val manufacturerAddress: String = "",
    val rawMaterialDate: String = "",
    val productionDate: String = "",
    val shelfLife: String = "",
    val storageCondition: String = "",
    val codexEntryId: String = "",
    val codexEntryName: String = "",
    val purchaseChannel: String = "",
    val craftFeatures: String = "",
    val packagingPhotoRefs: List<String> = emptyList(),
)

/** 新建/编辑茶卡表单状态。 */
data class TeaCardFormUiState(
    val editingTeaId: String? = null,
    val status: TeaStatus = TeaStatus.DRINKING,
    val name: String = "",
    val category: TeaCategory = TeaCategory.OOLONG,
    val brand: String = "",
    val origin: String = "",
    val harvestYearText: String = "",
    val craftFeatures: String = "",
    val standardCode: String = "",
    val grade: String = "",
    val purchasePriceText: String = "",
    val netWeightText: String = "",
    val purchaseChannel: String = "",
    val ingredients: String = "",
    val productionLicense: String = "",
    val manufacturer: String = "",
    val manufacturerAddress: String = "",
    val rawMaterialDate: String = "",
    val productionDate: String = "",
    val shelfLife: String = "",
    val storageCondition: String = "",
    val codexEntryId: String = "",
    val codexEntryName: String = "",
    val suggestedCodex: CodexTeaEntry? = null,
    val isDetailExpanded: Boolean = false,
    val nameError: String? = null,
    val isSaving: Boolean = false,
    val packagingPhotoRefs: List<String> = emptyList(),
    val isImportingPhoto: Boolean = false,
    val isRecognizing: Boolean = false,
    val isAiConfigured: Boolean = false,
    val aiStatusMessage: String? = null,
    val aiErrorMessage: String? = null,
    val categoryTouchedByUser: Boolean = false,
) {
    val orderedStandardPresets: List<StandardPreset>
        get() = TeaDictionaries.orderedStandardsFor(category)

    val costSummary: TeaCostSummary?
        get() = TeaCostCalculator.calculate(
            purchasePrice = purchasePriceText.toDoubleOrNull(),
            netWeightG = netWeightText.toDoubleOrNull(),
        )

    /** 统计已填写的包装详细标签项数。 */
    val filledDetailCount: Int
        get() = listOf(
            ingredients,
            productionLicense,
            manufacturer,
            manufacturerAddress,
            rawMaterialDate,
            productionDate,
            shelfLife,
            storageCondition,
        ).count { it.isNotBlank() }
}

/** 新建/编辑茶卡 ViewModel：持久化保存 1~2 张包装图（≤1600px WebP），并支持 AI 自动补全 16 项档案字段。 */
class TeaCardFormViewModel(
    private val repository: TeaRepository,
    private val visionService: TeaPackagingVisionService,
    private val aiSettingsStore: TeaAiSettingsStore,
    private val photoEncoder: TeaPhotoEncoder,
    private val codexRepository: TeaCodexRepository,
    teaId: String?,
    prefillCodexId: String? = null,
    prefillDraft: TeaFormPrefillDraft? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeaCardFormUiState(editingTeaId = teaId))
    val uiState: StateFlow<TeaCardFormUiState> = _uiState.asStateFlow()

    private var existingItem: TeaItem? = null
    private var autoCameraConsumed = false
    private var autoRecognizeConsumed = false

    init {
        viewModelScope.launch {
            aiSettingsStore.settings.collect { settings ->
                _uiState.update { it.copy(isAiConfigured = settings.isConfigured) }
            }
        }
        if (teaId != null) {
            viewModelScope.launch {
                val loaded = repository.getTeaById(teaId)
                if (loaded != null) {
                    existingItem = loaded
                    _uiState.update {
                        it.copy(
                            editingTeaId = loaded.teaId,
                            status = loaded.status,
                            name = loaded.name,
                            category = loaded.category,
                            brand = loaded.brand,
                            origin = loaded.origin,
                            harvestYearText = loaded.harvestYear?.toString() ?: "",
                            craftFeatures = loaded.craftFeatures,
                            standardCode = loaded.standardCode,
                            grade = loaded.grade,
                            purchasePriceText = loaded.purchasePrice?.let(::formatNum) ?: "",
                            netWeightText = loaded.netWeightG?.let(::formatNum) ?: "",
                            purchaseChannel = loaded.purchaseChannel,
                            packagingPhotoRefs = loaded.packagingPhotoRefs.take(2),
                            ingredients = loaded.ingredients,
                            productionLicense = loaded.productionLicense,
                            manufacturer = loaded.manufacturer,
                            manufacturerAddress = loaded.manufacturerAddress,
                            rawMaterialDate = loaded.rawMaterialDate,
                            productionDate = loaded.productionDate,
                            shelfLife = loaded.shelfLife,
                            storageCondition = loaded.storageCondition,
                            codexEntryId = loaded.codexEntryId,
                            codexEntryName = loaded.codexEntryName,
                            isDetailExpanded = loaded.hasPackagingDetails,
                        )
                    }
                    refreshCodexSuggestion()
                }
            }
        } else if (prefillDraft != null) {
            val hasDetails = listOf(
                prefillDraft.ingredients,
                prefillDraft.productionLicense,
                prefillDraft.manufacturer,
                prefillDraft.manufacturerAddress,
                prefillDraft.rawMaterialDate,
                prefillDraft.productionDate,
                prefillDraft.shelfLife,
                prefillDraft.storageCondition,
            ).any { it.isNotBlank() }
            _uiState.update {
                it.copy(
                    status = prefillDraft.status,
                    name = prefillDraft.name,
                    category = prefillDraft.category ?: it.category,
                    brand = prefillDraft.brand,
                    origin = prefillDraft.origin,
                    harvestYearText = prefillDraft.harvestYear?.toString() ?: "",
                    craftFeatures = prefillDraft.craftFeatures,
                    standardCode = prefillDraft.standardCode,
                    grade = prefillDraft.grade,
                    netWeightText = prefillDraft.netWeightG?.let(::formatNum) ?: "",
                    purchaseChannel = prefillDraft.purchaseChannel,
                    ingredients = prefillDraft.ingredients,
                    productionLicense = prefillDraft.productionLicense,
                    manufacturer = prefillDraft.manufacturer,
                    manufacturerAddress = prefillDraft.manufacturerAddress,
                    rawMaterialDate = prefillDraft.rawMaterialDate,
                    productionDate = prefillDraft.productionDate,
                    shelfLife = prefillDraft.shelfLife,
                    storageCondition = prefillDraft.storageCondition,
                    codexEntryId = prefillDraft.codexEntryId,
                    codexEntryName = prefillDraft.codexEntryName,
                    packagingPhotoRefs = prefillDraft.packagingPhotoRefs.take(2),
                    isDetailExpanded = hasDetails,
                    categoryTouchedByUser = prefillDraft.category != null,
                )
            }
            refreshCodexSuggestion()
        } else if (!prefillCodexId.isNullOrBlank()) {
            codexRepository.findById(prefillCodexId)?.let { entry ->
                _uiState.update {
                    it.copy(
                        name = entry.name,
                        category = entry.teaCategory ?: it.category,
                        origin = entry.origin,
                        codexEntryId = entry.id,
                        codexEntryName = entry.name,
                    )
                }
            }
        }
    }

    /** 消费一次性的自动拉起相机标记，避免配置变更重复拉起系统相机。 */
    fun consumeAutoCameraTrigger(): Boolean {
        if (autoCameraConsumed) return false
        autoCameraConsumed = true
        return true
    }

    fun setStatus(status: TeaStatus) = _uiState.update { it.copy(status = status) }
    fun setName(name: String) {
        _uiState.update { it.copy(name = name, nameError = null) }
        refreshCodexSuggestion()
    }
    fun setCategory(category: TeaCategory) {
        _uiState.update { it.copy(category = category, categoryTouchedByUser = true) }
        refreshCodexSuggestion()
    }
    fun setBrand(brand: String) = _uiState.update { it.copy(brand = brand) }
    fun setOrigin(origin: String) {
        _uiState.update { it.copy(origin = origin) }
        refreshCodexSuggestion()
    }

    fun bindCodex(entry: CodexTeaEntry) {
        _uiState.update { cur ->
            val nextName = cur.name.ifBlank { entry.name }
            val nextCategory = if (!cur.categoryTouchedByUser && cur.editingTeaId == null && entry.teaCategory != null) {
                entry.teaCategory
            } else {
                cur.category
            }
            val nextOrigin = cur.origin.ifBlank { entry.origin }
            cur.copy(
                name = nextName,
                nameError = if (nextName.isNotBlank()) null else cur.nameError,
                category = nextCategory,
                origin = nextOrigin,
                codexEntryId = entry.id,
                codexEntryName = entry.name,
                suggestedCodex = null,
            )
        }
    }

    fun unbindCodex() {
        _uiState.update { it.copy(codexEntryId = "", codexEntryName = "") }
        refreshCodexSuggestion()
    }

    private fun refreshCodexSuggestion() {
        val cur = _uiState.value
        if (cur.codexEntryId.isNotBlank()) return
        val match = TeaCodexMatcher.matchBest(
            teaName = cur.name,
            category = cur.category,
            origin = cur.origin,
            entries = codexRepository.allTeas,
        )?.entry
        _uiState.update { it.copy(suggestedCodex = match) }
    }
    fun setHarvestYear(year: String) = _uiState.update { it.copy(harvestYearText = year.filter(Char::isDigit).take(4)) }
    fun setCraftFeatures(features: String) = _uiState.update { it.copy(craftFeatures = features) }
    fun toggleCraftFeaturePreset(tag: String) {
        _uiState.update { state ->
            val tokens = state.craftFeatures.split(Regex("[\\s,，、/]+")).filter { it.isNotBlank() }.toMutableList()
            if (tokens.contains(tag)) tokens.remove(tag) else tokens.add(tag)
            state.copy(craftFeatures = tokens.joinToString(" "))
        }
    }
    fun setStandardCode(code: String) = _uiState.update { it.copy(standardCode = code) }
    fun setGrade(grade: String) = _uiState.update { it.copy(grade = if (it.grade == grade) "" else grade) }
    fun setPurchasePrice(price: String) = _uiState.update { it.copy(purchasePriceText = price) }
    fun setNetWeight(weight: String) = _uiState.update { it.copy(netWeightText = weight) }
    fun setPurchaseChannel(channel: String) = _uiState.update { it.copy(purchaseChannel = channel) }
    fun selectPurchaseChannelPreset(channel: String) =
        _uiState.update { it.copy(purchaseChannel = if (it.purchaseChannel == channel) "" else channel) }
    fun setIngredients(v: String) = _uiState.update { it.copy(ingredients = v) }
    fun setProductionLicense(v: String) = _uiState.update { it.copy(productionLicense = v) }
    fun setManufacturer(v: String) = _uiState.update { it.copy(manufacturer = v) }
    fun setManufacturerAddress(v: String) = _uiState.update { it.copy(manufacturerAddress = v) }
    fun setRawMaterialDate(v: String) = _uiState.update { it.copy(rawMaterialDate = v) }
    fun setProductionDate(v: String) = _uiState.update { it.copy(productionDate = v) }
    fun setShelfLife(v: String) = _uiState.update { it.copy(shelfLife = v) }
    fun setStorageCondition(v: String) = _uiState.update { it.copy(storageCondition = v) }
    fun toggleDetailExpanded() = _uiState.update { it.copy(isDetailExpanded = !it.isDetailExpanded) }

    /** 将拍摄或选中的包装照片按 EXIF 摆正压缩为 WebP，生成内容寻址 `media:<sha256>`，可选首次自动识图。 */
    fun addPackagingPhoto(uri: Uri, autoRecognizeIfFirst: Boolean = false) {
        if (_uiState.value.packagingPhotoRefs.size >= 2 || _uiState.value.isImportingPhoto) return
        _uiState.update { it.copy(isImportingPhoto = true, aiErrorMessage = null, aiStatusMessage = null) }
        viewModelScope.launch {
            runCatching { photoEncoder.importAndCompress(uri) }
                .onSuccess { mediaRef ->
                    _uiState.update { state ->
                        val updated = (state.packagingPhotoRefs + mediaRef).distinct().take(2)
                        state.copy(packagingPhotoRefs = updated, isImportingPhoto = false)
                    }
                    if (autoRecognizeIfFirst && !autoRecognizeConsumed) {
                        autoRecognizeConsumed = true
                        if (aiSettingsStore.settings.value.isConfigured) {
                            recognizePackaging()
                        } else {
                            _uiState.update {
                                it.copy(aiStatusMessage = "已导入包装照；前往首页右上角设置（⚙️）配置 AI 后可自动识图填表")
                            }
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isImportingPhoto = false,
                            aiErrorMessage = err.message ?: "包装照片压缩失败，请重试",
                        )
                    }
                }
        }
    }

    fun removePackagingPhoto(mediaRef: String) {
        _uiState.update { state ->
            state.copy(packagingPhotoRefs = state.packagingPhotoRefs - mediaRef, aiErrorMessage = null)
        }
    }

    /** 调用视觉模型识别包装文字，仅自动补齐当前为空的字段，保留已手填内容。 */
    fun recognizePackaging() {
        if (!aiSettingsStore.settings.value.isConfigured) {
            _uiState.update {
                it.copy(aiErrorMessage = "请先返回首页右上角设置（⚙️）完成 AI 识图配置")
            }
            return
        }
        val refs = _uiState.value.packagingPhotoRefs
        if (refs.isEmpty() || _uiState.value.isRecognizing) return

        val files = refs.mapNotNull { photoEncoder.resolveMediaFile(it) }
        if (files.isEmpty()) {
            _uiState.update { it.copy(aiErrorMessage = "本地包装照片文件不存在，请重新拍摄") }
            return
        }

        _uiState.update { it.copy(isRecognizing = true, aiErrorMessage = null, aiStatusMessage = null) }
        viewModelScope.launch {
            visionService.extractFromPackagingFiles(files)
                .onSuccess { ext ->
                    applyPackagingExtract(
                        ext = ext,
                        emptyHint = "未提取到新的可填入字段，可补拍背面标签后重试",
                    )
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRecognizing = false,
                            aiErrorMessage = err.message ?: "包装识图失败，请重试",
                        )
                    }
                }
        }
    }

    /** 网页版免费 AI 兜底：解析粘贴的 JSON 并仅补齐当前为空的字段，保留已手填内容。 */
    fun importPackagingJson(rawText: String, onSuccess: () -> Unit = {}) {
        val result = runCatching {
            TeaPackagingVisionService.parsePackagingExtractJson(rawText)
        }
        result.onSuccess { ext ->
            applyPackagingExtract(
                ext = ext,
                emptyHint = "JSON 已解析，但所有目标字段均已有手填内容或为 null",
            )
            onSuccess()
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    aiErrorMessage = err.message ?: "JSON 解析失败，请检查粘贴内容",
                    aiStatusMessage = null,
                )
            }
        }
    }

    private fun applyPackagingExtract(
        ext: TeaPackagingExtract,
        emptyHint: String,
    ) {
        var filledCount = 0
        var filledDetailCount = 0
        fun fillText(curVal: String, extVal: String?, isDetail: Boolean = false): String {
            return if (curVal.isBlank() && !extVal.isNullOrBlank()) {
                filledCount++
                if (isDetail) filledDetailCount++
                extVal
            } else {
                curVal
            }
        }

        _uiState.update { cur ->
            val nextName = fillText(cur.name, ext.name)
            val nextCategory = if (!cur.categoryTouchedByUser && cur.editingTeaId == null && ext.category != null) {
                filledCount++
                ext.category
            } else {
                cur.category
            }
            val nextBrand = fillText(cur.brand, ext.brand)
            val nextOrigin = fillText(cur.origin, ext.origin)
            val nextYear = if (cur.harvestYearText.isBlank() && ext.harvestYear != null) {
                filledCount++
                ext.harvestYear.toString()
            } else {
                cur.harvestYearText
            }
            val nextCraft = fillText(cur.craftFeatures, ext.craftFeatures)
            val nextStd = fillText(cur.standardCode, ext.standardCode)
            val nextGrade = fillText(cur.grade, ext.grade)
            val nextWeight = if (cur.netWeightText.isBlank() && ext.netWeightG != null) {
                filledCount++
                formatNum(ext.netWeightG)
            } else {
                cur.netWeightText
            }

            val nextIngredients = fillText(cur.ingredients, ext.ingredients, isDetail = true)
            val nextLicense = fillText(cur.productionLicense, ext.productionLicense, isDetail = true)
            val nextManufacturer = fillText(cur.manufacturer, ext.manufacturer, isDetail = true)
            val nextAddress = fillText(cur.manufacturerAddress, ext.manufacturerAddress, isDetail = true)
            val nextRawDate = fillText(cur.rawMaterialDate, ext.rawMaterialDate, isDetail = true)
            val nextProdDate = fillText(cur.productionDate, ext.productionDate, isDetail = true)
            val nextShelfLife = fillText(cur.shelfLife, ext.shelfLife, isDetail = true)
            val nextStorage = fillText(cur.storageCondition, ext.storageCondition, isDetail = true)

            val msg = if (filledCount > 0) {
                "已识别并自动填入 $filledCount 项（已有手填内容已保留）"
            } else {
                emptyHint
            }
            cur.copy(
                name = nextName,
                nameError = if (nextName.isNotBlank()) null else cur.nameError,
                category = nextCategory,
                brand = nextBrand,
                origin = nextOrigin,
                harvestYearText = nextYear,
                craftFeatures = nextCraft,
                standardCode = nextStd,
                grade = nextGrade,
                netWeightText = nextWeight,
                ingredients = nextIngredients,
                productionLicense = nextLicense,
                manufacturer = nextManufacturer,
                manufacturerAddress = nextAddress,
                rawMaterialDate = nextRawDate,
                productionDate = nextProdDate,
                shelfLife = nextShelfLife,
                storageCondition = nextStorage,
                isDetailExpanded = cur.isDetailExpanded || filledDetailCount > 0,
                isRecognizing = false,
                aiStatusMessage = msg,
                aiErrorMessage = null,
            )
        }
        refreshCodexSuggestion()
    }

    fun save(onSaved: (String) -> Unit) {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = "请输入茶品名称") }
            return
        }
        val netG = current.netWeightText.toDoubleOrNull()
        val targetId = current.editingTeaId ?: TeaRepository.newTeaId()
        val now = Instant.now().toString()

        val item = (existingItem ?: TeaItem(
            teaId = targetId,
            name = trimmedName,
            category = current.category,
            status = current.status,
            createdAt = now,
            updatedAt = now,
        )).copy(
            name = trimmedName,
            category = current.category,
            status = current.status,
            brand = current.brand.trim(),
            origin = current.origin.trim(),
            harvestYear = current.harvestYearText.toIntOrNull(),
            craftFeatures = current.craftFeatures.trim(),
            standardCode = current.standardCode.trim(),
            grade = current.grade.trim(),
            purchasePrice = current.purchasePriceText.toDoubleOrNull(),
            netWeightG = netG,
            remainingWeightG = null,
            purchaseChannel = current.purchaseChannel.trim(),
            packagingPhotoRefs = current.packagingPhotoRefs.take(2),
            ingredients = current.ingredients.trim(),
            productionLicense = current.productionLicense.trim(),
            manufacturer = current.manufacturer.trim(),
            manufacturerAddress = current.manufacturerAddress.trim(),
            rawMaterialDate = current.rawMaterialDate.trim(),
            productionDate = current.productionDate.trim(),
            shelfLife = current.shelfLife.trim(),
            storageCondition = current.storageCondition.trim(),
            codexEntryId = current.codexEntryId,
            codexEntryName = current.codexEntryName,
        )

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveTea(item)
            _uiState.update { it.copy(isSaving = false) }
            onSaved(targetId)
        }
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

    companion object {
        fun factory(
            repository: TeaRepository,
            visionService: TeaPackagingVisionService,
            aiSettingsStore: TeaAiSettingsStore,
            photoEncoder: TeaPhotoEncoder,
            codexRepository: TeaCodexRepository,
            teaId: String?,
            prefillCodexId: String? = null,
            prefillDraft: TeaFormPrefillDraft? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TeaCardFormViewModel(
                    repository = repository,
                    visionService = visionService,
                    aiSettingsStore = aiSettingsStore,
                    photoEncoder = photoEncoder,
                    codexRepository = codexRepository,
                    teaId = teaId,
                    prefillCodexId = prefillCodexId,
                    prefillDraft = prefillDraft,
                ) as T
        }
    }
}
