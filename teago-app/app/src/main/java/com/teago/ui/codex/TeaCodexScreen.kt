package com.teago.ui.codex

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiSettings
import com.teago.data.ai.TeaGlobalChatStore
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.codex.TeaCultureCatalog
import com.teago.data.repository.TeaRepository
import com.teago.domain.GbStandardsCatalog
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 底栏 Tab 3「茶谱」页面（4 段知识体系）：
 * 1) AI 问茶（DeepSeek 多维度评茶顾问 + `@引用茶卡`）；
 * 2) 名茶图鉴（对齐 OB 分类层级：大类 + 二级子类 + 顶部茶类工艺概述卡 + 茶柜点亮收集）；
 * 3) 国标速查（32 份国家标准结构化速查：茶叶分类 / 11 类权数与冲泡 / 28 项单品国标 / 贮存规范 / 风味词典）；
 * 4) 茶学速读（合并茶学实验室与深读 + 16 条茶学祛魅）。
 */
@Composable
fun TeaCodexScreen(
    codexRepository: TeaCodexRepository,
    teaRepository: TeaRepository,
    aiSettings: TeaAiSettings,
    aiAdvisorService: TeaAiAdvisorService,
    globalChatStore: TeaGlobalChatStore,
    onOpenAiSettings: () -> Unit,
    onOpenCodexDetail: (String) -> Unit,
    onOpenBeginnerGuide: () -> Unit = {},
) {
    var modeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var selectedSubCategory by remember { mutableStateOf<String?>(null) }
    var onlyLit by remember { mutableStateOf(false) }
    var overviewExpanded by remember { mutableStateOf(false) }

    var studySubTab by remember { mutableIntStateOf(0) }
    var selectedGuideCategory by remember { mutableStateOf<String?>(null) }
    var guideQuery by remember { mutableStateOf("") }
    var expandedArticleId by remember { mutableStateOf<String?>(null) }

    val activeTeas by teaRepository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val allEntries = codexRepository.allTeas
    val allGuides = codexRepository.allGuides

    // 统计茶柜中每款图鉴词条被绑定或自动匹配点亮的数量
    val litCountMap = remember(activeTeas, allEntries) {
        val counts = HashMap<String, Int>()
        for (tea in activeTeas) {
            val matchedId = if (tea.codexEntryId.isNotBlank()) {
                tea.codexEntryId
            } else {
                TeaCodexMatcher.matchBest(tea.name, tea.category, tea.origin, allEntries)?.entry?.id
            }
            if (!matchedId.isNullOrBlank()) {
                counts[matchedId] = (counts[matchedId] ?: 0) + 1
            }
        }
        counts
    }
    val totalLitSpecies = litCountMap.size

    val subCategories = remember(selectedGroup, allEntries) {
        selectedGroup?.let { codexRepository.subCategoriesForGroup(it) } ?: emptyList()
    }
    val overviewGuides = remember(selectedGroup, allGuides) {
        selectedGroup?.let { codexRepository.overviewGuidesForGroup(it) } ?: emptyList()
    }

    val filteredTeas = remember(searchQuery, selectedGroup, selectedSubCategory, onlyLit, allEntries, litCountMap) {
        codexRepository.searchTeas(searchQuery, selectedGroup, selectedSubCategory).filter { entry ->
            !onlyLit || (litCountMap[entry.id] ?: 0) > 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TeaGoColors.Background),
    ) {
        // 顶栏与进度徽章
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = if (codexRepository.isLocalFullEdition) "中国茶图鉴" else "茶谱 · 国标速查",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeaGoColors.Primary,
                )
                Text(
                    text = "${allEntries.size} 名茶 · ${allGuides.size} 茶学 · ${TeaCultureCatalog.myths.size} 祛魅 · ${GbStandardsCatalog.totalStandardCount} 国标",
                    style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                    fontSize = 10.sp,
                    color = TeaGoColors.TextMuted,
                )
            }
            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable {
                    modeTab = 1
                    onlyLit = !onlyLit
                },
            ) {
                Text(
                    text = if (onlyLit && modeTab == 1) "已点亮 $totalLitSpecies · 仅看点亮" else "已点亮 $totalLitSpecies/${allEntries.size}",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.Primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // 四段切换
        Surface(
            color = TeaGoColors.SurfaceContainer,
            shape = RoundedCornerShape(TeaGoRadii.Control),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf("AI 问茶", "名茶图鉴", "国标速查", "茶学速读").forEachIndexed { idx, label ->
                    val selected = modeTab == idx
                    Surface(
                        color = if (selected) TeaGoColors.PrimaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { modeTab = idx },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else TeaGoColors.TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        when (modeTab) {
            0 -> CodexAiChatTab(
                aiSettings = aiSettings,
                aiAdvisorService = aiAdvisorService,
                globalChatStore = globalChatStore,
                teaRepository = teaRepository,
                activeTeas = activeTeas,
                onOpenAiSettings = onOpenAiSettings,
            )

            1 -> {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("搜茶名、产区或二级子类（如：昔归、闽北乌龙、熟茶）", fontSize = 12.sp) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(TeaGoIcons.Close, contentDescription = "清空", modifier = Modifier.size(16.dp))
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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )

                // 一级大类胶囊（带条目数）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CodexFilterChip(
                        label = "全部 (${allEntries.size})",
                        selected = selectedGroup == null,
                        onClick = {
                            selectedGroup = null
                            selectedSubCategory = null
                            overviewExpanded = false
                        },
                    )
                    codexRepository.groups.forEach { grp ->
                        val count = codexRepository.groupCounts[grp] ?: 0
                        CodexFilterChip(
                            label = "$grp $count",
                            selected = selectedGroup == grp,
                            onClick = {
                                val nextGroup = if (selectedGroup == grp) null else grp
                                selectedGroup = nextGroup
                                selectedSubCategory = null
                                overviewExpanded = false
                            },
                        )
                    }
                }

                // 二级子类胶囊（存在 >= 2 个子类时展示）
                if (subCategories.size >= 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        CodexFilterChip(
                            label = "全部子类",
                            selected = selectedSubCategory == null,
                            onClick = { selectedSubCategory = null },
                        )
                        subCategories.forEach { sub ->
                            CodexFilterChip(
                                label = sub,
                                selected = selectedSubCategory == sub,
                                onClick = { selectedSubCategory = if (selectedSubCategory == sub) null else sub },
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // 选中大类时展示对应的 OB 茶类工艺与分类概述卡
                    if (overviewGuides.isNotEmpty() && searchQuery.isBlank()) {
                        item(key = "overview_${selectedGroup}") {
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = RoundedCornerShape(TeaGoRadii.Card),
                                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { overviewExpanded = !overviewExpanded },
                            ) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "茶类工艺与分类概述 · ${overviewGuides.first().title}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeaGoColors.Primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = if (overviewExpanded) "收起" else "展开",
                                            fontSize = 10.sp,
                                            color = TeaGoColors.Primary,
                                        )
                                    }
                                    if (!overviewExpanded) {
                                        Text(
                                            text = overviewGuides.first().summary,
                                            fontSize = 11.sp,
                                            color = TeaGoColors.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    AnimatedVisibility(visible = overviewExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            overviewGuides.forEach { art ->
                                                if (overviewGuides.size > 1) {
                                                    Text(art.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
                                                }
                                                art.paragraphs.forEach { p ->
                                                    Text(p, fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(filteredTeas, key = { it.id }) { entry ->
                        CodexTeaRowCard(
                            entry = entry,
                            litCount = litCountMap[entry.id] ?: 0,
                            onClick = { onOpenCodexDetail(entry.id) },
                        )
                    }
                }
            }

            2 -> CodexGbStandardsTabContent()

            else -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CodexFilterChip(
                        label = "茶学实验室与深读 (${allGuides.size})",
                        selected = studySubTab == 0,
                        onClick = { studySubTab = 0 },
                    )
                    CodexFilterChip(
                        label = "茶学祛魅 (${TeaCultureCatalog.myths.size})",
                        selected = studySubTab == 1,
                        onClick = { studySubTab = 1 },
                    )
                }
                if (studySubTab == 0) {
                    CodexGuidesTabContent(
                        allGuides = allGuides,
                        classificationGuides = codexRepository.classificationGuides,
                        categories = codexRepository.guideFilterCategories,
                        selectedCategory = selectedGuideCategory,
                        guideQuery = guideQuery,
                        expandedArticleId = expandedArticleId,
                        onSelectCategory = { selectedGuideCategory = it },
                        onGuideQueryChange = { guideQuery = it },
                        onToggleArticle = { id -> expandedArticleId = if (expandedArticleId == id) null else id },
                        onOpenBeginnerGuide = onOpenBeginnerGuide,
                    )
                } else {
                    CodexMythsTabContent()
                }
            }
        }
    }
}

@Composable
private fun CodexTeaRowCard(
    entry: CodexTeaEntry,
    litCount: Int,
    onClick: () -> Unit,
) {
    val isLit = litCount > 0
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(if (isLit) 1.5.dp else 1.dp, if (isLit) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.imageAsset.isNotBlank()) {
                AsyncImage(
                    model = "file:///android_asset/${entry.imageAsset}",
                    contentDescription = entry.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TeaGoColors.SurfaceLow),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TeaGoColors.SurfaceLow),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TeaGoIcons.EcoLeaf, contentDescription = null, tint = TeaGoColors.PrimaryContainer.copy(alpha = 0.4f), modifier = Modifier.size(22.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Surface(color = TeaGoColors.SurfaceContainer, shape = RoundedCornerShape(4.dp)) {
                        Text(entry.subCategory, fontSize = 10.sp, color = TeaGoColors.TextSecondary, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                }
                Text(
                    text = entry.origin.ifBlank { entry.group },
                    fontSize = 11.sp,
                    color = TeaGoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.brew.tempText.isNotBlank() || entry.brew.firstSteepText.isNotBlank()) {
                    Text(
                        text = listOf(entry.brew.tempText, entry.brew.firstSteepText).filter { it.isNotBlank() }.joinToString(" · "),
                        style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                        fontSize = 10.sp,
                        color = TeaGoColors.PrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isLit) {
                Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "已藏 $litCount",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
