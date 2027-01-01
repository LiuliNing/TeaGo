package com.teago.ui.cabinet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

@Composable
fun TeaCabinetRoute(
    viewModel: TeaCabinetViewModel,
    preferenceColors: TeaPreferenceColors,
    onOpenTeaDetail: (String) -> Unit,
    onOpenAddTea: () -> Unit,
    onOpenQrSync: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TeaCabinetScreen(
        state = state,
        preferenceColors = preferenceColors,
        onSelectStatus = viewModel::selectStatus,
        onSelectCategory = viewModel::selectCategory,
        onSelectPreference = viewModel::selectPreference,
        onSelectSort = viewModel::selectSort,
        onToggleSearch = viewModel::toggleSearch,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onToggleViewMode = viewModel::toggleViewMode,
        onUpdatePreference = viewModel::updatePreferenceTier,
        onOpenTeaDetail = onOpenTeaDetail,
        onOpenAddTea = onOpenAddTea,
        onOpenQrSync = onOpenQrSync,
        onOpenAiSettings = onOpenAiSettings,
    )
}

@Composable
fun TeaCabinetScreen(
    state: TeaCabinetUiState,
    preferenceColors: TeaPreferenceColors,
    onSelectStatus: (TeaStatus?) -> Unit,
    onSelectCategory: (TeaCategory?) -> Unit,
    onSelectPreference: (RepurchaseIntent?) -> Unit,
    onSelectSort: (TeaCabinetSort) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onUpdatePreference: (String, RepurchaseIntent) -> Unit,
    onOpenTeaDetail: (String) -> Unit,
    onOpenAddTea: () -> Unit,
    onOpenQrSync: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    var showInsightsSheet by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TeaGoColors.Background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TopAppBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = TeaGoIcons.EcoLeaf,
                        contentDescription = null,
                        tint = TeaGoColors.Primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "TeaGo",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.Primary,
                    )
                    Surface(
                        color = TeaGoColors.SurfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "${state.totalCount} 款",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { showInsightsSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(TeaGoIcons.Chart, contentDescription = "茶账本洞察", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleSearch, modifier = Modifier.size(36.dp)) {
                        Icon(TeaGoIcons.Search, contentDescription = "搜索", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onOpenQrSync),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(TeaGoIcons.QrScan, contentDescription = "扫码同步", tint = TeaGoColors.Primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = onToggleViewMode, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (state.isGridView) TeaGoIcons.ListView else TeaGoIcons.GridView,
                            contentDescription = "切换视图",
                            tint = TeaGoColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onOpenAiSettings, modifier = Modifier.size(36.dp)) {
                        Icon(TeaGoIcons.Settings, contentDescription = "TeaGo 设置", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            AnimatedVisibility(visible = state.isSearchVisible) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = { Text("搜茶名、品牌、产区、渠道、工艺或风味词", fontSize = 13.sp) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(TeaGoIcons.Close, contentDescription = "清空", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TeaGoColors.SurfaceCard,
                        unfocusedContainerColor = TeaGoColors.SurfaceLow,
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                )
            }

            // 第一行：状态胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPill(
                    label = "全部",
                    selected = state.selectedStatus == null,
                    isPrimaryDark = true,
                    onClick = { onSelectStatus(null) },
                )
                TeaStatus.entries.forEach { status ->
                    val count = state.statusCounts[status] ?: 0
                    val text = if (count > 0) "${status.label} $count" else status.label
                    FilterPill(
                        label = text,
                        selected = state.selectedStatus == status,
                        isPrimaryDark = true,
                        onClick = { onSelectStatus(if (state.selectedStatus == status) null else status) },
                    )
                }
            }

            // 第二行：六大茶类筛选胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPill(
                    label = "全部茶类",
                    selected = state.selectedCategory == null,
                    isPrimaryDark = false,
                    onClick = { onSelectCategory(null) },
                )
                TeaCategory.entries.forEach { cat ->
                    FilterPill(
                        label = cat.shortLabel,
                        selected = state.selectedCategory == cat,
                        isPrimaryDark = false,
                        onClick = { onSelectCategory(if (state.selectedCategory == cat) null else cat) },
                    )
                }
            }

            // 第三行：口碑色标快筛 + 排序开关
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        RepurchaseIntent.MUST_BUY,
                        RepurchaseIntent.DAILY,
                        RepurchaseIntent.NEUTRAL,
                        RepurchaseIntent.AVOID,
                    ).forEach { tier ->
                        val active = state.selectedPreference == tier
                        val c = preferenceColors.colorFor(tier)
                        Surface(
                            color = if (active) c.copy(alpha = 0.16f) else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) c else TeaGoColors.Border),
                            modifier = Modifier.clickable { onSelectPreference(tier) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(c),
                                )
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
                Box(modifier = Modifier.padding(start = 8.dp)) {
                    Surface(
                        color = if (state.sort != TeaCabinetSort.RECENT) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (state.sort != TeaCabinetSort.RECENT) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                        ),
                        modifier = Modifier.clickable { sortMenuExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = TeaGoIcons.Sort,
                                contentDescription = "排序",
                                tint = if (state.sort != TeaCabinetSort.RECENT) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = state.sort.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (state.sort != TeaCabinetSort.RECENT) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        TeaCabinetSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (option == state.sort) FontWeight.Bold else FontWeight.Normal,
                                        color = if (option == state.sort) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                    )
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSort(option)
                                },
                            )
                        }
                    }
                }
            }

            if (state.filteredTeas.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(TeaGoRadii.Card),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(TeaGoIcons.EcoLeaf, contentDescription = null, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(36.dp))
                            Text(
                                text = if (state.totalCount == 0) "茶柜里还没有茶叶" else "当前筛选下暂无茶卡",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.TextPrimary,
                            )
                            Text(
                                text = "点击右下角「+ 记一款茶」开始建档，或右上角扫码从电脑 Obsidian 恢复。",
                                fontSize = 12.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                    }
                }
            } else if (state.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.filteredTeas, key = { it.teaId }) { tea ->
                        TeaCabinetGridCard(
                            tea = tea,
                            prefColors = preferenceColors,
                            onSelectPreference = { tier -> onUpdatePreference(tea.teaId, tier) },
                            onClick = { onOpenTeaDetail(tea.teaId) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.filteredTeas, key = { it.teaId }) { tea ->
                        TeaCabinetListCard(
                            tea = tea,
                            prefColors = preferenceColors,
                            onSelectPreference = { tier -> onUpdatePreference(tea.teaId, tier) },
                            onClick = { onOpenTeaDetail(tea.teaId) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenAddTea,
            containerColor = TeaGoColors.PrimaryContainer,
            contentColor = Color.White,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(TeaGoIcons.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("记一款茶", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showInsightsSheet) {
        TeaCabinetInsightsSheet(
            insights = state.insights,
            preferenceColors = preferenceColors,
            onOpenTeaDetail = onOpenTeaDetail,
            onDismiss = { showInsightsSheet = false },
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    isPrimaryDark: Boolean,
    onClick: () -> Unit,
) {
    val bg = when {
        selected && isPrimaryDark -> TeaGoColors.PrimaryContainer
        selected && !isPrimaryDark -> TeaGoColors.PrimaryFixed
        isPrimaryDark -> TeaGoColors.SurfaceContainer
        else -> TeaGoColors.SurfaceLow
    }
    val fg = when {
        selected && isPrimaryDark -> Color.White
        selected && !isPrimaryDark -> TeaGoColors.Primary
        else -> TeaGoColors.TextSecondary
    }
    val border = if (!selected && !isPrimaryDark) BorderStroke(1.dp, TeaGoColors.Border) else null

    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = border,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}
