package com.teago.ui.beginner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.codex.BeginnerBrewPath
import com.teago.data.codex.BeginnerBrewStep
import com.teago.data.codex.BeginnerCategoryRecipe
import com.teago.domain.TeaCategory
import com.teago.ui.theme.LocalTeaGoPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoPalette
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 7 大茶类在泡茶流程动画剧场中的视觉档案（茶汤色泽渐变、干茶色、注水手法与盖缝散热提示）。
 */
data class TeaBrewVisualProfile(
    val liquorColorLight: Color,
    val liquorColorRich: Color,
    val leafColor: Color,
    val isHighPour: Boolean,
    val leaveLidAjar: Boolean,
    val pourTag: String,
)

/**
 * 根据茶类返回对应的泡茶流程视觉参数。
 */
fun brewVisualProfileFor(category: TeaCategory): TeaBrewVisualProfile = when (category) {
    TeaCategory.GREEN -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFDCECB3),
        liquorColorRich = Color(0xFF9FCA62),
        leafColor = Color(0xFF3E7A4B),
        isHighPour = false,
        leaveLidAjar = true,
        pourTag = "低斟沿壁 · 留缝不闷熟",
    )

    TeaCategory.WHITE -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFF5EAC0),
        liquorColorRich = Color(0xFFE2C16A),
        leafColor = Color(0xFF7B9076),
        isHighPour = false,
        leaveLidAjar = false,
        pourTag = "轻绕沿壁 · 嫩芽缓沉",
    )

    TeaCategory.YELLOW -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFF4E493),
        liquorColorRich = Color(0xFFDBB43A),
        leafColor = Color(0xFF6B8548),
        isHighPour = false,
        leaveLidAjar = true,
        pourTag = "轻缓沿壁 · 留缝散闷气",
    )

    TeaCategory.OOLONG -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFF1CA72),
        liquorColorRich = Color(0xFFD68623),
        leafColor = Color(0xFF4F5D3A),
        isHighPour = true,
        leaveLidAjar = false,
        pourTag = "高冲激荡 · 逼出高香",
    )

    TeaCategory.BLACK -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFDF7C46),
        liquorColorRich = Color(0xFFB53E18),
        leafColor = Color(0xFF563427),
        isHighPour = false,
        leaveLidAjar = false,
        pourTag = "细水旋注 · 醇甜不酸涩",
    )

    TeaCategory.DARK -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFC86F3B),
        liquorColorRich = Color(0xFF7E2C15),
        leafColor = Color(0xFF422D25),
        isHighPour = true,
        leaveLidAjar = false,
        pourTag = "沸水高冲 · 吃透陈韵",
    )

    TeaCategory.PUERH -> TeaBrewVisualProfile(
        liquorColorLight = Color(0xFFD16937),
        liquorColorRich = Color(0xFF8F2616),
        leafColor = Color(0xFF4B3227),
        isHighPour = true,
        leaveLidAjar = false,
        pourTag = "沸水稳注 · 醒茶出醇厚",
    )
}

internal val BREW_FLOW_STAGE_HEIGHT = 222.dp

/**
 * Tab 1「懂流程」顶部固定「交互式泡茶流程动画剧场」：
 * - 纯 Compose Canvas 矢量分镜，随泡法路径（懒人泡 3 步 / 功夫泡 6 步）与 7 大茶类实时变色、变手法；
 * - 支持自动连播、单步循环、暂停/播放与上下步及圆点直跳联动。
 */
@Composable
fun TeaBrewFlowAnimationStage(
    path: BeginnerBrewPath,
    category: TeaCategory,
    recipe: BeginnerCategoryRecipe,
    steps: List<BeginnerBrewStep>,
    activeStepIndex: Int,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeIndex = activeStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)
    val visual = remember(category) { brewVisualProfileFor(category) }

    var isPlaying by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(true) }
    var progress by remember(safeIndex, path, category) { mutableFloatStateOf(0f) }

    val stepDurationMs = remember(path, safeIndex, recipe.needRinse) {
        if (path == BeginnerBrewPath.GONGFU && safeIndex == 2 && !recipe.needRinse) {
            2600f
        } else {
            3800f
        }
    }

    LaunchedEffect(isPlaying, autoAdvance, safeIndex, path, category, steps.size) {
        if (!isPlaying || steps.isEmpty()) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val deltaMs = ((frameNanos - lastNanos) / 1_000_000f).coerceIn(0f, 64f)
                    lastNanos = frameNanos
                    val next = progress + deltaMs / stepDurationMs
                    if (next >= 1f) {
                        if (autoAdvance && steps.size > 1) {
                            progress = 0f
                            onSelectStep((safeIndex + 1) % steps.size)
                        } else {
                            progress = next - 1f
                        }
                    } else {
                        progress = next
                    }
                }
            }
        }
    }

    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val badgeStyle = remember(palette.primary) {
        TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.primary)
    }
    val noteStyle = remember(palette.textSecondary) {
        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
    }
    val timerStyle = remember(palette.primary) {
        TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.primary)
    }

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .height(BREW_FLOW_STAGE_HEIGHT),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. 剧场顶栏：步骤标题与播放控制
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TeaGoColors.SurfaceCard)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (currentStep != null) {
                        "第 ${safeIndex + 1}/${steps.size} 步 · ${currentStep.title}"
                    } else {
                        "泡茶流程演示"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeaGoColors.Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StageMiniChip(
                        label = if (autoAdvance) "连播" else "单步",
                        active = autoAdvance,
                        onClick = { autoAdvance = !autoAdvance },
                    )
                    StageMiniChip(
                        label = if (isPlaying) "暂停" else "播放",
                        active = isPlaying,
                        onClick = { isPlaying = !isPlaying },
                    )
                    StageMiniChip(
                        label = "‹",
                        active = false,
                        onClick = {
                            if (steps.isNotEmpty()) {
                                progress = 0f
                                onSelectStep((safeIndex - 1 + steps.size) % steps.size)
                            }
                        },
                    )
                    StageMiniChip(
                        label = "›",
                        active = false,
                        onClick = {
                            if (steps.isNotEmpty()) {
                                progress = 0f
                                onSelectStep((safeIndex + 1) % steps.size)
                            }
                        },
                    )
                }
            }

            // 2. 分镜矢量动画画布
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = progress.coerceIn(0f, 1f)
                    val leafCol = if (palette.isDark) {
                        lerp(visual.leafColor, Color(0xFFA7BF9F), 0.28f)
                    } else {
                        visual.leafColor
                    }

                    // 柔和茶席桌沿底线
                    val tableY = size.height * 0.84f
                    drawLine(
                        color = palette.border,
                        start = Offset(size.width * 0.06f, tableY),
                        end = Offset(size.width * 0.94f, tableY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )

                    when (path) {
                        BeginnerBrewPath.GONGFU -> drawGongfuScene(
                            stepIndex = safeIndex,
                            t = t,
                            tableY = tableY,
                            recipe = recipe,
                            visual = visual,
                            leafColor = leafCol,
                            palette = palette,
                            measurer = textMeasurer,
                            badgeStyle = badgeStyle,
                            noteStyle = noteStyle,
                            timerStyle = timerStyle,
                        )

                        BeginnerBrewPath.LAZY -> drawLazyScene(
                            stepIndex = safeIndex,
                            t = t,
                            tableY = tableY,
                            recipe = recipe,
                            visual = visual,
                            leafColor = leafCol,
                            palette = palette,
                            measurer = textMeasurer,
                            badgeStyle = badgeStyle,
                            noteStyle = noteStyle,
                        )
                    }
                }
            }

            // 3. 底部周期进度条 + 步骤指示圆点
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TeaGoColors.SurfaceCard)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(TeaGoColors.SurfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .background(TeaGoColors.PrimaryContainer),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = visual.pourTag,
                        fontSize = 9.5.sp,
                        color = TeaGoColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        steps.forEachIndexed { idx, _ ->
                            val active = idx == safeIndex
                            Surface(
                                color = if (active) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        progress = 0f
                                        onSelectStep(idx)
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (idx + 1).toString(),
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 9.sp,
                                        color = if (active) Color.White else TeaGoColors.TextSecondary,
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
private fun StageMiniChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (active) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

private fun DrawScope.drawGongfuScene(
    stepIndex: Int,
    t: Float,
    tableY: Float,
    recipe: BeginnerCategoryRecipe,
    visual: TeaBrewVisualProfile,
    leafColor: Color,
    palette: TeaGoPalette,
    measurer: TextMeasurer,
    badgeStyle: TextStyle,
    noteStyle: TextStyle,
    timerStyle: TextStyle,
) {
    val w = size.width
    val h = size.height
    when (stepIndex) {
        // 1. 温杯洁具：水壶分段烫洗 盖碗 -> 公道杯 -> 品茗杯
        0 -> {
            val gaiwanPos = Offset(w * 0.28f, tableY)
            val pitcherPos = Offset(w * 0.56f, tableY)
            val cupPos = Offset(w * 0.80f, tableY)

            val targetIdx = when {
                t < 0.34f -> 0
                t < 0.68f -> 1
                else -> 2
            }
            val subT = when (targetIdx) {
                0 -> t / 0.34f
                1 -> (t - 0.34f) / 0.34f
                else -> (t - 0.68f) / 0.32f
            }.coerceIn(0f, 1f)

            val targetPos = when (targetIdx) {
                0 -> gaiwanPos
                1 -> pitcherPos
                else -> cupPos
            }
            val kettleCenter = Offset(targetPos.x - 42.dp.toPx(), h * 0.25f)
            val tiltDeg = 28f + 10f * sin(subT * PI).toFloat()
            val spoutEnd = drawKettleSimple(kettleCenter, tiltDeg, palette)

            // 温热高光（已烫过的杯子泛起暖意）
            drawGaiwanSide(
                baseCenter = gaiwanPos,
                widthPx = 50.dp.toPx(),
                heightPx = 34.dp.toPx(),
                liquorLevel = if (targetIdx == 0) subT * 0.45f else 0f,
                liquorColor = palette.primaryTint,
                lidMode = 2, // 敞开方便烫杯
                palette = palette,
                warmGlow = targetIdx >= 0,
            )
            drawPitcherSide(
                baseCenter = pitcherPos,
                widthPx = 42.dp.toPx(),
                heightPx = 38.dp.toPx(),
                liquorLevel = if (targetIdx == 1) subT * 0.45f else 0f,
                liquorColor = palette.primaryTint,
                palette = palette,
                warmGlow = targetIdx >= 1,
            )
            drawTastingCupSide(
                baseCenter = cupPos,
                widthPx = 28.dp.toPx(),
                heightPx = 22.dp.toPx(),
                liquorLevel = if (targetIdx == 2) subT * 0.45f else 0f,
                liquorColor = palette.primaryTint,
                palette = palette,
                warmGlow = targetIdx >= 2,
            )

            // 烫杯细水流
            if (subT in 0.1f..0.85f) {
                val targetMouthY = when (targetIdx) {
                    0 -> gaiwanPos.y - 30.dp.toPx()
                    1 -> pitcherPos.y - 34.dp.toPx()
                    else -> cupPos.y - 18.dp.toPx()
                }
                drawWaterArc(
                    start = spoutEnd,
                    end = Offset(targetPos.x, targetMouthY),
                    color = palette.primaryContainer.copy(alpha = 0.65f),
                    strokePx = 2.dp.toPx(),
                    phase = t,
                )
            }

            // 温热蒸汽
            if (targetIdx >= 1 || subT > 0.5f) {
                drawSteamWaves(Offset(gaiwanPos.x, gaiwanPos.y - 38.dp.toPx()), phase = t, color = palette.outline.copy(alpha = 0.45f))
            }
            if (targetIdx >= 2 || (targetIdx == 1 && subT > 0.5f)) {
                drawSteamWaves(Offset(pitcherPos.x, pitcherPos.y - 40.dp.toPx()), phase = t + 0.3f, color = palette.outline.copy(alpha = 0.45f))
            }

            drawCanvasBadge(measurer, "热水依次烫洗三件套", Offset(w * 0.62f, 10.dp.toPx()), badgeStyle, palette)
        }

        // 2. 投茶闻干香：茶荷倾倒干茶入盖碗 + 碗口热烘香波纹
        1 -> {
            val gaiwanPos = Offset(w * 0.54f, tableY)
            val pourDone = (t / 0.52f).coerceIn(0f, 1f)
            val aromaT = ((t - 0.52f) / 0.48f).coerceIn(0f, 1f)

            // 左侧倾斜茶荷
            val scoopCenter = Offset(w * 0.25f, h * 0.30f)
            val scoopTilt = if (t < 0.52f) 18f + 20f * sin(pourDone * PI).toFloat() else 12f
            rotate(degrees = scoopTilt, pivot = scoopCenter) {
                val scoopPath = Path().apply {
                    moveTo(scoopCenter.x - 24.dp.toPx(), scoopCenter.y - 6.dp.toPx())
                    quadraticTo(scoopCenter.x, scoopCenter.y + 12.dp.toPx(), scoopCenter.x + 26.dp.toPx(), scoopCenter.y - 2.dp.toPx())
                    lineTo(scoopCenter.x + 20.dp.toPx(), scoopCenter.y + 10.dp.toPx())
                    quadraticTo(scoopCenter.x - 4.dp.toPx(), scoopCenter.y + 18.dp.toPx(), scoopCenter.x - 24.dp.toPx(), scoopCenter.y - 6.dp.toPx())
                    close()
                }
                drawPath(scoopPath, color = palette.primaryTint)
                drawPath(scoopPath, color = palette.primary, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
            }

            // 落叶粒子
            val settledCount = (pourDone * 7f).toInt().coerceIn(0, 7)
            drawGaiwanSide(
                baseCenter = gaiwanPos,
                widthPx = 62.dp.toPx(),
                heightPx = 42.dp.toPx(),
                liquorLevel = 0f,
                liquorColor = Color.Transparent,
                lidMode = if (aromaT > 0.25f) 0 else 2,
                palette = palette,
                leafCount = settledCount.coerceAtLeast(if (t > 0.5f) 7 else 1),
                leafColor = leafColor,
            )

            if (t < 0.55f) {
                for (i in 0 until 5) {
                    val p = ((pourDone * 1.4f) - i * 0.14f).coerceIn(0f, 1f)
                    if (p > 0f && p < 1f) {
                        val lx = scoopCenter.x + 20.dp.toPx() + (gaiwanPos.x - scoopCenter.x - 20.dp.toPx()) * p
                        val ly = scoopCenter.y + (gaiwanPos.y - 16.dp.toPx() - scoopCenter.y) * p * p
                        drawCircle(color = leafColor, radius = 2.6.dp.toPx(), center = Offset(lx, ly))
                    }
                }
            }

            if (aromaT > 0.1f) {
                drawSteamWaves(
                    origin = Offset(gaiwanPos.x, gaiwanPos.y - 52.dp.toPx()),
                    phase = t * 2f,
                    color = palette.secondaryAmber.copy(alpha = (0.75f * aromaT).coerceIn(0.2f, 0.8f)),
                )
                drawCanvasBadge(measurer, "轻晃闻干茶甜香", Offset(w * 0.62f, 14.dp.toPx()), badgeStyle, palette)
            } else {
                drawCanvasBadge(measurer, "投茶 ${recipe.gongfuDosage}", Offset(w * 0.58f, 14.dp.toPx()), badgeStyle, palette)
            }
        }

        // 3. 温润泡 / 免洗直泡
        2 -> {
            if (recipe.needRinse) {
                val gaiwanPos = Offset(w * 0.44f, tableY)
                val jianshuiPos = Offset(w * 0.78f, tableY)
                // 建水废水缸
                drawJianshuiSide(jianshuiPos, fillLevel = ((t - 0.55f) / 0.45f).coerceIn(0f, 0.55f), liquorColor = visual.liquorColorLight, palette = palette)

                if (t < 0.50f) {
                    val subT = (t / 0.50f).coerceIn(0f, 1f)
                    val spoutEnd = drawKettleSimple(Offset(w * 0.20f, h * 0.24f), 36f, palette)
                    drawGaiwanSide(
                        baseCenter = gaiwanPos,
                        widthPx = 58.dp.toPx(),
                        heightPx = 38.dp.toPx(),
                        liquorLevel = (subT * 1.1f).coerceIn(0f, 0.8f),
                        liquorColor = visual.liquorColorLight,
                        lidMode = 2,
                        palette = palette,
                        leafCount = 7,
                        leafColor = leafColor,
                    )
                    if (subT < 0.75f) {
                        drawWaterArc(spoutEnd, Offset(gaiwanPos.x, gaiwanPos.y - 32.dp.toPx()), palette.primaryContainer.copy(alpha = 0.7f), 2.4.dp.toPx(), t)
                    }
                    drawTimerRing(Offset(w * 0.78f, h * 0.26f), progress = subT, label = "5s 醒茶", palette = palette, measurer = measurer, style = timerStyle)
                } else {
                    val subT = ((t - 0.50f) / 0.50f).coerceIn(0f, 1f)
                    val tilt = 46f * sin(subT * PI).toFloat().coerceAtLeast(0.25f)
                    val spoutTip = Offset(gaiwanPos.x + 26.dp.toPx(), gaiwanPos.y - 26.dp.toPx())
                    rotate(degrees = tilt, pivot = Offset(gaiwanPos.x, gaiwanPos.y - 18.dp.toPx())) {
                        drawGaiwanSide(
                            baseCenter = gaiwanPos,
                            widthPx = 58.dp.toPx(),
                            heightPx = 38.dp.toPx(),
                            liquorLevel = (0.8f - subT * 0.75f).coerceAtLeast(0.05f),
                            liquorColor = visual.liquorColorLight,
                            lidMode = 1,
                            palette = palette,
                            leafCount = 7,
                            leafColor = leafColor,
                        )
                    }
                    if (subT in 0.12f..0.85f) {
                        drawWaterArc(spoutTip, Offset(jianshuiPos.x - 4.dp.toPx(), jianshuiPos.y - 26.dp.toPx()), visual.liquorColorLight, 2.6.dp.toPx(), t)
                    }
                    drawCanvasBadge(measurer, "5s 快洗倒进建水", Offset(w * 0.34f, 12.dp.toPx()), badgeStyle, palette)
                }
            } else {
                // 免洗茶印章动画
                val gaiwanPos = Offset(w * 0.38f, tableY)
                drawGaiwanSide(
                    baseCenter = gaiwanPos,
                    widthPx = 62.dp.toPx(),
                    heightPx = 42.dp.toPx(),
                    liquorLevel = 0f,
                    liquorColor = Color.Transparent,
                    lidMode = 2,
                    palette = palette,
                    leafCount = 7,
                    leafColor = leafColor,
                    warmGlow = true,
                )
                val pulse = 0.5f + 0.5f * sin(t * 2f * PI).toFloat()
                drawCircle(
                    color = palette.primaryContainer.copy(alpha = 0.14f + 0.12f * pulse),
                    radius = (34f + 6f * pulse).dp.toPx(),
                    center = Offset(gaiwanPos.x, gaiwanPos.y - 20.dp.toPx()),
                )
                // 右侧直泡印章卡
                val stampX = w * 0.58f
                val stampY = h * 0.28f
                drawRoundRect(
                    color = palette.primaryTint,
                    topLeft = Offset(stampX, stampY),
                    size = Size(124.dp.toPx(), 46.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.primary,
                    topLeft = Offset(stampX, stampY),
                    size = Size(124.dp.toPx(), 46.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                val m1 = measurer.measure("免洗茶 · 直接喝", style = badgeStyle)
                val m2 = measurer.measure("保留头道鲜甜氨基酸", style = noteStyle)
                drawText(m1, topLeft = Offset(stampX + 10.dp.toPx(), stampY + 8.dp.toPx()))
                drawText(m2, topLeft = Offset(stampX + 10.dp.toPx(), stampY + 24.dp.toPx()))
            }
        }

        // 4. 控温注水 + 浸润计时
        3 -> {
            val gaiwanPos = Offset(w * 0.52f, tableY)
            val pourPhase = (t / 0.48f).coerceIn(0f, 1f)
            val steepPhase = ((t - 0.48f) / 0.52f).coerceIn(0f, 1f)
            val liquorLevel = if (t < 0.48f) (pourPhase * 0.84f) else 0.84f
            val liquorCol = lerp(visual.liquorColorLight, visual.liquorColorRich, steepPhase)

            if (t < 0.50f) {
                val kettleX = if (visual.isHighPour) w * 0.22f else w * 0.27f
                val kettleY = if (visual.isHighPour) h * 0.16f else h * 0.30f
                val spoutEnd = drawKettleSimple(Offset(kettleX, kettleY), if (visual.isHighPour) 42f else 30f, palette)
                val targetX = if (visual.isHighPour) gaiwanPos.x else gaiwanPos.x - 18.dp.toPx()
                drawWaterArc(
                    start = spoutEnd,
                    end = Offset(targetX, gaiwanPos.y - 34.dp.toPx()),
                    color = palette.primaryContainer.copy(alpha = 0.72f),
                    strokePx = if (visual.isHighPour) 3.dp.toPx() else 2.dp.toPx(),
                    phase = t * 2f,
                )
            }

            val lidMode = when {
                t < 0.50f -> 2
                visual.leaveLidAjar -> 3
                else -> 0
            }
            drawGaiwanSide(
                baseCenter = gaiwanPos,
                widthPx = 64.dp.toPx(),
                heightPx = 44.dp.toPx(),
                liquorLevel = liquorLevel,
                liquorColor = liquorCol,
                lidMode = lidMode,
                palette = palette,
                leafCount = 7,
                leafColor = leafColor,
                agitatePhase = if (t < 0.48f && visual.isHighPour) t * 4f else 0f,
            )

            // 右侧读秒进度环
            val curSec = (steepPhase * recipe.firstSteepSec).roundToInt().coerceIn(0, recipe.firstSteepSec)
            drawTimerRing(
                center = Offset(w * 0.82f, h * 0.36f),
                progress = steepPhase,
                label = "${curSec}/${recipe.firstSteepSec}s",
                palette = palette,
                measurer = measurer,
                style = timerStyle,
            )

            val topLabel = if (t >= 0.50f && visual.leaveLidAjar) {
                "留缝散热防闷熟"
            } else {
                "${recipe.waterTempC} · ${if (visual.isHighPour) "高冲激荡" else "低斟沿壁"}"
            }
            drawCanvasBadge(measurer, topLabel, Offset(12.dp.toPx(), 10.dp.toPx()), badgeStyle, palette)
        }

        // 5. 防烫出汤进公道杯
        4 -> {
            val gaiwanOrigin = Offset(w * 0.34f, tableY - 38.dp.toPx())
            val pitcherPos = Offset(w * 0.68f, tableY)
            val tiltAngle = 26f + 26f * sin((t / 0.85f).coerceIn(0f, 1f) * PI).toFloat()
            val gaiwanFill = (0.86f * (1f - (t / 0.82f).coerceIn(0f, 1f))).coerceAtLeast(0.05f)
            val pitcherFill = ((t / 0.84f).coerceIn(0f, 1f)) * 0.78f

            // 公道杯与架在杯口的茶滤
            drawPitcherSide(
                baseCenter = pitcherPos,
                widthPx = 54.dp.toPx(),
                heightPx = 46.dp.toPx(),
                liquorLevel = pitcherFill,
                liquorColor = visual.liquorColorRich,
                palette = palette,
                showStrainer = true,
            )

            // 倾斜中的三才盖碗（含防烫捏点圆点）
            rotate(degrees = tiltAngle, pivot = gaiwanOrigin) {
                drawGaiwanSide(
                    baseCenter = Offset(gaiwanOrigin.x, gaiwanOrigin.y + 22.dp.toPx()),
                    widthPx = 58.dp.toPx(),
                    heightPx = 40.dp.toPx(),
                    liquorLevel = gaiwanFill,
                    liquorColor = visual.liquorColorRich,
                    lidMode = 1, // 错开月牙缝
                    palette = palette,
                    leafCount = 7,
                    leafColor = leafColor,
                    showGripPoints = true,
                )
            }

            // 茶汤弧线穿过滤网落入公道杯
            val streamStart = Offset(gaiwanOrigin.x + 28.dp.toPx(), gaiwanOrigin.y + 2.dp.toPx())
            val strainerTarget = Offset(pitcherPos.x, pitcherPos.y - 46.dp.toPx())
            if (t < 0.82f) {
                drawWaterArc(streamStart, strainerTarget, visual.liquorColorRich, 3.2.dp.toPx(), t * 2f)
            } else {
                // 沥干最后两滴水珠
                val dropP = ((t - 0.82f) / 0.18f).coerceIn(0f, 1f)
                val dropY = streamStart.y + (strainerTarget.y - streamStart.y) * dropP
                drawCircle(color = visual.liquorColorRich, radius = 2.6.dp.toPx(), center = Offset(pitcherPos.x, dropY))
            }

            drawCanvasBadge(measurer, "捏外沿 · 滤网止渣 · 沥干", Offset(w * 0.44f, 10.dp.toPx()), badgeStyle, palette)
        }

        // 6. 分杯七分满
        else -> {
            val cup1 = Offset(w * 0.56f, tableY)
            val cup2 = Offset(w * 0.78f, tableY)
            val pitcherCenter = Offset(w * 0.28f, tableY - 34.dp.toPx())

            val fill1 = (t / 0.45f).coerceIn(0f, 1f) * 0.70f
            val fill2 = ((t - 0.45f) / 0.45f).coerceIn(0f, 1f) * 0.70f
            val pitcherTilt = if (t < 0.88f) 28f + 12f * sin(t * 2f * PI).toFloat() else 8f
            val pitcherLevel = (0.78f * (1f - t * 0.85f)).coerceAtLeast(0.08f)

            rotate(degrees = pitcherTilt, pivot = pitcherCenter) {
                drawPitcherSide(
                    baseCenter = Offset(pitcherCenter.x, pitcherCenter.y + 22.dp.toPx()),
                    widthPx = 50.dp.toPx(),
                    heightPx = 44.dp.toPx(),
                    liquorLevel = pitcherLevel,
                    liquorColor = visual.liquorColorRich,
                    palette = palette,
                )
            }

            drawTastingCupSide(cup1, 34.dp.toPx(), 26.dp.toPx(), fill1, visual.liquorColorRich, palette, showSevenTenthsLine = true)
            drawTastingCupSide(cup2, 34.dp.toPx(), 26.dp.toPx(), fill2, visual.liquorColorRich, palette, showSevenTenthsLine = true)

            val spoutPos = Offset(pitcherCenter.x + 28.dp.toPx(), pitcherCenter.y + 4.dp.toPx())
            if (t < 0.45f) {
                drawWaterArc(spoutPos, Offset(cup1.x, cup1.y - 24.dp.toPx()), visual.liquorColorRich, 2.5.dp.toPx(), t * 2f)
            } else if (t < 0.88f) {
                drawWaterArc(spoutPos, Offset(cup2.x, cup2.y - 24.dp.toPx()), visual.liquorColorRich, 2.5.dp.toPx(), t * 2f)
            }

            if (fill1 > 0.55f) {
                drawSteamWaves(Offset(cup1.x, cup1.y - 30.dp.toPx()), t, palette.secondaryAmber.copy(alpha = 0.55f))
            }
            if (fill2 > 0.55f) {
                drawSteamWaves(Offset(cup2.x, cup2.y - 30.dp.toPx()), t + 0.4f, palette.secondaryAmber.copy(alpha = 0.55f))
            }

            drawCanvasBadge(measurer, "分杯七分满 · 闻香慢饮", Offset(w * 0.48f, 10.dp.toPx()), badgeStyle, palette)
        }
    }
}

private fun DrawScope.drawLazyScene(
    stepIndex: Int,
    t: Float,
    tableY: Float,
    recipe: BeginnerCategoryRecipe,
    visual: TeaBrewVisualProfile,
    leafColor: Color,
    palette: TeaGoPalette,
    measurer: TextMeasurer,
    badgeStyle: TextStyle,
    noteStyle: TextStyle,
) {
    val w = size.width
    val h = size.height
    val cupCenter = Offset(w * 0.56f, tableY)

    when (stepIndex) {
        // 0. 备杯投茶进飘逸杯内胆
        0 -> {
            val pourDone = (t / 0.65f).coerceIn(0f, 1f)
            val scoopCenter = Offset(w * 0.28f, h * 0.24f)
            rotate(degrees = 20f + 16f * sin(pourDone * PI).toFloat(), pivot = scoopCenter) {
                drawRoundRect(
                    color = palette.primaryTint,
                    topLeft = Offset(scoopCenter.x - 20.dp.toPx(), scoopCenter.y - 5.dp.toPx()),
                    size = Size(40.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.primary,
                    topLeft = Offset(scoopCenter.x - 20.dp.toPx(), scoopCenter.y - 5.dp.toPx()),
                    size = Size(40.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx()),
                    style = Stroke(1.6.dp.toPx()),
                )
            }

            drawEasyCupSide(
                baseCenter = cupCenter,
                innerLevel = 0f,
                outerLevel = 0f,
                liquorColor = Color.Transparent,
                palette = palette,
                leafCount = (pourDone * 6f).toInt().coerceAtLeast(1),
                leafColor = leafColor,
                lidOpen = true,
            )

            for (i in 0 until 4) {
                val p = ((pourDone * 1.3f) - i * 0.16f).coerceIn(0f, 1f)
                if (p > 0f && p < 1f) {
                    val lx = scoopCenter.x + 18.dp.toPx() + (cupCenter.x - scoopCenter.x - 18.dp.toPx()) * p
                    val ly = scoopCenter.y + (cupCenter.y - 44.dp.toPx() - scoopCenter.y) * p * p
                    drawCircle(color = leafColor, radius = 2.6.dp.toPx(), center = Offset(lx, ly))
                }
            }
            drawCanvasBadge(measurer, "投入滤网内胆 · ${recipe.lazyDosage}", Offset(w * 0.62f, 10.dp.toPx()), badgeStyle, palette)
        }

        // 1. 控温注水浸润
        1 -> {
            val pourP = (t / 0.55f).coerceIn(0f, 1f)
            val steepP = ((t - 0.55f) / 0.45f).coerceIn(0f, 1f)
            val spoutEnd = drawKettleSimple(
                Offset(w * 0.24f, if (visual.isHighPour) h * 0.18f else h * 0.28f),
                if (visual.isHighPour) 40f else 30f,
                palette,
            )
            if (t < 0.56f) {
                drawWaterArc(spoutEnd, Offset(cupCenter.x, cupCenter.y - 72.dp.toPx()), palette.primaryContainer.copy(alpha = 0.72f), 2.6.dp.toPx(), t * 2f)
            }
            drawEasyCupSide(
                baseCenter = cupCenter,
                innerLevel = (pourP * 0.85f).coerceIn(0f, 0.85f),
                outerLevel = 0f,
                liquorColor = lerp(visual.liquorColorLight, visual.liquorColorRich, steepP),
                palette = palette,
                leafCount = 6,
                leafColor = leafColor,
                lidOpen = t < 0.58f,
            )
            drawCanvasBadge(measurer, "${recipe.waterTempC} · 浸润出味", Offset(w * 0.62f, 10.dp.toPx()), badgeStyle, palette)
        }

        // 2. 一键茶水分离
        else -> {
            val pressP = (t / 0.30f).coerceIn(0f, 1f)
            val drainP = ((t - 0.18f) / 0.72f).coerceIn(0f, 1f)
            val buttonDown = t in 0.10f..0.78f

            drawEasyCupSide(
                baseCenter = cupCenter,
                innerLevel = (0.85f * (1f - drainP)).coerceAtLeast(0f),
                outerLevel = (drainP * 0.72f).coerceIn(0f, 0.72f),
                liquorColor = visual.liquorColorRich,
                palette = palette,
                leafCount = 6,
                leafColor = leafColor,
                lidOpen = false,
                buttonPressed = buttonDown,
                draining = drainP in 0.04f..0.94f,
            )

            // 按钮按压涟漪提示
            if (pressP in 0.15f..0.95f) {
                val btnPos = Offset(cupCenter.x + 14.dp.toPx(), cupCenter.y - 84.dp.toPx())
                drawCircle(
                    color = palette.secondaryAmber.copy(alpha = (1f - pressP) * 0.6f),
                    radius = (6f + pressP * 14f).dp.toPx(),
                    center = btnPos,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }

            val m = measurer.measure("按下出水 · 茶叶留网内", style = noteStyle)
            drawCanvasBadge(measurer, "茶水彻底分离", Offset(w * 0.12f, 14.dp.toPx()), badgeStyle, palette)
            drawText(m, topLeft = Offset(w * 0.12f, 38.dp.toPx()))
        }
    }
}

private fun DrawScope.drawKettleSimple(
    center: Offset,
    tiltDeg: Float,
    palette: TeaGoPalette,
): Offset {
    val bodyW = 34.dp.toPx()
    val bodyH = 32.dp.toPx()
    rotate(degrees = tiltDeg, pivot = center) {
        val body = Path().apply {
            moveTo(center.x - bodyW * 0.42f, center.y - bodyH * 0.46f)
            lineTo(center.x + bodyW * 0.42f, center.y - bodyH * 0.46f)
            lineTo(center.x + bodyW * 0.50f, center.y + bodyH * 0.48f)
            lineTo(center.x - bodyW * 0.50f, center.y + bodyH * 0.48f)
            close()
        }
        drawPath(body, color = palette.surfaceCard)
        drawPath(body, color = palette.outline, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))

        // 把手
        drawArc(
            color = palette.outline,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - bodyW * 0.85f, center.y - bodyH * 0.34f),
            size = Size(bodyW * 0.5f, bodyH * 0.68f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        // 鹅颈细嘴
        val spout = Path().apply {
            moveTo(center.x + bodyW * 0.46f, center.y + bodyH * 0.22f)
            quadraticTo(center.x + bodyW * 0.92f, center.y + bodyH * 0.06f, center.x + bodyW * 0.95f, center.y - bodyH * 0.38f)
        }
        drawPath(spout, color = palette.outline, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
    }

    val rad = tiltDeg * PI / 180.0
    val localX = bodyW * 0.95f
    val localY = -bodyH * 0.38f
    val rotX = (localX * kotlin.math.cos(rad) - localY * kotlin.math.sin(rad)).toFloat()
    val rotY = (localX * kotlin.math.sin(rad) + localY * kotlin.math.cos(rad)).toFloat()
    return Offset(center.x + rotX, center.y + rotY)
}

/**
 * 绘制侧视白瓷盖碗。
 * @param lidMode 0=合盖, 1=错开2mm出汤缝, 2=掀盖打开, 3=斜架留缝散热
 */
private fun DrawScope.drawGaiwanSide(
    baseCenter: Offset,
    widthPx: Float,
    heightPx: Float,
    liquorLevel: Float,
    liquorColor: Color,
    lidMode: Int,
    palette: TeaGoPalette,
    leafCount: Int = 0,
    leafColor: Color = palette.primary,
    warmGlow: Boolean = false,
    agitatePhase: Float = 0f,
    showGripPoints: Boolean = false,
) {
    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (warmGlow) {
        drawOval(
            color = palette.secondaryAmber.copy(alpha = 0.16f),
            topLeft = Offset(baseCenter.x - widthPx * 0.56f, baseCenter.y - heightPx * 0.9f),
            size = Size(widthPx * 1.12f, heightPx * 0.95f),
        )
    }

    // 碗托
    drawLine(
        color = palette.primary,
        start = Offset(baseCenter.x - widthPx * 0.52f, baseCenter.y - 2.dp.toPx()),
        end = Offset(baseCenter.x + widthPx * 0.52f, baseCenter.y - 2.dp.toPx()),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // 碗身轮廓
    val bowlTopY = baseCenter.y - heightPx
    val bowlBotY = baseCenter.y - 3.dp.toPx()
    val bowlPath = Path().apply {
        moveTo(baseCenter.x - widthPx * 0.50f, bowlTopY)
        quadraticTo(baseCenter.x - widthPx * 0.36f, bowlBotY, baseCenter.x - widthPx * 0.22f, bowlBotY)
        lineTo(baseCenter.x + widthPx * 0.22f, bowlBotY)
        quadraticTo(baseCenter.x + widthPx * 0.36f, bowlBotY, baseCenter.x + widthPx * 0.50f, bowlTopY)
    }
    drawPath(bowlPath, color = palette.surfaceCard)

    // 茶汤填充
    if (liquorLevel > 0.02f) {
        val fillTopY = bowlBotY - (bowlBotY - bowlTopY - 4.dp.toPx()) * liquorLevel.coerceIn(0f, 1f)
        val wRatio = 0.22f + 0.24f * liquorLevel.coerceIn(0f, 1f)
        val liqPath = Path().apply {
            moveTo(baseCenter.x - widthPx * wRatio, fillTopY)
            lineTo(baseCenter.x + widthPx * wRatio, fillTopY)
            lineTo(baseCenter.x + widthPx * 0.24f, bowlBotY - 1.dp.toPx())
            lineTo(baseCenter.x - widthPx * 0.24f, bowlBotY - 1.dp.toPx())
            close()
        }
        drawPath(liqPath, color = liquorColor.copy(alpha = 0.85f))
    }

    // 碗内茶叶颗粒
    for (i in 0 until leafCount) {
        val frac = (i - (leafCount - 1) / 2f) * 4.5.dp.toPx()
        val lift = if (agitatePhase > 0f) {
            kotlin.math.abs(sin(agitatePhase * PI + i * 0.8f)).toFloat() * 12.dp.toPx()
        } else {
            (i % 2) * 2.5.dp.toPx()
        }
        drawCircle(
            color = leafColor,
            radius = 2.4.dp.toPx(),
            center = Offset(baseCenter.x + frac, bowlBotY - 4.dp.toPx() - lift),
        )
    }

    // 碗身描边与外翻撇口沿
    drawPath(bowlPath, color = palette.primary, style = stroke)
    drawLine(palette.primary, Offset(baseCenter.x - widthPx * 0.56f, bowlTopY), Offset(baseCenter.x - widthPx * 0.44f, bowlTopY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(palette.primary, Offset(baseCenter.x + widthPx * 0.44f, bowlTopY), Offset(baseCenter.x + widthPx * 0.56f, bowlTopY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)

    // 碗盖
    when (lidMode) {
        0, 1 -> {
            val shiftX = if (lidMode == 1) -6.dp.toPx() else 0f
            drawArc(
                color = palette.surfaceLow,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(baseCenter.x - widthPx * 0.42f + shiftX, bowlTopY - 10.dp.toPx()),
                size = Size(widthPx * 0.84f, 20.dp.toPx()),
            )
            drawArc(
                color = palette.primary,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(baseCenter.x - widthPx * 0.42f + shiftX, bowlTopY - 10.dp.toPx()),
                size = Size(widthPx * 0.84f, 20.dp.toPx()),
                style = stroke,
            )
            drawCircle(palette.primary, radius = 3.2.dp.toPx(), center = Offset(baseCenter.x + shiftX, bowlTopY - 12.dp.toPx()))
        }

        3 -> {
            // 斜架留缝散热
            rotate(degrees = -16f, pivot = Offset(baseCenter.x - widthPx * 0.3f, bowlTopY)) {
                drawArc(
                    color = palette.primary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(baseCenter.x - widthPx * 0.40f, bowlTopY - 12.dp.toPx()),
                    size = Size(widthPx * 0.80f, 18.dp.toPx()),
                    style = stroke,
                )
            }
        }
        // lidMode == 2: 掀盖旁置，不盖碗口
    }

    if (showGripPoints) {
        drawCircle(palette.secondary, radius = 3.5.dp.toPx(), center = Offset(baseCenter.x - widthPx * 0.52f, bowlTopY))
        drawCircle(palette.secondary, radius = 3.5.dp.toPx(), center = Offset(baseCenter.x - 6.dp.toPx(), bowlTopY - 12.dp.toPx()))
    }
}

private fun DrawScope.drawPitcherSide(
    baseCenter: Offset,
    widthPx: Float,
    heightPx: Float,
    liquorLevel: Float,
    liquorColor: Color,
    palette: TeaGoPalette,
    warmGlow: Boolean = false,
    showStrainer: Boolean = false,
) {
    val topY = baseCenter.y - heightPx
    val botY = baseCenter.y - 2.dp.toPx()
    val glassStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glassTint = if (palette.isDark) Color(0xFF5D7678).copy(alpha = 0.25f) else Color(0xFFCDE2E4).copy(alpha = 0.35f)
    val glassEdge = if (palette.isDark) Color(0xFFA4CDD1) else Color(0xFF4E787D)

    if (warmGlow) {
        drawOval(
            color = palette.secondaryAmber.copy(alpha = 0.14f),
            topLeft = Offset(baseCenter.x - widthPx * 0.58f, topY - 4.dp.toPx()),
            size = Size(widthPx * 1.16f, heightPx + 4.dp.toPx()),
        )
    }

    val body = Path().apply {
        moveTo(baseCenter.x - widthPx * 0.42f, topY)
        lineTo(baseCenter.x + widthPx * 0.38f, topY)
        quadraticTo(baseCenter.x + widthPx * 0.50f, botY, baseCenter.x + widthPx * 0.30f, botY)
        lineTo(baseCenter.x - widthPx * 0.30f, botY)
        quadraticTo(baseCenter.x - widthPx * 0.50f, botY, baseCenter.x - widthPx * 0.42f, topY)
        close()
    }
    drawPath(body, color = glassTint)

    if (liquorLevel > 0.02f) {
        val fillTop = botY - (botY - topY - 4.dp.toPx()) * liquorLevel.coerceIn(0f, 1f)
        drawRoundRect(
            color = liquorColor.copy(alpha = 0.85f),
            topLeft = Offset(baseCenter.x - widthPx * 0.38f, fillTop),
            size = Size(widthPx * 0.76f, (botY - fillTop).coerceAtLeast(2f)),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
    }

    drawPath(body, color = glassEdge, style = glassStroke)
    // 把手
    drawArc(
        color = glassEdge,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(baseCenter.x - widthPx * 0.72f, topY + heightPx * 0.20f),
        size = Size(widthPx * 0.42f, heightPx * 0.56f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )

    if (showStrainer) {
        // 茶滤网兜架在杯口
        drawLine(palette.textSecondary, Offset(baseCenter.x - widthPx * 0.56f, topY), Offset(baseCenter.x + widthPx * 0.62f, topY), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = palette.textSecondary,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(baseCenter.x - widthPx * 0.34f, topY - 8.dp.toPx()),
            size = Size(widthPx * 0.68f, 16.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
}

private fun DrawScope.drawTastingCupSide(
    baseCenter: Offset,
    widthPx: Float,
    heightPx: Float,
    liquorLevel: Float,
    liquorColor: Color,
    palette: TeaGoPalette,
    warmGlow: Boolean = false,
    showSevenTenthsLine: Boolean = false,
) {
    val topY = baseCenter.y - heightPx
    val botY = baseCenter.y - 2.dp.toPx()
    if (warmGlow) {
        drawOval(
            color = palette.secondaryAmber.copy(alpha = 0.16f),
            topLeft = Offset(baseCenter.x - widthPx * 0.6f, topY - 2.dp.toPx()),
            size = Size(widthPx * 1.2f, heightPx + 2.dp.toPx()),
        )
    }
    val cup = Path().apply {
        moveTo(baseCenter.x - widthPx * 0.50f, topY)
        quadraticTo(baseCenter.x - widthPx * 0.35f, botY, baseCenter.x - widthPx * 0.22f, botY)
        lineTo(baseCenter.x + widthPx * 0.22f, botY)
        quadraticTo(baseCenter.x + widthPx * 0.35f, botY, baseCenter.x + widthPx * 0.50f, topY)
        close()
    }
    drawPath(cup, color = palette.surfaceCard)
    if (liquorLevel > 0.02f) {
        val fillTop = botY - (botY - topY - 2.dp.toPx()) * liquorLevel.coerceIn(0f, 1f)
        drawRoundRect(
            color = liquorColor.copy(alpha = 0.86f),
            topLeft = Offset(baseCenter.x - widthPx * 0.34f, fillTop),
            size = Size(widthPx * 0.68f, (botY - fillTop).coerceAtLeast(2f)),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
    }
    drawPath(cup, color = palette.primary, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))

    if (showSevenTenthsLine) {
        val markY = botY - (botY - topY - 2.dp.toPx()) * 0.70f
        drawLine(
            color = palette.secondaryAmber,
            start = Offset(baseCenter.x - widthPx * 0.44f, markY),
            end = Offset(baseCenter.x + widthPx * 0.44f, markY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
        )
    }
}

private fun DrawScope.drawJianshuiSide(
    baseCenter: Offset,
    fillLevel: Float,
    liquorColor: Color,
    palette: TeaGoPalette,
) {
    val w = 44.dp.toPx()
    val h = 30.dp.toPx()
    val topY = baseCenter.y - h
    val botY = baseCenter.y - 2.dp.toPx()
    val path = Path().apply {
        moveTo(baseCenter.x - w * 0.48f, topY)
        lineTo(baseCenter.x + w * 0.48f, topY)
        lineTo(baseCenter.x + w * 0.34f, botY)
        lineTo(baseCenter.x - w * 0.34f, botY)
        close()
    }
    drawPath(path, color = palette.surfaceContainer)
    if (fillLevel > 0.02f) {
        val fillTop = botY - (botY - topY - 3.dp.toPx()) * fillLevel
        drawRect(
            color = liquorColor.copy(alpha = 0.75f),
            topLeft = Offset(baseCenter.x - w * 0.34f, fillTop),
            size = Size(w * 0.68f, (botY - fillTop).coerceAtLeast(2f)),
        )
    }
    drawPath(path, color = palette.outline, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawEasyCupSide(
    baseCenter: Offset,
    innerLevel: Float,
    outerLevel: Float,
    liquorColor: Color,
    palette: TeaGoPalette,
    leafCount: Int,
    leafColor: Color,
    lidOpen: Boolean,
    buttonPressed: Boolean = false,
    draining: Boolean = false,
) {
    val w = 62.dp.toPx()
    val h = 82.dp.toPx()
    val topY = baseCenter.y - h
    val botY = baseCenter.y - 2.dp.toPx()
    val glassEdge = if (palette.isDark) Color(0xFFA4CDD1) else Color(0xFF4E787D)
    val glassTint = if (palette.isDark) Color(0xFF5D7678).copy(alpha = 0.22f) else Color(0xFFCDE2E4).copy(alpha = 0.30f)

    // 外杯主体
    drawRoundRect(
        color = glassTint,
        topLeft = Offset(baseCenter.x - w * 0.5f, topY),
        size = Size(w, botY - topY),
        cornerRadius = CornerRadius(6.dp.toPx()),
    )
    // 下层外杯茶汤
    if (outerLevel > 0.02f) {
        val lowerMax = h * 0.48f
        val fillH = lowerMax * outerLevel.coerceIn(0f, 1f)
        drawRoundRect(
            color = liquorColor.copy(alpha = 0.88f),
            topLeft = Offset(baseCenter.x - w * 0.46f, botY - fillH),
            size = Size(w * 0.92f, fillH),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
    }

    // 上层茶水分离内胆
    val innerBot = topY + h * 0.46f
    val innerTop = topY + 2.dp.toPx()
    if (innerLevel > 0.02f) {
        val fillH = (innerBot - innerTop - 3.dp.toPx()) * innerLevel.coerceIn(0f, 1f)
        drawRect(
            color = liquorColor.copy(alpha = 0.85f),
            topLeft = Offset(baseCenter.x - w * 0.40f, innerBot - fillH),
            size = Size(w * 0.80f, fillH),
        )
    }
    // 留在滤网上方的茶叶
    for (i in 0 until leafCount) {
        val lx = baseCenter.x + (i - (leafCount - 1) / 2f) * 5.dp.toPx()
        drawCircle(color = leafColor, radius = 2.4.dp.toPx(), center = Offset(lx, innerBot - 3.5.dp.toPx()))
    }
    // 内胆网底虚线
    drawLine(
        color = palette.textSecondary,
        start = Offset(baseCenter.x - w * 0.42f, innerBot),
        end = Offset(baseCenter.x + w * 0.42f, innerBot),
        strokeWidth = 1.8.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f),
    )
    drawLine(palette.textSecondary, Offset(baseCenter.x - w * 0.42f, innerTop), Offset(baseCenter.x - w * 0.42f, innerBot), strokeWidth = 1.4.dp.toPx())
    drawLine(palette.textSecondary, Offset(baseCenter.x + w * 0.42f, innerTop), Offset(baseCenter.x + w * 0.42f, innerBot), strokeWidth = 1.4.dp.toPx())

    // 漏水细流（从内胆网底漏向外杯）
    if (draining) {
        drawLine(
            color = liquorColor,
            start = Offset(baseCenter.x, innerBot + 2.dp.toPx()),
            end = Offset(baseCenter.x, botY - 4.dp.toPx()),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // 外杯描边与把手
    drawRoundRect(
        color = glassEdge,
        topLeft = Offset(baseCenter.x - w * 0.5f, topY),
        size = Size(w, botY - topY),
        cornerRadius = CornerRadius(6.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx()),
    )
    drawArc(
        color = glassEdge,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(baseCenter.x + w * 0.38f, topY + h * 0.22f),
        size = Size(w * 0.40f, h * 0.52f),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
    )

    // 顶盖与一键出水开关
    if (!lidOpen) {
        drawRoundRect(
            color = palette.primaryContainer,
            topLeft = Offset(baseCenter.x - w * 0.52f, topY - 5.dp.toPx()),
            size = Size(w * 1.04f, 6.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        val btnTop = if (buttonPressed) topY - 7.dp.toPx() else topY - 10.dp.toPx()
        drawRoundRect(
            color = palette.secondaryAmber,
            topLeft = Offset(baseCenter.x + 6.dp.toPx(), btnTop),
            size = Size(16.dp.toPx(), 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawWaterArc(
    start: Offset,
    end: Offset,
    color: Color,
    strokePx: Float,
    phase: Float,
) {
    val ctrl = Offset((start.x + end.x) * 0.5f + 8.dp.toPx(), minOf(start.y, end.y) + 4.dp.toPx())
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), -(phase * 60f)),
        ),
    )
}

private fun DrawScope.drawSteamWaves(
    origin: Offset,
    phase: Float,
    color: Color,
) {
    for (i in -1..1) {
        val xBase = origin.x + i * 9.dp.toPx()
        val sway = sin((phase * 2f * PI) + i * 1.2f).toFloat() * 3.5.dp.toPx()
        val steam = Path().apply {
            moveTo(xBase, origin.y)
            quadraticTo(xBase + sway, origin.y - 10.dp.toPx(), xBase - sway * 0.6f, origin.y - 20.dp.toPx())
        }
        drawPath(steam, color = color, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawTimerRing(
    center: Offset,
    progress: Float,
    label: String,
    palette: TeaGoPalette,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    val r = 21.dp.toPx()
    drawCircle(color = palette.surfaceCard, radius = r, center = center)
    drawCircle(color = palette.border, radius = r, center = center, style = Stroke(width = 2.6.dp.toPx()))
    drawArc(
        color = palette.primaryContainer,
        startAngle = -90f,
        sweepAngle = 360f * progress.coerceIn(0f, 1f),
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )
    val m = measurer.measure(label, style = style)
    drawText(m, topLeft = Offset(center.x - m.size.width / 2f, center.y - m.size.height / 2f))
}

private fun DrawScope.drawCanvasBadge(
    measurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    style: TextStyle,
    palette: TeaGoPalette,
) {
    val m = measurer.measure(text, style = style)
    val ph = 7.dp.toPx()
    val pv = 3.dp.toPx()
    val maxX = (size.width - m.size.width - ph * 2 - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())
    val pos = Offset(topLeft.x.coerceIn(4.dp.toPx(), maxX), topLeft.y)
    drawRoundRect(
        color = palette.surfaceCard.copy(alpha = 0.92f),
        topLeft = pos,
        size = Size(m.size.width + ph * 2, m.size.height + pv * 2),
        cornerRadius = CornerRadius(6.dp.toPx()),
    )
    drawRoundRect(
        color = palette.primaryContainer.copy(alpha = 0.35f),
        topLeft = pos,
        size = Size(m.size.width + ph * 2, m.size.height + pv * 2),
        cornerRadius = CornerRadius(6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
    drawText(m, topLeft = Offset(pos.x + ph, pos.y + pv))
}
