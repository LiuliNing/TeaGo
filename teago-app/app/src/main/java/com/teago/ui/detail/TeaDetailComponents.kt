package com.teago.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.TastingSession
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

@Composable
fun TeaDetailHeroCarousel(
    mediaRef: String?,
    teaName: String,
    heroTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .background(TeaGoColors.SurfaceContainer),
    ) {
        TeaMediaImage(
            mediaRef = mediaRef,
            contentDescription = teaName,
            cornerRadius = 0.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FloatingCircleButton(icon = TeaGoIcons.ArrowBack, description = "返回", onClick = onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingCircleButton(icon = TeaGoIcons.Delete, description = "删除", onClick = onDelete)
                FloatingCircleButton(icon = TeaGoIcons.Edit, description = "编辑", onClick = onEdit)
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.45f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 14.dp),
        ) {
            Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("干茶", "汤色", "叶底").forEachIndexed { idx, label ->
                    val selected = heroTab == idx
                    Surface(
                        color = if (selected) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onSelectTab(idx) },
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) TeaGoColors.TextPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCircleButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard.copy(alpha = 0.86f),
        shape = CircleShape,
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = TeaGoColors.TextPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun CostCol(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = TeaGoColors.TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = TeaGoTypographyTokens.MonoTabular, fontSize = 12.sp, color = TeaGoColors.TextPrimary)
    }
}

@Composable
fun FactorProgressRow(name: String, weightPct: Int, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "$name $weightPct%", fontSize = 12.sp, color = TeaGoColors.TextPrimary)
            Text(text = score.toString(), style = TeaGoTypographyTokens.MonoTabular, fontSize = 12.sp, color = TeaGoColors.PrimaryContainer)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            color = TeaGoColors.PrimaryContainer,
            trackColor = TeaGoColors.SurfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
        )
    }
}

@Composable
fun TastingTimelineItem(
    session: TastingSession,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val params = listOfNotNull(
        session.vessel.label,
        session.volumeMl?.let { "${it}ml" },
        session.leafGrams?.let { "${formatTrimNum(it)}g" },
        session.waterTempC?.let { "${it}℃" },
    ).joinToString(" · ")

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = session.tastedAt.take(10),
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 12.sp,
                    color = TeaGoColors.TextPrimary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "国标 ${String.format("%.1f", session.gbWeightedScore)} · 喜爱 ${session.personalScore}",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 11.sp,
                        color = TeaGoColors.PrimaryContainer,
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
                        Icon(TeaGoIcons.Delete, contentDescription = "删除评测", tint = TeaGoColors.TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(params, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
            if (session.notes.isNotBlank()) {
                Text(session.notes, fontSize = 12.sp, color = TeaGoColors.TextPrimary)
            }
        }
    }
}

fun formatTrimNum(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.1f", v)
