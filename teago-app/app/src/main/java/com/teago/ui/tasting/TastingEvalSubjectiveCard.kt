package com.teago.ui.tasting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.AftertasteLevel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.TeaGoCircleSlider
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** Card 4: 琥珀金点缀个人主观感受卡（圆点式滑块）。 */
@Composable
fun PersonalSubjectiveCard(
    state: TastingEvalUiState,
    onPersonalScoreChange: (Int) -> Unit,
    onEnduranceSelect: (EnduranceLevel) -> Unit,
    onAftertasteSelect: (AftertasteLevel) -> Unit,
    onCaffeineSelect: (CaffeineLevel) -> Unit,
    onRepurchaseSelect: (RepurchaseIntent) -> Unit,
) {
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(TeaGoColors.Secondary))
                Text("个人主观感受", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
            }
            Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(6.dp)) {
                Text("主观偏好", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Secondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
        }
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("个人喜爱度", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                Text(state.personalScore.toString(), style = TeaGoTypographyTokens.MonoTabular, fontSize = 14.sp, color = TeaGoColors.Secondary)
            }
            TeaGoCircleSlider(
                value = state.personalScore,
                onValueChange = onPersonalScoreChange,
                valueRange = 0..100,
                activeColor = TeaGoColors.Secondary,
            )
        }
        SubjectivePillRow("耐泡度", EnduranceLevel.entries, state.endurance, { it.label }, onEnduranceSelect)
        SubjectivePillRow("回甘生津", AftertasteLevel.entries, state.aftertaste, { it.label }, onAftertasteSelect)
        SubjectivePillRow("咖啡因刺激", CaffeineLevel.entries, state.caffeineLevel, { it.label }, onCaffeineSelect)

        Text("复购意愿", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(RepurchaseIntent.MUST_BUY, RepurchaseIntent.NEUTRAL, RepurchaseIntent.AVOID).forEach { intent ->
                val active = state.repurchaseIntent == intent
                Surface(
                    color = if (active) TeaGoColors.SecondaryFixed else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = if (active) BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onRepurchaseSelect(intent) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = intent.label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) TeaGoColors.SecondaryFixedText else TeaGoColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SubjectivePillRow(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 12.sp, color = TeaGoColors.TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { item ->
                val active = item == selected
                Surface(
                    color = if (active) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                    border = if (active) BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.3f)) else null,
                    modifier = Modifier.clickable { onSelect(item) },
                ) {
                    Text(
                        text = labelOf(item),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (active) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/** Card 5: 风味轮标签（单击选中/取消，双击选中并快速填入短评）与短评卡片。 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun FlavorWheelCard(
    state: TastingEvalUiState,
    onSelectTab: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onDoubleTapTag: (String) -> Unit,
    onOpenCustomTag: () -> Unit,
    onNotesChange: (String) -> Unit,
) {
    val groups = TeaDictionaries.flavorGroups
    val activeGroup = groups.getOrElse(state.activeFlavorTabIdx) { groups.first() }
    val customSelected = state.selectedTags.filter { tag -> groups.none { g -> tag in g.tags } }

    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("风味轮标签", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
            Text("单击选标签 · 双击填入短评", fontSize = 10.sp, color = TeaGoColors.TextMuted)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            groups.forEachIndexed { idx, grp ->
                val active = idx == state.activeFlavorTabIdx
                Surface(
                    color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable { onSelectTab(idx) },
                ) {
                    Text(
                        text = grp.title,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) Color.White else TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (activeGroup.tags + customSelected).distinct().forEach { tag ->
                val selected = tag in state.selectedTags
                Surface(
                    color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                    border = if (selected) BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .combinedClickable(
                            onClick = { onToggleTag(tag) },
                            onDoubleClick = { onDoubleTapTag(tag) },
                        ),
                ) {
                    Text(
                        text = tag,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TeaGoColors.OutlineVariant),
                modifier = Modifier.clickable(onClick = onOpenCustomTag),
            ) {
                Text(
                    text = "+ 自定义",
                    fontSize = 12.sp,
                    color = TeaGoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        OutlinedTextField(
            value = state.notes,
            onValueChange = onNotesChange,
            minLines = 2,
            maxLines = 4,
            placeholder = { Text("记录汤感、香气变化或冲泡体会…", fontSize = 12.sp) },
            shape = RoundedCornerShape(TeaGoRadii.Control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TeaGoColors.SurfaceCard,
                unfocusedContainerColor = TeaGoColors.SurfaceLow,
                focusedBorderColor = TeaGoColors.PrimaryContainer,
                unfocusedBorderColor = TeaGoColors.Border,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
