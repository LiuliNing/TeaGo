package com.teago.ui.detail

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.components.TeaStatusChip
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

@Composable
fun TeaDetailRoute(
    viewModel: TeaDetailViewModel,
    onBack: () -> Unit,
    onEditTea: (String) -> Unit,
    onAddTasting: (String) -> Unit,
    onEditTasting: (String, String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TeaDetailScreen(
        state = state,
        onBack = onBack,
        onStatusSelect = viewModel::updateStatus,
        onEditTea = { state.tea?.let { onEditTea(it.teaId) } },
        onAddTasting = { state.tea?.let { onAddTasting(it.teaId) } },
        onEditTasting = { sessId -> state.tea?.let { onEditTasting(it.teaId, sessId) } },
        onDeleteTasting = viewModel::deleteTasting,
        onDeleteTea = { viewModel.deleteTea(onBack) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaDetailScreen(
    state: TeaDetailUiState,
    onBack: () -> Unit,
    onStatusSelect: (TeaStatus) -> Unit,
    onEditTea: () -> Unit,
    onAddTasting: () -> Unit,
    onEditTasting: (String) -> Unit,
    onDeleteTasting: (String) -> Unit,
    onDeleteTea: () -> Unit,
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

    var heroTab by remember { mutableIntStateOf(0) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var confirmDeleteTea by remember { mutableStateOf(false) }
    val heroRef = when (heroTab) {
        0 -> tea.coverDryRef ?: tea.coverLiquorRef ?: tea.coverLeafRef
        1 -> tea.coverLiquorRef
        else -> tea.coverLeafRef
    }
    val latestSession = state.tastings.firstOrNull()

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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditTea,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text("编辑茶卡", color = TeaGoColors.TextPrimary, fontSize = 14.sp)
                    }
                    Button(
                        onClick = onAddTasting,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(44.dp),
                    ) {
                        Text("+ 新增品饮评测", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                onSelectTab = { heroTab = it },
                onBack = onBack,
                onDelete = { confirmDeleteTea = true },
                onEdit = onEditTea,
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Card 1: 基础与成本
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = tea.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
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
                        ) {
                            TeaCategoryPill(category = tea.category, useShortLabel = false)
                            val originLine = listOfNotNull(
                                tea.brand.takeIf { it.isNotBlank() },
                                tea.origin.takeIf { it.isNotBlank() },
                                tea.harvestYear?.toString(),
                            ).joinToString(" · ")
                            if (originLine.isNotEmpty()) {
                                Text(originLine, fontSize = 12.sp, color = TeaGoColors.TextSecondary)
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
                                        fontSize = 11.sp,
                                        color = TeaGoColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            CostCol(
                                label = "购入",
                                value = tea.purchasePrice?.let { "¥${formatTrimNum(it)}" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            CostCol(
                                label = "净重 / 余量",
                                value = "${tea.netWeightG?.let(::formatTrimNum) ?: "—"}g / ${tea.remainingWeightG?.let(::formatTrimNum) ?: "—"}g",
                                modifier = Modifier.weight(1f),
                            )
                            val cost = state.costSummary
                            CostCol(
                                label = "单价",
                                value = cost?.let {
                                    "¥${String.format("%.2f", it.pricePerGram)}/g · ¥${String.format("%.1f", it.pricePerBrew)}/泡"
                                } ?: "—",
                                modifier = Modifier.weight(1.2f),
                            )
                        }
                    }
                }

                // Card 2: 双轨审评与五因子进度条
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("国标加权", fontSize = 12.sp, color = TeaGoColors.PrimaryContainer, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = tea.latestGbScore?.let { String.format("%.1f", it) } ?: "待评",
                                        style = TeaGoTypographyTokens.HeroScore,
                                        color = TeaGoColors.PrimaryContainer,
                                    )
                                }
                            }
                            Surface(
                                color = TeaGoColors.SecondaryTint,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("个人喜爱", fontSize = 12.sp, color = TeaGoColors.Secondary, fontWeight = FontWeight.Medium)
                                        if (tea.repurchaseIntent != RepurchaseIntent.UNDECIDED) {
                                            Surface(color = TeaGoColors.SecondaryFixed, shape = RoundedCornerShape(50)) {
                                                Text(
                                                    text = tea.repurchaseIntent.badgeLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TeaGoColors.SecondaryFixedText,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = tea.latestPersonalScore?.toString() ?: "待评",
                                        style = TeaGoTypographyTokens.HeroScore,
                                        color = TeaGoColors.Secondary,
                                    )
                                }
                            }
                        }

                        if (latestSession != null && state.weights != null) {
                            Text("GB/T 23776-2018 感官审评因子", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                            val w = state.weights
                            FactorProgressRow("外形", w.shapePct, latestSession.factorScores.shape)
                            FactorProgressRow("汤色", w.liquorColorPct, latestSession.factorScores.liquorColor)
                            FactorProgressRow("香气", w.aromaPct, latestSession.factorScores.aroma)
                            FactorProgressRow("滋味", w.tastePct, latestSession.factorScores.taste)
                            FactorProgressRow("叶底", w.infusedLeafPct, latestSession.factorScores.infusedLeaf)
                        }

                        if (tea.flavorTags.isNotEmpty()) {
                            HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tea.flavorTags.forEach { tag ->
                                    Surface(
                                        color = TeaGoColors.SurfaceLow,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, TeaGoColors.Border),
                                    ) {
                                        Text(
                                            text = tag,
                                            fontSize = 12.sp,
                                            color = TeaGoColors.TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 3: 品饮记录时间线
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("品饮记录", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            Text(
                                text = "共 ${state.tastings.size} 次",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 12.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                        if (state.tastings.isEmpty()) {
                            Text(
                                text = "暂无品饮评测，点击右下角「+ 新增品饮评测」记录第一次冲泡体验。",
                                fontSize = 12.sp,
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
