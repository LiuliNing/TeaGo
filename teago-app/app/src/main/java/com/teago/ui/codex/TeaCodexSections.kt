package com.teago.ui.codex

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.teago.data.codex.CodexArticle
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.codex.TeaCultureCatalog
import com.teago.data.codex.TeaMythVerdict
import com.teago.domain.GbStandardsCatalog
import com.teago.domain.TeaCategory
import com.teago.domain.TeaDictionaries
import com.teago.ui.components.FlavorTagChip
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** Tab 1「泡茶茶学」：支持 OB 专题分组筛选、8 维分类速览卡片与正文搜索。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodexGuidesTabContent(
    allGuides: List<CodexArticle>,
    classificationGuides: List<CodexArticle>,
    categories: List<String>,
    selectedCategory: String?,
    guideQuery: String,
    expandedArticleId: String?,
    onSelectCategory: (String?) -> Unit,
    onGuideQueryChange: (String) -> Unit,
    onToggleArticle: (String) -> Unit,
    onOpenBeginnerGuide: () -> Unit = {},
) {
    val q = guideQuery.trim().lowercase()
    val filteredGuides = remember(allGuides, selectedCategory, q) {
        allGuides.filter { art ->
            val key = TeaCodexRepository.guideCategoryKeyOf(art)
            val matchCat = selectedCategory == null || key == selectedCategory
            val matchQ = q.isEmpty() ||
                art.title.lowercase().contains(q) ||
                art.summary.lowercase().contains(q) ||
                art.subSection.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = guideQuery,
            onValueChange = onGuideQueryChange,
            singleLine = true,
            placeholder = { Text("搜茶学指南（如：发酵、紫砂、存茶、水温）", fontSize = 12.sp) },
            trailingIcon = {
                if (guideQuery.isNotEmpty()) {
                    IconButton(onClick = { onGuideQueryChange("") }) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CodexFilterChip(
                label = "全部 (${allGuides.size})",
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
            )
            categories.forEach { cat ->
                CodexFilterChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (q.isEmpty()) {
                item(key = "beginner_guide_entry_card") {
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(TeaGoRadii.Card),
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBeginnerGuide),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = "新手泡茶指南 · 3D 认器皿与步骤图解",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.Secondary,
                                )
                                Text(
                                    text = "不认识盖碗/公道杯/茶针？点进来看交互茶席、懒人/功夫双路径与防烫避坑。",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                    lineHeight = 15.sp,
                                )
                            }
                            Surface(
                                color = TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                Text(
                                    text = "去看看 →",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.Secondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (q.isEmpty() && (selectedCategory == null || selectedCategory == "茶学深读")) {
                item(key = "tea_science_lab_card") {
                    TeaScienceLabCard()
                }
            }

            if (q.isEmpty() && (selectedCategory == null || selectedCategory == "茶的分类") && classificationGuides.isNotEmpty()) {
                item(key = "ob_8d_classification_card") {
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(TeaGoRadii.Card),
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text(
                                text = "中国茶 8 维分类体系（OB · 点击直达）",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.Primary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                classificationGuides.forEach { art ->
                                    val active = expandedArticleId == art.id
                                    val shortTitle = art.title
                                        .substringBefore("：")
                                        .replace("通行的", "")
                                        .replace("按", "")
                                    Surface(
                                        color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceCard,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                                        modifier = Modifier.clickable { onToggleArticle(art.id) },
                                    ) {
                                        Text(
                                            text = shortTitle,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (active) Color.White else TeaGoColors.Primary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(filteredGuides, key = { it.id }) { article ->
                val expanded = expandedArticleId == article.id
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleArticle(article.id) },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${article.section} · ${article.subSection}",
                                fontSize = 10.sp,
                                color = TeaGoColors.Primary,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (expanded) "收起" else "阅读",
                                fontSize = 10.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }
                        Text(article.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        if (!expanded && article.summary.isNotBlank()) {
                            Text(article.summary, fontSize = 11.sp, color = TeaGoColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                article.paragraphs.forEach { para ->
                                    Text(para, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tab 2「国标速查」：32 份国家标准完整结构化速查（分类树 / 11 类权数与冲泡 / 28 项产品国标 / 贮存国标 / 风味词典）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodexGbStandardsTabContent() {
    var subTab by remember { mutableIntStateOf(0) }
    var stdQuery by remember { mutableStateOf("") }
    // null = 全部, "REPROCESS" = 再加工/通用, 其余为 TeaCategory.name
    var stdFilterKey by remember { mutableStateOf<String?>(null) }
    var expandedRubricIdx by remember { mutableStateOf<Int?>(null) }
    var expandedSpecCode by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                "茶叶分类",
                "权数与冲泡",
                "产品国标 (${GbStandardsCatalog.productStandards.size})",
                "贮存国标",
                "风味词典",
            ).forEachIndexed { idx, title ->
                CodexFilterChip(
                    label = title,
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                )
            }
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Text(
                            text = "GB/T 30766-2014《茶叶分类》标准体系",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TeaGoColors.Primary,
                        )
                    }
                    items(GbStandardsCatalog.gbCategoryTree, key = { it.title }) { node ->
                        Surface(
                            color = TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(node.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                    Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = node.groupType,
                                            fontSize = 10.sp,
                                            color = TeaGoColors.Primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text("核心工艺：${node.processCore}", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    node.subTypes.forEach { st ->
                                        Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, TeaGoColors.Border)) {
                                            Text(st, fontSize = 10.sp, color = TeaGoColors.TextPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("GB/T 23776-2018 感官审评总则", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                                Text("• 审评顺序：${GbStandardsCatalog.EVAL_FLOW_BANNER}", fontSize = 11.sp, color = TeaGoColors.TextPrimary)
                                Text("• 同分名次顺位（§6.3.5）：滋味 → 外形 → 香气 → 汤色 → 叶底", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                                Text("• 嗅香温度：热嗅 ≈75℃ · 温嗅 ≈45℃ · 冷嗅 接近室温；滋味适宜温度 50℃", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }
                    items(GbStandardsCatalog.appendixBRubrics.size, key = { it }) { idx ->
                        val rubric = GbStandardsCatalog.appendixBRubrics[idx]
                        val profile = rubric.profile
                        val protocol = GbStandardsCatalog.brewProtocolFor(profile)
                        val expanded = expandedRubricIdx == idx
                        Surface(
                            color = TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedRubricIdx = if (expanded) null else idx },
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(profile.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                    Text(
                                        text = "形${profile.shapePct}% 汤${profile.liquorColorPct}% 香${profile.aromaPct}% 味${profile.tastePct}% 叶${profile.infusedLeafPct}%",
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 10.sp,
                                        color = TeaGoColors.PrimaryContainer,
                                    )
                                }
                                Text(
                                    text = "${protocol.methodName} · ${protocol.evalSequenceTip}",
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                )
                                Text(
                                    text = if (expanded) "收起附录 B 甲乙丙评语 ▲" else "展开附录 B 甲/乙/丙分档评语 ▼",
                                    fontSize = 10.sp,
                                    color = TeaGoColors.Primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                AnimatedVisibility(visible = expanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        rubric.criteria.forEach { c ->
                                            Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(6.dp)) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("${c.factorName}（${c.weightPct}%）", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                                                    Text("甲(90~99)：${c.gradeA}", fontSize = 10.sp, color = TeaGoColors.TextSecondary)
                                                    Text("乙(80~89)：${c.gradeB}", fontSize = 10.sp, color = TeaGoColors.TextSecondary)
                                                    Text("丙(70~79)：${c.gradeC}", fontSize = 10.sp, color = TeaGoColors.TextMuted)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val q = stdQuery.trim().lowercase()
                val filteredSpecs = remember(q, stdFilterKey) {
                    GbStandardsCatalog.productStandards.filter { spec ->
                        val matchCat = when (stdFilterKey) {
                            null -> true
                            "REPROCESS" -> spec.category == null || spec.categoryBadge.contains("再加工")
                            else -> spec.category?.name == stdFilterKey
                        }
                        val matchQ = q.isEmpty() ||
                            spec.code.lowercase().contains(q) ||
                            spec.shortName.lowercase().contains(q) ||
                            spec.title.lowercase().contains(q) ||
                            spec.keywords.any { it.lowercase().contains(q) }
                        matchCat && matchQ
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = stdQuery,
                        onValueChange = { stdQuery = it },
                        singleLine = true,
                        placeholder = { Text("搜国标号或茶名（如：18745、13738、碧螺春、茉莉）", fontSize = 12.sp) },
                        trailingIcon = {
                            if (stdQuery.isNotEmpty()) {
                                IconButton(onClick = { stdQuery = "" }) {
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
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        CodexFilterChip("全部", stdFilterKey == null) { stdFilterKey = null }
                        TeaCategory.entries.forEach { cat ->
                            CodexFilterChip(cat.label, stdFilterKey == cat.name) {
                                stdFilterKey = if (stdFilterKey == cat.name) null else cat.name
                            }
                        }
                        CodexFilterChip("再加工/通用", stdFilterKey == "REPROCESS") {
                            stdFilterKey = if (stdFilterKey == "REPROCESS") null else "REPROCESS"
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredSpecs, key = { it.code }) { spec ->
                            val expanded = expandedSpecCode == spec.code
                            Surface(
                                color = TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(TeaGoRadii.Card),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedSpecCode = if (expanded) null else spec.code },
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = spec.code,
                                            style = TeaGoTypographyTokens.MonoTabular,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeaGoColors.Primary,
                                        )
                                        if (spec.category != null && !spec.categoryBadge.contains("再加工")) {
                                            TeaCategoryPill(category = spec.category, useShortLabel = true)
                                        } else {
                                            Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(50)) {
                                                Text(
                                                    text = spec.categoryBadge,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TeaGoColors.Secondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(spec.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                    Text(spec.scopeAndTypes, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                                    AnimatedVisibility(visible = expanded) {
                                        Column(
                                            modifier = Modifier.padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text("• 优等感官：${spec.topGradeSensory}", fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                            Text("• 其他等级：${spec.standardGradeSensory}", fontSize = 11.sp, color = TeaGoColors.TextSecondary, lineHeight = 16.sp)
                                            Text("• 理化指标：${spec.keyMetrics}", fontSize = 11.sp, color = TeaGoColors.PrimaryContainer, lineHeight = 16.sp)
                                        }
                                    }
                                    if (!expanded) {
                                        Text("点击展开等级特征与理化指标 ▼", fontSize = 10.sp, color = TeaGoColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${GbStandardsCatalog.STORAGE_STANDARD_CODE}《茶叶贮存》",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.Primary,
                                )
                                Text(
                                    text = GbStandardsCatalog.STORAGE_STANDARD_NOTE,
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextPrimary,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }
                    items(GbStandardsCatalog.storageRules, key = { it.teaType }) { rule ->
                        Surface(
                            color = TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(rule.teaType, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = "温度 ${rule.tempLimit}",
                                                style = TeaGoTypographyTokens.MonoTabular,
                                                fontSize = 10.sp,
                                                color = TeaGoColors.Primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                        Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = "湿度 ${rule.humidityLimit}",
                                                style = TeaGoTypographyTokens.MonoTabular,
                                                fontSize = 10.sp,
                                                color = TeaGoColors.Secondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(rule.tip, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Surface(
                            color = TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(TeaGoRadii.Card),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "8 大家族风味词典（GB/T 14487-2017 & T/CTSS 58 · ${TeaDictionaries.allFlavorTags.size} 词）",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.TextPrimary,
                                )
                                TeaDictionaries.flavorGroups.forEach { group ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(group.family.accentArgb)),
                                        )
                                        Text(
                                            text = "${group.title} (${group.tags.size})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(group.family.textArgb),
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        group.tags.forEach { tag ->
                                            FlavorTagChip(tag = tag, selected = true, onClick = {})
                                        }
                                    }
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
fun CodexFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(50),
        border = if (!selected) BorderStroke(1.dp, TeaGoColors.Border) else null,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else TeaGoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        )
    }
}

/** 茶学交互实验室卡片：内置六大茶类氧化光谱与酚氨比拖动标尺。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeaScienceLabCard() {
    var expanded by remember { mutableStateOf(false) }
    var labTab by remember { mutableIntStateOf(0) }
    var selectedOxId by remember { mutableStateOf("green") }
    var ratioValue by remember { mutableFloatStateOf(8.0f) }

    val activeOx = remember(selectedOxId) {
        TeaCultureCatalog.oxidationNodes.firstOrNull { it.id == selectedOxId }
            ?: TeaCultureCatalog.oxidationNodes.first()
    }
    val activeBand = remember(ratioValue) {
        TeaCultureCatalog.bandForRatio(ratioValue)
    }

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(TeaGoIcons.Sparkles, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(15.dp))
                    Column {
                        Text("茶学交互实验室 · 氧化光谱与酚氨比", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                        Text("一轴看懂六大茶类工艺分岔与鲜涩风味密码", fontSize = 10.sp, color = TeaGoColors.TextMuted)
                    }
                }
                Text(
                    text = if (expanded) "收起" else "展开体验",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.Primary,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CodexFilterChip("六大茶类氧化光谱", labTab == 0) { labTab = 0 }
                        CodexFilterChip("酚氨比标尺", labTab == 1) { labTab = 1 }
                    }

                    if (labTab == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TeaCultureCatalog.oxidationNodes.forEach { node ->
                                val active = node.id == activeOx.id
                                val dotColor = Color(node.colorHex)
                                Surface(
                                    color = if (active) dotColor.copy(alpha = 0.14f) else TeaGoColors.SurfaceLow,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, if (active) dotColor else TeaGoColors.Border),
                                    modifier = Modifier.clickable { selectedOxId = node.id },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                        )
                                        Text(
                                            text = node.name,
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) TeaGoColors.TextPrimary else TeaGoColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${activeOx.name} · ${activeOx.subtitle}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                                    Text(activeOx.oxidationRange, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = Color(activeOx.colorHex))
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    activeOx.processChain.forEachIndexed { idx, step ->
                                        val isPivot = idx == activeOx.pivotIndex
                                        Surface(
                                            color = if (isPivot) Color(activeOx.colorHex) else TeaGoColors.SurfaceCard,
                                            shape = RoundedCornerShape(6.dp),
                                            border = if (!isPivot) BorderStroke(1.dp, TeaGoColors.Border) else null,
                                        ) {
                                            Text(
                                                text = if (idx < activeOx.processChain.lastIndex) "$step →" else step,
                                                fontSize = 10.sp,
                                                fontWeight = if (isPivot) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isPivot) Color.White else TeaGoColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(activeOx.keyInsight, fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                Text("生化：${activeOx.chemistryNote}", fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 15.sp)
                                Text("代表：${activeOx.examples} ｜ 存茶：${activeOx.shelfLife}", fontSize = 10.sp, color = TeaGoColors.TextMuted, lineHeight = 15.sp)
                            }
                        }
                    } else {
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("茶多酚 ÷ 游离氨基酸", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
                                    Text(
                                        text = String.format("%.1f · %s", ratioValue, activeBand.title),
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 11.sp,
                                        color = TeaGoColors.Primary,
                                    )
                                }
                                Slider(
                                    value = ratioValue,
                                    onValueChange = { ratioValue = it },
                                    valueRange = 3f..26f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = TeaGoColors.Primary,
                                        activeTrackColor = TeaGoColors.PrimaryContainer,
                                        inactiveTrackColor = TeaGoColors.SurfaceContainer,
                                    ),
                                )
                                Text("口感倾向：${activeBand.tasteProfile}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                Text("适制茶类：${activeBand.suitedTeas}（如 ${activeBand.examples}）", fontSize = 10.sp, color = TeaGoColors.Primary, lineHeight = 15.sp)
                                Text("机理：${activeBand.whyScience}", fontSize = 10.sp, color = TeaGoColors.TextSecondary, lineHeight = 15.sp)
                            }
                        }
                    }
                    Text(
                        text = TeaCultureCatalog.ATTRIBUTION_NOTE,
                        fontSize = 10.sp,
                        color = TeaGoColors.TextMuted,
                    )
                }
            }
        }
    }
}

/** Tab 2「茶学祛魅」：16 条茶圈流行说法核查与判定。 */
@Composable
fun CodexMythsTabContent() {
    var query by remember { mutableStateOf("") }
    var selectedVerdict by remember { mutableStateOf<TeaMythVerdict?>(null) }
    var expandedMythId by remember { mutableStateOf<String?>(null) }

    val q = query.trim().lowercase()
    val filtered = remember(query, selectedVerdict) {
        TeaCultureCatalog.myths.filter { item ->
            val matchV = selectedVerdict == null || item.verdict == selectedVerdict
            val matchQ = q.isEmpty() ||
                item.claim.lowercase().contains(q) ||
                item.summary.lowercase().contains(q) ||
                item.reasoning.lowercase().contains(q) ||
                item.topic.lowercase().contains(q)
            matchV && matchQ
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("搜流行说法（如：隔夜茶、洗茶、明前、紫砂、解酒）", fontSize = 12.sp) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CodexFilterChip("全部 (${TeaCultureCatalog.myths.size})", selectedVerdict == null) { selectedVerdict = null }
            TeaMythVerdict.entries.forEach { verdict ->
                val count = TeaCultureCatalog.myths.count { it.verdict == verdict }
                CodexFilterChip("${verdict.label} ($count)", selectedVerdict == verdict) {
                    selectedVerdict = if (selectedVerdict == verdict) null else verdict
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(filtered, key = { it.id }) { item ->
                val expanded = expandedMythId == item.id
                val badgeBg = Color(item.verdict.tintHex)
                val badgeFg = Color(item.verdict.accentHex)

                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, if (expanded) badgeFg.copy(alpha = 0.45f) else TeaGoColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedMythId = if (expanded) null else item.id },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(color = badgeBg, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = item.verdict.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = "#${item.index.toString().padStart(2, '0')} · ${item.topic}",
                                    style = TeaGoTypographyTokens.MonoTabular.copy(fontWeight = FontWeight.Normal),
                                    fontSize = 10.sp,
                                    color = TeaGoColors.TextMuted,
                                )
                            }
                            Text(
                                text = if (expanded) "收起" else "核查",
                                fontSize = 10.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }

                        Text(
                            text = item.claim,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = item.summary,
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 17.sp,
                        )

                        AnimatedVisibility(visible = expanded) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = "科学依据：${item.reasoning}",
                                    fontSize = 12.sp,
                                    color = TeaGoColors.TextPrimary,
                                    lineHeight = 18.sp,
                                )
                                Surface(
                                    color = TeaGoColors.PrimaryTint,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("更准确的说法", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                                        Text(item.betterWay, fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "myths_attribution_footer") {
                Text(
                    text = TeaCultureCatalog.ATTRIBUTION_NOTE,
                    fontSize = 10.sp,
                    color = TeaGoColors.TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}
