package com.teago.ui.cabinet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCostCalculator
import com.teago.domain.TeaItem
import com.teago.domain.isSample
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaQuadPhotoCollage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 茶柜列表态卡片：统一展示名称、种类、产地、时间、单价、国标分与三级喜爱色标（四图拼凑）。 */
@Composable
fun TeaCabinetListCard(
    tea: TeaItem,
    prefColors: TeaPreferenceColors,
    onSelectPreference: (RepurchaseIntent) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cost = TeaCostCalculator.calculate(tea.purchasePrice, tea.netWeightG)
    val originYearLine = formatOriginAndTime(tea)
    val priceText = cost?.let { "¥${String.format("%.2f", it.pricePerGram)}/g" } ?: "单价 —"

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
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeaQuadPhotoCollage(
                packagingRef = tea.packagingPhotoRefs.firstOrNull(),
                dryRef = tea.coverDryRef,
                liquorRef = tea.coverLiquorRef,
                leafRef = tea.coverLeafRef,
                contentDescription = tea.name,
                cornerRadius = 10.dp,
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
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TeaCategoryPill(category = tea.category)
                    if (tea.isSample) {
                        SampleTeaBadge()
                    }
                }
                Text(
                    text = originYearLine,
                    style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                    fontSize = 11.sp,
                    color = TeaGoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(TeaGoRadii.Micro),
                    ) {
                        Text(
                            text = priceText,
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    GbScorePill(gbScore = tea.latestGbScore)
                }
            }
            PreferenceColorBadge(
                intent = tea.repurchaseIntent,
                prefColors = prefColors,
                onSelect = onSelectPreference,
            )
        }
    }
}

/** 茶柜双列图鉴卡片：与列表态保持完全一致的 7 项信息与四图拼凑封面。 */
@Composable
fun TeaCabinetGridCard(
    tea: TeaItem,
    prefColors: TeaPreferenceColors,
    onSelectPreference: (RepurchaseIntent) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cost = TeaCostCalculator.calculate(tea.purchasePrice, tea.netWeightG)
    val originYearLine = formatOriginAndTime(tea)
    val priceText = cost?.let { "¥${String.format("%.2f", it.pricePerGram)}/g" } ?: "单价 —"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            TeaQuadPhotoCollage(
                packagingRef = tea.packagingPhotoRefs.firstOrNull(),
                dryRef = tea.coverDryRef,
                liquorRef = tea.coverLiquorRef,
                leafRef = tea.coverLeafRef,
                contentDescription = tea.name,
                cornerRadius = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TeaCategoryPill(category = tea.category)
                    if (tea.isSample) {
                        SampleTeaBadge()
                    }
                }
                PreferenceColorBadge(
                    intent = tea.repurchaseIntent,
                    prefColors = prefColors,
                    onSelect = onSelectPreference,
                )
            }
            Text(
                text = tea.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = originYearLine,
                style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                fontSize = 11.sp,
                color = TeaGoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = priceText,
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.TextPrimary,
                )
                GbScorePill(gbScore = tea.latestGbScore)
            }
        }
    }
}

@Composable
private fun SampleTeaBadge() {
    Surface(
        color = TeaGoColors.SecondaryTint,
        shape = RoundedCornerShape(TeaGoRadii.Micro),
        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.25f)),
    ) {
        Text(
            text = "示例",
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = TeaGoColors.Secondary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun GbScorePill(gbScore: Double?) {
    Surface(
        color = if (gbScore != null) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
        shape = RoundedCornerShape(TeaGoRadii.Micro),
    ) {
        Text(
            text = if (gbScore != null) "国标 ${String.format("%.1f", gbScore)}" else "待评",
            style = TeaGoTypographyTokens.MonoTabular,
            fontSize = 11.sp,
            color = if (gbScore != null) TeaGoColors.Primary else TeaGoColors.TextMuted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** 首页可直选的四档主观口碑色标（必囤 / 口粮 / 无感 / 避坑 / 未标，颜色可在设置中自定义）。 */
@Composable
private fun PreferenceColorBadge(
    intent: RepurchaseIntent,
    prefColors: TeaPreferenceColors,
    onSelect: (RepurchaseIntent) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val color = prefColors.colorFor(intent)
    val isUnset = intent == RepurchaseIntent.UNDECIDED

    Box {
        Surface(
            color = if (isUnset) TeaGoColors.SurfaceContainer else color.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, color.copy(alpha = if (isUnset) 0.5f else 0.45f)),
            modifier = Modifier.clickable { expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (isUnset) Color.Transparent else color)
                        .then(
                            if (isUnset) Modifier.border(1.5.dp, color, CircleShape) else Modifier,
                        ),
                )
                Text(
                    text = prefColors.labelFor(intent),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isUnset) TeaGoColors.TextMuted else color,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            listOf(
                RepurchaseIntent.MUST_BUY,
                RepurchaseIntent.DAILY,
                RepurchaseIntent.NEUTRAL,
                RepurchaseIntent.AVOID,
                RepurchaseIntent.UNDECIDED,
            ).forEach { tier ->
                val tierColor = prefColors.colorFor(tier)
                val tierLabel = if (tier == RepurchaseIntent.UNDECIDED) "清除标记" else prefColors.labelFor(tier)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (tier == RepurchaseIntent.UNDECIDED) Color.Transparent else tierColor)
                                    .border(1.5.dp, tierColor, CircleShape),
                            )
                            Text(tierLabel, fontSize = 12.sp)
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(tier)
                    },
                )
            }
        }
    }
}

private fun formatOriginAndTime(tea: TeaItem): String {
    val yearText = tea.harvestYear?.toString()
        ?: Regex("""(19|20)\d{2}""").find(tea.rawMaterialDate.ifBlank { tea.productionDate })?.value
        ?: tea.createdAt.take(4).takeIf { it.all(Char::isDigit) }
    val originText = tea.origin.ifBlank { tea.brand.ifBlank { "未知产地" } }
    return listOfNotNull(originText, yearText).joinToString(" · ")
}
