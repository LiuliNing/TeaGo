package com.teago.ui.cabinet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.ui.components.FlavorTagChip
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 茶柜轻量「茶账本洞察」抽屉：展示存茶规模、花销均价、茶类分布、性价比口粮榜与高频风味词。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeaCabinetInsightsSheet(
    insights: TeaCabinetInsights,
    preferenceColors: TeaPreferenceColors,
    onOpenTeaDetail: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TeaGoColors.SurfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("茶账本 · 洞察", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                Text("基于本地茶柜实时聚合，服务购茶复盘与口粮选茶", fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }

            if (insights.isSampleOnly || insights.excludedSampleCount > 0) {
                Surface(
                    color = TeaGoColors.SecondaryTint,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.28f)),
                ) {
                    Text(
                        text = if (insights.isSampleOnly) {
                            "当前仅含示例茶，以下为体验演示数据"
                        } else {
                            "已自动排除 ${insights.excludedSampleCount} 款示例茶，仅统计你的真实茶柜"
                        },
                        fontSize = 11.sp,
                        color = TeaGoColors.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            // 核心指标 4 格
            Surface(
                color = TeaGoColors.SurfaceLow,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    InsightMetricCol("茶柜总数", "${insights.totalCount} 款")
                    InsightMetricCol("在喝 / 存茶", "${insights.drinkingCount} / ${insights.agingCount}")
                    InsightMetricCol(
                        "累计投入",
                        if (insights.totalSpent > 0) "¥${insights.totalSpent.toInt()}" else "—",
                    )
                    InsightMetricCol(
                        "平均克价",
                        insights.avgPricePerGram?.let { "¥${String.format("%.2f", it)}" } ?: "—",
                    )
                }
            }

            // 六大茶类分布与口碑统计
            if (insights.categoryCounts.isNotEmpty() || insights.preferenceCounts.isNotEmpty()) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (insights.categoryCounts.isNotEmpty()) {
                            Text("茶类结构", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                insights.categoryCounts.forEach { (cat, count) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        TeaCategoryPill(category = cat, useShortLabel = false)
                                        Text(
                                            text = "$count",
                                            style = TeaGoTypographyTokens.MonoTabular,
                                            fontSize = 11.sp,
                                            color = TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                        if (insights.preferenceCounts.isNotEmpty()) {
                            HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                            Text("口碑分布", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                insights.preferenceCounts.forEach { (intent, count) ->
                                    val c = preferenceColors.colorFor(intent)
                                    Surface(
                                        color = c.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, c.copy(alpha = 0.35f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c))
                                            Text("${preferenceColors.labelFor(intent)} $count", fontSize = 11.sp, color = c, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 性价比口粮榜 Top 3
            if (insights.valueTopTeas.isNotEmpty()) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("性价比口粮榜 Top 3", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        insights.valueTopTeas.forEachIndexed { idx, item ->
                            val c = preferenceColors.colorFor(item.intent)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TeaGoColors.SurfaceLow)
                                    .clickable {
                                        onDismiss()
                                        onOpenTeaDetail(item.teaId)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 12.sp,
                                        color = TeaGoColors.Primary,
                                    )
                                    Text(
                                        text = item.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TeaGoColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    TeaCategoryPill(category = item.category)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "¥${String.format("%.2f", item.pricePerGram)}/g",
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 11.sp,
                                        color = TeaGoColors.TextSecondary,
                                    )
                                    item.gbScore?.let {
                                        Text(
                                            text = String.format("%.1f", it),
                                            style = TeaGoTypographyTokens.MonoTabular,
                                            fontSize = 11.sp,
                                            color = TeaGoColors.Primary,
                                        )
                                    }
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                                }
                            }
                        }
                    }
                }
            }

            // 个人高频风味偏好 Top 6
            if (insights.topFlavors.isNotEmpty()) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("偏爱风味词 Top ${insights.topFlavors.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            insights.topFlavors.forEach { (tag, count) ->
                                FlavorTagChip(
                                    tag = "$tag · $count",
                                    selected = true,
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = TeaGoTypographyTokens.MonoTabular, fontSize = 15.sp, color = TeaGoColors.Primary)
        Text(label, fontSize = 10.sp, color = TeaGoColors.TextMuted)
    }
}
