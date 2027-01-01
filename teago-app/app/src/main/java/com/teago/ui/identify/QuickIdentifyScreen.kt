package com.teago.ui.identify

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.teago.data.ai.TeaQuickIdentifyResult
import com.teago.data.codex.CodexTeaEntry
import com.teago.domain.TeaStatus
import com.teago.ui.components.LightboxPhotoItem
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaImageLightboxDialog
import com.teago.ui.detail.BrewSpecChip
import com.teago.ui.detail.TeaAiChatBottomSheet
import com.teago.ui.form.TeaFormPrefillDraft
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

private val IDENTIFY_FOLLOW_UP_QUESTIONS = listOf(
    "这款茶大概什么品质或档次？",
    "怎么泡才不容易苦涩？",
    "和同类常见名茶有什么区别？",
    "买来或存放需要注意什么？",
)

/**
 * 桌面长按「快速识茶」路由壳：负责相机权限、临时拍照、相册选图、追问抽屉与转入茶卡生命周期。
 */
@Composable
fun QuickIdentifyRoute(
    viewModel: QuickIdentifyViewModel,
    autoLaunchCamera: Boolean = true,
    onBack: () -> Unit,
    onOpenCodexDetail: (String) -> Unit,
    onTransferToTeaForm: (TeaFormPrefillDraft) -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showFollowUpSheet by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val target = pendingCameraFile
        pendingCameraFile = null
        if (ok && target != null) {
            viewModel.onPhotoCaptured(target)
        } else if (target != null) {
            runCatching { target.delete() }
        }
    }

    fun launchCameraDirect() {
        val file = viewModel.createTempCameraFile()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraFile = file
        cameraLauncher.launch(uri)
    }

    val camPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraDirect()
        } else {
            Toast.makeText(context, "未授予相机权限，可从相册选图识茶", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraDirect()
        } else {
            camPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onPhotoPickedFromGallery(uri)
        }
    }

    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera && viewModel.consumeAutoCameraTrigger()) {
            triggerCamera()
        }
    }

    fun exitWithCleanup() {
        viewModel.cleanupSessionTempFiles()
        onBack()
    }

    BackHandler(onBack = ::exitWithCleanup)

    QuickIdentifyScreen(
        state = state,
        onBack = ::exitWithCleanup,
        onCapturePhoto = ::triggerCamera,
        onPickGallery = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRetake = {
            viewModel.resetForRetake()
            triggerCamera()
        },
        onRemovePhoto = viewModel::removePhoto,
        onPreviewPhoto = { idx -> previewPhotoIndex = idx },
        onRetryIdentify = viewModel::identifyCurrentPhotos,
        onOpenAiSettings = onOpenAiSettings,
        onOpenCodexDetail = onOpenCodexDetail,
        onOpenFollowUp = { showFollowUpSheet = true },
        onTransferWishlist = {
            viewModel.transferToTeaForm(TeaStatus.WISHLIST) { draft ->
                viewModel.cleanupSessionTempFiles()
                onTransferToTeaForm(draft)
            }
        },
        onTransferDrinking = {
            viewModel.transferToTeaForm(TeaStatus.DRINKING) { draft ->
                viewModel.cleanupSessionTempFiles()
                onTransferToTeaForm(draft)
            }
        },
    )

    if (showFollowUpSheet && state.result != null) {
        val identified = state.result!!
        TeaAiChatBottomSheet(
            teaName = identified.teaName,
            messages = state.chatMessages,
            isSending = state.isChatSending,
            errorMessage = state.chatErrorMessage,
            onSend = viewModel::askFollowUp,
            onClearHistory = viewModel::clearChat,
            onCopyMessage = { text ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("TeaGo AI 识茶回答", text))
                Toast.makeText(context, "已复制回答内容", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showFollowUpSheet = false },
            introText = "已根据照片识别结果（${identified.subjectType} · 把握度${identified.confidence}）载入茶品分析，可继续向 AI 追问选购、工艺或冲泡细节：",
            quickQuestions = IDENTIFY_FOLLOW_UP_QUESTIONS,
        )
    }

    previewPhotoIndex?.let { idx ->
        val items = state.tempPhotoFiles.mapIndexed { i, file ->
            LightboxPhotoItem(mediaRef = file.toURI().toString(), label = "识茶照片 ${i + 1}")
        }
        if (items.isNotEmpty()) {
            TeaImageLightboxDialog(
                photos = items,
                initialIndex = idx,
                onDismiss = { previewPhotoIndex = null },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickIdentifyScreen(
    state: QuickIdentifyUiState,
    onBack: () -> Unit,
    onCapturePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRetake: () -> Unit,
    onRemovePhoto: (File) -> Unit,
    onPreviewPhoto: (Int) -> Unit,
    onRetryIdentify: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenCodexDetail: (String) -> Unit,
    onOpenFollowUp: () -> Unit,
    onTransferWishlist: () -> Unit,
    onTransferDrinking: () -> Unit,
) {
    Scaffold(
        containerColor = TeaGoColors.Background,
        topBar = {
            Surface(color = TeaGoColors.Surface, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = TeaGoIcons.Sparkles,
                            contentDescription = null,
                            tint = TeaGoColors.Primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "快速识茶",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.TextPrimary,
                            )
                            Text(
                                text = "包装 / 干茶 / 茶汤随手拍 · 阅后即焚",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenAiSettings, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = TeaGoIcons.Settings,
                                contentDescription = "AI 配置",
                                tint = TeaGoColors.TextSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = TeaGoIcons.Close,
                                contentDescription = "关闭",
                                tint = TeaGoColors.TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (state.tempPhotoFiles.isNotEmpty()) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onTransferWishlist,
                            enabled = !state.isPreparingCabinetTransfer && !state.isIdentifying,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Text(
                                text = "收入种草",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                            )
                        }
                        Button(
                            onClick = onTransferDrinking,
                            enabled = !state.isPreparingCabinetTransfer && !state.isIdentifying,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeaGoColors.PrimaryContainer,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(44.dp),
                        ) {
                            Text(
                                text = if (state.isPreparingCabinetTransfer) "正在转入茶卡…" else "收入茶柜（在喝）",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.tempPhotoFiles.isEmpty()) {
                EmptyCapturePromptCard(
                    isLoadingPhoto = state.isLoadingPhoto,
                    onCapturePhoto = onCapturePhoto,
                    onPickGallery = onPickGallery,
                )
            } else {
                PhotoStripCard(
                    photos = state.tempPhotoFiles,
                    isBusy = state.isIdentifying || state.isLoadingPhoto,
                    onPreviewPhoto = onPreviewPhoto,
                    onRemovePhoto = onRemovePhoto,
                    onCaptureSecond = onCapturePhoto,
                    onPickGallerySecond = onPickGallery,
                    onRetake = onRetake,
                    onRetryIdentify = onRetryIdentify,
                )
            }

            if (state.isIdentifying || state.isLoadingPhoto) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = TeaGoColors.PrimaryContainer,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (state.isLoadingPhoto) "正在读取图片…" else "正在识别茶样与冲泡方案…",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.TextPrimary,
                            )
                            Text(
                                text = "将同步匹配本地《中国茶图鉴》词条，请稍候",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = TeaGoColors.ErrorContainer,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = state.errorMessage,
                            fontSize = 12.sp,
                            color = TeaGoColors.OnErrorContainer,
                            lineHeight = 18.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.errorMessage.contains("配置")) {
                                TextButton(onClick = onOpenAiSettings) {
                                    Text("去配置 AI", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
                                }
                            }
                            if (state.tempPhotoFiles.isNotEmpty()) {
                                TextButton(onClick = onRetryIdentify) {
                                    Text("重新识别", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
                                }
                            }
                        }
                    }
                }
            }

            state.result?.let { identified ->
                IdentifyResultCard(
                    result = identified,
                    matchedCodex = state.matchedCodex,
                    chatCount = state.chatMessages.size,
                    onOpenCodexDetail = onOpenCodexDetail,
                    onOpenFollowUp = onOpenFollowUp,
                )
            }
        }
    }
}

@Composable
private fun EmptyCapturePromptCard(
    isLoadingPhoto: Boolean,
    onCapturePhoto: () -> Unit,
    onPickGallery: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = TeaGoIcons.CameraAdd,
                        contentDescription = null,
                        tint = TeaGoColors.Primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(
                text = "随手拍茶 · 立刻看懂",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
            )
            Text(
                text = "支持拍茶叶包装、干茶条索、茶汤叶底或茶饼棉纸；识别完不想留存直接返回即可，喜欢可一键收入茶柜或种草。",
                fontSize = 12.sp,
                color = TeaGoColors.TextSecondary,
                lineHeight = 18.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCapturePhoto,
                    enabled = !isLoadingPhoto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TeaGoColors.PrimaryContainer,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                ) {
                    Icon(TeaGoIcons.CameraAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("拍照识茶", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    enabled = !isLoadingPhoto,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                ) {
                    Icon(TeaGoIcons.Gallery, contentDescription = null, tint = TeaGoColors.TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("相册选图", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun PhotoStripCard(
    photos: List<File>,
    isBusy: Boolean,
    onPreviewPhoto: (Int) -> Unit,
    onRemovePhoto: (File) -> Unit,
    onCaptureSecond: () -> Unit,
    onPickGallerySecond: () -> Unit,
    onRetake: () -> Unit,
    onRetryIdentify: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "待识别照片（${photos.size}/2）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "重拍",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TeaGoColors.TextSecondary,
                        modifier = Modifier.clickable(enabled = !isBusy, onClick = onRetake),
                    )
                    Text(
                        text = "重新识别",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.clickable(enabled = !isBusy, onClick = onRetryIdentify),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                photos.forEachIndexed { index, file ->
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TeaGoColors.SurfaceContainer)
                            .clickable { onPreviewPhoto(index) },
                    ) {
                        AsyncImage(
                            model = file,
                            contentDescription = "识茶照片 ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                                .clickable(enabled = !isBusy) { onRemovePhoto(file) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = TeaGoIcons.Close,
                                    contentDescription = "移除照片",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                if (photos.size < 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy, onClick = onCaptureSecond),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(TeaGoIcons.CameraAdd, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(15.dp))
                                Text("补拍第 2 张（背面/茶汤）", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Primary)
                            }
                        }
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy, onClick = onPickGallerySecond),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(TeaGoIcons.Gallery, contentDescription = null, tint = TeaGoColors.TextSecondary, modifier = Modifier.size(15.dp))
                                Text("从相册补选 1 张", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdentifyResultCard(
    result: TeaQuickIdentifyResult,
    matchedCodex: CodexTeaEntry?,
    chatCount: Int,
    onOpenCodexDetail: (String) -> Unit,
    onOpenFollowUp: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = result.teaName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        result.category?.let { TeaCategoryPill(category = it, useShortLabel = false) }
                        MetaBadge(text = "${result.subjectType} · 把握度${result.confidence}")
                    }
                }

                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable(onClick = onOpenFollowUp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(TeaGoIcons.Sparkles, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (chatCount > 0) "继续问 AI ($chatCount)" else "继续问 AI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                        )
                    }
                }
            }

            if (!result.isTeaRelated) {
                Surface(
                    color = TeaGoColors.SecondaryTint,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = result.summary,
                        fontSize = 12.sp,
                        color = TeaGoColors.TextPrimary,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                return@Column
            }

            Text(
                text = result.summary,
                fontSize = 13.sp,
                color = TeaGoColors.TextPrimary,
                lineHeight = 19.sp,
            )

            val metaTags = buildList {
                result.brand?.let { add("品牌 $it") }
                result.origin?.let { add("产区 $it") }
                result.harvestYear?.let { add("${it}年") }
                result.grade?.let { add(it) }
                result.standardCode?.let { add(it) }
                result.netWeightG?.let { w ->
                    val wStr = if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
                    add("${wStr}g")
                }
            }
            if (metaTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    metaTags.forEach { tag ->
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Micro),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                        ) {
                            Text(
                                text = tag,
                                style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (result.flavorAndCraft.isNotBlank()) {
                SectionNoteBox(
                    title = "风味与工艺看点",
                    content = result.flavorAndCraft,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "推荐冲泡参数",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.TextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BrewSpecChip(
                        label = "器皿 / 投茶",
                        value = "${result.vesselHint.label} · ${result.dosageText}",
                        modifier = Modifier.weight(1.15f),
                    )
                    BrewSpecChip(
                        label = "水温",
                        value = result.tempText,
                        modifier = Modifier.weight(0.75f),
                    )
                    BrewSpecChip(
                        label = "首泡",
                        value = result.firstSteepText,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (result.brewTip.isNotBlank()) {
                    Text(
                        text = result.brewTip,
                        fontSize = 11.sp,
                        color = TeaGoColors.TextMuted,
                        lineHeight = 16.sp,
                    )
                }
            }

            if (result.buyingAndTastingTip.isNotBlank()) {
                SectionNoteBox(
                    title = "品饮与选购提示",
                    content = result.buyingAndTastingTip,
                )
            }

            if (matchedCodex != null) {
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCodexDetail(matchedCodex.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "已匹配本地茶谱 · ${matchedCodex.name}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${matchedCodex.group} · ${matchedCodex.subCategory} · ${matchedCodex.origin}",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "查看百科 →",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String) {
    Surface(
        color = TeaGoColors.SurfaceContainer,
        shape = RoundedCornerShape(TeaGoRadii.Micro),
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = TeaGoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SectionNoteBox(title: String, content: String) {
    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TeaGoColors.Primary,
            )
            Text(
                text = content,
                fontSize = 12.sp,
                color = TeaGoColors.TextPrimary,
                lineHeight = 18.sp,
            )
        }
    }
}
