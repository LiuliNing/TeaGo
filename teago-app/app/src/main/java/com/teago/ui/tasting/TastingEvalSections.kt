package com.teago.ui.tasting

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.BrewVessel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorKey
import com.teago.domain.GbFactorModifierTag
import com.teago.domain.GbFactorReviewCatalog
import com.teago.domain.GbFactorSelection
import com.teago.domain.GbQualityTier
import com.teago.domain.GbStandardsCatalog
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 评茶页顶部双模式切换条：「日常品饮（轻记）」vs「国标审评（GB/T 23776）」。 */
@Composable
fun EvalModeSwitcherBar(
    evalMode: TastingEvalMode,
    onSelectMode: (TastingEvalMode) -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceContainer,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                TastingEvalMode.DAILY to "日常品饮 · 轻记",
                TastingEvalMode.GB_STANDARD to "国标审评 · 23776",
            ).forEach { (mode, label) ->
                val active = evalMode == mode
                Surface(
                    color = if (active) TeaGoColors.PrimaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectMode(mode) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else TeaGoColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

/** 紧凑单行「本次留影（可选）」条：干茶 / 汤色 / 叶底 3 个 54dp 小方槽，兼顾零干扰记录与陈化对比留底。 */
@Composable
fun CompactTastingPhotoStrip(
    state: TastingEvalUiState,
    onCaptureCamera: (PhotoSlot) -> Unit,
    onPickGallery: (PhotoSlot) -> Unit,
    onPreviewPhoto: (PhotoSlot) -> Unit,
) {
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("本次留影", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                    Text("${state.capturedCount}/3", style = TeaGoTypographyTokens.MonoTabular, fontSize = 10.sp, color = TeaGoColors.Outline)
                }
                Text("可选拍干茶、汤色或叶底（点击拍，角标选相册）", fontSize = 10.sp, color = TeaGoColors.TextMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CompactPhotoSlotBox(
                    label = "干茶",
                    mediaRef = state.dryPhotoRef,
                    onCameraClick = { onCaptureCamera(PhotoSlot.DRY) },
                    onGalleryClick = { onPickGallery(PhotoSlot.DRY) },
                    onPreviewClick = { onPreviewPhoto(PhotoSlot.DRY) },
                )
                CompactPhotoSlotBox(
                    label = "汤色",
                    mediaRef = state.liquorPhotoRef,
                    onCameraClick = { onCaptureCamera(PhotoSlot.LIQUOR) },
                    onGalleryClick = { onPickGallery(PhotoSlot.LIQUOR) },
                    onPreviewClick = { onPreviewPhoto(PhotoSlot.LIQUOR) },
                )
                CompactPhotoSlotBox(
                    label = "叶底",
                    mediaRef = state.leafPhotoRef,
                    onCameraClick = { onCaptureCamera(PhotoSlot.LEAF) },
                    onGalleryClick = { onPickGallery(PhotoSlot.LEAF) },
                    onPreviewClick = { onPreviewPhoto(PhotoSlot.LEAF) },
                )
            }
        }
    }
}

@Composable
private fun CompactPhotoSlotBox(
    label: String,
    mediaRef: String?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onPreviewClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(54.dp)
            .clickable(onClick = if (mediaRef != null) onPreviewClick else onCameraClick),
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (mediaRef != null) TeaGoColors.PrimaryContainer else TeaGoColors.OutlineVariant),
    ) {
        if (mediaRef != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                TeaMediaImage(mediaRef = mediaRef, contentDescription = label, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(TeaGoIcons.CameraAdd, contentDescription = label, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(15.dp))
                    Text(label, fontSize = 9.sp, color = TeaGoColors.TextSecondary)
                }
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(16.dp)
                        .clickable(onClick = onGalleryClick),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.Gallery, contentDescription = "相册", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(9.dp))
                    }
                }
            }
        }
    }
}

/** 国标 GB/T 23776-2018 感官审评流程导引条。 */
@Composable
fun GbEvalSequenceBanner() {
    Surface(
        color = TeaGoColors.PrimaryTint,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(color = TeaGoColors.PrimaryContainer, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "审评序",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            Text(
                text = GbStandardsCatalog.EVAL_FLOW_BANNER,
                fontSize = 10.sp,
                color = TeaGoColors.Primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp,
            )
        }
    }
}

/** Card 1: 干茶/汤色/叶底三态留影槽（空槽位直达相机/相册，已拍槽位点击看大图）。 */
@Composable
fun PhotoCaptureRowCard(
    state: TastingEvalUiState,
    onCaptureCamera: (PhotoSlot) -> Unit,
    onPickGallery: (PhotoSlot) -> Unit,
    onPreviewPhoto: (PhotoSlot) -> Unit,
) {
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("茶样留影（外形 → 汤色 → 叶底）", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
            Text("${state.capturedCount} / 3", style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.Outline)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PhotoSlotBox(
                label = "干茶",
                mediaRef = state.dryPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.DRY) },
                onGalleryClick = { onPickGallery(PhotoSlot.DRY) },
                onPreviewClick = { onPreviewPhoto(PhotoSlot.DRY) },
                modifier = Modifier.weight(1f),
            )
            PhotoSlotBox(
                label = "汤色",
                mediaRef = state.liquorPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.LIQUOR) },
                onGalleryClick = { onPickGallery(PhotoSlot.LIQUOR) },
                onPreviewClick = { onPreviewPhoto(PhotoSlot.LIQUOR) },
                modifier = Modifier.weight(1f),
            )
            PhotoSlotBox(
                label = "叶底",
                mediaRef = state.leafPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.LEAF) },
                onGalleryClick = { onPickGallery(PhotoSlot.LEAF) },
                onPreviewClick = { onPreviewPhoto(PhotoSlot.LEAF) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PhotoSlotBox(
    label: String,
    mediaRef: String?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = if (mediaRef != null) onPreviewClick else onCameraClick),
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, if (mediaRef != null) TeaGoColors.PrimaryContainer else TeaGoColors.OutlineVariant),
    ) {
        if (mediaRef != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                TeaMediaImage(mediaRef = mediaRef, contentDescription = label, cornerRadius = TeaGoRadii.Control, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(TeaGoIcons.CameraAdd, contentDescription = label, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("+ $label", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                }
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(24.dp)
                        .clickable(onClick = onGalleryClick),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.Gallery, contentDescription = "从相册选$label", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

/** Card 2: 冲泡参数、功夫茶进阶（用水/醒茶/前中后段）、最佳泡法复用、AI 排障与计时卡片。 */
@Composable
fun BrewParamsCard(
    state: TastingEvalUiState,
    onSelectProfile: (GbEvalProfile) -> Unit,
    onSelectVessel: (BrewVessel) -> Unit,
    onOpenVesselGuide: () -> Unit = {},
    onLeafGramsChange: (String) -> Unit,
    onWaterTempChange: (String) -> Unit,
    onVolumeChange: (String) -> Unit,
    onSelectWaterTypePreset: (String) -> Unit,
    onWaterTypeChange: (String) -> Unit,
    onSelectWakingPreset: (String) -> Unit,
    onWakingStateChange: (String) -> Unit,
    onToggleSteepCurve: () -> Unit,
    onUpdateSteepCurve: ((SteepCurveRecord) -> SteepCurveRecord) -> Unit,
    onApplyBestBrew: () -> Unit,
    onApplyCodexBrew: () -> Unit,
    onApplyGbBrew: () -> Unit,
    onOpenBrewTrouble: () -> Unit,
    onSelectDailyDuration: (Int) -> Unit,
    onAdvanceDailySteep: () -> Unit,
    onSelectSteepStep: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
) {
    val codex = state.linkedCodex
    val protocol = state.brewProtocol
    val steps = protocol.steps
    val activeStep = steps[state.currentSteepIndex.coerceIn(0, steps.lastIndex)]
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.timerFinished) {
        if (state.timerFinished) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.evalMode == TastingEvalMode.GB_STANDARD) "冲泡参数与国标计时" else "冲泡参数与功夫茶记录",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TeaGoColors.TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.bestBrewSession != null) {
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable(onClick = onApplyBestBrew),
                    ) {
                        Text(
                            text = "★ 最佳泡法",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (state.evalMode == TastingEvalMode.GB_STANDARD) {
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onApplyGbBrew),
                    ) {
                        Text(
                            text = "套用国标",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (codex != null) {
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onApplyCodexBrew),
                    ) {
                        Text(
                            text = "套用图鉴",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.3f)),
                    modifier = Modifier.clickable(onClick = onOpenBrewTrouble),
                ) {
                    Text(
                        text = "AI 排障",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // 国标 11 类审评形态（仅国标审评模式下展示）
        AnimatedVisibility(visible = state.evalMode == TastingEvalMode.GB_STANDARD) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("国标审评形态（决定权数与审评泡法）", fontSize = 10.sp, color = TeaGoColors.TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    GbEvalProfile.entries.forEach { profile ->
                        val active = state.gbEvalProfile == profile
                        Surface(
                            color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { onSelectProfile(profile) },
                        ) {
                            Text(
                                text = profile.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        state.brewPresetTip?.let { tip ->
            Text(
                text = tip,
                fontSize = 10.sp,
                color = TeaGoColors.PrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BrewVessel.entries.forEach { vessel ->
                    val active = state.vessel == vessel
                    Surface(
                        color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(50),
                        border = if (active) BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)) else null,
                        modifier = Modifier.clickable { onSelectVessel(vessel) },
                    ) {
                        Text(
                            text = vessel.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Surface(
                color = TeaGoColors.SurfaceLow,
                shape = CircleShape,
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier
                    .size(26.dp)
                    .clickable(onClick = onOpenVesselGuide),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = TeaGoIcons.Help,
                        contentDescription = "查看器具图解",
                        tint = TeaGoColors.TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniParamField("投茶(g)", state.leafGramsText, onLeafGramsChange, Modifier.weight(1f))
            MiniParamField("水温(℃)", state.waterTempText, onWaterTempChange, Modifier.weight(1f))
            MiniParamField("容量(ml)", state.volumeMlText, onVolumeChange, Modifier.weight(1f))
        }

        // 功夫茶进阶：冲泡用水 & 醒茶状态快选
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("用水", fontSize = 10.sp, color = TeaGoColors.TextMuted, modifier = Modifier.padding(end = 2.dp))
                TeaDictionaries.waterTypePresets.forEach { preset ->
                    val active = state.waterType == preset
                    Surface(
                        color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                        modifier = Modifier.clickable { onSelectWaterTypePreset(preset) },
                    ) {
                        Text(
                            text = preset,
                            fontSize = 10.sp,
                            color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("醒茶", fontSize = 10.sp, color = TeaGoColors.TextMuted, modifier = Modifier.padding(end = 2.dp))
                TeaDictionaries.wakingStatePresets.forEach { preset ->
                    val active = state.wakingState == preset
                    Surface(
                        color = if (active) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) TeaGoColors.Secondary else TeaGoColors.Border),
                        modifier = Modifier.clickable { onSelectWakingPreset(preset) },
                    ) {
                        Text(
                            text = preset,
                            fontSize = 10.sp,
                            color = if (active) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        // 可折叠：前中后段出汤变化（功夫茶核心风味演进记录）
        Surface(
            color = TeaGoColors.SurfaceLow,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, TeaGoColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleSteepCurve),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.steepCurve.isBlank) "前中后段出汤变化（可选折叠）" else "前中后段出汤变化 · 已记",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.steepCurve.isBlank) TeaGoColors.TextSecondary else TeaGoColors.Primary,
                    )
                    Text(
                        text = if (state.isSteepCurveExpanded) "收起" else "展开",
                        fontSize = 10.sp,
                        color = TeaGoColors.Primary,
                    )
                }
                AnimatedVisibility(visible = state.isSteepCurveExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SteepStageRow(
                            stageLabel = "前段 1-3泡",
                            sec = state.steepCurve.earlySeconds,
                            note = state.steepCurve.earlyNotes,
                            onSecChange = { v -> onUpdateSteepCurve { it.copy(earlySeconds = v) } },
                            onNoteChange = { v -> onUpdateSteepCurve { it.copy(earlyNotes = v) } },
                        )
                        SteepStageRow(
                            stageLabel = "中段 4-6泡",
                            sec = state.steepCurve.midSeconds,
                            note = state.steepCurve.midNotes,
                            onSecChange = { v -> onUpdateSteepCurve { it.copy(midSeconds = v) } },
                            onNoteChange = { v -> onUpdateSteepCurve { it.copy(midNotes = v) } },
                        )
                        SteepStageRow(
                            stageLabel = "尾水 7泡+",
                            sec = state.steepCurve.lateSeconds,
                            note = state.steepCurve.lateNotes,
                            onSecChange = { v -> onUpdateSteepCurve { it.copy(lateSeconds = v) } },
                            onNoteChange = { v -> onUpdateSteepCurve { it.copy(lateNotes = v) } },
                        )
                    }
                }
            }
        }

        // 计时器：日常模式用秒级功夫泡快出计时（与茶桌统一）；国标模式明确标注实验室强浸提审评法
        Surface(
            color = if (state.timerFinished) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceLow,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (state.timerFinished) TeaGoColors.Secondary.copy(alpha = 0.55f) else TeaGoColors.Border,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.evalMode == TastingEvalMode.DAILY) {
                val dailyPresets = listOf(5, 8, 10, 15, 20, 30, 45, 60)
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("功夫泡计时", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable(onClick = onAdvanceDailySteep),
                            ) {
                                Text(
                                    text = "第 ${state.dailySteepNumber} 泡 ↻",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 10.sp,
                                    color = TeaGoColors.Primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = formatTimerMmSs(state.dailyRemainingSec),
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                state.timerFinished -> TeaGoColors.Secondary
                                state.isTimerRunning -> TeaGoColors.Primary
                                else -> TeaGoColors.TextPrimary
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        dailyPresets.forEach { sec ->
                            val selected = state.dailyTargetSec == sec
                            Surface(
                                color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                                modifier = Modifier.clickable { onSelectDailyDuration(sec) },
                            ) {
                                Text(
                                    text = "${sec}s",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 10.sp,
                                    color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.timerFinished) "已到出汤时间，请沥干茶汤" else "日常功夫泡快出计时（点泡次可顺延）",
                            fontSize = 10.sp,
                            color = if (state.timerFinished) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (state.isTimerRunning) TeaGoColors.Secondary else TeaGoColors.PrimaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable(onClick = onToggleTimer),
                            ) {
                                Text(
                                    text = when {
                                        state.isTimerRunning -> "暂停"
                                        state.timerFinished -> "再来一泡"
                                        state.dailyRemainingSec < state.dailyTargetSec -> "继续"
                                        else -> "开始计时"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                            Surface(
                                color = TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier.clickable(onClick = onResetTimer),
                            ) {
                                Text(
                                    text = "重置",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "国标审评 · ${protocol.methodName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = "${protocol.grams.let { if (it % 1.0 == 0.0) it.toInt() else it }}g · ${protocol.volumeMl}ml · ${protocol.waterTempC}℃",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = TeaGoColors.TextMuted,
                        )
                    }
                    Text(
                        text = "GB/T 23776 实验室强浸提审评法（用于暴露优缺点，非日常饮用泡法）",
                        fontSize = 9.sp,
                        color = TeaGoColors.TextMuted,
                    )

                    if (steps.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            steps.forEachIndexed { idx, step ->
                                val selected = idx == state.currentSteepIndex
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceCard,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                                    modifier = Modifier.clickable { onSelectSteepStep(idx) },
                                ) {
                                    Text(
                                        text = step.title,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = formatTimerMmSs(state.timerRemainingSec),
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    state.timerFinished -> TeaGoColors.Secondary
                                    state.isTimerRunning -> TeaGoColors.Primary
                                    else -> TeaGoColors.TextPrimary
                                },
                            )
                            val midTriggered = activeStep.midAlertSec != null &&
                                state.timerRemainingSec <= activeStep.midAlertSec &&
                                state.timerRemainingSec > 0
                            val hintText = when {
                                state.timerFinished -> "已到出汤时间 · ${activeStep.focusTip}"
                                midTriggered -> activeStep.midHint ?: activeStep.focusTip
                                else -> activeStep.focusTip
                            }
                            Text(
                                text = hintText,
                                fontSize = 10.sp,
                                color = if (state.timerFinished || midTriggered) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                                lineHeight = 14.sp,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (state.isTimerRunning) TeaGoColors.Secondary else TeaGoColors.PrimaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable(onClick = onToggleTimer),
                            ) {
                                Text(
                                    text = when {
                                        state.isTimerRunning -> "暂停"
                                        state.timerFinished -> "重来"
                                        state.timerRemainingSec < activeStep.durationSec -> "继续"
                                        else -> "开始计时"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                            Surface(
                                color = TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier.clickable(onClick = onResetTimer),
                            ) {
                                Text(
                                    text = "重置",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimerMmSs(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return String.format("%02d:%02d", safe / 60, safe % 60)
}

@Composable
private fun SteepStageRow(
    stageLabel: String,
    sec: String,
    note: String,
    onSecChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stageLabel, fontSize = 10.sp, color = TeaGoColors.TextSecondary, modifier = Modifier.width(56.dp))
        OutlinedTextField(
            value = sec,
            onValueChange = onSecChange,
            singleLine = true,
            placeholder = { Text("5s/8s", fontSize = 10.sp) },
            textStyle = TeaGoTypographyTokens.MonoTabular.copy(fontSize = 11.sp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(0.75f),
        )
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            singleLine = true,
            placeholder = { Text("花香清甜/汤稠", fontSize = 10.sp) },
            textStyle = TeaGoTypographyTokens.MonoTabular.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1.35f),
        )
    }
}

@Composable
private fun MiniParamField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label, fontSize = 10.sp) },
        textStyle = TeaGoTypographyTokens.MonoTabular.copy(fontSize = 12.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(TeaGoRadii.Control),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TeaGoColors.SurfaceCard,
            unfocusedContainerColor = TeaGoColors.SurfaceLow,
            focusedBorderColor = TeaGoColors.PrimaryContainer,
            unfocusedBorderColor = TeaGoColors.Border,
        ),
        modifier = modifier,
    )
}

/**
 * Card 3: 国标五因子手风琴点选审评卡片：
 * 按当前茶审评形态展示每个因子的 4 档基线与特征/缺陷标签，点击自动算分并支持 ±1 分微调。
 */
@Composable
fun GbFactorsCard(
    state: TastingEvalUiState,
    onToggleExpandFactor: (GbFactorKey) -> Unit,
    onExpandNextFactor: (GbFactorKey) -> Unit,
    onSelectTier: (GbFactorKey, GbQualityTier) -> Unit,
    onToggleTag: (GbFactorKey, String) -> Unit,
    onAdjustScore: (GbFactorKey, Int) -> Unit,
    onToggleSensoryReference: () -> Unit,
    onSelectRefTab: (Int) -> Unit,
) {
    val sensory = state.linkedCodex?.sensory
    val hasCodexSensory = sensory != null && sensory.hasAny
    val productStd = state.matchedProductStandard
    val hasReference = hasCodexSensory || productStd != null
    val activeFactors = GbFactorKey.entries.filter {
        GbFactorReviewCatalog.isFactorEvaluated(state.gbEvalProfile, it)
    }

    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TeaGoColors.PrimaryContainer))
                Text("国标五因子审评", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Surface(color = TeaGoColors.SurfaceContainer, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "已评 ${state.ratedFactorCount}/${state.totalEvaluatedFactorCount}",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = if (state.ratedFactorCount == state.totalEvaluatedFactorCount) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hasReference) {
                    Surface(
                        color = if (state.isSensoryRefExpanded) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable(onClick = onToggleSensoryReference),
                    ) {
                        Text(
                            text = if (state.isSensoryRefExpanded) "收起对照" else "图鉴/实标对照",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.isSensoryRefExpanded) Color.White else TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "GB/T 23776",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = TeaGoColors.PrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = hasReference && state.isSensoryRefExpanded) {
            Surface(
                color = TeaGoColors.SurfaceLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hasCodexSensory && productStd != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RefModeChip("图鉴感官对照", state.refTabIndex == 0) { onSelectRefTab(0) }
                            RefModeChip("单品国标实标", state.refTabIndex == 1) { onSelectRefTab(1) }
                        }
                    }

                    if (hasCodexSensory && (productStd == null || state.refTabIndex == 0)) {
                        SensoryRefLine("外形", listOf(sensory!!.shape, sensory.color).filter { it.isNotBlank() }.joinToString("，"))
                        SensoryRefLine("汤色", sensory.liquorColor)
                        SensoryRefLine("香气", sensory.aroma)
                        SensoryRefLine("滋味", sensory.taste)
                        SensoryRefLine("叶底", sensory.infusedLeaf)
                    } else if (productStd != null) {
                        Text(
                            text = "单品国标：${productStd.code} ${productStd.shortName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TeaGoColors.Primary,
                        )
                        Text(productStd.topGradeSensory, fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 14.sp)
                        if (productStd.standardGradeSensory.isNotBlank()) {
                            Text(productStd.standardGradeSensory, fontSize = 10.sp, color = TeaGoColors.TextMuted, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            GbFactorKey.entries.forEach { factor ->
                val weightPct = factor.weightFor(state.gbEvalProfile)
                val evaluated = GbFactorReviewCatalog.isFactorEvaluated(state.gbEvalProfile, factor)
                val score = when (factor) {
                    GbFactorKey.SHAPE -> state.factorScores.shape
                    GbFactorKey.LIQUOR_COLOR -> state.factorScores.liquorColor
                    GbFactorKey.AROMA -> state.factorScores.aroma
                    GbFactorKey.TASTE -> state.factorScores.taste
                    GbFactorKey.INFUSED_LEAF -> state.factorScores.infusedLeaf
                }
                val selection = state.factorSelections[factor]
                val isLastEvaluated = activeFactors.lastOrNull() == factor

                GbFactorAccordionItem(
                    profile = state.gbEvalProfile,
                    factor = factor,
                    weightPct = weightPct,
                    isEvaluated = evaluated,
                    score = score,
                    selection = selection,
                    isExpanded = evaluated && state.expandedFactor == factor,
                    isLastEvaluated = isLastEvaluated,
                    onToggleExpand = { onToggleExpandFactor(factor) },
                    onSelectTier = { tier -> onSelectTier(factor, tier) },
                    onToggleTag = { tag -> onToggleTag(factor, tag) },
                    onAdjustScore = { delta -> onAdjustScore(factor, delta) },
                    onAdvanceNext = { onExpandNextFactor(factor) },
                )
            }
        }
    }
}

@Composable
private fun RefModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(50),
        border = if (!selected) BorderStroke(1.dp, TeaGoColors.Border) else null,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else TeaGoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun SensoryRefLine(label: String, text: String) {
    if (text.isBlank()) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary, modifier = Modifier.width(28.dp))
        Text(text, fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 14.sp, modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GbFactorAccordionItem(
    profile: GbEvalProfile,
    factor: GbFactorKey,
    weightPct: Int,
    isEvaluated: Boolean,
    score: Int,
    selection: GbFactorSelection,
    isExpanded: Boolean,
    isLastEvaluated: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTier: (GbQualityTier) -> Unit,
    onToggleTag: (String) -> Unit,
    onAdjustScore: (Int) -> Unit,
    onAdvanceNext: () -> Unit,
) {
    if (!isEvaluated) {
        Surface(
            color = TeaGoColors.SurfaceLow,
            shape = RoundedCornerShape(TeaGoRadii.Control),
            border = BorderStroke(1.dp, TeaGoColors.Border.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${factor.label} 0% · ${profile.label}不参与审评",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Text(
                    text = "—",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 12.sp,
                    color = TeaGoColors.TextMuted,
                )
            }
        }
        return
    }

    val spec = GbFactorReviewCatalog.specFor(profile, factor)
    val summaryText = if (selection.isRated) {
        GbFactorReviewCatalog.formatSelectionSummary(profile, factor, selection)
    } else {
        "点选档位与特征自动打分（默认 84）"
    }

    Surface(
        color = if (isExpanded) TeaGoColors.SurfaceLow else TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isExpanded -> TeaGoColors.PrimaryContainer.copy(alpha = 0.6f)
                selection.isRated -> TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)
                else -> TeaGoColors.Border
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 因子头部摘要行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${factor.label} ×$weightPct%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.TextPrimary,
                    )
                    Surface(
                        color = if (selection.isRated) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = selection.tier?.let { "${it.label}档" } ?: "待评",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selection.isRated) TeaGoColors.Primary else TeaGoColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    if (!isExpanded) {
                        Text(
                            text = summaryText,
                            fontSize = 10.sp,
                            color = if (selection.isRated) TeaGoColors.TextSecondary else TeaGoColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (selection.isRated) "${score}分" else "—",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 13.sp,
                        color = if (selection.isRated) TeaGoColors.Primary else TeaGoColors.TextMuted,
                    )
                    Text(
                        text = if (isExpanded) "▲" else "▼",
                        fontSize = 9.sp,
                        color = TeaGoColors.TextMuted,
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 1. 4 档国标品质基线（单选）
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        spec.tiers.forEach { tierOpt ->
                            val selected = selection.tier == tierOpt.tier
                            Surface(
                                color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTier(tierOpt.tier) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Surface(
                                                color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = tierOpt.tier.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else TeaGoColors.TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                            Text(
                                                text = tierOpt.headline,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                            )
                                        }
                                        Text(
                                            text = "基线 ${tierOpt.tier.baseScore}",
                                            style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                                            fontSize = 10.sp,
                                            color = if (selected) TeaGoColors.Primary else TeaGoColors.TextMuted,
                                        )
                                    }
                                    Text(
                                        text = tierOpt.detail,
                                        fontSize = 10.sp,
                                        color = TeaGoColors.TextSecondary,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                        }
                    }

                    // 2. 正向亮点（加分）
                    if (spec.positiveTags.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("正向亮点（可多选加分）", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Primary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                spec.positiveTags.forEach { tag ->
                                    ModifierTagChip(
                                        tag = tag,
                                        selected = tag.label in selection.selectedTags,
                                        onClick = { onToggleTag(tag.label) },
                                    )
                                }
                            }
                        }
                    }

                    // 3. 常见缺陷（扣分）
                    if (spec.defectTags.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("常见缺陷（可多选扣分）", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Secondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                spec.defectTags.forEach { tag ->
                                    ModifierTagChip(
                                        tag = tag,
                                        selected = tag.label in selection.selectedTags,
                                        onClick = { onToggleTag(tag.label) },
                                    )
                                }
                            }
                        }
                    }

                    // 4. 轻量 ±1 微调 + 推进下一项
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("微调", fontSize = 10.sp, color = TeaGoColors.TextMuted)
                            StepAdjustButton(label = "−", enabled = score > 60) { onAdjustScore(-1) }
                            Text(
                                text = if (selection.isRated) "$score" else "84(默认)",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 12.sp,
                                color = if (selection.isRated) TeaGoColors.Primary else TeaGoColors.TextMuted,
                            )
                            StepAdjustButton(label = "+", enabled = score < 100) { onAdjustScore(1) }
                        }

                        Surface(
                            color = TeaGoColors.PrimaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable(onClick = onAdvanceNext),
                        ) {
                            Text(
                                text = if (isLastEvaluated) "完成并收起" else "下一项 →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModifierTagChip(
    tag: GbFactorModifierTag,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val deltaText = if (tag.delta > 0) "+${tag.delta}" else "${tag.delta}"
    val bgColor = when {
        selected && tag.isPositive -> TeaGoColors.PrimaryTint
        selected && !tag.isPositive -> TeaGoColors.ErrorContainer
        else -> TeaGoColors.SurfaceCard
    }
    val borderColor = when {
        selected && tag.isPositive -> TeaGoColors.PrimaryContainer
        selected && !tag.isPositive -> TeaGoColors.Error.copy(alpha = 0.55f)
        else -> TeaGoColors.Border
    }
    val textColor = when {
        selected && tag.isPositive -> TeaGoColors.Primary
        selected && !tag.isPositive -> TeaGoColors.OnErrorContainer
        else -> TeaGoColors.TextSecondary
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = "${tag.label} $deltaText",
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun StepAdjustButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (enabled) TeaGoColors.Border else TeaGoColors.Border.copy(alpha = 0.4f)),
        modifier = Modifier
            .size(24.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) TeaGoColors.TextPrimary else TeaGoColors.TextMuted,
            )
        }
    }
}

@Composable
fun EvalCard(content: @Composable () -> Unit) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            content()
        }
    }
}
