package com.teago.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.FlavorFamily
import com.teago.domain.TeaDictionaries
import com.teago.ui.theme.LocalTeaGoPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 统一风味标签芯片（按所属 8 大风味家族自动着色，支持单击、双击追加短评与可选移除图标）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FlavorTagChip(
    tag: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalTeaGoPalette.current.isDark
    val family = TeaDictionaries.familyForTag(tag)
    val accent = family?.let { Color(it.accentArgb) } ?: TeaGoColors.PrimaryContainer
    val tint = if (family == null) {
        TeaGoColors.PrimaryTint
    } else if (isDark) {
        lerp(TeaGoColors.SurfaceCard, accent, 0.24f)
    } else {
        Color(family.tintArgb)
    }
    val fgSelected = if (family == null) {
        TeaGoColors.Primary
    } else if (isDark) {
        lerp(accent, Color.White, 0.44f)
    } else {
        Color(family.textArgb)
    }

    Surface(
        color = if (selected) tint else TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent.copy(alpha = 0.55f) else TeaGoColors.Border,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = onDoubleClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(
                start = 9.dp,
                end = if (onRemove != null) 6.dp else 10.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 1f else 0.7f)),
            )
            Text(
                text = tag,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) fgSelected else TeaGoColors.TextSecondary,
            )
            if (onRemove != null) {
                Icon(
                    imageVector = TeaGoIcons.Close,
                    contentDescription = "移除 $tag",
                    tint = fgSelected.copy(alpha = 0.75f),
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove),
                )
            }
        }
    }
}

/**
 * 交互式 8 扇区「宣纸风味轮」Canvas 组件：
 * 点击任意扇区立即切换到对应风味家族，中心显示当前家族名称与已选数量。
 */
@Composable
fun InteractiveFlavorWheelCanvas(
    selectedFamily: FlavorFamily,
    selectedCountsByFamily: Map<FlavorFamily, Int>,
    onSelectFamily: (FlavorFamily) -> Unit,
    modifier: Modifier = Modifier,
) {
    val families = FlavorFamily.entries
    val textMeasurer = rememberTextMeasurer()
    val isDark = LocalTeaGoPalette.current.isDark
    val wheelCenterBg = TeaGoColors.Background
    val subTextColor = TeaGoColors.TextSecondary
    val surfaceCard = TeaGoColors.SurfaceCard

    Canvas(
        modifier = modifier
            .size(214.dp)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = pos.x - cx
                    val dy = pos.y - cy
                    val dist = hypot(dx, dy)
                    val minDim = minOf(size.width, size.height).toFloat()
                    val innerR = minDim * 0.19f
                    val outerR = minDim * 0.49f
                    if (dist < innerR || dist > outerR) return@detectTapGestures
                    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                    if (deg < 0) deg += 360.0
                    val sectorIdx = ((deg / 45.0).toInt()).coerceIn(0, families.lastIndex)
                    onSelectFamily(families[sectorIdx])
                }
            },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = size.minDimension * 0.43f
        val selectedRadius = size.minDimension * 0.47f
        val innerRadius = size.minDimension * 0.19f
        val sweep = 45f

        families.forEachIndexed { idx, family ->
            val startAngle = -90f + idx * sweep
            val isSelected = family == selectedFamily
            val r = if (isSelected) selectedRadius else baseRadius
            val topLeft = Offset(cx - r, cy - r)
            val arcSize = Size(r * 2f, r * 2f)

            val sectorFill = if (isDark) {
                val baseFill = lerp(surfaceCard, Color(family.accentArgb), 0.22f)
                if (isSelected) lerp(surfaceCard, Color(family.accentArgb), 0.38f) else baseFill
            } else {
                if (isSelected) Color(family.accentArgb).copy(alpha = 0.28f) else Color(family.tintArgb)
            }
            val sectorTextColor = if (isDark) {
                lerp(Color(family.accentArgb), Color.White, 0.48f)
            } else {
                Color(family.textArgb)
            }

            drawArc(
                color = sectorFill,
                startAngle = startAngle,
                sweepAngle = sweep - 1.5f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            drawArc(
                color = if (isSelected) Color(family.accentArgb) else Color(family.accentArgb).copy(alpha = 0.32f),
                startAngle = startAngle,
                sweepAngle = sweep - 1.5f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.dp.toPx()),
            )

            // 扇区中文标签与已选小角标
            val midRad = ((startAngle + sweep / 2f) * PI / 180.0)
            val labelR = r * 0.67f
            val lx = cx + (cos(midRad) * labelR).toFloat()
            val ly = cy + (sin(midRad) * labelR).toFloat()
            val count = selectedCountsByFamily[family] ?: 0
            val labelText = if (count > 0) "${family.shortTitle}·$count" else family.shortTitle
            val layout = textMeasurer.measure(
                text = labelText,
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Medium,
                    color = sectorTextColor,
                ),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f),
            )
        }

        // 中心圆盘
        drawCircle(
            color = wheelCenterBg,
            radius = innerRadius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = Color(selectedFamily.accentArgb).copy(alpha = 0.65f),
            radius = innerRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        val centerTitleColor = if (isDark) {
            lerp(Color(selectedFamily.accentArgb), Color.White, 0.48f)
        } else {
            Color(selectedFamily.textArgb)
        }
        val centerTitle = textMeasurer.measure(
            text = selectedFamily.shortTitle,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = centerTitleColor,
            ),
        )
        val totalSelected = selectedCountsByFamily.values.sum()
        val subLayout = textMeasurer.measure(
            text = "已选 $totalSelected",
            style = TeaGoTypographyTokens.MonoTabular.copy(
                fontSize = 10.sp,
                color = subTextColor,
            ),
        )
        drawText(
            textLayoutResult = centerTitle,
            topLeft = Offset(cx - centerTitle.size.width / 2f, cy - centerTitle.size.height + 2.dp.toPx()),
        )
        drawText(
            textLayoutResult = subLayout,
            topLeft = Offset(cx - subLayout.size.width / 2f, cy + 4.dp.toPx()),
        )
    }
}

/**
 * 评茶页全功能「风味轮图谱 + 实时搜词 + 持久化自定义风味池」抽屉。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlavorWheelExplorerSheet(
    selectedTags: List<String>,
    customPool: List<String>,
    onToggleTag: (String) -> Unit,
    onDoubleTapTag: (String) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onRemoveCustomFromPool: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFamily by remember { mutableStateOf(FlavorFamily.FLORAL) }
    var searchQuery by remember { mutableStateOf("") }

    val countsByFamily = remember(selectedTags) {
        FlavorFamily.entries.associateWith { fam ->
            selectedTags.count { TeaDictionaries.familyForTag(it) == fam }
        }
    }

    val allSearchable = remember(customPool) {
        (TeaDictionaries.allFlavorTags + customPool).distinct()
    }
    val trimmedQuery = searchQuery.trim()
    val searchResults = remember(trimmedQuery, allSearchable) {
        if (trimmedQuery.isEmpty()) emptyList()
        else allSearchable.filter { it.contains(trimmedQuery, ignoreCase = true) }
    }
    val tagScrollState = rememberScrollState()
    LaunchedEffect(selectedFamily, trimmedQuery) {
        tagScrollState.scrollTo(0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TeaGoColors.SurfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("茶叶风味轮图谱", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "已选 ${selectedTags.size}",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("完成", color = TeaGoColors.Primary, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("搜风味词（如：兰花、冰糖、堆味）或直接新增", fontSize = 12.sp) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(TeaGoIcons.Close, contentDescription = "清空", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(TeaGoRadii.Control),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TeaGoColors.SurfaceLow,
                    unfocusedContainerColor = TeaGoColors.SurfaceLow,
                    focusedBorderColor = TeaGoColors.PrimaryContainer,
                    unfocusedBorderColor = TeaGoColors.Border,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            if (trimmedQuery.isNotEmpty()) {
                Text(
                    text = "搜索结果 (${searchResults.size}) · 单击选中 · 双击写入短评",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(tagScrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        searchResults.forEach { tag ->
                            FlavorTagChip(
                                tag = tag,
                                selected = tag in selectedTags,
                                onClick = { onToggleTag(tag) },
                                onDoubleClick = { onDoubleTapTag(tag) },
                            )
                        }
                        if (trimmedQuery !in allSearchable) {
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable {
                                    onAddCustomTag(trimmedQuery)
                                    searchQuery = ""
                                },
                            ) {
                                Text(
                                    text = "+ 新增并选中「$trimmedQuery」",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.Primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    InteractiveFlavorWheelCanvas(
                        selectedFamily = selectedFamily,
                        selectedCountsByFamily = countsByFamily,
                        onSelectFamily = { selectedFamily = it },
                    )
                }

                val activeGroup = TeaDictionaries.flavorGroups.first { it.family == selectedFamily }
                val activeTitleColor = if (LocalTeaGoPalette.current.isDark) {
                    lerp(Color(selectedFamily.accentArgb), Color.White, 0.48f)
                } else {
                    Color(selectedFamily.textArgb)
                }
                Text(
                    text = "${activeGroup.title}（${activeGroup.tags.size} 词 · 单击选中，双击写入短评）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeTitleColor,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(tagScrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        activeGroup.tags.forEach { tag ->
                            FlavorTagChip(
                                tag = tag,
                                selected = tag in selectedTags,
                                onClick = { onToggleTag(tag) },
                                onDoubleClick = { onDoubleTapTag(tag) },
                            )
                        }
                    }

                    if (customPool.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("我的自定义风味（点 × 从常用池移除）", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            customPool.forEach { tag ->
                                FlavorTagChip(
                                    tag = tag,
                                    selected = tag in selectedTags,
                                    onClick = { onToggleTag(tag) },
                                    onDoubleClick = { onDoubleTapTag(tag) },
                                    onRemove = { onRemoveCustomFromPool(tag) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
