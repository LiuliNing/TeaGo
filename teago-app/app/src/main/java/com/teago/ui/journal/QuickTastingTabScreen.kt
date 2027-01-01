package com.teago.ui.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.data.repository.TeaRepository
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TastingEvalMode
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.navigation.BeginnerDeskBrewPreset
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlinx.coroutines.delay

/**
 * 底栏 Tab 2「茶桌」工作台：
 * 1) 内置独立功夫茶分泡计时器（随时开泡，一键记入茶卡）；
 * 2) 置顶「在喝 / 存茶」快速开泡选茶区（标示最佳泡法，分流日常轻记 / 国标审评）；
 * 3) 按时间倒序的品饮日记时间线（点击条目直达编辑该次评测，点击茶名跳茶详情）。
 */
@Composable
fun QuickTastingTabScreen(
    repository: TeaRepository,
    preferenceColors: TeaPreferenceColors,
    incomingPreset: BeginnerDeskBrewPreset? = null,
    onConsumePreset: () -> Unit = {},
    onStartEval: (teaId: String, evalMode: TastingEvalMode, applyBestBrew: Boolean) -> Unit,
    onEditSession: (teaId: String, sessionId: String) -> Unit,
    onOpenTeaDetail: (String) -> Unit,
    onAddTea: () -> Unit,
    onOpenBeginnerGuide: () -> Unit = {},
) {
    val teas by repository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val tastings by repository.observeAllTastings().collectAsStateWithLifecycle(initialValue = emptyList())
    val teaMap = remember(teas) { teas.associateBy { it.teaId } }
    val bestBrewTeaIds = remember(tastings) {
        tastings.filter { it.isBestBrew }.map { it.teaId }.toSet()
    }
    val prioritizedTeas = remember(teas) {
        teas.sortedBy {
            when (it.status) {
                TeaStatus.DRINKING -> 0
                TeaStatus.AGING -> 1
                TeaStatus.WISHLIST -> 2
                TeaStatus.FINISHED -> 3
            }
        }
    }

    // 独立茶桌计时器状态（与评茶页日常功夫泡秒级计时统一）
    val presets = listOf(5, 8, 10, 15, 20, 30, 45, 60)
    var steepCount by remember { mutableIntStateOf(1) }
    var targetSec by remember { mutableIntStateOf(8) }
    var remainingSec by remember { mutableIntStateOf(8) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var showPickTeaForTimer by remember { mutableStateOf(false) }
    var activePresetBanner by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(incomingPreset?.instanceId) {
        val preset = incomingPreset ?: return@LaunchedEffect
        steepCount = 1
        targetSec = preset.targetSec.coerceAtLeast(3)
        remainingSec = targetSec
        isRunning = false
        isFinished = false
        activePresetBanner = "新手预设 · ${preset.categoryLabel} · ${preset.waterTempText} · ${preset.dosageText} · ${preset.rinseSummary}"
        onConsumePreset()
    }

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (isRunning) {
            delay(1_000L)
            if (remainingSec <= 1) {
                remainingSec = 0
                isRunning = false
                isFinished = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            } else {
                remainingSec -= 1
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TeaGoColors.Background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("茶桌 · 泡茶台", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                Text("即时功夫泡计时、轻记 / 国标双模开评与品饮日记", fontSize = 12.sp, color = TeaGoColors.TextMuted)
            }
            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                modifier = Modifier.clickable(onClick = onOpenBeginnerGuide),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = TeaGoIcons.Help,
                        contentDescription = null,
                        tint = TeaGoColors.Primary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "新手指南",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                    )
                }
            }
        }

        // 1. 内置功夫茶分泡计时卡
        Surface(
            color = if (isFinished) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceCard,
            shape = RoundedCornerShape(TeaGoRadii.Card),
            border = BorderStroke(1.dp, if (isFinished) TeaGoColors.Secondary else TeaGoColors.Border),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("功夫泡计时", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable {
                                steepCount = if (steepCount >= 12) 1 else steepCount + 1
                                isRunning = false
                                isFinished = false
                                remainingSec = targetSec
                            },
                        ) {
                            Text(
                                text = "第 $steepCount 泡 ↻",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = String.format("%02d:%02d", remainingSec / 60, remainingSec % 60),
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isFinished -> TeaGoColors.Secondary
                            isRunning -> TeaGoColors.Primary
                            else -> TeaGoColors.TextPrimary
                        },
                    )
                }

                activePresetBanner?.let { banner ->
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = banner,
                                fontSize = 10.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.weight(1f),
                                lineHeight = 14.sp,
                            )
                            Text(
                                text = "收起",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable { activePresetBanner = null },
                            )
                        }
                    }
                }

                val displayPresets = remember(targetSec) {
                    if (targetSec in presets) presets else (listOf(targetSec) + presets).sorted()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    displayPresets.forEach { sec ->
                        val active = targetSec == sec
                        Surface(
                            color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.clickable {
                                targetSec = sec
                                remainingSec = sec
                                isRunning = false
                                isFinished = false
                            },
                        ) {
                            Text(
                                text = "${sec}s",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = if (active) Color.White else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (isRunning) TeaGoColors.Secondary else TeaGoColors.PrimaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable {
                            if (isRunning) {
                                isRunning = false
                            } else {
                                if (remainingSec <= 0) remainingSec = targetSec
                                isFinished = false
                                isRunning = true
                            }
                        },
                    ) {
                        Text(
                            text = when {
                                isRunning -> "暂停"
                                isFinished -> "再来一泡"
                                remainingSec < targetSec -> "继续"
                                else -> "开始计时"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.clickable {
                            isRunning = false
                            isFinished = false
                            remainingSec = targetSec
                        },
                    ) {
                        Text(
                            text = "重置",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Box(modifier = Modifier.weight(1f))
                    if (teas.isNotEmpty()) {
                        Surface(
                            color = TeaGoColors.SecondaryTint,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { showPickTeaForTimer = true },
                        ) {
                            Text(
                                text = "记入茶卡 →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. 快速开泡选茶区
        if (teas.isEmpty()) {
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable(onClick = onAddTea),
            ) {
                Text(
                    text = "茶柜暂无茶卡，点此先建一款茶 →",
                    fontSize = 13.sp,
                    color = TeaGoColors.Primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Text(
                text = "快速开泡（在喝 / 存茶优先）",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TeaGoColors.TextSecondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                prioritizedTeas.take(14).forEach { tea ->
                    val hasBest = tea.teaId in bestBrewTeaIds
                    Surface(
                        color = TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.widthIn(min = 148.dp, max = 185.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                TeaCategoryPill(category = tea.category)
                                Text(
                                    text = tea.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = TeaGoColors.PrimaryTint,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onStartEval(tea.teaId, TastingEvalMode.DAILY, hasBest) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            text = if (hasBest) "★ 日常泡" else "日常轻记",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TeaGoColors.Primary,
                                        )
                                    }
                                }
                                Surface(
                                    color = TeaGoColors.SurfaceLow,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TeaGoColors.Border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onStartEval(tea.teaId, TastingEvalMode.GB_STANDARD, false) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            text = "国标审评",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. 近期品饮时间线（点击条目直接进入编辑）
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(tastings, key = { it.sessionId }) { sess ->
                val tea = teaMap[sess.teaId] ?: return@items
                val isGb = sess.evalMode == TastingEvalMode.GB_STANDARD
                val prefColor = preferenceColors.colorFor(sess.repurchaseIntent)
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditSession(tea.teaId, sess.sessionId) },
                ) {
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                Text(
                                    text = tea.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clickable { onOpenTeaDetail(tea.teaId) },
                                )
                                TeaCategoryPill(category = tea.category)
                                if (sess.isBestBrew) {
                                    Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "★ 最佳",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TeaGoColors.Secondary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (sess.repurchaseIntent != RepurchaseIntent.UNDECIDED) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(prefColor))
                                }
                                Text(
                                    text = sess.tastedAt.take(10),
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextMuted,
                                )
                            }
                        }
                        val modeText = if (isGb) "国标 ${String.format("%.1f", sess.gbWeightedScore)}" else "日常轻记"
                        val paramLine = listOfNotNull(
                            modeText,
                            sess.vessel.label,
                            sess.waterType.takeIf { it.isNotBlank() },
                            sess.endurance.label,
                            sess.aftertaste.label,
                        ).joinToString(" · ")
                        Text(
                            text = paramLine,
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = if (isGb) TeaGoColors.PrimaryContainer else TeaGoColors.TextSecondary,
                        )
                        val curveText = sess.steepCurve.summaryText()
                        if (curveText.isNotBlank()) {
                            Text(curveText, fontSize = 10.sp, color = TeaGoColors.Primary, lineHeight = 14.sp)
                        }
                        if (sess.notes.isNotBlank()) {
                            Text(sess.notes, fontSize = 11.sp, color = TeaGoColors.TextSecondary, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }

    if (showPickTeaForTimer) {
        AlertDialog(
            onDismissRequest = { showPickTeaForTimer = false },
            containerColor = TeaGoColors.SurfaceCard,
            title = { Text("选择要记入的茶品", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(prioritizedTeas, key = { it.teaId }) { tea ->
                        val hasBest = tea.teaId in bestBrewTeaIds
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPickTeaForTimer = false
                                    onStartEval(tea.teaId, TastingEvalMode.DAILY, hasBest)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tea.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                                TeaCategoryPill(category = tea.category)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPickTeaForTimer = false }) {
                    Text("取消", color = TeaGoColors.TextSecondary)
                }
            },
        )
    }
}
