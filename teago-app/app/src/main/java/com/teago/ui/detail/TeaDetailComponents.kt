package com.teago.ui.detail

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.domain.TastingEvalMode
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 茶品详情顶部四态轮播：
 * 顺序为 包装 / 干茶 / 汤色 / 茶底；
 * 空槽位支持直接在中央点选「拍一张 / 选相册」，有图点击打开大图并支持独立替换/删除。
 */
@Composable
fun TeaDetailHeroCarousel(
    mediaRef: String?,
    teaName: String,
    heroTab: Int,
    packagingCount: Int,
    packagingIndex: Int,
    onSelectTab: (Int) -> Unit,
    onSelectPackagingIndex: (Int) -> Unit,
    onImageClick: () -> Unit,
    onCaptureCurrentSlot: () -> Unit,
    onPickCurrentSlotGallery: () -> Unit,
    onAddPackagingBack: () -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(226.dp)
            .background(TeaGoColors.SurfaceContainer),
    ) {
        TeaMediaImage(
            mediaRef = mediaRef,
            contentDescription = teaName,
            cornerRadius = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = mediaRef != null, onClick = onImageClick),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FloatingCircleButton(icon = TeaGoIcons.ArrowBack, description = "返回", onClick = onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingCircleButton(icon = TeaGoIcons.Delete, description = "删除", onClick = onDelete)
                FloatingCircleButton(icon = TeaGoIcons.Edit, description = "编辑", onClick = onEdit)
            }
        }

        if (mediaRef == null) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroOverlayPill(
                    icon = TeaGoIcons.CameraAdd,
                    label = "拍一张",
                    onClick = onCaptureCurrentSlot,
                )
                HeroOverlayPill(
                    icon = TeaGoIcons.Gallery,
                    label = "选相册",
                    onClick = onPickCurrentSlotGallery,
                )
            }
        }

        Surface(
            color = Color.Black.copy(alpha = 0.48f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 12.dp),
        ) {
            Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("包装", "干茶", "汤色", "茶底").forEachIndexed { idx, label ->
                    val selected = heroTab == idx
                    Surface(
                        color = if (selected) TeaGoColors.SurfaceCard else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onSelectTab(idx) },
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) TeaGoColors.TextPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        if (heroTab == 0 && packagingCount >= 1) {
            Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 12.dp),
            ) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (packagingCount == 1) {
                        Surface(
                            color = TeaGoColors.SurfaceCard.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable(onClick = onAddPackagingBack),
                        ) {
                            Text(
                                text = "+ 背面",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        listOf("正面", "背面").forEachIndexed { idx, label ->
                            val selected = packagingIndex == idx
                            Surface(
                                color = if (selected) TeaGoColors.SurfaceCard else Color.Transparent,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { onSelectPackagingIndex(idx) },
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) TeaGoColors.TextPrimary else Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroOverlayPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

/** 详情页可折叠「包装详细标签」展示卡（默认折叠，仅渲染非空项）。 */
@Composable
fun PackagingDetailInfoCard(tea: TeaItem) {
    val rows = remember(tea) {
        buildList {
            if (tea.ingredients.isNotBlank()) add("配料" to tea.ingredients)
            if (tea.rawMaterialDate.isNotBlank()) add("原料日期" to tea.rawMaterialDate)
            if (tea.productionDate.isNotBlank()) add("生产日期" to tea.productionDate)
            if (tea.productionLicense.isNotBlank()) add("生产许可证" to tea.productionLicense)
            if (tea.manufacturer.isNotBlank()) add("生产厂名" to tea.manufacturer)
            if (tea.manufacturerAddress.isNotBlank()) add("生产地址" to tea.manufacturerAddress)
            if (tea.shelfLife.isNotBlank()) add("保质期" to tea.shelfLife)
            if (tea.storageCondition.isNotBlank()) add("贮存条件" to tea.storageCondition)
        }
    }
    if (rows.isEmpty()) return
    var expanded by remember(tea.teaId) { mutableStateOf(false) }

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("包装详细标签", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Surface(color = TeaGoColors.SurfaceContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "${rows.size} 项",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = if (expanded) "收起" else "展开",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TeaGoColors.Primary,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    rows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                                modifier = Modifier.width(66.dp),
                            )
                            Text(
                                text = value,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextPrimary,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 详情页《中国茶图鉴》智能冲泡推荐与超链跳转卡（内置 AI 解析茶情、裸卡默认上桌开泡与 AI 问茶入口）。 */
@Composable
fun SmartBrewCodexCard(
    teaCategory: TeaCategory,
    showCategoryFallbackBrew: Boolean,
    boundEntry: CodexTeaEntry?,
    suggestedEntry: CodexTeaEntry?,
    hasAiCard: Boolean,
    isGeneratingAiCard: Boolean,
    aiMessageCount: Int,
    onOpenCodex: (String) -> Unit,
    onBindSuggestion: (CodexTeaEntry) -> Unit,
    onPickCodex: () -> Unit,
    onBrewWithPreset: () -> Unit,
    onBrewWithCategoryDefault: () -> Unit,
    onGenerateAiCard: () -> Unit,
    onOpenAiChat: () -> Unit,
) {
    val activeEntry = boundEntry ?: suggestedEntry
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, if (boundEntry != null) TeaGoColors.PrimaryContainer.copy(alpha = 0.3f) else TeaGoColors.Border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (activeEntry == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPickCodex),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(TeaGoIcons.Codex, contentDescription = null, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(15.dp))
                        Text("关联《中国茶图鉴》获取冲泡推荐", fontSize = 12.sp, color = TeaGoColors.TextPrimary, fontWeight = FontWeight.Medium)
                    }
                    Text("选择 →", fontSize = 11.sp, color = TeaGoColors.Primary, fontWeight = FontWeight.SemiBold)
                }
                if (showCategoryFallbackBrew) {
                    val recipe = remember(teaCategory) { TeaBeginnerCatalog.recipeFor(teaCategory) }
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${teaCategory.label}参考：${recipe.waterTempC} · 首泡 ${recipe.firstSteepSec}s",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TeaGoColors.TextPrimary,
                                )
                                Text(
                                    text = recipe.oneLineKey,
                                    fontSize = 10.sp,
                                    color = TeaGoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = TeaGoColors.PrimaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable(onClick = onBrewWithCategoryDefault),
                            ) {
                                Text(
                                    text = "按${teaCategory.shortLabel}默认开泡",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable { onOpenCodex(activeEntry.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(TeaGoIcons.Codex, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (boundEntry != null) "图鉴 · ${activeEntry.name} →" else "智能匹配 · ${activeEntry.name} →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (boundEntry == null && suggestedEntry != null) {
                            Text(
                                text = "确认绑定",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.PrimaryContainer,
                                modifier = Modifier.clickable { onBindSuggestion(suggestedEntry) },
                            )
                        }
                        Text(
                            text = "换绑",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextMuted,
                            modifier = Modifier.clickable(onClick = onPickCodex),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BrewSpecChip("投茶", activeEntry.brew.dosage.ifBlank { activeEntry.brew.vesselHint.label }, Modifier.weight(1f))
                    BrewSpecChip("水温", activeEntry.brew.tempText.ifBlank { "100℃" }, Modifier.weight(0.75f))
                    BrewSpecChip("首泡", activeEntry.brew.firstSteepText.ifBlank { "即冲即出" }, Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeEntry.guide.brew.ifBlank { "按图鉴推荐参数上茶桌多泡计时" },
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = TeaGoColors.PrimaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onBrewWithPreset),
                    ) {
                        Text(
                            text = "按此开泡",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (activeEntry == null) "图鉴未收录？试试大模型" else "匹配不准或想了解更多？",
                    fontSize = 10.sp,
                    color = TeaGoColors.TextMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!hasAiCard) {
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable(enabled = !isGeneratingAiCard, onClick = onGenerateAiCard),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(TeaGoIcons.Sparkles, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(11.dp))
                                Text(
                                    text = if (isGeneratingAiCard) "解析中…" else "AI 解析茶情",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.Primary,
                                )
                            }
                        }
                    }
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.clickable(onClick = onOpenAiChat),
                    ) {
                        Text(
                            text = if (aiMessageCount > 0) "AI 问茶 ($aiMessageCount)" else "AI 问茶",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BrewSpecChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(label, fontSize = 10.sp, color = TeaGoColors.TextMuted)
            Text(
                text = value,
                style = TeaGoTypographyTokens.MonoTabular,
                fontSize = 11.sp,
                color = TeaGoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FloatingCircleButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard.copy(alpha = 0.86f),
        shape = CircleShape,
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier
            .size(34.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = TeaGoColors.TextPrimary, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
fun CostCol(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = TeaGoColors.TextMuted,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TeaGoTypographyTokens.MonoTabular,
            fontSize = 11.sp,
            color = TeaGoColors.TextPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun formatJinPrice(pricePerJin: Double): String =
    if (pricePerJin >= 100.0) {
        "¥${Math.round(pricePerJin)}/斤"
    } else {
        "¥${String.format("%.1f", pricePerJin)}/斤"
    }

@Composable
fun FactorProgressRow(
    name: String,
    weightPct: Int,
    score: Int,
    reviewSummary: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (weightPct == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$name 0% · 不参与审评",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Text(
                    text = "—",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "$name $weightPct%",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextPrimary,
                    modifier = Modifier.width(62.dp),
                )
                LinearProgressIndicator(
                    progress = { (score / 100f).coerceIn(0f, 1f) },
                    color = TeaGoColors.PrimaryContainer,
                    trackColor = TeaGoColors.SurfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Text(
                    text = score.toString(),
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.PrimaryContainer,
                )
            }
            if (!reviewSummary.isNullOrBlank()) {
                Text(
                    text = reviewSummary,
                    fontSize = 10.sp,
                    color = TeaGoColors.TextSecondary,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(start = 70.dp),
                )
            }
        }
    }
}

@Composable
fun TastingTimelineItem(
    session: TastingSession,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val params = listOfNotNull(
        session.vessel.label,
        session.volumeMl?.let { "${it}ml" },
        session.leafGrams?.let { "${formatTrimNum(it)}g" },
        session.waterTempC?.let { "${it}℃" },
        session.waterType.takeIf { it.isNotBlank() },
        session.wakingState.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val isGb = session.evalMode == TastingEvalMode.GB_STANDARD
    val photos = listOfNotNull(session.dryPhotoRef, session.liquorPhotoRef, session.leafPhotoRef)

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, if (session.isBestBrew) TeaGoColors.Secondary.copy(alpha = 0.45f) else TeaGoColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = session.tastedAt.take(10),
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 11.sp,
                        color = TeaGoColors.TextPrimary,
                    )
                    if (session.isBestBrew) {
                        Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "★ 最佳泡法",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (isGb) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = if (isGb) "国标 ${String.format("%.1f", session.gbWeightedScore)}" else "日常轻记",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = if (isGb) TeaGoColors.PrimaryContainer else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    Text(
                        text = session.endurance.label,
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = TeaGoColors.TextMuted,
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(18.dp)) {
                        Icon(TeaGoIcons.Delete, contentDescription = "删除评测", tint = TeaGoColors.TextMuted, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Text(params, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextSecondary)
            val curveText = session.steepCurve.summaryText()
            if (curveText.isNotBlank()) {
                Text(curveText, fontSize = 10.sp, color = TeaGoColors.Primary, lineHeight = 14.sp)
            }
            if (session.notes.isNotBlank()) {
                Text(session.notes, fontSize = 11.sp, color = TeaGoColors.TextPrimary, lineHeight = 15.sp)
            }
            if (photos.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    photos.forEach { ref ->
                        TeaMediaImage(
                            mediaRef = ref,
                            contentDescription = "品饮留影",
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
        }
    }
}

fun formatTrimNum(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.1f", v)
