package com.teago.ui.cabinet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaItem
import com.teago.ui.components.DualTrackScoreColumn
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 茶柜列表态卡片，高保真还原 Stitch `01-tea-cabinet`。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaCabinetListCard(
    tea: TeaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coverRef = tea.coverDryRef ?: tea.coverLiquorRef ?: tea.coverLeafRef
    val cost = TeaCostCalculator.calculate(tea.purchasePrice, tea.netWeightG)
    val metaLine = buildList {
        if (tea.brand.isNotBlank()) add(tea.brand)
        if (tea.origin.isNotBlank()) add(tea.origin)
        tea.harvestYear?.let { add(it.toString()) }
        if (tea.standardCode.isNotBlank()) add(tea.standardCode)
    }.joinToString(" · ")

    val costText = buildList {
        cost?.let { add("¥${String.format("%.2f", it.pricePerGram)}/g") }
        tea.remainingWeightG?.let { add("余 ${formatWeight(it)}g") }
            ?: tea.netWeightG?.let { add("${formatWeight(it)}g") }
    }.joinToString(" · ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            TeaMediaImage(
                mediaRef = coverRef,
                contentDescription = tea.name,
                cornerRadius = 12.dp,
                modifier = Modifier.size(76.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tea.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TeaCategoryPill(category = tea.category)
                }
                if (metaLine.isNotEmpty()) {
                    Text(
                        text = metaLine,
                        style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (costText.isNotEmpty()) {
                    Surface(
                        color = TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(TeaGoRadii.Micro),
                    ) {
                        Text(
                            text = costText,
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (tea.flavorTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        tea.flavorTags.take(3).forEach { tag ->
                            Surface(
                                color = TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 10.sp,
                                    color = TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
            DualTrackScoreColumn(
                gbScore = tea.latestGbScore,
                personalScore = tea.latestPersonalScore,
            )
        }
    }
}

/** 茶柜双列图鉴卡片。 */
@Composable
fun TeaCabinetGridCard(
    tea: TeaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coverRef = tea.coverDryRef ?: tea.coverLiquorRef ?: tea.coverLeafRef
    val cost = TeaCostCalculator.calculate(tea.purchasePrice, tea.netWeightG)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TeaMediaImage(
                mediaRef = coverRef,
                contentDescription = tea.name,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TeaCategoryPill(category = tea.category)
                Text(
                    text = tea.status.label,
                    fontSize = 10.sp,
                    color = TeaGoColors.TextMuted,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tea.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = cost?.let { "¥${String.format("%.2f", it.pricePerGram)}/g" } ?: "—",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Text(
                    text = if (tea.latestGbScore != null) {
                        "国标 ${String.format("%.1f", tea.latestGbScore)}"
                    } else {
                        "待评"
                    },
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = if (tea.latestGbScore != null) TeaGoColors.Primary else TeaGoColors.TextMuted,
                )
            }
        }
    }
}

private fun formatWeight(g: Double): String =
    if (g % 1.0 == 0.0) g.toInt().toString() else String.format("%.1f", g)
