package com.teago.ui.form

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.teago.data.ai.TeaAiSettings
import com.teago.domain.TeaCategory
import com.teago.domain.TeaDictionaries
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaAiSettingsDialog
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

@Composable
fun TeaCardFormRoute(
    viewModel: TeaCardFormViewModel,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val aiSettings by viewModel.aiSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAiDialog by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val uri = tempCameraUri
        if (ok && uri != null) {
            viewModel.addPackagingPhoto(uri)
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

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.addPackagingPhoto(uri)
    }

    TeaCardFormScreen(
        state = state,
        aiSettings = aiSettings,
        onBack = onBack,
        onCapturePackaging = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCameraDirect()
            } else {
                camPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        onPickPackagingGallery = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePackagingUri = viewModel::removePackagingPhoto,
        onRecognizePackaging = { viewModel.recognizePackaging { showAiDialog = true } },
        onOpenAiSettings = { showAiDialog = true },
        onStatusChange = viewModel::setStatus,
        onNameChange = viewModel::setName,
        onCategoryChange = viewModel::setCategory,
        onBrandChange = viewModel::setBrand,
        onOriginChange = viewModel::setOrigin,
        onYearChange = viewModel::setHarvestYear,
        onStandardChange = viewModel::setStandardCode,
        onGradeToggle = viewModel::setGrade,
        onPriceChange = viewModel::setPurchasePrice,
        onNetWeightChange = viewModel::setNetWeight,
        onRemainingWeightChange = viewModel::setRemainingWeight,
        onSave = { viewModel.save(onSaved) },
    )

    if (showAiDialog) {
        TeaAiSettingsDialog(
            currentSettings = aiSettings,
            onDismiss = { showAiDialog = false },
            onSave = { url, key, model ->
                viewModel.saveAiSettings(url, key, model)
                showAiDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaCardFormScreen(
    state: TeaCardFormUiState,
    aiSettings: TeaAiSettings,
    onBack: () -> Unit,
    onCapturePackaging: () -> Unit,
    onPickPackagingGallery: () -> Unit,
    onRemovePackagingUri: (Uri) -> Unit,
    onRecognizePackaging: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onStatusChange: (TeaStatus) -> Unit,
    onNameChange: (String) -> Unit,
    onCategoryChange: (TeaCategory) -> Unit,
    onBrandChange: (String) -> Unit,
    onOriginChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onStandardChange: (String) -> Unit,
    onGradeToggle: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onNetWeightChange: (String) -> Unit,
    onRemainingWeightChange: (String) -> Unit,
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
                        enabled = !state.isSaving,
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
                uris = state.packagingUris,
                isRecognizing = state.isRecognizing,
                isAiConfigured = aiSettings.isConfigured,
                statusMessage = state.aiStatusMessage,
                errorMessage = state.aiErrorMessage,
                onCaptureCamera = onCapturePackaging,
                onPickGallery = onPickPackagingGallery,
                onRemoveUri = onRemovePackagingUri,
                onRecognize = onRecognizePackaging,
                onOpenAiSettings = onOpenAiSettings,
            )

            // 5 档状态分段控件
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
                FormTextField(
                    label = "茶品名称 *",
                    value = state.name,
                    onValueChange = onNameChange,
                    placeholder = "输入茶品全称或俗称",
                    isError = state.nameError != null,
                    supportingText = state.nameError,
                )
                Text("六大茶类", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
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
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("品牌 / 制茶师", state.brand, onBrandChange, "如：海堤", Modifier.weight(1f))
                    FormTextField("产地", state.origin, onOriginChange, "如：福建武夷山", Modifier.weight(1f))
                }
                FormTextField("采摘 / 生产年份", state.harvestYearText, onYearChange, "2025", keyboardType = KeyboardType.Number)
            }

            // Card 02: 执行标准与等级
            FormSectionCard(title = "执行标准与等级", number = "02", accent = TeaGoColors.PrimaryContainer) {
                Text("常用国标快选", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.orderedStandardPresets.take(6).forEach { preset ->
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
                FormTextField("当前余量 (g，留空默认等于净重)", state.remainingWeightText, onRemainingWeightChange, "35", keyboardType = KeyboardType.Decimal)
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
        }
    }
}
