package com.teago.ui.tasting

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.teago.domain.GbFactorScores
import com.teago.domain.GbScoringEngine
import com.teago.domain.GbStandardsCatalog
import com.teago.ui.components.TeaGoCircleSlider
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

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

/** Card 2: 冲泡器具、国标 11 类审评形态切换与内置泡次倒计时卡片。 */
@Composable
fun BrewParamsCard(
    state: TastingEvalUiState,
    onSelectProfile: (GbEvalProfile) -> Unit,
    onSelectVessel: (BrewVessel) -> Unit,
    onLeafGramsChange: (String) -> Unit,
    onWaterTempChange: (String) -> Unit,
    onVolumeChange: (String) -> Unit,
    onApplyCodexBrew: () -> Unit,
    onApplyGbBrew: () -> Unit,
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
            Text("冲泡参数与国标计时", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = TeaGoColors.SecondaryTint,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable(onClick = onApplyGbBrew),
                ) {
                    Text(
                        text = "套用国标参数",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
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
            }
        }

        // 国标 11 类审评形态（影响权数表 4 与审评计时方案）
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
            modifier = Modifier
                .fillMaxWidth()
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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniParamField("投茶(g)", state.leafGramsText, onLeafGramsChange, Modifier.weight(1f))
            MiniParamField("水温(℃)", state.waterTempText, onWaterTempChange, Modifier.weight(1f))
            MiniParamField("容量(ml)", state.volumeMlText, onVolumeChange, Modifier.weight(1f))
        }

        // 内置国标审评泡次倒计时条
        Surface(
            color = if (state.timerFinished) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceLow,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (state.timerFinished) TeaGoColors.Secondary.copy(alpha = 0.55f) else TeaGoColors.Border,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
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
                        text = protocol.methodName,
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

private fun formatTimerMmSs(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return String.format("%02d:%02d", safe / 60, safe % 60)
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

/** Card 3: 国标五因子滑块卡片（甲/乙/丙分档实时标注 + 可展开附录 B/单品国标 & 图鉴感官对照尺）。 */
@Composable
fun GbFactorsCard(
    state: TastingEvalUiState,
    onUpdateFactor: ((GbFactorScores) -> GbFactorScores) -> Unit,
    onToggleSensoryReference: () -> Unit,
    onSelectRefTab: (Int) -> Unit,
) {
    val w = state.weights
    val fs = state.factorScores
    val sensory = state.linkedCodex?.sensory
    val hasCodexSensory = sensory != null && sensory.hasAny
    val rubric = GbStandardsCatalog.rubricFor(state.gbEvalProfile)
    val productStd = state.matchedProductStandard

    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TeaGoColors.PrimaryContainer))
                Text("国标五因子审评", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (state.isSensoryRefExpanded) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable(onClick = onToggleSensoryReference),
                ) {
                    Text(
                        text = if (state.isSensoryRefExpanded) "收起对照" else "国标/图鉴对照",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.isSensoryRefExpanded) Color.White else TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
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

        AnimatedVisibility(visible = state.isSensoryRefExpanded) {
            Surface(
                color = TeaGoColors.SurfaceLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hasCodexSensory) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RefModeChip("附录B 甲乙丙", state.refTabIndex == 0) { onSelectRefTab(0) }
                            RefModeChip("图鉴感官对照", state.refTabIndex == 1) { onSelectRefTab(1) }
                        }
                    }

                    if (!hasCodexSensory || state.refTabIndex == 0) {
                        Text(
                            text = "${state.gbEvalProfile.label} · 附录 B 评分基准（甲90~99 / 乙80~89 / 丙70~79）",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                        )
                        rubric.criteria.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "${item.factorName}（${item.weightPct}%）",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.TextPrimary,
                                )
                                Text("甲：${item.gradeA}", fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 13.sp)
                                Text("乙：${item.gradeB}", fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 13.sp)
                                Text("丙：${item.gradeC}", fontSize = 10.sp, color = TeaGoColors.TextMuted, lineHeight = 13.sp)
                            }
                        }
                        if (productStd != null) {
                            Surface(
                                color = TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "单品国标：${productStd.code} ${productStd.shortName}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TeaGoColors.Primary,
                                    )
                                    Text(productStd.topGradeSensory, fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 13.sp)
                                }
                            }
                        }
                    } else {
                        SensoryRefLine("外形", listOf(sensory!!.shape, sensory.color).filter { it.isNotBlank() }.joinToString("，"))
                        SensoryRefLine("汤色", sensory.liquorColor)
                        SensoryRefLine("香气", sensory.aroma)
                        SensoryRefLine("滋味", sensory.taste)
                        SensoryRefLine("叶底", sensory.infusedLeaf)
                    }
                }
            }
        }

        GbFactorSlider("外形", w.shapePct, fs.shape) { v -> onUpdateFactor { it.copy(shape = v) } }
        GbFactorSlider("汤色", w.liquorColorPct, fs.liquorColor) { v -> onUpdateFactor { it.copy(liquorColor = v) } }
        GbFactorSlider("香气", w.aromaPct, fs.aroma) { v -> onUpdateFactor { it.copy(aroma = v) } }
        GbFactorSlider("滋味", w.tastePct, fs.taste) { v -> onUpdateFactor { it.copy(taste = v) } }
        GbFactorSlider("叶底", w.infusedLeafPct, fs.infusedLeaf) { v -> onUpdateFactor { it.copy(infusedLeaf = v) } }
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

@Composable
private fun GbFactorSlider(label: String, weightPct: Int, value: Int, onChange: (Int) -> Unit) {
    val tier = GbScoringEngine.gradeTierFor(value)
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                val weightText = if (weightPct == 0) "非审评项 0%" else "×$weightPct%"
                Text("$label $weightText", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                if (weightPct > 0) {
                    Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = "${tier}档",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Text(value.toString(), style = TeaGoTypographyTokens.MonoTabular, fontSize = 12.sp, color = TeaGoColors.Primary)
        }
        TeaGoCircleSlider(
            value = value,
            onValueChange = onChange,
            valueRange = 60..100,
            activeColor = if (weightPct == 0) TeaGoColors.Outline else TeaGoColors.PrimaryContainer,
        )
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
