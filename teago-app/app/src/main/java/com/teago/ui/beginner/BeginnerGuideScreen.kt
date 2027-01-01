package com.teago.ui.beginner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.teago.data.codex.BeginnerBrewPath
import com.teago.data.codex.BeginnerVesselItem
import com.teago.data.codex.BeginnerVesselTier
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.domain.TeaCategory
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.navigation.BeginnerDeskBrewPreset
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 独立全屏「新手泡茶指南」专题页：
 * - Tab 0「认器皿 (12)」：俯视茶席交互摆台 + 纯 Compose 3D 旋转/拆解舞台 + 12 件器皿三档分级卡；
 * - Tab 1「懂流程」：顶部固定交互式泡茶流程动画剧场 + 懒人泡/功夫泡双路径 + 7 大茶类实时联动 + 一键带参数去茶桌计时；
 * - Tab 2「不踩坑」：盖碗三指防烫动态对比 + 看水泡判水温互动模拟器 + 无秤/无温度计土办法 + 6 大踩坑速救。
 */
@Composable
fun BeginnerGuideScreen(
    initialTab: Int = 0,
    initialVesselId: String? = null,
    onBack: () -> Unit,
    onStartBrewOnDesk: (BeginnerDeskBrewPreset) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedVesselId by remember(initialVesselId) {
        mutableStateOf(TeaBeginnerCatalog.findVesselById(initialVesselId).id)
    }
    var selectedPath by remember { mutableStateOf(BeginnerBrewPath.GONGFU) }
    var selectedCategory by remember { mutableStateOf(TeaCategory.OOLONG) }

    val selectedVessel = remember(selectedVesselId) {
        TeaBeginnerCatalog.findVesselById(selectedVesselId)
    }
    val activeRecipe = remember(selectedCategory) {
        TeaBeginnerCatalog.recipeFor(selectedCategory)
    }

    Scaffold(
        containerColor = TeaGoColors.Background,
        topBar = {
            Surface(color = TeaGoColors.Surface, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = TeaGoIcons.ArrowBack,
                                contentDescription = "返回",
                                tint = TeaGoColors.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "新手泡茶指南",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.Primary,
                            )
                            Text(
                                text = "认器皿 · 懂流程 · 不踩坑（离线可用）",
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                    }

                    // 三段切换胶囊
                    Surface(
                        color = TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            listOf("认器皿 (12)", "懂流程", "不踩坑").forEachIndexed { idx, label ->
                                val selected = activeTab == idx
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTab = idx },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (activeTab == 1) {
                Surface(color = TeaGoColors.SurfaceCard, border = BorderStroke(1.dp, TeaGoColors.Border)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Button(
                            onClick = {
                                val dosage = if (selectedPath == BeginnerBrewPath.LAZY) {
                                    activeRecipe.lazyDosage
                                } else {
                                    activeRecipe.gongfuDosage
                                }
                                onStartBrewOnDesk(
                                    BeginnerDeskBrewPreset(
                                        categoryLabel = activeRecipe.category.label,
                                        pathLabel = selectedPath.label,
                                        targetSec = activeRecipe.firstSteepSec,
                                        waterTempText = activeRecipe.waterTempC,
                                        dosageText = dosage,
                                        rinseSummary = if (activeRecipe.needRinse) "需 5s 润茶" else "免洗茶",
                                    ),
                                )
                            },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeaGoColors.PrimaryContainer,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                        ) {
                            Text(
                                text = "带 ${activeRecipe.category.label}（首泡 ${activeRecipe.firstSteepSec}s）去茶桌开泡计时 →",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        when (activeTab) {
            0 -> VesselsGuideTab(
                selectedVessel = selectedVessel,
                onSelectVessel = { selectedVesselId = it },
                modifier = Modifier.padding(innerPadding),
            )

            1 -> BrewFlowGuideTab(
                selectedPath = selectedPath,
                selectedCategory = selectedCategory,
                onSelectPath = { selectedPath = it },
                onSelectCategory = { selectedCategory = it },
                modifier = Modifier.padding(innerPadding),
            )

            else -> PitfallsGuideTab(
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun VesselsGuideTab(
    selectedVessel: BeginnerVesselItem,
    onSelectVessel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTableMap by remember { mutableStateOf(false) }
    var selectedTier by remember { mutableStateOf<BeginnerVesselTier?>(null) }

    val visibleVessels = remember(selectedTier) {
        if (selectedTier == null) TeaBeginnerCatalog.vessels
        else TeaBeginnerCatalog.vessels.filter { it.tier == selectedTier }
    }
    val pickerListState = rememberLazyListState()
    val detailScrollState = rememberScrollState()

    LaunchedEffect(selectedVessel.id, visibleVessels) {
        val idx = visibleVessels.indexOfFirst { it.id == selectedVessel.id }
        if (idx >= 0) {
            pickerListState.animateScrollToItem(idx)
        }
    }

    LaunchedEffect(selectedVessel.id) {
        detailScrollState.scrollTo(0)
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // 层 1：顶部固定双切舞台（3D/结构图 ↔ 俯视茶席，永远不滚出屏幕）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (showTableMap) {
                InteractiveTeaTableMap(
                    vessels = TeaBeginnerCatalog.vessels,
                    selectedVesselId = selectedVessel.id,
                    onSelectVessel = { id ->
                        if (id == selectedVessel.id) {
                            showTableMap = false
                        } else {
                            onSelectVessel(id)
                        }
                    },
                    onSwitchTo3D = { showTableMap = false },
                )
            } else {
                TeaVessel3DStage(
                    vesselId = selectedVessel.id,
                    supports3D = selectedVessel.supports3D,
                    supportsExplode = selectedVessel.supportsExplode,
                    explodeHint = selectedVessel.explodeHint,
                    onSwitchToTableMap = { showTableMap = true },
                )
            }
        }

        // 层 2：紧贴舞台下方的固定两行快选条（点击名称立刻切换上方 3D）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VesselTierChip(
                    label = "全部 ${TeaBeginnerCatalog.vessels.size}",
                    selected = selectedTier == null,
                    onClick = { selectedTier = null },
                )
                BeginnerVesselTier.entries.forEach { tier ->
                    val count = TeaBeginnerCatalog.vessels.count { it.tier == tier }
                    VesselTierChip(
                        label = "${tier.label} $count",
                        selected = selectedTier == tier,
                        onClick = { selectedTier = if (selectedTier == tier) null else tier },
                    )
                }
            }

            LazyRow(
                state = pickerListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(visibleVessels, key = { it.id }) { item ->
                    val active = item.id == selectedVessel.id
                    Surface(
                        color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                        ),
                        modifier = Modifier.clickable {
                            onSelectVessel(item.id)
                            showTableMap = false
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.tableZone.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else TeaGoColors.TextPrimary,
                            )
                            if (item.supports3D) {
                                Text(
                                    text = if (item.supportsExplode) "3D·拆" else "3D",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White.copy(alpha = 0.85f) else TeaGoColors.Primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 层 3：下方独立滚动详情卡
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(detailScrollState)
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
        ) {
            VesselDetailInfoCard(vessel = selectedVessel)
        }
    }
}

@Composable
private fun VesselTierChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun VesselDetailInfoCard(vessel: BeginnerVesselItem) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(vessel.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Text("常见叫法：${vessel.alias}", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                }
                Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = vessel.tier.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Secondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            Text(vessel.oneLiner, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Primary)

            InfoLineBlock(label = "用来干嘛", body = vessel.whatItDoes)
            InfoLineBlock(label = "新手买不买", body = vessel.buyAdvice)
            InfoLineBlock(label = "家里怎么平替", body = vessel.homeAlternative)

            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "防踩坑提示：${vessel.keyTip}",
                    fontSize = 11.sp,
                    color = TeaGoColors.Primary,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(9.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoLineBlock(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextMuted)
        Text(body, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 17.sp)
    }
}

@Composable
private fun BrewFlowGuideTab(
    selectedPath: BeginnerBrewPath,
    selectedCategory: TeaCategory,
    onSelectPath: (BeginnerBrewPath) -> Unit,
    onSelectCategory: (TeaCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val recipe = remember(selectedCategory) { TeaBeginnerCatalog.recipeFor(selectedCategory) }
    val steps = remember(selectedPath, selectedCategory) {
        TeaBeginnerCatalog.buildStepsFor(selectedPath, selectedCategory)
    }
    var activeStepIndex by remember(selectedPath, selectedCategory) { mutableIntStateOf(0) }
    val safeStepIndex = activeStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val stepListState = rememberLazyListState()

    LaunchedEffect(safeStepIndex, selectedPath, selectedCategory) {
        if (steps.isNotEmpty()) {
            // +1 跳过首项参数摘要卡，仅在目标步骤卡片不在可见区时温和滚入视野
            val targetItemIndex = safeStepIndex + 1
            val visibleIndices = stepListState.layoutInfo.visibleItemsInfo.map { it.index }
            if (targetItemIndex !in visibleIndices) {
                stepListState.animateScrollToItem(targetItemIndex)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // 层 1：顶部固定交互式泡茶流程动画剧场
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            TeaBrewFlowAnimationStage(
                path = selectedPath,
                category = selectedCategory,
                recipe = recipe,
                steps = steps,
                activeStepIndex = safeStepIndex,
                onSelectStep = { idx ->
                    activeStepIndex = idx.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
                },
            )
        }

        // 层 2：紧贴舞台下方的紧凑泡法路径 + 7 大茶类横滑胶囊条
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = TeaGoColors.SurfaceContainer,
                shape = RoundedCornerShape(TeaGoRadii.Control),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BeginnerBrewPath.entries.forEach { path ->
                        val active = selectedPath == path
                        Surface(
                            color = if (active) TeaGoColors.SurfaceCard else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            border = if (active) BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    activeStepIndex = 0
                                    onSelectPath(path)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = path.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TeaCategory.entries.forEach { category ->
                    val active = selectedCategory == category
                    val catColors = TeaGoCategoryPalette.colorsFor(category)
                    Surface(
                        color = if (active) catColors.background else TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) catColors.text else TeaGoColors.Border),
                        modifier = Modifier.clickable {
                            activeStepIndex = 0
                            onSelectCategory(category)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(catColors.text),
                            )
                            Text(
                                text = category.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) catColors.text else TeaGoColors.TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // 层 3：下方独立滚动参数卡与分步时间轴（点击步卡联动上方动画）
        LazyColumn(
            state = stepListState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            item(key = "recipe_summary") {
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${recipe.category.label} · 傻瓜参数",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.Primary,
                            )
                            Surface(
                                color = if (recipe.needRinse) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (recipe.needRinse) "建议 5s 润茶" else "免洗茶直接喝",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (recipe.needRinse) TeaGoColors.Secondary else TeaGoColors.Primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "水温 ${recipe.waterTempC} · 投茶 ${if (selectedPath == BeginnerBrewPath.LAZY) recipe.lazyDosage else recipe.gongfuDosage} · 首泡 ${recipe.firstSteepSec}s",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = "核心口诀：${recipe.oneLineKey}",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                        )
                    }
                }
            }

            itemsIndexed(
                items = steps,
                key = { _, step -> "${selectedPath.name}_${step.stepNumber}" },
            ) { idx, step ->
                val isDemonstrating = idx == safeStepIndex
                Surface(
                    color = if (isDemonstrating) TeaGoColors.PrimaryTint.copy(alpha = 0.42f) else TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(
                        width = if (isDemonstrating) 1.5.dp else 1.dp,
                        color = if (isDemonstrating) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeStepIndex = idx },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Surface(
                            color = if (isDemonstrating) TeaGoColors.Primary else TeaGoColors.PrimaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = step.stepNumber.toString(),
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = step.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isDemonstrating) {
                                    Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "演示中",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TeaGoColors.Primary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = step.highlightChip,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.Secondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                            Text(step.actionDesc, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 18.sp)
                            Text("注意：${step.cautionNote}", fontSize = 11.sp, color = TeaGoColors.TextMuted, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PitfallsGuideTab(modifier: Modifier = Modifier) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "gaiwan_grip") {
            GaiwanGripDiagram()
        }

        item(key = "hacks_header") {
            Text(
                text = "家里没有专业秤和温度计？用这 3 个土办法",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(TeaBeginnerCatalog.hacks, key = { it.id }) { hack ->
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = hack.badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(hack.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    }
                    Text(hack.method, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 17.sp)
                    Text("原理：${hack.whyUseful}", fontSize = 11.sp, color = TeaGoColors.TextMuted, lineHeight = 15.sp)
                }
            }
            if (hack.id == "hack_bubbles") {
                Spacer(modifier = Modifier.height(10.dp))
                WaterTempBubbleSimulator()
            }
        }

        item(key = "pitfalls_header") {
            Text(
                text = "常见踩坑 & 茶汤翻车速救卡",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        items(TeaBeginnerCatalog.pitfalls, key = { it.id }) { pit ->
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = pit.tag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(pit.symptomOrMyth, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Text("原因：${pit.rootCause}", fontSize = 11.sp, color = TeaGoColors.TextSecondary, lineHeight = 16.sp)
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "立刻怎么改：${pit.quickFix}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TeaGoColors.Primary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }
        }
    }
}
