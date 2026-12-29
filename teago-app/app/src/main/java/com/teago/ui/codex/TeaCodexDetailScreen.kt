package com.teago.ui.codex

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.data.repository.TeaRepository
import com.teago.domain.GbStandardsCatalog
import com.teago.ui.components.LightboxPhotoItem
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaImageLightboxDialog
import com.teago.ui.components.TeaQuadPhotoCollage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 《中国茶图鉴》名茶详情页：
 * 展示原书配图（支持放大）、三联冲泡指南、六维感官标准、识泡品分段及「我茶柜里的同款茶」反向超链。
 */
@Composable
fun TeaCodexDetailScreen(
    entryId: String,
    codexRepository: TeaCodexRepository,
    teaRepository: TeaRepository,
    prefColors: TeaPreferenceColors,
    onBack: () -> Unit,
    onOpenTeaDetail: (String) -> Unit,
    onCreateTeaFromCodex: (String) -> Unit,
) {
    val entry = remember(entryId) { codexRepository.findById(entryId) }
    val allTeas by teaRepository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val allCodex = codexRepository.allTeas

    if (entry == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TeaGoColors.Background),
            contentAlignment = Alignment.Center,
        ) {
            Text("未找到该茶谱词条", color = TeaGoColors.TextMuted, fontSize = 13.sp)
        }
        return
    }

    val matchingCabinetTeas = remember(allTeas, entry.id) {
        allTeas.filter { tea ->
            if (tea.codexEntryId.isNotBlank()) {
                tea.codexEntryId == entry.id
            } else {
                TeaCodexMatcher.matchBest(tea.name, tea.category, tea.origin, allCodex)?.entry?.id == entry.id
            }
        }
    }

    var showImageLightbox by remember { mutableStateOf(false) }
    var loreExpanded by remember { mutableStateOf(false) }
    var gbStdExpanded by remember { mutableStateOf(false) }
    val matchedStandard = remember(entry.id) {
        GbStandardsCatalog.findMatchingProductStandard("", entry.name, entry.name)
    }

    Scaffold(
        containerColor = TeaGoColors.Background,
        bottomBar = {
            Surface(color = TeaGoColors.SurfaceCard, border = BorderStroke(1.dp, TeaGoColors.Border)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Button(
                        onClick = { onCreateTeaFromCodex(entry.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                    ) {
                        Icon(TeaGoIcons.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("记一款「${entry.name}」入茶柜", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
        ) {
            // 顶部配图与返回钮
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(TeaGoColors.SurfaceContainer),
            ) {
                if (entry.imageAsset.isNotBlank()) {
                    AsyncImage(
                        model = "file:///android_asset/${entry.imageAsset}",
                        contentDescription = entry.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { showImageLightbox = true },
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.EcoLeaf, contentDescription = null, tint = TeaGoColors.PrimaryContainer.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
                    }
                }

                Surface(
                    color = TeaGoColors.SurfaceCard.copy(alpha = 0.88f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(14.dp)
                        .size(34.dp)
                        .clickable(onClick = onBack),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.ArrowBack, contentDescription = "返回", tint = TeaGoColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 基础简介卡
                CodexCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(entry.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = entry.subCategory,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (entry.origin.isNotBlank()) {
                        Text("产地：${entry.origin}", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                    }
                    if (entry.intro.isNotBlank()) {
                        Text(entry.intro, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 18.sp)
                    }
                }

                // 冲泡参数卡
                CodexCard {
                    Text("冲泡参数指南", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CodexSpecTile("推荐器皿", entry.brew.vesselHint.label, Modifier.weight(0.9f))
                        CodexSpecTile("投茶量", entry.brew.dosage.ifBlank { "适量" }, Modifier.weight(1.1f))
                        CodexSpecTile("水温", entry.brew.tempText.ifBlank { "100℃" }, Modifier.weight(0.8f))
                    }
                    if (entry.brew.firstSteepText.isNotBlank()) {
                        Text("首泡出汤：${entry.brew.firstSteepText}", fontSize = 11.sp, color = TeaGoColors.PrimaryContainer)
                    }
                }

                // 六维标准感官特征
                if (entry.sensory.hasAny) {
                    CodexCard {
                        Text("六维标准感官特征", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        CodexSensoryRow("外形", entry.sensory.shape)
                        CodexSensoryRow("色泽", entry.sensory.color)
                        CodexSensoryRow("汤色", entry.sensory.liquorColor)
                        CodexSensoryRow("香气", entry.sensory.aroma)
                        CodexSensoryRow("滋味", entry.sensory.taste)
                        CodexSensoryRow("叶底", entry.sensory.infusedLeaf)
                    }
                }

                // 对应国家标准参考
                if (matchedStandard != null) {
                    CodexCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { gbStdExpanded = !gbStdExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "对应国家标准 · ${matchedStandard.code}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(if (gbStdExpanded) "收起" else "展开", fontSize = 11.sp, color = TeaGoColors.Primary)
                        }
                        Text(matchedStandard.scopeAndTypes, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                        AnimatedVisibility(visible = gbStdExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("• 优等感官：${matchedStandard.topGradeSensory}", fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp)
                                Text("• 理化指标：${matchedStandard.keyMetrics}", fontSize = 11.sp, color = TeaGoColors.PrimaryContainer, lineHeight = 16.sp)
                            }
                        }
                    }
                }

                // 识 · 泡 · 品
                if (entry.guide.identify.isNotBlank() || entry.guide.brew.isNotBlank() || entry.guide.taste.isNotBlank()) {
                    CodexCard {
                        Text("识茶 · 泡茶 · 品茶", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        CodexGuideRow("识", entry.guide.identify)
                        CodexGuideRow("泡", entry.guide.brew)
                        CodexGuideRow("品", entry.guide.taste)
                    }
                }

                // 历史典故
                if (entry.loreTitle.isNotBlank() && entry.loreText.isNotBlank()) {
                    CodexCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { loreExpanded = !loreExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("茶史轶闻 · ${entry.loreTitle}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary, modifier = Modifier.weight(1f))
                            Text(if (loreExpanded) "收起" else "展开", fontSize = 11.sp, color = TeaGoColors.Primary)
                        }
                        AnimatedVisibility(visible = loreExpanded) {
                            Text(entry.loreText, fontSize = 12.sp, color = TeaGoColors.TextSecondary, lineHeight = 18.sp)
                        }
                    }
                }

                // 反向联动：茶柜同款
                CodexCard {
                    Text("我茶柜里的同款茶 (${matchingCabinetTeas.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    if (matchingCabinetTeas.isEmpty()) {
                        Text("茶柜里还没有收录这款茶，点下方按钮即可新建档案并关联本词条。", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                    } else {
                        matchingCabinetTeas.forEach { tea ->
                            Surface(
                                color = TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTeaDetail(tea.teaId) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TeaQuadPhotoCollage(
                                        packagingRef = tea.packagingPhotoRefs.firstOrNull(),
                                        dryRef = tea.coverDryRef,
                                        liquorRef = tea.coverLiquorRef,
                                        leafRef = tea.coverLeafRef,
                                        contentDescription = tea.name,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tea.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                                        Text(
                                            text = "${tea.latestGbScore?.let { "国标 ${String.format("%.1f", it)}" } ?: "待评"} · ${prefColors.labelFor(tea.repurchaseIntent)}",
                                            style = TeaGoTypographyTokens.MonoTabular,
                                            fontSize = 10.sp,
                                            color = TeaGoColors.TextSecondary,
                                        )
                                    }
                                    Text("查看 →", fontSize = 11.sp, color = TeaGoColors.Primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImageLightbox && entry.imageRef != null) {
        TeaImageLightboxDialog(
            photos = listOf(LightboxPhotoItem(entry.imageRef!!, entry.name)),
            initialIndex = 0,
            onDismiss = { showImageLightbox = false },
        )
    }
}

@Composable
private fun CodexCard(content: @Composable () -> Unit) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}

@Composable
private fun CodexSpecTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, fontSize = 10.sp, color = TeaGoColors.TextMuted)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
        }
    }
}

@Composable
private fun CodexSensoryRow(label: String, text: String) {
    if (text.isBlank()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text("〔$label〕", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary, modifier = Modifier.width(48.dp))
        Text(text, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 16.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CodexGuideRow(tag: String, text: String) {
    if (text.isBlank()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Surface(color = TeaGoColors.PrimaryContainer, shape = RoundedCornerShape(4.dp)) {
            Text(tag, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        Text(text, fontSize = 12.sp, color = TeaGoColors.TextPrimary, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}
