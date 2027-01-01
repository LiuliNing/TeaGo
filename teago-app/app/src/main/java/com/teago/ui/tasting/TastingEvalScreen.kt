package com.teago.ui.tasting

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.domain.BrewVessel
import com.teago.domain.TastingEvalMode
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.FlavorWheelExplorerSheet
import com.teago.ui.components.LightboxPhotoItem
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaImageLightboxDialog
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

@Composable
fun TastingEvalRoute(
    viewModel: TastingEvalViewModel,
    preferenceColors: TeaPreferenceColors,
    onBack: () -> Unit,
    onOpenVesselGuide: (BrewVessel) -> Unit = {},
    onBrewTimerFinished: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.timerFinishedEventId) {
        if (state.timerFinishedEventId > 0L) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onBrewTimerFinished()
        }
    }

    var pendingSlot by remember { mutableStateOf<PhotoSlot?>(null) }
    var previewSlot by remember { mutableStateOf<PhotoSlot?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
    var showFlavorWheelSheet by remember { mutableStateOf(false) }
    var showBrewTroubleDialog by remember { mutableStateOf(false) }
    var customTagDraft by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val slot = pendingSlot
        val uri = cameraTempUri
        if (ok && slot != null && uri != null) {
            viewModel.importPhoto(slot, uri)
        }
        pendingSlot = null
    }

    fun launchCameraForSlot(slot: PhotoSlot) {
        pendingSlot = slot
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(cacheDir, "cap_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraTempUri = uri
        cameraLauncher.launch(uri)
    }

    val camPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val slot = pendingSlot
        if (granted && slot != null) {
            launchCameraForSlot(slot)
        } else {
            pendingSlot = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val slot = pendingSlot
        if (slot != null && uri != null) {
            viewModel.importPhoto(slot, uri)
        }
        pendingSlot = null
    }

    Scaffold(
        containerColor = TeaGoColors.Background,
        topBar = {
            Surface(color = TeaGoColors.Surface, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(TeaGoIcons.ArrowBack, contentDescription = "返回", tint = TeaGoColors.TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.teaName.ifBlank { "品饮评测" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (state.evalMode == TastingEvalMode.GB_STANDARD) {
                                    "${state.gbEvalProfile.label} · GB/T 23776 权数"
                                } else {
                                    "日常品饮 · 30 秒轻记（不计入国标分）"
                                },
                                style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                            )
                        }
                    }
                    Surface(
                        color = if (state.evalMode == TastingEvalMode.GB_STANDARD) TeaGoColors.PrimaryTint else TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (state.evalMode == TastingEvalMode.GB_STANDARD) {
                                "国标 ${String.format("%.1f", state.liveGbScore)}"
                            } else {
                                "日常品饮"
                            },
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = if (state.evalMode == TastingEvalMode.GB_STANDARD) TeaGoColors.Primary else TeaGoColors.Secondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = TeaGoColors.SurfaceCard, border = BorderStroke(1.dp, TeaGoColors.Border)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Button(
                        onClick = { viewModel.save(onBack) },
                        enabled = !state.isSaving && !state.isImportingPhoto,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Icon(TeaGoIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (state.isImportingPhoto) "正在压缩照片…" else "保存本次评测", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.errorMessage?.let { err ->
                Surface(color = TeaGoColors.ErrorContainer, shape = RoundedCornerShape(TeaGoRadii.Control)) {
                    Text(err, fontSize = 12.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.padding(10.dp))
                }
            }
            EvalModeSwitcherBar(
                evalMode = state.evalMode,
                onSelectMode = viewModel::setEvalMode,
            )
            CompactTastingPhotoStrip(
                state = state,
                onCaptureCamera = { slot ->
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        launchCameraForSlot(slot)
                    } else {
                        pendingSlot = slot
                        camPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onPickGallery = { slot ->
                    pendingSlot = slot
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPreviewPhoto = { slot -> previewSlot = slot },
            )
            BrewParamsCard(
                state = state,
                onSelectProfile = viewModel::selectGbEvalProfile,
                onSelectVessel = viewModel::selectVessel,
                onOpenVesselGuide = { onOpenVesselGuide(state.vessel) },
                onLeafGramsChange = viewModel::setLeafGrams,
                onWaterTempChange = viewModel::setWaterTemp,
                onVolumeChange = viewModel::setVolumeMl,
                onSelectWaterTypePreset = viewModel::selectWaterTypePreset,
                onWaterTypeChange = viewModel::setWaterType,
                onSelectWakingPreset = viewModel::selectWakingStatePreset,
                onWakingStateChange = viewModel::setWakingState,
                onToggleSteepCurve = viewModel::toggleSteepCurveExpanded,
                onUpdateSteepCurve = viewModel::updateSteepCurve,
                onApplyBestBrew = viewModel::applyBestBrewParams,
                onApplyCodexBrew = viewModel::applyCodexBrewParams,
                onApplyGbBrew = viewModel::applyGbBrewParams,
                onOpenBrewTrouble = {
                    viewModel.clearBrewDiagnosis()
                    showBrewTroubleDialog = true
                },
                onSelectDailyDuration = viewModel::selectDailyDurationSec,
                onAdvanceDailySteep = viewModel::advanceDailySteep,
                onSelectSteepStep = viewModel::selectSteepStep,
                onToggleTimer = viewModel::toggleTimer,
                onResetTimer = viewModel::resetTimer,
            )
            if (state.evalMode == TastingEvalMode.GB_STANDARD) {
                GbEvalSequenceBanner()
                GbFactorsCard(
                    state = state,
                    onToggleExpandFactor = viewModel::toggleExpandFactor,
                    onExpandNextFactor = viewModel::expandNextFactor,
                    onSelectTier = viewModel::selectFactorTier,
                    onToggleTag = viewModel::toggleFactorModifierTag,
                    onAdjustScore = viewModel::adjustFactorScore,
                    onToggleSensoryReference = viewModel::toggleSensoryReference,
                    onSelectRefTab = viewModel::selectRefTab,
                )
            }
            PersonalSubjectiveCard(
                state = state,
                preferenceColors = preferenceColors,
                onRepurchaseSelect = viewModel::setRepurchaseIntent,
                onEnduranceSelect = viewModel::setEndurance,
                onAftertasteSelect = viewModel::setAftertaste,
                onCaffeineSelect = viewModel::setCaffeineLevel,
            )
            FlavorWheelCard(
                state = state,
                onSelectTab = viewModel::selectFlavorTab,
                onToggleTag = viewModel::toggleTag,
                onDoubleTapTag = viewModel::quickFillFlavorTag,
                onOpenFlavorWheel = { showFlavorWheelSheet = true },
                onOpenCustomTag = {
                    customTagDraft = ""
                    showCustomTagDialog = true
                },
                onNotesChange = viewModel::setNotes,
            )
            Surface(
                color = if (state.isBestBrew) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, if (state.isBestBrew) TeaGoColors.Secondary else TeaGoColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = viewModel::toggleBestBrew),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (state.isBestBrew) "★ 已设为本茶「最佳泡法」" else "☆ 设为本茶「最佳泡法」",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isBestBrew) TeaGoColors.Secondary else TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = "下次在茶桌或详情页可一键复用本次投茶、水温、水质与出汤节奏",
                            fontSize = 10.sp,
                            color = TeaGoColors.TextMuted,
                        )
                    }
                    Surface(
                        color = if (state.isBestBrew) TeaGoColors.Secondary else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (state.isBestBrew) "已标杆" else "点击标记",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.isBestBrew) Color.White else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }

    if (showCustomTagDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTagDialog = false },
            title = { Text("添加自定义风味词", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customTagDraft,
                    onValueChange = { customTagDraft = it },
                    singleLine = true,
                    placeholder = { Text("如：水仙韵、马肉味") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addCustomTag(customTagDraft)
                    showCustomTagDialog = false
                }) {
                    Text("添加", color = TeaGoColors.Primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTagDialog = false }) {
                    Text("取消", color = TeaGoColors.TextSecondary)
                }
            },
        )
    }

    if (showFlavorWheelSheet) {
        FlavorWheelExplorerSheet(
            selectedTags = state.selectedTags,
            customPool = state.customFlavorPool,
            onToggleTag = viewModel::toggleTag,
            onDoubleTapTag = viewModel::quickFillFlavorTag,
            onAddCustomTag = viewModel::addCustomTag,
            onRemoveCustomFromPool = viewModel::removeCustomFlavorFromPool,
            onDismiss = { showFlavorWheelSheet = false },
        )
    }

    if (showBrewTroubleDialog) {
        BrewTroubleDialog(
            state = state,
            onDiagnose = viewModel::diagnoseBrewTrouble,
            onCopyReply = { reply ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("冲泡排障建议", reply))
                Toast.makeText(context, "已复制调参建议", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showBrewTroubleDialog = false },
        )
    }

    previewSlot?.let { targetSlot ->
        val slotPhotos = buildList {
            state.dryPhotoRef?.let { add(PhotoSlot.DRY to LightboxPhotoItem(it, "干茶")) }
            state.liquorPhotoRef?.let { add(PhotoSlot.LIQUOR to LightboxPhotoItem(it, "汤色")) }
            state.leafPhotoRef?.let { add(PhotoSlot.LEAF to LightboxPhotoItem(it, "叶底")) }
        }
        if (slotPhotos.isNotEmpty()) {
            val initIdx = slotPhotos.indexOfFirst { it.first == targetSlot }.coerceAtLeast(0)
            TeaImageLightboxDialog(
                photos = slotPhotos.map { it.second },
                initialIndex = initIdx,
                onDismiss = { previewSlot = null },
                bottomActions = { item ->
                    val currentSlot = slotPhotos.firstOrNull { it.second == item }?.first ?: targetSlot
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LightboxActionPill(
                            text = "重拍",
                            containerColor = Color.Black.copy(alpha = 0.68f),
                            onClick = {
                                previewSlot = null
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    launchCameraForSlot(currentSlot)
                                } else {
                                    pendingSlot = currentSlot
                                    camPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                        )
                        LightboxActionPill(
                            text = "换相册",
                            containerColor = Color.Black.copy(alpha = 0.68f),
                            onClick = {
                                previewSlot = null
                                pendingSlot = currentSlot
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        )
                        LightboxActionPill(
                            text = "删除",
                            containerColor = TeaGoColors.Error.copy(alpha = 0.9f),
                            onClick = {
                                viewModel.clearPhoto(currentSlot)
                                if (slotPhotos.size <= 1) {
                                    previewSlot = null
                                }
                            },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun LightboxActionPill(
    text: String,
    containerColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        onClick = onClick,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrewTroubleDialog(
    state: TastingEvalUiState,
    onDiagnose: (List<String>, String) -> Unit,
    onCopyReply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedIssues = remember { mutableStateListOf<String>() }
    var extraNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("AI 冲泡排障调参", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                Text("自动带入当前投茶、水温、容量与用水情况", fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("出现了什么口感问题？", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TeaDictionaries.brewTroubleTags.forEach { tag ->
                        val active = tag in selectedIssues
                        Surface(
                            color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.clickable {
                                if (active) selectedIssues.remove(tag) else selectedIssues.add(tag)
                            },
                        ) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = extraNote,
                    onValueChange = { extraNote = it },
                    minLines = 2,
                    maxLines = 3,
                    placeholder = { Text("补充细节，如：第3泡出汤慢了5秒、老茶刚撬开…", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                )
                state.brewDiagnosisError?.let { err ->
                    Surface(color = TeaGoColors.ErrorContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(err, fontSize = 11.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.fillMaxWidth().padding(8.dp))
                    }
                }
                if (state.isDiagnosingBrew) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TeaGoColors.Primary)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("正在结合当前参数分析…", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                    }
                }
                state.brewDiagnosisReply?.let { reply ->
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("调参建议", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                                Text(
                                    text = "复制",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.Primary,
                                    modifier = Modifier.clickable { onCopyReply(reply) },
                                )
                            }
                            Text(reply, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 17.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.isDiagnosingBrew,
                onClick = { onDiagnose(selectedIssues.toList(), extraNote) },
            ) {
                Text(if (state.brewDiagnosisReply == null) "诊断下一泡" else "重新诊断", color = TeaGoColors.Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = TeaGoColors.TextSecondary)
            }
        },
    )
}
