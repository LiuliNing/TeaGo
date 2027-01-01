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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.ai.TeaAiKnowledgeStore
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.data.repository.TeaRepository
import com.teago.domain.DeskBrewEvalDraft
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TastingEvalMode
import com.teago.domain.TeaBrewPlanBuilder
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 底栏 Tab 2「茶桌 · 泡茶台」工作台：
 * 1) 应用级功夫茶多泡计时台（切页不重置，支持选茶自动生成多泡流程、自定义分秒与 ±5s 微调）；
 * 2) 置顶「在喝 / 存茶」快速开泡选茶区（一键上桌计时或直达日常/国标评茶）；
 * 3) 按时间倒序的品饮日记时间线（点击条目直达编辑该次评测，点击茶名跳茶详情）。
 */
@Composable
fun QuickTastingTabScreen(
    repository: TeaRepository,
    codexRepository: TeaCodexRepository,
    aiKnowledgeStore: TeaAiKnowledgeStore,
    timerController: TeaBrewTimerController,
    preferenceColors: TeaPreferenceColors,
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onStartEval: (teaId: String, evalMode: TastingEvalMode, applyBestBrew: Boolean) -> Unit,
    onStartEvalWithDraft: (DeskBrewEvalDraft) -> Unit,
    onEditSession: (teaId: String, sessionId: String) -> Unit,
    onOpenTeaDetail: (String) -> Unit,
    onAddTea: () -> Unit,
    onOpenBeginnerGuide: () -> Unit = {},
) {
    val teas by repository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val tastings by repository.observeAllTastings().collectAsStateWithLifecycle(initialValue = emptyList())
    val timerState by timerController.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val teaMap = remember(teas) { teas.associateBy { it.teaId } }
    val bestBrewMap = remember(tastings) {
        tastings.filter { it.isBestBrew }.associateBy { it.teaId }
    }
    val bestBrewTeaIds = remember(bestBrewMap) { bestBrewMap.keys }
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

    val presets = remember { listOf(5, 8, 10, 15, 20, 30, 45, 60) }
    var showPickTeaForDesk by remember { mutableStateOf(false) }
    var showPickTeaForRecord by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    fun loadTeaOntoDesk(tea: TeaItem) {
        scope.launch {
            val best = bestBrewMap[tea.teaId]
            val codex = TeaCodexMatcher.resolveForTea(tea, codexRepository.allTeas)
            val aiCard = withContext(Dispatchers.IO) { aiKnowledgeStore.load(tea.teaId).quickCard }
            val plan = TeaBrewPlanBuilder.buildForTea(
                tea = tea,
                bestBrewSession = best,
                codexEntry = codex,
                aiQuickCard = aiCard,
            )
            timerController.loadPlan(plan)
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
                Text("选茶自动生成多泡流程 · 切页不中断计时", fontSize = 12.sp, color = TeaGoColors.TextMuted)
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

        // 1. 功夫茶多泡计时台（状态托管于 AppContainer，跨页不重置）
        val activePlan = timerState.activePlan
        Surface(
            color = if (timerState.isFinished) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceCard,
            shape = RoundedCornerShape(TeaGoRadii.Card),
            border = BorderStroke(1.dp, if (timerState.isFinished) TeaGoColors.Secondary else TeaGoColors.Border),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 1a. 选茶上桌头部条
                if (activePlan != null) {
                    Surface(
                        color = TeaGoColors.PrimaryTint.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.22f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = activePlan.teaName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TeaGoColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        color = TeaGoColors.SurfaceCard,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                                    ) {
                                        Text(
                                            text = activePlan.source.badge,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TeaGoColors.Primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (teas.isNotEmpty()) {
                                        Text(
                                            text = "换茶",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TeaGoColors.Primary,
                                            modifier = Modifier.clickable { showPickTeaForDesk = true },
                                        )
                                    }
                                    Text(
                                        text = "清空",
                                        fontSize = 11.sp,
                                        color = TeaGoColors.TextMuted,
                                        modifier = Modifier.clickable { timerController.clearPlan() },
                                    )
                                    BrewSoundToggleButton(
                                        enabled = soundEnabled,
                                        onToggle = onToggleSound,
                                    )
                                }
                            }
                            Text(
                                text = listOf(
                                    activePlan.vessel.label,
                                    activePlan.dosageText,
                                    activePlan.waterTempText,
                                    activePlan.rinseSummary,
                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                fontSize = 10.sp,
                                color = TeaGoColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 1b. 多泡流程横条（润茶 + 1..N 泡，带已泡 ✓ 标）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        activePlan.steps.forEachIndexed { idx, step ->
                            val isCurrent = idx == timerState.currentStepIndex
                            val isDone = step.index in timerState.recordedStepSeconds
                            val shortTitle = if (step.isRinse) "润茶" else "${step.index}泡"
                            Surface(
                                color = when {
                                    isCurrent -> TeaGoColors.PrimaryContainer
                                    isDone -> TeaGoColors.PrimaryTint
                                    else -> TeaGoColors.SurfaceLow
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCurrent -> TeaGoColors.PrimaryContainer
                                        isDone -> TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)
                                        else -> TeaGoColors.Border
                                    },
                                ),
                                modifier = Modifier.clickable { timerController.selectStep(idx) },
                            ) {
                                Text(
                                    text = "$shortTitle ${step.defaultSeconds}s${if (isDone) " ✓" else ""}",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 10.sp,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                    color = when {
                                        isCurrent -> Color.White
                                        isDone -> TeaGoColors.Primary
                                        else -> TeaGoColors.TextSecondary
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                } else if (teas.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showPickTeaForDesk = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "选择一款茶卡，自动生成多泡流程与参数",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "选茶上桌 →",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.Primary,
                                )
                            }
                        }
                        BrewSoundToggleButton(
                            enabled = soundEnabled,
                            onToggle = onToggleSound,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "建卡后可选茶自动生成多泡流程",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextMuted,
                        )
                        BrewSoundToggleButton(
                            enabled = soundEnabled,
                            onToggle = onToggleSound,
                        )
                    }
                }

                // 1c. 泡数 + 大号倒计时（可点击自定义）+ ±5s 微调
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
                            modifier = Modifier.clickable { timerController.nextStep() },
                        ) {
                            Text(
                                text = "${timerState.currentStepLabel} ↻",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.clickable { timerController.adjustSeconds(-5) },
                        ) {
                            Text(
                                text = "-5s",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = formatTimerDisplay(timerState.remainingSec),
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                timerState.isFinished -> TeaGoColors.Secondary
                                timerState.isRunning -> TeaGoColors.Primary
                                else -> TeaGoColors.TextPrimary
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showCustomDurationDialog = true }
                                .padding(horizontal = 4.dp),
                        )
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.clickable { timerController.adjustSeconds(5) },
                        ) {
                            Text(
                                text = "+5s",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // 到点出汤提示条
                timerState.finishedMessage?.let { finishMsg ->
                    Surface(
                        color = TeaGoColors.Secondary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = finishMsg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "收起",
                                fontSize = 10.sp,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable { timerController.dismissFinishedBanner() },
                            )
                        }
                    }
                }

                // 1d. 秒数预设胶囊 + 自定义入口
                val displayPresets = remember(timerState.targetSec) {
                    if (timerState.targetSec in presets) presets else (listOf(timerState.targetSec) + presets).sorted()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    displayPresets.forEach { sec ->
                        val active = timerState.targetSec == sec
                        Surface(
                            color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier.clickable { timerController.setTargetSeconds(sec) },
                        ) {
                            Text(
                                text = formatPresetChip(sec),
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = if (active) Color.White else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable { showCustomDurationDialog = true },
                    ) {
                        Text(
                            text = "+ 自定义",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                // 1e. 控制栏（开始/暂停/下一泡/重置 + 记入茶卡）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (timerState.isFinished) {
                        Surface(
                            color = TeaGoColors.PrimaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { timerController.nextStep() },
                        ) {
                            Text(
                                text = "下一泡 · ${timerState.nextStepPreviewLabel}",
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
                            modifier = Modifier.clickable { timerController.resetCurrent() },
                        ) {
                            Text(
                                text = "重泡本泡",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        Surface(
                            color = if (timerState.isRunning) TeaGoColors.Secondary else TeaGoColors.PrimaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { timerController.toggleStartPause() },
                        ) {
                            Text(
                                text = when {
                                    timerState.isRunning -> "暂停"
                                    timerState.remainingSec < timerState.targetSec -> "继续"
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
                            modifier = Modifier.clickable { timerController.resetCurrent() },
                        ) {
                            Text(
                                text = "重置",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f))
                    if (teas.isNotEmpty()) {
                        Surface(
                            color = TeaGoColors.SecondaryTint,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable {
                                val draft = timerController.buildEvalDraft()
                                if (draft != null) {
                                    onStartEvalWithDraft(draft)
                                } else {
                                    showPickTeaForRecord = true
                                }
                            },
                        ) {
                            Text(
                                text = if (activePlan?.teaId != null) {
                                    val count = timerState.completedBrewCount
                                    if (count > 0) "记入茶卡(${count}泡) →" else "记入茶卡 →"
                                } else {
                                    "记入茶卡 →"
                                },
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
                    val isOnDesk = activePlan?.teaId == tea.teaId
                    Surface(
                        color = if (isOnDesk) TeaGoColors.PrimaryTint.copy(alpha = 0.45f) else TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, if (isOnDesk) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                        modifier = Modifier.widthIn(min = 162.dp, max = 205.dp),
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
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(
                                    color = if (isOnDesk) TeaGoColors.PrimaryContainer else TeaGoColors.SecondaryTint,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { loadTeaOntoDesk(tea) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            text = if (isOnDesk) "计时中" else "上桌",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isOnDesk) Color.White else TeaGoColors.Secondary,
                                        )
                                    }
                                }
                                Surface(
                                    color = TeaGoColors.PrimaryTint,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onStartEval(tea.teaId, TastingEvalMode.DAILY, hasBest) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text(
                                            text = if (hasBest) "★ 轻记" else "轻记",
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
                                            text = "国标",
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

    if (showPickTeaForDesk) {
        PickTeaDialog(
            title = "选择上桌泡茶的茶品",
            teas = prioritizedTeas,
            bestBrewTeaIds = bestBrewTeaIds,
            onDismiss = { showPickTeaForDesk = false },
            onSelect = { tea ->
                showPickTeaForDesk = false
                loadTeaOntoDesk(tea)
            },
        )
    }

    if (showPickTeaForRecord) {
        PickTeaDialog(
            title = "选择要记入的茶品",
            teas = prioritizedTeas,
            bestBrewTeaIds = bestBrewTeaIds,
            onDismiss = { showPickTeaForRecord = false },
            onSelect = { tea ->
                showPickTeaForRecord = false
                onStartEval(tea.teaId, TastingEvalMode.DAILY, tea.teaId in bestBrewTeaIds)
            },
        )
    }

    if (showCustomDurationDialog) {
        CustomBrewDurationDialog(
            initialSec = timerState.targetSec,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { sec ->
                showCustomDurationDialog = false
                timerController.setTargetSeconds(sec)
            },
        )
    }
}

@Composable
private fun PickTeaDialog(
    title: String,
    teas: List<TeaItem>,
    bestBrewTeaIds: Set<String>,
    onDismiss: () -> Unit,
    onSelect: (TeaItem) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(teas, key = { it.teaId }) { tea ->
                    val hasBest = tea.teaId in bestBrewTeaIds
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(tea) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tea.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TeaGoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (hasBest) {
                                    Text("★ 已有最佳泡法", fontSize = 10.sp, color = TeaGoColors.Secondary)
                                }
                            }
                            TeaCategoryPill(category = tea.category)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TeaGoColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun CustomBrewDurationDialog(
    initialSec: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minText by remember(initialSec) { mutableStateOf((initialSec / 60).takeIf { it > 0 }?.toString() ?: "") }
    var secText by remember(initialSec) { mutableStateOf((initialSec % 60).toString()) }
    val totalSec = ((minText.toIntOrNull() ?: 0) * 60 + (secText.toIntOrNull() ?: 0)).coerceIn(1, 3600)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = { Text("自定义泡茶时长", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("常用长泡 / 国标快选", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        90 to "90s",
                        120 to "2分",
                        180 to "3分(国标)",
                        300 to "5分(国标)",
                    ).forEach { (presetSec, label) ->
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable { onConfirm(presetSec) },
                        ) {
                            Text(
                                text = label,
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it.filter(Char::isDigit).take(2) },
                        label = { Text("分", fontSize = 11.sp) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TeaGoColors.PrimaryContainer,
                            unfocusedBorderColor = TeaGoColors.Border,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = secText,
                        onValueChange = { secText = it.filter(Char::isDigit).take(4) },
                        label = { Text("秒", fontSize = 11.sp) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TeaGoColors.PrimaryContainer,
                            unfocusedBorderColor = TeaGoColors.Border,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "合计：${formatTimerDisplay(totalSec)}（$totalSec 秒）",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 12.sp,
                    color = TeaGoColors.Primary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(totalSec) }) {
                Text("确定", color = TeaGoColors.Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TeaGoColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun BrewSoundToggleButton(
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        color = if (enabled) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) TeaGoColors.PrimaryContainer.copy(alpha = 0.3f) else TeaGoColors.Border,
        ),
        modifier = Modifier
            .size(28.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (enabled) TeaGoIcons.VolumeUp else TeaGoIcons.VolumeOff,
                contentDescription = if (enabled) "倒计时提示音：已开启（点击静音）" else "倒计时提示音：已静音（点击开启）",
                tint = if (enabled) TeaGoColors.Primary else TeaGoColors.TextMuted,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

private fun formatTimerDisplay(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return String.format("%02d:%02d", safe / 60, safe % 60)
}

private fun formatPresetChip(sec: Int): String =
    if (sec >= 60 && sec % 60 == 0) "${sec / 60}m" else "${sec}s"
