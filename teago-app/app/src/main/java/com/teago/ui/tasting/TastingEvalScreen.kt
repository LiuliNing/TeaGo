package com.teago.ui.tasting

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

@Composable
fun TastingEvalRoute(
    viewModel: TastingEvalViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingSlot by remember { mutableStateOf<PhotoSlot?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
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
                                text = "${state.category.label} · GB/T 23776 权数",
                                style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "国标 ${String.format("%.1f", state.liveGbScore)}",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "喜爱 ${state.personalScore}",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            .height(48.dp),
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.errorMessage?.let { err ->
                Surface(color = TeaGoColors.ErrorContainer, shape = RoundedCornerShape(TeaGoRadii.Control)) {
                    Text(err, fontSize = 12.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            PhotoCaptureRowCard(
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
                onClearPhoto = viewModel::clearPhoto,
            )
            BrewParamsCard(
                state = state,
                onSelectVessel = viewModel::selectVessel,
                onLeafGramsChange = viewModel::setLeafGrams,
                onWaterTempChange = viewModel::setWaterTemp,
                onVolumeChange = viewModel::setVolumeMl,
            )
            GbFactorsCard(
                state = state,
                onUpdateFactor = viewModel::updateFactorScore,
            )
            PersonalSubjectiveCard(
                state = state,
                onPersonalScoreChange = viewModel::setPersonalScore,
                onEnduranceSelect = viewModel::setEndurance,
                onAftertasteSelect = viewModel::setAftertaste,
                onCaffeineSelect = viewModel::setCaffeineLevel,
                onRepurchaseSelect = viewModel::setRepurchaseIntent,
            )
            FlavorWheelCard(
                state = state,
                onSelectTab = viewModel::selectFlavorTab,
                onToggleTag = viewModel::toggleTag,
                onDoubleTapTag = viewModel::quickFillFlavorTag,
                onOpenCustomTag = {
                    customTagDraft = ""
                    showCustomTagDialog = true
                },
                onNotesChange = viewModel::setNotes,
            )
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
}
