package com.teago.ui.codex

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.GbScoringEngine
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 底栏 Tab 3「茶谱」页面：
 * 离线速查 GB/T 30766 六大茶类、GB/T 23776-2018 因子权数、常见国标号与 GB/T 14487 风味词典。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaCodexScreen() {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(TeaGoColors.Background),
    ) {
        item {
            Column {
                Text("茶谱 · 国标速查", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                Text("GB/T 30766 · GB/T 23776-2018 · GB/T 14487-2017", style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }
        }

        items(TeaDictionaries.categoryCodexEntries, key = { it.category.name }) { entry ->
            val w = GbScoringEngine.weightsFor(entry.category)
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeaCategoryPill(category = entry.category, useShortLabel = false)
                        Text(
                            text = "形${w.shapePct}% 汤${w.liquorColorPct}% 香${w.aromaPct}% 味${w.tastePct}% 叶${w.infusedLeafPct}%",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = TeaGoColors.PrimaryContainer,
                        )
                    }
                    Text(entry.processSummary, fontSize = 12.sp, color = TeaGoColors.TextPrimary)
                    Text("代表名茶：${entry.representatives}", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                    Text("冲泡建议：${entry.brewTip}", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                }
            }
        }

        item {
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("常用风味轮词库（GB/T 14487 & T/CTSS 58）", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    TeaDictionaries.flavorGroups.forEach { group ->
                        Text(group.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.PrimaryContainer)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            group.tags.forEach { tag ->
                                Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(50)) {
                                    Text(tag, fontSize = 11.sp, color = TeaGoColors.TextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
