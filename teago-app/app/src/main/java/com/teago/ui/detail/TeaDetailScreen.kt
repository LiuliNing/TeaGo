package com.teago.ui.detail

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.codex.CodexTeaEntry
import com.teago.domain.BrewPlanSource
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorKey
import com.teago.domain.GbScoringEngine
import com.teago.domain.TeaStatus
import com.teago.ui.codex.CodexPickerDialog
import com.teago.ui.components.FlavorTagChip
import com.teago.ui.components.LightboxPhotoItem
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaImageLightboxDialog
import com.teago.ui.components.TeaStatusChip
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun TeaDetailRoute(
    viewModel: TeaDetailViewModel,
    allCodexTeas: List<CodexTeaEntry>,
    onBack: () -> Unit,
    onEditTea: (String) -> Unit,
    onAddTasting: (String, Boolean) -> Unit,
    onBrewOnDesk: (String, BrewPlanSource) -> Unit,
    onEditTasting: (String, String) -> Unit,
    onOpenCodexDetail: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingSlot by remember { mutableStateOf<DetailPhotoSlot?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCodexPicker by remember { mutableStateOf(false) }
    var showAiChatSheet by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val slot = pendingSlot
        val uri = tempCameraUri
        if (ok && slot != null && uri != null) {
            viewModel.replacePhoto(slot, uri)
        }
        pendingSlot = null
    }

    fun launchCameraForSlot(slot: DetailPhotoSlot) {
        pendingSlot = slot
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "detail_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        tempCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val slot = pendingSlot
        if (granted && slot != null) {
            launchCameraForSlot(slot)
        } else {
            pendingSlot = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val slot = pendingSlot
        if (slot != null && uri != null) {
            viewModel.replacePhoto(slot, uri)
        }
        pendingSlot = null
    }

    fun startCapture(slot: DetailPhotoSlot) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraForSlot(slot)
        } else {
            pendingSlot = slot
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startGallery(slot: DetailPhotoSlot) {
        pendingSlot = slot
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    TeaDetailScreen(
        state = state,
        onBack = onBack,
        onStatusSelect = viewModel::updateStatus,
        onEditTea = { state.tea?.let { onEditTea(it.teaId) } },
        onAddTasting = { applyCodex -> state.tea?.let { onAddTasting(it.teaId, applyCodex) } },
        onBrewOnDesk = { source -> state.tea?.let { onBrewOnDesk(it.teaId, source) } },
        onEditTasting = { sessId -> state.tea?.let { onEditTasting(it.teaId, sessId) } },
        onDeleteTasting = viewModel::deleteTasting,
        onDeleteTea = { viewModel.deleteTea(onBack) },
        onCaptureSlot = ::startCapture,
        onPickSlotGallery = ::startGallery,
        onDeleteSlot = viewModel::deletePhoto,
        onOpenCodex = onOpenCodexDetail,
        onBindCodex = viewModel::bindCodex,
        onOpenCodexPicker = { showCodexPicker = true },
        onGenerateAiCard = viewModel::generateAiQuickCard,
        onOpenAiChat = { showAiChatSheet = true },
    )

    if (showCodexPicker && state.tea != null) {
        CodexPickerDialog(
            allTeas = allCodexTeas,
            currentBoundId = state.tea!!.codexEntryId,
            initialQuery = state.tea!!.name.take(4),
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

    if (showAiChatSheet && state.tea != null) {
        TeaAiChatBottomSheet(
            teaName = state.tea!!.name,
            messages = state.aiMessages,
            isSending = state.isSendingAiMessage,
            errorMessage = state.aiChatError,
            onSend = viewModel::sendAiQuestion,
            onClearHistory = viewModel::clearAiChatHistory,
            onCopyMessage = { content ->
                copyTextToClipboard(context, "AI回答", content, "已复制回答")
            },
            onDismiss = { showAiChatSheet = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaDetailScreen(
    state: TeaDetailUiState,
    onBack: () -> Unit,
    onStatusSelect: (TeaStatus) -> Unit,
    onEditTea: () -> Unit,
    onAddTasting: (Boolean) -> Unit,
    onBrewOnDesk: (BrewPlanSource) -> Unit,
    onEditTasting: (String) -> Unit,
    onDeleteTasting: (String) -> Unit,
    onDeleteTea: () -> Unit,
    onCaptureSlot: (DetailPhotoSlot) -> Unit,
    onPickSlotGallery: (DetailPhotoSlot) -> Unit,
    onDeleteSlot: (DetailPhotoSlot) -> Unit,
    onOpenCodex: (String) -> Unit,
    onBindCodex: (CodexTeaEntry) -> Unit,
    onOpenCodexPicker: () -> Unit,
    onGenerateAiCard: () -> Unit,
    onOpenAiChat: () -> Unit,
) {
    val tea = state.tea
    if (tea == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TeaGoColors.Background),
            contentAlignment = Alignment.Center,
        ) {
            Text("正在加载茶品详情…", color = TeaGoColors.TextMuted, fontSize = 13.sp)
        }
        return
    }

    val context = LocalContext.current
    var heroTab by remember(tea.teaId) { mutableIntStateOf(0) }
    var packagingIndex by remember(tea.teaId) { mutableIntStateOf(0) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var confirmDeleteTea by remember { mutableStateOf(false) }
    var lightboxInitialIndex by remember { mutableStateOf<Int?>(null) }
    var copiedName by remember(tea.teaId) { mutableStateOf(false) }

    LaunchedEffect(copiedName) {
        if (copiedName) {
            delay(1_500L)
            copiedName = false
        }
    }

    LaunchedEffect(tea.teaId) {
        heroTab = when {
            tea.packagingPhotoRefs.isNotEmpty() -> 0
            tea.coverDryRef != null -> 1
            tea.coverLiquorRef != null -> 2
            tea.coverLeafRef != null -> 3
            else -> 0
        }
    }

    val safePackagingIdx = packagingIndex.coerceIn(0, (tea.packagingPhotoRefs.size - 1).coerceAtLeast(0))
    val activeSlot = when (heroTab) {
        0 -> if (safePackagingIdx == 1) DetailPhotoSlot.PACKAGING_BACK else DetailPhotoSlot.PACKAGING_FRONT
        1 -> DetailPhotoSlot.DRY
        2 -> DetailPhotoSlot.LIQUOR
        else -> DetailPhotoSlot.LEAF
    }
    val heroRef = when (heroTab) {
        0 -> tea.packagingPhotoRefs.getOrNull(safePackagingIdx)
        1 -> tea.coverDryRef
        2 -> tea.coverLiquorRef
        else -> tea.coverLeafRef
    }

    val slottedPhotos = remember(
        tea.packagingPhotoRefs,
        tea.coverDryRef,
        tea.coverLiquorRef,
        tea.coverLeafRef,
    ) {
        buildList<Pair<DetailPhotoSlot, LightboxPhotoItem>> {
            tea.packagingPhotoRefs.forEachIndexed { idx, ref ->
                val slot = if (idx == 0) DetailPhotoSlot.PACKAGING_FRONT else DetailPhotoSlot.PACKAGING_BACK
                val label = if (tea.packagingPhotoRefs.size > 1) {
                    if (idx == 0) "包装（正面）" else "包装（背面）"
                } else {
                    "包装"
                }
                add(slot to LightboxPhotoItem(ref, label))
            }
            tea.coverDryRef?.let { add(DetailPhotoSlot.DRY to LightboxPhotoItem(it, "干茶")) }
            tea.coverLiquorRef?.let { add(DetailPhotoSlot.LIQUOR to LightboxPhotoItem(it, "汤色")) }
            tea.coverLeafRef?.let { add(DetailPhotoSlot.LEAF to LightboxPhotoItem(it, "茶底")) }
        }
    }
    val latestGbSession = state.latestGbSession

    Scaffold(
        containerColor = TeaGoColors.Background,
        bottomBar = {
            Surface(
                color = TeaGoColors.SurfaceCard,
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditTea,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                    ) {
                        Text("编辑茶卡", color = TeaGoColors.TextPrimary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onAddTasting(false) },
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(42.dp),
                    ) {
                        Text("+ 新增品饮评测", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
        ) {
            TeaDetailHeroCarousel(
                mediaRef = heroRef,
                teaName = tea.name,
                heroTab = heroTab,
                packagingCount = tea.packagingPhotoRefs.size,
                packagingIndex = safePackagingIdx,
                onSelectTab = { heroTab = it },
                onSelectPackagingIndex = { packagingIndex = it },
                onImageClick = {
                    val targetRef = heroRef ?: return@TeaDetailHeroCarousel
                    val idx = slottedPhotos.indexOfFirst { it.second.mediaRef == targetRef }.coerceAtLeast(0)
                    lightboxInitialIndex = idx
                },
                onCaptureCurrentSlot = { onCaptureSlot(activeSlot) },
                onPickCurrentSlotGallery = { onPickSlotGallery(activeSlot) },
                onAddPackagingBack = { onCaptureSlot(DetailPhotoSlot.PACKAGING_BACK) },
                onBack = onBack,
                onDelete = { confirmDeleteTea = true },
                onEdit = onEditTea,
            )

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.photoError?.let { err ->
                    Surface(color = TeaGoColors.ErrorContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(err, fontSize = 11.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.fillMaxWidth().padding(8.dp))
                    }
                }

                // Card 1: 基础与成本（紧凑）
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tea.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.TextPrimary,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    color = if (copiedName) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (copiedName) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                    ),
                                    modifier = Modifier.clickable {
                                        copyTextToClipboard(context, "茶叶名称", tea.name, "已复制茶名")
                                        copiedName = true
                                    },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (copiedName) TeaGoIcons.Check else TeaGoIcons.Copy,
                                            contentDescription = "复制茶名",
                                            tint = if (copiedName) TeaGoColors.Primary else TeaGoColors.TextMuted,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                            Box {
                                Box(modifier = Modifier.clickable { statusMenuExpanded = true }) {
                                    TeaStatusChip(status = tea.status)
                                }
                                DropdownMenu(
                                    expanded = statusMenuExpanded,
                                    onDismissRequest = { statusMenuExpanded = false },
                                ) {
                                    TeaStatus.entries.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st.label, fontSize = 13.sp) },
                                            onClick = {
                                                statusMenuExpanded = false
                                                onStatusSelect(st)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            TeaCategoryPill(category = tea.category, useShortLabel = false)
                            val originLine = listOfNotNull(
                                tea.brand.takeIf { it.isNotBlank() },
                                tea.origin.takeIf { it.isNotBlank() },
                                tea.harvestYear?.toString(),
                            ).joinToString(" · ")
                            if (originLine.isNotEmpty()) {
                                Text(originLine, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                            }
                            if (tea.standardCode.isNotBlank() || tea.grade.isNotBlank()) {
                                val stdText = listOfNotNull(
                                    tea.standardCode.takeIf { it.isNotBlank() },
                                    tea.grade.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                Surface(
                                    color = TeaGoColors.SurfaceLow,
                                    shape = RoundedCornerShape(TeaGoRadii.Micro),
                                    border = BorderStroke(1.dp, TeaGoColors.Border),
                                ) {
                                    Text(
                                        text = stdText,
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 10.sp,
                                        color = TeaGoColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (tea.craftFeatures.isNotBlank()) {
                                Surface(
                                    color = TeaGoColors.PrimaryTint.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(TeaGoRadii.Micro),
                                ) {
                                    Text(
                                        text = tea.craftFeatures,
                                        fontSize = 10.sp,
                                        color = TeaGoColors.Primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (tea.purchaseChannel.isNotBlank()) {
                                Surface(
                                    color = TeaGoColors.SecondaryTint.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(TeaGoRadii.Micro),
                                ) {
                                    Text(
                                        text = "来源 ${tea.purchaseChannel}",
                                        fontSize = 10.sp,
                                        color = TeaGoColors.Secondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                        val cost = state.costSummary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CostCol(
                                label = "购入",
                                value = tea.purchasePrice?.let { "¥${formatTrimNum(it)}" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(TeaGoColors.Border.copy(alpha = 0.6f)),
                            )
                            CostCol(
                                label = "净量",
                                value = tea.netWeightG?.let { "${formatTrimNum(it)}g" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(TeaGoColors.Border.copy(alpha = 0.6f)),
                            )
                            CostCol(
                                label = "克价",
                                value = cost?.let { "¥${String.format("%.2f", it.pricePerGram)}/g" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(TeaGoColors.Border.copy(alpha = 0.6f)),
                            )
                            CostCol(
                                label = "斤价",
                                value = cost?.let { formatJinPrice(it.pricePerJin) } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 包装详细标签（默认折叠）
                if (tea.hasPackagingDetails) {
                    PackagingDetailInfoCard(tea = tea)
                }

                // 最佳泡法记忆速览卡
                state.bestBrewSession?.let { best ->
                    val summary = listOfNotNull(
                        best.vessel.label,
                        best.leafGrams?.let { "${formatTrimNum(it)}g" },
                        best.waterTempC?.let { "${it}℃" },
                        best.volumeMl?.let { "${it}ml" },
                        best.waterType.takeIf { it.isNotBlank() },
                        best.wakingState.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(TeaGoRadii.Card),
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("★ 已记录最佳泡法", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Secondary)
                                Text(summary, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextPrimary)
                                val curveText = best.steepCurve.summaryText()
                                if (curveText.isNotBlank()) {
                                    Text(curveText, fontSize = 10.sp, color = TeaGoColors.TextSecondary)
                                }
                            }
                            Surface(
                                color = TeaGoColors.Secondary,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { onBrewOnDesk(BrewPlanSource.BEST_BREW) },
                            ) {
                                Text(
                                    text = "按此开泡",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                // 《中国茶图鉴》智能冲泡推荐与超链跳转（内嵌 AI 入口与裸卡茶类默认开泡兜底）
                SmartBrewCodexCard(
                    teaCategory = tea.category,
                    showCategoryFallbackBrew = state.bestBrewSession == null &&
                        state.boundCodex == null &&
                        state.suggestedCodex == null &&
                        state.aiQuickCard == null,
                    boundEntry = state.boundCodex,
                    suggestedEntry = state.suggestedCodex,
                    hasAiCard = state.aiQuickCard != null,
                    isGeneratingAiCard = state.isGeneratingAiCard,
                    aiMessageCount = state.aiMessages.size,
                    onOpenCodex = onOpenCodex,
                    onBindSuggestion = onBindCodex,
                    onPickCodex = onOpenCodexPicker,
                    onBrewWithPreset = { onBrewOnDesk(BrewPlanSource.CODEX) },
                    onBrewWithCategoryDefault = { onBrewOnDesk(BrewPlanSource.CATEGORY_DEFAULT) },
                    onGenerateAiCard = onGenerateAiCard,
                    onOpenAiChat = onOpenAiChat,
                )

                // AI 茶情速查卡（按茶品持久化，未收录或匹配不准时由大模型补充）
                TeaAiQuickCardSection(
                    quickCard = state.aiQuickCard,
                    isGenerating = state.isGeneratingAiCard,
                    errorMessage = state.aiCardError,
                    messageCount = state.aiMessages.size,
                    onRegenerate = onGenerateAiCard,
                    onOpenChat = onOpenAiChat,
                    onBrewWithAiPreset = { onBrewOnDesk(BrewPlanSource.AI_CARD) },
                )

                // Card 2: 国标客观审评与紧凑五因子（已移除个人喜爱选择/评分）
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("GB/T 23776-2018 国标审评", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = tea.latestGbScore?.let { "国标 ${String.format("%.1f", it)}" } ?: "待评",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 13.sp,
                                    color = TeaGoColors.PrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (latestGbSession != null && state.weights != null) {
                            val resolvedProfile = latestGbSession.gbEvalProfile ?: GbEvalProfile.defaultFor(tea.category)
                            val w = latestGbSession.gbEvalProfile?.let(GbScoringEngine::weightsFor) ?: state.weights
                            val selections = latestGbSession.factorSelections
                            FactorProgressRow(
                                name = "外形",
                                weightPct = w.shapePct,
                                score = latestGbSession.factorScores.shape,
                                reviewSummary = selections.resolveSummary(resolvedProfile, GbFactorKey.SHAPE),
                            )
                            FactorProgressRow(
                                name = "汤色",
                                weightPct = w.liquorColorPct,
                                score = latestGbSession.factorScores.liquorColor,
                                reviewSummary = selections.resolveSummary(resolvedProfile, GbFactorKey.LIQUOR_COLOR),
                            )
                            FactorProgressRow(
                                name = "香气",
                                weightPct = w.aromaPct,
                                score = latestGbSession.factorScores.aroma,
                                reviewSummary = selections.resolveSummary(resolvedProfile, GbFactorKey.AROMA),
                            )
                            FactorProgressRow(
                                name = "滋味",
                                weightPct = w.tastePct,
                                score = latestGbSession.factorScores.taste,
                                reviewSummary = selections.resolveSummary(resolvedProfile, GbFactorKey.TASTE),
                            )
                            FactorProgressRow(
                                name = "叶底",
                                weightPct = w.infusedLeafPct,
                                score = latestGbSession.factorScores.infusedLeaf,
                                reviewSummary = selections.resolveSummary(resolvedProfile, GbFactorKey.INFUSED_LEAF),
                            )
                        } else {
                            Text("尚无国标五因子审评（日常轻记不计入国标分）", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                        }

                        if (tea.flavorTags.isNotEmpty()) {
                            HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.55f))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                tea.flavorTags.forEach { tag ->
                                    FlavorTagChip(
                                        tag = tag,
                                        selected = true,
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 3: 品饮记录时间线（紧凑行距）
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("品饮记录", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            Text(
                                text = "共 ${state.tastings.size} 次",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                        if (state.tastings.isEmpty()) {
                            Text(
                                text = "暂无品饮评测，点击右下角「+ 新增品饮评测」开始记录。",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        } else {
                            state.tastings.forEach { sess ->
                                TastingTimelineItem(
                                    session = sess,
                                    onEdit = { onEditTasting(sess.sessionId) },
                                    onDelete = { onDeleteTasting(sess.sessionId) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    lightboxInitialIndex?.let { initIdx ->
        if (slottedPhotos.isNotEmpty()) {
            TeaImageLightboxDialog(
                photos = slottedPhotos.map { it.second },
                initialIndex = initIdx,
                onDismiss = { lightboxInitialIndex = null },
                bottomActions = { item ->
                    val targetSlot = slottedPhotos.firstOrNull { it.second == item }?.first ?: activeSlot
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailLightboxAction("重拍", Color.Black.copy(alpha = 0.68f)) {
                            lightboxInitialIndex = null
                            onCaptureSlot(targetSlot)
                        }
                        DetailLightboxAction("换相册", Color.Black.copy(alpha = 0.68f)) {
                            lightboxInitialIndex = null
                            onPickSlotGallery(targetSlot)
                        }
                        DetailLightboxAction("删除", TeaGoColors.Error.copy(alpha = 0.9f)) {
                            onDeleteSlot(targetSlot)
                            if (slottedPhotos.size <= 1) {
                                lightboxInitialIndex = null
                            }
                        }
                    }
                },
            )
        }
    }

    if (confirmDeleteTea) {
        AlertDialog(
            onDismissRequest = { confirmDeleteTea = false },
            title = { Text("删除茶卡", fontWeight = FontWeight.Bold) },
            text = { Text("确认从手机茶柜删除「${tea.name}」吗？（已同步到电脑 Obsidian 的随笔文件不会被自动删除。）") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteTea = false
                    onDeleteTea()
                }) {
                    Text("确认删除", color = TeaGoColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTea = false }) {
                    Text("取消", color = TeaGoColors.TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun DetailLightboxAction(
    text: String,
    bgColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = bgColor,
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

private fun copyTextToClipboard(
    context: Context,
    label: String,
    text: String,
    toastMessage: String,
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
