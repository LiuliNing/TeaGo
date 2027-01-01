package com.teago.ui.tasting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.domain.AftertasteLevel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.FlavorTagChip
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** Card 4: 口碑直选 + 口感与体感卡片（支持评茶现场直接标记 必囤 / 口粮 / 无感 / 避坑）。 */
@Composable
fun PersonalSubjectiveCard(
    state: TastingEvalUiState,
    preferenceColors: TeaPreferenceColors,
    onRepurchaseSelect: (RepurchaseIntent) -> Unit,
    onEnduranceSelect: (EnduranceLevel) -> Unit,
    onAftertasteSelect: (AftertasteLevel) -> Unit,
    onCaffeineSelect: (CaffeineLevel) -> Unit,
) {
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TeaGoColors.Secondary))
                Text("口碑与体感", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
            }
            Text("当场定口碑 · 同步至茶柜", fontSize = 10.sp, color = TeaGoColors.TextMuted)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("主观口碑", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    RepurchaseIntent.MUST_BUY,
                    RepurchaseIntent.DAILY,
                    RepurchaseIntent.NEUTRAL,
                    RepurchaseIntent.AVOID,
                ).forEach { tier ->
                    val active = state.repurchaseIntent == tier
                    val c = preferenceColors.colorFor(tier)
                    Surface(
                        color = if (active) c.copy(alpha = 0.16f) else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(50),
                        border = if (active) BorderStroke(1.dp, c) else null,
                        modifier = Modifier.clickable { onRepurchaseSelect(tier) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(c))
                            Text(
                                text = preferenceColors.labelFor(tier),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) c else TeaGoColors.TextSecondary,
                            )
                        }
                    }
                }
            }
        }
        SubjectivePillRow("耐泡度", EnduranceLevel.entries, state.endurance, { it.label }, onEnduranceSelect)
        SubjectivePillRow("回甘生津", AftertasteLevel.entries, state.aftertaste, { it.label }, onAftertasteSelect)
        SubjectivePillRow("咖啡因刺激", CaffeineLevel.entries, state.caffeineLevel, { it.label }, onCaffeineSelect)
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
        Text(title, fontSize = 11.sp, color = TeaGoColors.TextSecondary, maxLines = 1, softWrap = false)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

/**
 * Card 5: 双态风味标签卡片：
 * - 紧凑态：已选风味分色汇总条 + 「★ 本茶常用」& 8 色家族胶囊（带已选计数）+ 词条快选（单击选/取消，双击写入短评）；
 * - 展开态：点击右上角「风味轮 / 搜词」弹出交互式 8 扇区风味轮 + 全库搜词 + 持久化自定义风味池。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlavorWheelCard(
    state: TastingEvalUiState,
    onSelectTab: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onDoubleTapTag: (String) -> Unit,
    onOpenFlavorWheel: () -> Unit,
    onOpenCustomTag: () -> Unit,
    onNotesChange: (String) -> Unit,
) {
    val groups = TeaDictionaries.flavorGroups
    val recommended = remember(state.category, state.customFlavorPool) {
        (TeaDictionaries.recommendedFlavorsFor(state.category) + state.customFlavorPool).distinct()
    }
    val tabIdx = state.activeFlavorTabIdx.coerceIn(0, groups.size)
    val visibleTags = remember(tabIdx, recommended, groups) {
        if (tabIdx == 0) recommended else groups[tabIdx - 1].tags
    }

    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("风味标签", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                if (state.selectedTags.isNotEmpty()) {
                    Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "已选 ${state.selectedTags.size}",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                modifier = Modifier.clickable(onClick = onOpenFlavorWheel),
            ) {
                Text(
                    text = "风味轮 / 搜词 →",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.Primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }

        // 已选汇总条（固定最小高度占位，消除首点/清空时的高度跳动）
        Surface(
            color = TeaGoColors.SurfaceLow,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, TeaGoColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
        ) {
            if (state.selectedTags.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "单击下方风味词点选，双击直接写入短评",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextMuted,
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    state.selectedTags.forEach { tag ->
                        FlavorTagChip(
                            tag = tag,
                            selected = true,
                            onClick = { onToggleTag(tag) },
                            onDoubleClick = { onDoubleTapTag(tag) },
                            onRemove = { onToggleTag(tag) },
                        )
                    }
                }
            }
        }

        // 分类胶囊：★ 本茶常用 + 8 色家族胶囊（带已选计数）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val recActive = tabIdx == 0
            Surface(
                color = if (recActive) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { onSelectTab(0) },
            ) {
                Text(
                    text = "★ ${state.category.shortLabel}常用",
                    fontSize = 11.sp,
                    fontWeight = if (recActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (recActive) Color.White else TeaGoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            groups.forEachIndexed { idx, grp ->
                val active = tabIdx == idx + 1
                val selectedInGroup = state.selectedTags.count { TeaDictionaries.familyForTag(it) == grp.family }
                val famColor = Color(grp.family.accentArgb)
                Surface(
                    color = if (active) Color(grp.family.tintArgb) else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                    border = if (active) BorderStroke(1.dp, famColor.copy(alpha = 0.55f)) else null,
                    modifier = Modifier.clickable { onSelectTab(idx + 1) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(famColor),
                        )
                        Text(
                            text = if (selectedInGroup > 0) "${grp.family.shortTitle} $selectedInGroup" else grp.family.shortTitle,
                            fontSize = 11.sp,
                            fontWeight = if (active || selectedInGroup > 0) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color(grp.family.textArgb) else TeaGoColors.TextSecondary,
                        )
                    }
                }
            }
        }

        // 当前分组风味词流（锁定统一最小高度，避免切换分组时整页上下跳动）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 204.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                visibleTags.forEach { tag ->
                    FlavorTagChip(
                        tag = tag,
                        selected = tag in state.selectedTags,
                        onClick = { onToggleTag(tag) },
                        onDoubleClick = { onDoubleTapTag(tag) },
                    )
                }
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.OutlineVariant),
                    modifier = Modifier.clickable(onClick = onOpenCustomTag),
                ) {
                    Text(
                        text = "+ 自定义",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.notes,
            onValueChange = onNotesChange,
            minLines = 2,
            maxLines = 4,
            placeholder = { Text("品饮短评（单击选词，双击风味词自动以顿号写入此框）", fontSize = 11.sp) },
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
