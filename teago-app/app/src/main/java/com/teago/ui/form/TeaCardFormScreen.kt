package com.teago.ui.form

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.ai.TeaPackagingVisionService
import com.teago.data.codex.CodexTeaEntry
import com.teago.domain.TeaCategory
import com.teago.domain.TeaDictionaries
import com.teago.domain.TeaStatus
import com.teago.ui.codex.CodexPickerDialog
import com.teago.ui.components.LightboxPhotoItem
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaImageLightboxDialog
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

@Composable
fun TeaCardFormRoute(
    viewModel: TeaCardFormViewModel,
    allCodexTeas: List<CodexTeaEntry>,
    autoLaunchCamera: Boolean = false,
    autoRecognizeAfterCapture: Boolean = false,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showCodexPicker by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val uri = tempCameraUri
        if (ok && uri != null) {
            viewModel.addPackagingPhoto(uri, autoRecognizeIfFirst = autoRecognizeAfterCapture)
        }
    }

    fun launchCameraDirect() {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "pkg_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        tempCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val camPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) launchCameraDirect()
    }

    fun triggerCapturePackaging() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraDirect()
        } else {
            camPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera && viewModel.consumeAutoCameraTrigger()) {
            triggerCapturePackaging()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.addPackagingPhoto(uri)
    }

    TeaCardFormScreen(
        state = state,
        onBack = onBack,
        onCapturePackaging = ::triggerCapturePackaging,
        onPickPackagingGallery = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onPreviewPackaging = { idx -> previewPhotoIndex = idx },
        onRemovePackagingRef = viewModel::removePackagingPhoto,
        onRecognizePackaging = viewModel::recognizePackaging,
        onCopyManualPrompt = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(
                ClipData.newPlainText("TeaGo 包装识图提示词", TeaPackagingVisionService.MANUAL_WEB_AI_PROMPT),
            )
            Toast.makeText(context, "已复制识图提示词，请在网页 AI 附包装图发送", Toast.LENGTH_SHORT).show()
        },
        onOpenImportJson = { showImportJsonDialog = true },
        onStatusChange = viewModel::setStatus,
        onNameChange = viewModel::setName,
        onCategoryChange = viewModel::setCategory,
        onBrandChange = viewModel::setBrand,
        onOriginChange = viewModel::setOrigin,
        onYearChange = viewModel::setHarvestYear,
        onCraftFeaturesChange = viewModel::setCraftFeatures,
        onToggleCraftPreset = viewModel::toggleCraftFeaturePreset,
        onStandardChange = viewModel::setStandardCode,
        onGradeToggle = viewModel::setGrade,
        onPriceChange = viewModel::setPurchasePrice,
        onNetWeightChange = viewModel::setNetWeight,
        onPurchaseChannelChange = viewModel::setPurchaseChannel,
        onSelectChannelPreset = viewModel::selectPurchaseChannelPreset,
        onToggleDetail = viewModel::toggleDetailExpanded,
        onIngredientsChange = viewModel::setIngredients,
        onProductionLicenseChange = viewModel::setProductionLicense,
        onManufacturerChange = viewModel::setManufacturer,
        onManufacturerAddressChange = viewModel::setManufacturerAddress,
        onRawMaterialDateChange = viewModel::setRawMaterialDate,
        onProductionDateChange = viewModel::setProductionDate,
        onShelfLifeChange = viewModel::setShelfLife,
        onStorageConditionChange = viewModel::setStorageCondition,
        onBindCodex = viewModel::bindCodex,
        onOpenCodexPicker = { showCodexPicker = true },
        onSave = { viewModel.save(onSaved) },
    )

    if (showCodexPicker) {
        CodexPickerDialog(
            allTeas = allCodexTeas,
            currentBoundId = state.codexEntryId,
            initialQuery = state.name.take(4),
            onDismiss = { showCodexPicker = false },
            onSelect = { entry ->
                viewModel.bindCodex(entry)
                showCodexPicker = false
            },
            onUnbind = {
                viewModel.unbindCodex()
                showCodexPicker = false
            },
        )
    }

    if (showImportJsonDialog) {
        ImportPackagingJsonDialog(
            errorMessage = state.aiErrorMessage,
            onDismiss = { showImportJsonDialog = false },
            onReadClipboard = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
            },
            onImport = { raw ->
                viewModel.importPackagingJson(raw) {
                    showImportJsonDialog = false
                }
            },
        )
    }

    previewPhotoIndex?.let { idx ->
        val photos = state.packagingPhotoRefs.mapIndexed { i, ref ->
            LightboxPhotoItem(mediaRef = ref, label = "包装图 ${i + 1}")
        }
        if (photos.isNotEmpty()) {
            TeaImageLightboxDialog(
                photos = photos,
                initialIndex = idx,
                onDismiss = { previewPhotoIndex = null },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaCardFormScreen(
    state: TeaCardFormUiState,
    onBack: () -> Unit,
    onCapturePackaging: () -> Unit,
    onPickPackagingGallery: () -> Unit,
    onPreviewPackaging: (Int) -> Unit,
    onRemovePackagingRef: (String) -> Unit,
    onRecognizePackaging: () -> Unit,
    onCopyManualPrompt: () -> Unit,
    onOpenImportJson: () -> Unit,
    onStatusChange: (TeaStatus) -> Unit,
    onNameChange: (String) -> Unit,
    onCategoryChange: (TeaCategory) -> Unit,
    onBrandChange: (String) -> Unit,
    onOriginChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onCraftFeaturesChange: (String) -> Unit,
    onToggleCraftPreset: (String) -> Unit,
    onStandardChange: (String) -> Unit,
    onGradeToggle: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onNetWeightChange: (String) -> Unit,
    onPurchaseChannelChange: (String) -> Unit,
    onSelectChannelPreset: (String) -> Unit,
    onToggleDetail: () -> Unit,
    onIngredientsChange: (String) -> Unit,
    onProductionLicenseChange: (String) -> Unit,
    onManufacturerChange: (String) -> Unit,
    onManufacturerAddressChange: (String) -> Unit,
    onRawMaterialDateChange: (String) -> Unit,
    onProductionDateChange: (String) -> Unit,
    onShelfLifeChange: (String) -> Unit,
    onStorageConditionChange: (String) -> Unit,
    onBindCodex: (CodexTeaEntry) -> Unit,
    onOpenCodexPicker: () -> Unit,
    onSave: () -> Unit,
) {
    Scaffold(
        containerColor = TeaGoColors.Background,
        topBar = {
            Surface(color = TeaGoColors.Surface, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.size(36.dp))
                    Text(
                        text = if (state.editingTeaId == null) "新建茶卡" else "编辑茶卡",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                    )
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(TeaGoIcons.Close, contentDescription = "关闭", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = TeaGoColors.SurfaceCard,
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = onSave,
                        enabled = !state.isSaving && !state.isImportingPhoto,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(TeaGoIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("保存茶卡", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PackagingOcrCard(
                mediaRefs = state.packagingPhotoRefs,
                isImportingPhoto = state.isImportingPhoto,
                isRecognizing = state.isRecognizing,
                isAiConfigured = state.isAiConfigured,
                statusMessage = state.aiStatusMessage,
                errorMessage = state.aiErrorMessage,
                onCaptureCamera = onCapturePackaging,
                onPickGallery = onPickPackagingGallery,
                onPreviewPhoto = onPreviewPackaging,
                onRemoveMediaRef = onRemovePackagingRef,
                onRecognize = onRecognizePackaging,
                onCopyManualPrompt = onCopyManualPrompt,
                onOpenImportJson = onOpenImportJson,
            )

            // 4 档纯生命周期状态分段控件
            Surface(
                color = TeaGoColors.SurfaceContainer,
                shape = RoundedCornerShape(TeaGoRadii.Control),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TeaStatus.entries.forEach { st ->
                        val active = state.status == st
                        Surface(
                            color = if (active) TeaGoColors.PrimaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onStatusChange(st) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = st.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color.White else TeaGoColors.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Card 01: 基础信息
            FormSectionCard(title = "基础信息", number = "01", accent = TeaGoColors.PrimaryContainer) {
                // 前置《中国茶图鉴》品种快速引用条（已绑定折叠为紧凑单行）
                val isBoundCodex = state.codexEntryName.isNotBlank()
                Surface(
                    color = if (isBoundCodex) TeaGoColors.PrimaryTint.copy(alpha = 0.5f) else TeaGoColors.PrimaryTint.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCodexPicker)
                            .padding(horizontal = 12.dp, vertical = if (isBoundCodex) 7.dp else 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isBoundCodex -> "已引用图鉴：${state.codexEntryName}"
                                    state.suggestedCodex != null -> "推荐引用图鉴：${state.suggestedCodex.name}"
                                    else -> "从《中国茶图鉴》快速引用品种"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                            )
                            if (!isBoundCodex) {
                                Text(
                                    text = "选中自动补全茶名、茶类与产区（不覆盖手填），并联动冲泡参数",
                                    fontSize = 10.sp,
                                    color = TeaGoColors.TextSecondary,
                                )
                            }
                        }
                        if (!isBoundCodex && state.suggestedCodex != null) {
                            Text(
                                text = "一键引用",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.PrimaryContainer,
                                modifier = Modifier.clickable { onBindCodex(state.suggestedCodex) },
                            )
                        } else {
                            Text(
                                text = if (isBoundCodex) "更换" else "选择 →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TeaGoColors.PrimaryContainer,
                            )
                        }
                    }
                }
                FormTextField(
                    label = "茶品名称 *",
                    value = state.name,
                    onValueChange = onNameChange,
                    placeholder = "输入茶品全称或俗称",
                    isError = state.nameError != null,
                    supportingText = state.nameError,
                )
                Text("茶品分类", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeaCategory.entries.chunked(3).forEach { rowCats ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowCats.forEach { cat ->
                                val selected = state.category == cat
                                val catColors = TeaGoCategoryPalette.colorsFor(cat)
                                Surface(
                                    color = if (selected) catColors.background else TeaGoColors.SurfaceLow,
                                    shape = RoundedCornerShape(TeaGoRadii.Control),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onCategoryChange(cat) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(catColors.text))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = cat.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) TeaGoColors.TextPrimary else TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowCats.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("品牌 / 制茶师", state.brand, onBrandChange, "如：海堤", Modifier.weight(1f))
                    FormTextField("产地", state.origin, onOriginChange, "如：福建武夷山", Modifier.weight(1f))
                }
                FormTextField("采摘 / 生产年份", state.harvestYearText, onYearChange, "2025", keyboardType = KeyboardType.Number)
                FormTextField("季别 / 工艺特征（可选）", state.craftFeatures, onCraftFeaturesChange, "如：明前春茶 轻火 / 熟茶饼茶")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val activeTokens = state.craftFeatures.split(Regex("[\\s,，、/]+")).filter { it.isNotBlank() }.toSet()
                    TeaDictionaries.craftFeaturePresets.forEach { preset ->
                        val active = preset in activeTokens
                        Surface(
                            color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.clickable { onToggleCraftPreset(preset) },
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Card 02: 执行标准与等级
            FormSectionCard(title = "执行标准与等级", number = "02", accent = TeaGoColors.PrimaryContainer) {
                Text("常用国标快选", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.orderedStandardPresets.take(10).forEach { preset ->
                        val active = state.standardCode == preset.code
                        Surface(
                            color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.clickable { onStandardChange(preset.code) },
                        ) {
                            Text(
                                text = preset.label,
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                FormTextField("执行标准号", state.standardCode, onStandardChange, "手动输入，如 GB/T 18745")
                Text("产品等级", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeaDictionaries.gradePresets.forEach { grade ->
                        val active = state.grade == grade
                        Surface(
                            color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.weight(1f).clickable { onGradeToggle(grade) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = grade,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Card 03: 购入与成本
            FormSectionCard(title = "购入与成本", number = "03", accent = TeaGoColors.Secondary) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("购入总价 (¥)", state.purchasePriceText, onPriceChange, "165", Modifier.weight(1f), KeyboardType.Decimal)
                    FormTextField("净含量 (g)", state.netWeightText, onNetWeightChange, "100", Modifier.weight(1f), KeyboardType.Decimal)
                }
                FormTextField("购入渠道 / 来源（可选）", state.purchaseChannel, onPurchaseChannelChange, "如：旗舰店 / 线下茶友派样")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TeaDictionaries.purchaseChannelPresets.forEach { preset ->
                        val active = state.purchaseChannel == preset
                        Surface(
                            color = if (active) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.Secondary else TeaGoColors.Border),
                            modifier = Modifier.clickable { onSelectChannelPreset(preset) },
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                color = if (active) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Surface(
                    color = TeaGoColors.SecondaryTint,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.SecondaryFixed),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("单泡成本估算", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Secondary)
                        val cost = state.costSummary
                        Text(
                            text = if (cost != null) {
                                "折合 ¥${String.format("%.2f", cost.pricePerGram)}/g · 约 ¥${String.format("%.2f", cost.pricePerBrew)}/泡"
                            } else {
                                "折合 —/g · 约 —/泡"
                            },
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 12.sp,
                            color = TeaGoColors.SecondaryFixedText,
                        )
                    }
                }
            }

            // Card 04: 可折叠包装详细标签（图 2 全部 8 项）
            PackagingDetailSectionCard(
                state = state,
                onToggleExpand = onToggleDetail,
                onIngredientsChange = onIngredientsChange,
                onProductionLicenseChange = onProductionLicenseChange,
                onManufacturerChange = onManufacturerChange,
                onManufacturerAddressChange = onManufacturerAddressChange,
                onRawMaterialDateChange = onRawMaterialDateChange,
                onProductionDateChange = onProductionDateChange,
                onShelfLifeChange = onShelfLifeChange,
                onStorageConditionChange = onStorageConditionChange,
            )
        }
    }
}

@Composable
private fun ImportPackagingJsonDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onReadClipboard: () -> String,
    onImport: (String) -> Unit,
) {
    var jsonInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = { Text("粘贴网页 AI 返回的 JSON", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "可直接粘贴包含 ```json 围栏或前后说明文字的整段回复，系统会自动提取 {...} 并仅补齐当前空白字段。",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextSecondary,
                    lineHeight = 15.sp,
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("在此粘贴 {...} 内容", fontSize = 12.sp) },
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        fontSize = 11.sp,
                        color = TeaGoColors.Error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImport(jsonInput) },
                enabled = jsonInput.isNotBlank(),
            ) {
                Text("解析填表", color = TeaGoColors.Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val clip = onReadClipboard()
                    if (clip.isNotBlank()) jsonInput = clip
                }) {
                    Text("读取剪贴板", color = TeaGoColors.Secondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("取消", color = TeaGoColors.TextSecondary)
                }
            }
        },
    )
}
