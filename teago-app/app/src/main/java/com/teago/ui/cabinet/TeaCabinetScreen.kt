package com.teago.ui.cabinet

import android.widget.Toast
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCategory
import com.teago.domain.TeaSampleCatalog.TeaSamplePack
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoStatusPalette
import com.teago.ui.theme.TeaGoTypographyTokens

@Composable
fun TeaCabinetRoute(
    viewModel: TeaCabinetViewModel,
    preferenceColors: TeaPreferenceColors,
    hasAppUpdate: Boolean = false,
    onOpenTeaDetail: (String) -> Unit,
    onOpenAddTea: () -> Unit,
    onOpenQrSync: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenBeginnerGuide: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TeaCabinetScreen(
        state = state,
        preferenceColors = preferenceColors,
        hasAppUpdate = hasAppUpdate,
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
        onOpenBeginnerGuide = onOpenBeginnerGuide,
        onImportSamplePack = { pack, replace -> viewModel.importSamplePack(pack, replace) },
        onImportSampleCategories = { cats, replace -> viewModel.importSampleCategories(cats, replace) },
        onDismissSampleOnboarding = viewModel::dismissSampleOnboarding,
        onClearAllSamples = viewModel::clearAllSampleTeas,
    )
}

@Composable
fun TeaCabinetScreen(
    state: TeaCabinetUiState,
    preferenceColors: TeaPreferenceColors,
    hasAppUpdate: Boolean = false,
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
    onOpenBeginnerGuide: () -> Unit = {},
    onImportSamplePack: (TeaSamplePack, Boolean) -> Unit = { _, _ -> },
    onImportSampleCategories: (Set<TeaCategory>, Boolean) -> Unit = { _, _ -> },
    onDismissSampleOnboarding: () -> Unit = {},
    onClearAllSamples: () -> Unit = {},
) {
    val context = LocalContext.current
    var showInsightsSheet by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showManualSampleSheet by remember { mutableStateOf(false) }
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
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { showInsightsSheet = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(TeaGoIcons.Chart, contentDescription = "茶账本洞察", tint = TeaGoColors.Secondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        color = if (state.isSearchVisible) TeaGoColors.PrimaryTint else Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onToggleSearch),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                TeaGoIcons.Search,
                                contentDescription = "搜索",
                                tint = if (state.isSearchVisible) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onOpenQrSync),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(TeaGoIcons.QrScan, contentDescription = "扫码同步", tint = TeaGoColors.Primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        color = if (state.isGridView) TeaGoColors.PrimaryTint else Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onToggleViewMode),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isGridView) TeaGoIcons.ListView else TeaGoIcons.GridView,
                                contentDescription = "切换视图",
                                tint = if (state.isGridView) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = onOpenAiSettings, modifier = Modifier.size(34.dp)) {
                            Icon(TeaGoIcons.Settings, contentDescription = "设置", tint = TeaGoColors.TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        if (hasAppUpdate) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 5.dp, end = 5.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(TeaGoColors.Error),
                            )
                        }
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

            // 第一行：4 档状态胶囊（每档独立语义配色）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusFilterPill(
                    label = "全部",
                    selected = state.selectedStatus == null,
                    accent = TeaGoColors.TextPrimary,
                    softBg = TeaGoColors.SurfaceContainer,
                    onClick = { onSelectStatus(null) },
                )
                TeaStatus.entries.forEach { status ->
                    val count = state.statusCounts[status] ?: 0
                    val text = if (count > 0) "${status.label} $count" else status.label
                    val palette = TeaGoStatusPalette.colorsFor(status)
                    StatusFilterPill(
                        label = text,
                        selected = state.selectedStatus == status,
                        accent = palette.accent,
                        softBg = palette.softBackground,
                        onClick = { onSelectStatus(if (state.selectedStatus == status) null else status) },
                    )
                }
            }

            // 第二行：紧凑 2×4 无拖动茶类色卡矩阵（全部 + 7 大茶类 = 8 项，高区分全色环着色）
            val categoryCells: List<TeaCategory?> = remember {
                listOf<TeaCategory?>(null) + TeaCategory.entries
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                categoryCells.chunked(4).forEach { rowCells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowCells.forEach { cat ->
                            val selected = state.selectedCategory == cat
                            val count = if (cat == null) state.categoryTotalCount else (state.categoryCounts[cat] ?: 0)
                            CategoryMatrixCell(
                                category = cat,
                                count = count,
                                selected = selected,
                                onClick = {
                                    onSelectCategory(
                                        when {
                                            cat == null -> null
                                            state.selectedCategory == cat -> null
                                            else -> cat
                                        },
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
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
                    val sortActive = state.sort != TeaCabinetSort.SMART
                    Surface(
                        color = if (sortActive) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (sortActive) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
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
                                tint = if (sortActive) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = state.sort.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (sortActive) TeaGoColors.Primary else TeaGoColors.TextPrimary,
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

            if (state.sampleCount > 0) {
                Surface(
                    color = TeaGoColors.PrimaryTint.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "含 ${state.sampleCount} 款示例茶 · 不同步",
                            fontSize = 11.sp,
                            color = TeaGoColors.Primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "换示例",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.clickable { showManualSampleSheet = true },
                            )
                            Text(
                                text = "一键清空",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.clickable {
                                    onClearAllSamples()
                                    Toast.makeText(context, "已清空全部示例茶", Toast.LENGTH_SHORT).show()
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
                                text = if (state.totalCount == 0) {
                                    "点击右下角「+ 记一款茶」拍照或手动建档，也可以先导入示例茶体验全部功能。"
                                } else {
                                    "调整上方状态、茶类或口碑筛选条件即可查看其他茶卡。"
                                },
                                fontSize = 12.sp,
                                color = TeaGoColors.TextMuted,
                                textAlign = TextAlign.Center,
                            )
                            if (state.totalCount == 0) {
                                Text(
                                    text = "已有电脑 Obsidian 存档可点右上角扫码恢复",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextMuted,
                                    textAlign = TextAlign.Center,
                                )
                                Surface(
                                    color = TeaGoColors.PrimaryContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clickable { showManualSampleSheet = true },
                                ) {
                                    Text(
                                        text = "体验示例茶（7 大茶类 / 普洱专场）",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                                Surface(
                                    color = TeaGoColors.PrimaryTint,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clickable(onClick = onOpenBeginnerGuide),
                                ) {
                                    Text(
                                        text = "还不熟泡茶器皿与步骤？先看新手指南 →",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TeaGoColors.Primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (state.isGridView) {
                val groupedByCategory = remember(state.filteredTeas, state.sort) {
                    if (state.sort == TeaCabinetSort.CATEGORY) {
                        state.filteredTeas.groupBy { it.category }
                    } else {
                        null
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (groupedByCategory != null) {
                        groupedByCategory.forEach { (cat, groupTeas) ->
                            item(key = "grid_hdr_${cat.name}", span = { GridItemSpan(2) }) {
                                CategoryGroupHeader(category = cat, count = groupTeas.size)
                            }
                            items(groupTeas, key = { it.teaId }) { tea ->
                                TeaCabinetGridCard(
                                    tea = tea,
                                    prefColors = preferenceColors,
                                    onSelectPreference = { tier -> onUpdatePreference(tea.teaId, tier) },
                                    onClick = { onOpenTeaDetail(tea.teaId) },
                                )
                            }
                        }
                    } else {
                        items(state.filteredTeas, key = { it.teaId }) { tea ->
                            TeaCabinetGridCard(
                                tea = tea,
                                prefColors = preferenceColors,
                                onSelectPreference = { tier -> onUpdatePreference(tea.teaId, tier) },
                                onClick = { onOpenTeaDetail(tea.teaId) },
                            )
                        }
                    }
                }
            } else {
                val groupedByCategory = remember(state.filteredTeas, state.sort) {
                    if (state.sort == TeaCabinetSort.CATEGORY) {
                        state.filteredTeas.groupBy { it.category }
                    } else {
                        null
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (groupedByCategory != null) {
                        groupedByCategory.forEach { (cat, groupTeas) ->
                            item(key = "list_hdr_${cat.name}") {
                                CategoryGroupHeader(category = cat, count = groupTeas.size)
                            }
                            items(groupTeas, key = { it.teaId }) { tea ->
                                TeaCabinetListCard(
                                    tea = tea,
                                    prefColors = preferenceColors,
                                    onSelectPreference = { tier -> onUpdatePreference(tea.teaId, tier) },
                                    onClick = { onOpenTeaDetail(tea.teaId) },
                                )
                            }
                        }
                    } else {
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

    if (showManualSampleSheet || state.shouldShowSampleOnboarding) {
        val isFirstLaunchSheet = state.shouldShowSampleOnboarding && !showManualSampleSheet
        TeaSampleOnboardingDialog(
            isFirstLaunch = isFirstLaunchSheet,
            existingSampleCount = state.sampleCount,
            onImportPack = { pack ->
                showManualSampleSheet = false
                onImportSamplePack(pack, state.sampleCount > 0)
                Toast.makeText(context, "已导入「${pack.title}」", Toast.LENGTH_SHORT).show()
            },
            onImportCategories = { cats ->
                showManualSampleSheet = false
                onImportSampleCategories(cats, state.sampleCount > 0)
                Toast.makeText(context, "已导入 ${cats.size} 款示例茶", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                if (showManualSampleSheet) {
                    showManualSampleSheet = false
                }
                if (state.shouldShowSampleOnboarding) {
                    onDismissSampleOnboarding()
                }
            },
        )
    }
}

@Composable
private fun StatusFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    softBg: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) accent else softBg,
        shape = RoundedCornerShape(50),
        border = if (selected) null else BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun CategoryMatrixCell(
    category: TeaCategory?,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = category?.let { TeaGoCategoryPalette.colorsFor(it) }
    val dotColor = palette?.text ?: TeaGoColors.PrimaryContainer
    val bgColor = when {
        selected && palette != null -> palette.background
        selected -> TeaGoColors.PrimaryTint
        else -> TeaGoColors.SurfaceCard
    }
    val borderColor = when {
        selected && palette != null -> palette.text
        selected -> TeaGoColors.PrimaryContainer
        else -> TeaGoColors.Border
    }
    val textColor = when {
        selected && palette != null -> palette.text
        selected -> TeaGoColors.Primary
        else -> TeaGoColors.TextPrimary
    }
    val title = category?.shortLabel ?: "全部"

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
            if (count > 0) {
                Spacer(modifier = Modifier.size(3.dp))
                Text(
                    text = count.toString(),
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 10.sp,
                    color = if (selected) textColor else TeaGoColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun CategoryGroupHeader(category: TeaCategory, count: Int) {
    val palette = TeaGoCategoryPalette.colorsFor(category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.text),
            )
            Text(
                text = category.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
        }
        Surface(
            color = palette.background,
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = "$count 款",
                style = TeaGoTypographyTokens.MonoTabular,
                fontSize = 10.sp,
                color = palette.text,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
