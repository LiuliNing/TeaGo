package com.teago.ui.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.repository.TeaRepository
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 底栏 Tab 2「记茶」页面：
 * 顶部提供快速选茶开评条，下方按时间倒序展示全部品饮评测流。
 */
@Composable
fun QuickTastingTabScreen(
    repository: TeaRepository,
    onStartEval: (String) -> Unit,
    onOpenTeaDetail: (String) -> Unit,
    onAddTea: () -> Unit,
) {
    val teas by repository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val tastings by repository.observeAllTastings().collectAsStateWithLifecycle(initialValue = emptyList())
    val teaMap = teas.associateBy { it.teaId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TeaGoColors.Background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("记茶 · 速记", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
            Text("选一款茶直接开评，或回顾近期品饮记录", fontSize = 12.sp, color = TeaGoColors.TextMuted)
        }

        if (teas.isEmpty()) {
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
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
                text = "快速开评",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TeaGoColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                teas.take(12).forEach { tea ->
                    Surface(
                        color = TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.clickable { onStartEval(tea.teaId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TeaCategoryPill(category = tea.category)
                            Text(
                                text = tea.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TeaGoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(tastings, key = { it.sessionId }) { sess ->
                val tea = teaMap[sess.teaId] ?: return@items
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTeaDetail(tea.teaId) },
                ) {
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                                Text(tea.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                TeaCategoryPill(category = tea.category)
                            }
                            Text(
                                text = sess.tastedAt.take(10),
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                        Text(
                            text = "国标 ${String.format("%.1f", sess.gbWeightedScore)} · ${sess.vessel.label} · ${sess.endurance.label} · ${sess.aftertaste.label}",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.PrimaryContainer,
                        )
                        if (sess.notes.isNotBlank()) {
                            Text(sess.notes, fontSize = 11.sp, color = TeaGoColors.TextSecondary, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}
