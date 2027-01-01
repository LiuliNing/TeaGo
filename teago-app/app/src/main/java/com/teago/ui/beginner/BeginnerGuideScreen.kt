package com.teago.ui.beginner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
 * - Tab 1「懂流程」：懒人泡/功夫泡双路径 + 7 大茶类实时参数联动 + 一键带参数去茶桌计时；
 * - Tab 2「不踩坑」：盖碗三指防烫图解 + 无秤/无温度计土办法 + 6 大踩坑翻车速救。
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
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "table_map") {
            InteractiveTeaTableMap(
                vessels = TeaBeginnerCatalog.vessels,
                selectedVesselId = selectedVessel.id,
                onSelectVessel = onSelectVessel,
            )
        }

        item(key = "stage_3d") {
            TeaVessel3DStage(
                vesselId = selectedVessel.id,
                supports3D = selectedVessel.supports3D,
                supportsExplode = selectedVessel.supportsExplode,
                explodeHint = selectedVessel.explodeHint,
            )
        }

        item(key = "selected_vessel_card") {
            VesselDetailInfoCard(vessel = selectedVessel)
        }

        BeginnerVesselTier.entries.forEach { tier ->
            val group = TeaBeginnerCatalog.vessels.filter { it.tier == tier }
            item(key = "tier_${tier.name}") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(tier.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        Text("· ${tier.subtitle}", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        group.forEach { item ->
                            val active = item.id == selectedVessel.id
                            Surface(
                                color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                ),
                                modifier = Modifier
                                    .widthIn(min = 136.dp, max = 166.dp)
                                    .clickable { onSelectVessel(item.id) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = item.tableZone.shortLabel,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                        )
                                        if (item.supports3D) {
                                            Surface(
                                                color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = if (item.supportsExplode) "3D 拆解" else "3D",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (active) Color.White else TeaGoColors.TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.oneLiner,
                                        fontSize = 10.sp,
                                        color = TeaGoColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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

@OptIn(ExperimentalLayoutApi::class)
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 泡法路径切换
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BeginnerBrewPath.entries.forEach { path ->
                val active = selectedPath == path
                Surface(
                    color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectPath(path) },
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = path.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = path.subtitle,
                            fontSize = 10.sp,
                            color = TeaGoColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 2. 选择你手头的茶类
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("选你手头正在泡的茶类（自动联动参数）", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TeaCategory.entries.forEach { category ->
                    val active = selectedCategory == category
                    val catColors = TeaGoCategoryPalette.colorsFor(category)
                    Surface(
                        color = if (active) catColors.background else TeaGoColors.SurfaceCard,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) catColors.text else TeaGoColors.Border),
                        modifier = Modifier.clickable { onSelectCategory(category) },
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

        // 3. 当前茶类核心参数摘要卡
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

        // 4. 分步动作时间轴卡片
        steps.forEach { step ->
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        color = TeaGoColors.PrimaryContainer,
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
                        Text(step.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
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
        Spacer(modifier = Modifier.height(6.dp))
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
