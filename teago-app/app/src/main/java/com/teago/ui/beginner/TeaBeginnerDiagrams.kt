package com.teago.ui.beginner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.codex.BeginnerVesselItem
import com.teago.ui.theme.LocalTeaGoPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 交互式俯视茶席摆台图（严格 2 区 + 3×3 防碰撞网格）：
 * - 左栏懒人区（马克杯、飘逸杯）；
 * - 右栏功夫茶席（9 件圆点均匀分布在 3×3 网格 + 中列壶承底框），杜绝文字遮挡或越界；
 * - 支持与 3D 舞台原地互切。
 */
@Composable
fun InteractiveTeaTableMap(
    vessels: List<BeginnerVesselItem>,
    selectedVesselId: String,
    onSelectVessel: (String) -> Unit,
    onSwitchTo3D: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val normalTextStyle = remember(palette.textSecondary) {
        TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
    }
    val activeTextStyle = remember(palette.primary) {
        TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.primary)
    }
    val zoneHintStyle = remember(palette.textMuted) {
        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = palette.textMuted)
    }
    val trayActive = selectedVesselId == "tea_tray"
    val infiniteTransition = rememberInfiniteTransition(label = "table_map_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "node_ripple",
    )

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .height(BEGINNER_STAGE_HEIGHT),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("俯视茶席（点击选器皿）", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (trayActive) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (trayActive) TeaGoColors.Primary else TeaGoColors.Border),
                        modifier = Modifier.clickable { onSelectVessel("tea_tray") },
                    ) {
                        Text(
                            text = "壶承茶盘",
                            fontSize = 10.sp,
                            fontWeight = if (trayActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (trayActive) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (onSwitchTo3D != null) {
                        Surface(
                            color = TeaGoColors.PrimaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable(onClick = onSwitchTo3D),
                        ) {
                            Text(
                                text = "看 3D",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(vessels) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val hitR = 26.dp.toPx()
                            val pointNodes = vessels.filter { it.id != "tea_tray" }
                            val nearest = pointNodes
                                .map { item ->
                                    item to hypot(offset.x - item.tableZone.x * w, offset.y - item.tableZone.y * h)
                                }
                                .minByOrNull { it.second }

                            if (nearest != null && nearest.second <= hitR) {
                                onSelectVessel(nearest.first.id)
                            } else if (offset.x in (w * 0.50f)..(w * 0.77f) && offset.y in (h * 0.14f)..(h * 0.68f)) {
                                // 点中中列壶承茶盘虚线底框空白区域时选中茶盘
                                onSelectVessel("tea_tray")
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

                // 左区：懒人单杯区 (0.02..0.26)
                drawRoundRect(
                    color = palette.surfaceLow,
                    topLeft = Offset(w * 0.02f, h * 0.03f),
                    size = Size(w * 0.24f, h * 0.94f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.border,
                    topLeft = Offset(w * 0.02f, h * 0.03f),
                    size = Size(w * 0.24f, h * 0.94f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = dash),
                )

                // 右区：功夫茶席 (0.29..0.98)
                drawRoundRect(
                    color = palette.surfaceLow.copy(alpha = 0.72f),
                    topLeft = Offset(w * 0.29f, h * 0.03f),
                    size = Size(w * 0.69f, h * 0.94f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.border,
                    topLeft = Offset(w * 0.29f, h * 0.03f),
                    size = Size(w * 0.69f, h * 0.94f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )

                val lazyHint = textMeasurer.measure("懒人区", style = zoneHintStyle)
                drawText(lazyHint, topLeft = Offset(w * 0.045f, h * 0.055f))

                val gongfuHint = textMeasurer.measure("功夫茶席", style = zoneHintStyle)
                drawText(gongfuHint, topLeft = Offset(w * 0.315f, h * 0.055f))

                // 右区中列主泡区虚线框表示「壶承茶盘」底座（不放字压住节点）
                drawRoundRect(
                    color = if (trayActive) palette.primaryTint.copy(alpha = 0.75f) else palette.surfaceCard.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.525f, h * 0.14f),
                    size = Size(w * 0.22f, h * 0.53f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
                if (trayActive) {
                    val glowAlpha = 0.45f * (1f - pulse)
                    val expand = (pulse * 6f).dp.toPx()
                    drawRoundRect(
                        color = palette.primaryContainer.copy(alpha = glowAlpha),
                        topLeft = Offset(w * 0.525f - expand, h * 0.14f - expand),
                        size = Size(w * 0.22f + expand * 2f, h * 0.53f + expand * 2f),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }
                drawRoundRect(
                    color = if (trayActive) palette.primary else palette.outlineVariant,
                    topLeft = Offset(w * 0.525f, h * 0.14f),
                    size = Size(w * 0.22f, h * 0.53f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = if (trayActive) 2.dp.toPx() else 1.dp.toPx(), pathEffect = if (trayActive) null else dash),
                )

                // 均匀绘制 11 个器皿节点（圆点半径统一 12.5dp，线条全留在圆内）
                val nodeR = 12.5.dp.toPx()
                val pointNodes = vessels.filter { it.id != "tea_tray" }
                for (item in pointNodes) {
                    val active = item.id == selectedVesselId
                    val cx = item.tableZone.x * w
                    val cy = item.tableZone.y * h

                    if (active) {
                        drawCircle(
                            color = palette.primaryContainer.copy(alpha = 0.42f * (1f - pulse)),
                            radius = nodeR + (2f + 9f * pulse).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        drawCircle(
                            color = palette.primaryContainer.copy(alpha = 0.18f),
                            radius = nodeR + 4.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                    drawCircle(
                        color = if (active) palette.primaryTint else palette.surfaceCard,
                        radius = nodeR,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = if (active) palette.primary else palette.outlineVariant,
                        radius = nodeR,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (active) 2.dp.toPx() else 1.2.dp.toPx()),
                    )

                    val innerColor = if (active) palette.primary else palette.outline
                    when (item.id) {
                        "gaiwan" -> drawCircle(
                            color = innerColor,
                            radius = nodeR * 0.42f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                        "zisha", "kettle" -> {
                            drawCircle(
                                color = innerColor,
                                radius = nodeR * 0.24f,
                                center = Offset(cx, cy),
                            )
                            drawLine(
                                color = innerColor,
                                start = Offset(cx - nodeR * 0.35f, cy),
                                end = Offset(cx - nodeR * 0.80f, cy - nodeR * 0.25f),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        "strainer" -> {
                            drawLine(
                                color = innerColor,
                                start = Offset(cx - nodeR * 0.5f, cy),
                                end = Offset(cx + nodeR * 0.5f, cy),
                                strokeWidth = 1.1.dp.toPx(),
                            )
                            drawLine(
                                color = innerColor,
                                start = Offset(cx, cy - nodeR * 0.5f),
                                end = Offset(cx, cy + nodeR * 0.5f),
                                strokeWidth = 1.1.dp.toPx(),
                            )
                        }
                        "mug", "easy_cup", "pitcher" -> drawArc(
                            color = innerColor,
                            startAngle = -45f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(cx + nodeR * 0.12f, cy - nodeR * 0.42f),
                            size = Size(nodeR * 0.6f, nodeR * 0.84f),
                            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    val m = textMeasurer.measure(item.tableZone.shortLabel, style = if (active) activeTextStyle else normalTextStyle)
                    val isLeftZone = item.id == "mug" || item.id == "easy_cup"
                    val minX = if (isLeftZone) w * 0.03f else w * 0.30f
                    val maxX = if (isLeftZone) w * 0.25f - m.size.width else w * 0.97f - m.size.width
                    val tx = (cx - m.size.width / 2f).coerceIn(minX, maxX.coerceAtLeast(minX))
                    val ty = (cy + nodeR + 2.dp.toPx()).coerceAtMost(h - m.size.height - 2.dp.toPx())
                    drawText(m, topLeft = Offset(tx, ty))
                }
            }
        }
    }
}

/**
 * 盖碗防烫「三指握法」与出汤月牙缝动态对比图解：
 * 支持切换「正确 · 捏外沿（蒸汽向上散走、外沿清凉）」与「错误 · 抓碗肚（红热警示、灼手）」动画演示。
 */
@Composable
fun GaiwanGripDiagram(modifier: Modifier = Modifier) {
    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    var showCorrectMode by remember { mutableStateOf(true) }

    val infiniteTransition = rememberInfiniteTransition(label = "gaiwan_grip_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "grip_cycle",
    )

    val noteStyle = remember(palette.textPrimary) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
    }
    val accentStyle = remember(palette.primary) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.primary)
    }
    val dangerStyle = remember(palette.error) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.error)
    }

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("盖碗防烫「三指握法」示意", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Surface(
                    color = TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Row(modifier = Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(true to "正确·捏外沿", false to "错误·抓碗肚").forEach { (mode, label) ->
                            val selected = showCorrectMode == mode
                            val bg = when {
                                selected && mode -> TeaGoColors.PrimaryContainer
                                selected && !mode -> TeaGoColors.Error
                                else -> Color.Transparent
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { showCorrectMode = mode },
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp),
            ) {
                val cx = size.width * 0.30f
                val cy = size.height * 0.56f
                val bowlR = 44.dp.toPx()
                val stroke = Stroke(width = 2.dp.toPx())
                val pulse = 0.5f + 0.5f * sin(animPhase * 2f * PI).toFloat()

                // 错误模式：碗肚滚烫红色热晕
                if (!showCorrectMode) {
                    drawCircle(
                        color = palette.error.copy(alpha = 0.14f + 0.14f * pulse),
                        radius = bowlR * (0.88f + 0.08f * pulse),
                        center = Offset(cx, cy),
                    )
                }

                // 撇口外翻碗沿
                drawCircle(
                    color = if (showCorrectMode) palette.primaryTint else palette.errorContainer.copy(alpha = 0.55f),
                    radius = bowlR,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = if (showCorrectMode) palette.primary else palette.error,
                    radius = bowlR,
                    center = Offset(cx, cy),
                    style = stroke,
                )
                // 内碗壁（热水与茶汤导热区）
                drawCircle(
                    color = if (showCorrectMode) palette.surfaceCard else palette.error.copy(alpha = 0.16f + 0.08f * pulse),
                    radius = bowlR * 0.78f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = if (showCorrectMode) palette.outlineVariant else palette.error.copy(alpha = 0.65f),
                    radius = bowlR * 0.78f,
                    center = Offset(cx, cy),
                    style = Stroke(1.2.dp.toPx()),
                )

                // 微错开 2mm 的碗盖（正确模式下做柔和开合出汤循环）
                val slideFrac = if (showCorrectMode) 0.55f + 0.45f * sin(animPhase * 2f * PI).toFloat() else 0.75f
                val lidCenter = Offset(cx - (3.5f + 2.5f * slideFrac).dp.toPx(), cy + (4.5f + 2.5f * slideFrac).dp.toPx())
                drawCircle(color = palette.surfaceLow, radius = bowlR * 0.74f, center = lidCenter)
                drawCircle(color = palette.primaryContainer, radius = bowlR * 0.74f, center = lidCenter, style = stroke)
                drawCircle(color = palette.primaryContainer, radius = 8.5.dp.toPx(), center = lidCenter)

                // 月牙缝出水流动茶汤弧 + 飘散蒸汽
                val gapOrigin = Offset(cx + 18.dp.toPx(), cy - 33.dp.toPx())
                if (showCorrectMode) {
                    val gapPath = Path().apply {
                        moveTo(gapOrigin.x, gapOrigin.y)
                        quadraticTo(cx + 32.dp.toPx(), cy - 42.dp.toPx(), cx + 42.dp.toPx(), cy - 52.dp.toPx())
                    }
                    drawPath(
                        path = gapPath,
                        color = palette.secondaryAmber,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), -(animPhase * 48f)),
                        ),
                    )
                    // 蒸汽朝上方散走（远离捏外沿的两指）
                    for (i in -1..1) {
                        val sx = cx + 14.dp.toPx() + i * 7.dp.toPx()
                        val sway = sin(animPhase * 2f * PI + i).toFloat() * 3.dp.toPx()
                        val steam = Path().apply {
                            moveTo(sx, cy - bowlR * 0.72f)
                            quadraticTo(sx + sway, cy - bowlR - 6.dp.toPx(), sx - sway * 0.5f, cy - bowlR - 14.dp.toPx())
                        }
                        drawPath(steam, color = palette.primary.copy(alpha = 0.45f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }

                // 三个指位标注点
                val indexFinger = lidCenter
                val thumb = if (showCorrectMode) {
                    Offset(cx - bowlR * 0.92f, cy - bowlR * 0.10f)
                } else {
                    Offset(cx - bowlR * 0.64f, cy - bowlR * 0.12f)
                }
                val middleFinger = if (showCorrectMode) {
                    Offset(cx + bowlR * 0.92f, cy - bowlR * 0.10f)
                } else {
                    Offset(cx + bowlR * 0.64f, cy - bowlR * 0.12f)
                }

                val fingerColor = if (showCorrectMode) palette.primary else palette.error
                listOf(indexFinger, thumb, middleFinger).forEach { pt ->
                    if (!showCorrectMode && pt != indexFinger) {
                        drawCircle(
                            color = palette.error.copy(alpha = 0.45f * (1f - animPhase)),
                            radius = (6f + animPhase * 8f).dp.toPx(),
                            center = pt,
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                    } else if (showCorrectMode) {
                        drawCircle(
                            color = palette.primaryContainer.copy(alpha = 0.28f + 0.18f * pulse),
                            radius = 7.5.dp.toPx(),
                            center = pt,
                        )
                    }
                    drawCircle(color = if (pt == indexFinger) palette.secondary else fingerColor, radius = 4.8.dp.toPx(), center = pt)
                }

                val labelX = cx + 56.dp.toPx()
                if (showCorrectMode) {
                    val t1 = textMeasurer.measure("① 食指轻压盖钮稳住盖子", style = accentStyle)
                    val t2 = textMeasurer.measure("② 拇指+中指捏最凉外翻沿", style = noteStyle)
                    val t3 = textMeasurer.measure("③ 错开 2mm 缝，汤出蒸汽上散", style = noteStyle)
                    drawText(t1, topLeft = Offset(labelX, 12.dp.toPx()))
                    drawText(t2, topLeft = Offset(labelX, cy - 8.dp.toPx()))
                    drawText(t3, topLeft = Offset(labelX, size.height - 30.dp.toPx()))

                    drawLine(palette.primary, indexFinger, Offset(labelX - 4.dp.toPx(), 18.dp.toPx()), strokeWidth = 1.dp.toPx())
                    drawLine(palette.outline, middleFinger, Offset(labelX - 4.dp.toPx(), cy), strokeWidth = 1.dp.toPx())
                    drawLine(palette.secondaryAmber, Offset(cx + 34.dp.toPx(), cy - 44.dp.toPx()), Offset(labelX - 4.dp.toPx(), size.height - 22.dp.toPx()), strokeWidth = 1.dp.toPx())
                } else {
                    val e1 = textMeasurer.measure("烫手！手指捏在盛满沸水的碗壁", style = dangerStyle)
                    val e2 = textMeasurer.measure("碗肚与茶汤零隔热，瞬间传热烫伤", style = noteStyle)
                    val e3 = textMeasurer.measure("改法：手指向外退到最外圈撇口沿", style = accentStyle)
                    drawText(e1, topLeft = Offset(labelX, 16.dp.toPx()))
                    drawText(e2, topLeft = Offset(labelX, cy - 8.dp.toPx()))
                    drawText(e3, topLeft = Offset(labelX, size.height - 32.dp.toPx()))

                    drawLine(palette.error, middleFinger, Offset(labelX - 4.dp.toPx(), 24.dp.toPx()), strokeWidth = 1.2.dp.toPx())
                }
            }

            Text(
                text = if (showCorrectMode) {
                    "小技巧：倒茶时保持碗口朝前倾斜，热蒸汽往盖缝上方散走，捏外翻碗沿的两根手指几乎不烫。"
                } else {
                    "翻车原因：买到直口盖碗或手捏太靠内，手指直接贴在 95°C 热水碗壁上，一倒茶就被烫得松手撒汤。"
                },
                fontSize = 11.sp,
                color = if (showCorrectMode) TeaGoColors.TextSecondary else TeaGoColors.Error,
                lineHeight = 16.sp,
            )
        }
    }
}

private data class BubbleSeed(
    val xFrac: Float,
    val phaseOffset: Float,
    val speedScale: Float,
    val sizeScale: Float,
)

private val WATER_BUBBLE_SEEDS = List(18) { idx ->
    BubbleSeed(
        xFrac = 0.14f + ((idx * 37) % 73) / 100f,
        phaseOffset = ((idx * 53) % 100) / 100f,
        speedScale = 0.78f + ((idx * 29) % 45) / 100f,
        sizeScale = 0.75f + ((idx * 17) % 50) / 100f,
    )
}

/**
 * 烧水「看水泡判水温」交互模拟器：
 * 拖动 75°C–100°C 滑块（或点击蟹眼/鱼眼/大沸快捷档位），实时观察底盘气泡形态与适泡茶类变化。
 */
@Composable
fun WaterTempBubbleSimulator(modifier: Modifier = Modifier) {
    val palette = LocalTeaGoPalette.current
    var tempC by remember { mutableFloatStateOf(85f) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = frameNanos
                    elapsedSec += dt
                }
            }
        }
    }

    val stageInfo = remember(tempC.roundToInt()) {
        val t = tempC.roundToInt()
        when {
            t < 85 -> Triple("蟹眼水", "锅底冒出针尖大小微泡", "适泡：绿茶 · 嫩芽白茶")
            t < 95 -> Triple("鱼眼水", "气泡增大如鱼眼成串上浮", "适泡：黄茶 · 红茶 · 寿眉")
            else -> Triple("翻滚大沸", "水面剧烈翻涌 · 白气直冒", "适泡：乌龙 · 黑茶 · 普洱")
        }
    }

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("互动演示 · 看水泡判水温", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Text("${stageInfo.first}：${stageInfo.second}", fontSize = 11.sp, color = TeaGoColors.TextSecondary)
                }
                Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${tempC.roundToInt()}°C",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            // 玻璃烧水壶实时冒泡剖面画布
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) {
                val w = size.width
                val h = size.height
                val heatFrac = ((tempC - 75f) / 25f).coerceIn(0f, 1f)
                val potLeft = w * 0.14f
                val potRight = w * 0.86f
                val potTop = 18.dp.toPx()
                val potBot = h - 12.dp.toPx()
                val potW = potRight - potLeft
                val waterTop = potTop + (potBot - potTop) * 0.28f

                // 底部发热盘（随温度由暖橙渐变为炽红）
                val heaterColor = lerp(palette.secondaryAmber.copy(alpha = 0.45f), palette.error, heatFrac)
                drawRoundRect(
                    color = heaterColor,
                    topLeft = Offset(potLeft + 8.dp.toPx(), potBot + 2.dp.toPx()),
                    size = Size(potW - 16.dp.toPx(), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )

                // 水体填充与起伏水面波
                val waveAmp = (0.8f + heatFrac * 4.5f).dp.toPx()
                val waveFreq = 2f + heatFrac * 2.5f
                val waterPath = Path().apply {
                    moveTo(potLeft + 2.dp.toPx(), potBot)
                    lineTo(potLeft + 2.dp.toPx(), waterTop)
                    val steps = 28
                    for (i in 0..steps) {
                        val frac = i.toFloat() / steps
                        val x = potLeft + 2.dp.toPx() + (potW - 4.dp.toPx()) * frac
                        val y = waterTop + sin(frac * waveFreq * PI + elapsedSec * (3f + heatFrac * 6f)).toFloat() * waveAmp
                        lineTo(x, y)
                    }
                    lineTo(potRight - 2.dp.toPx(), potBot)
                    close()
                }
                val waterCol = if (palette.isDark) Color(0xFF47696B).copy(alpha = 0.45f) else Color(0xFFC4E1E4).copy(alpha = 0.55f)
                drawPath(waterPath, color = waterCol)

                // 上升气泡粒子
                val activeBubbleCount = (8 + (heatFrac * 10f).roundToInt()).coerceIn(8, WATER_BUBBLE_SEEDS.size)
                val riseSpeed = 0.18f + heatFrac * 0.85f
                val baseRadius = (1.5f + heatFrac * 3.8f).dp.toPx()
                val bubbleEdge = if (palette.isDark) Color(0xFFB5E2E6) else Color(0xFF3E787F)

                for (i in 0 until activeBubbleCount) {
                    val seed = WATER_BUBBLE_SEEDS[i]
                    val life = (seed.phaseOffset + elapsedSec * riseSpeed * seed.speedScale) % 1f
                    val bx = potLeft + 10.dp.toPx() + (potW - 20.dp.toPx()) * seed.xFrac +
                        sin(life * 4f * PI + i).toFloat() * (1.5f + heatFrac * 2f).dp.toPx()
                    val by = (potBot - 4.dp.toPx()) - (potBot - waterTop - 6.dp.toPx()) * life
                    val radius = baseRadius * seed.sizeScale * (0.65f + 0.55f * life)
                    val alpha = if (life > 0.88f) (1f - life) / 0.12f else 0.85f

                    if (heatFrac < 0.35f && life > 0.38f) {
                        // 蟹眼阶段细泡多停留在壶底附着/半途消散
                        continue
                    }
                    drawCircle(
                        color = bubbleEdge.copy(alpha = alpha * 0.25f),
                        radius = radius,
                        center = Offset(bx, by),
                    )
                    drawCircle(
                        color = bubbleEdge.copy(alpha = alpha * 0.82f),
                        radius = radius,
                        center = Offset(bx, by),
                        style = Stroke(width = 1.1.dp.toPx()),
                    )
                }

                // 壶壁玻璃外框
                drawRoundRect(
                    color = palette.outline,
                    topLeft = Offset(potLeft, potTop),
                    size = Size(potW, potBot - potTop),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round),
                )

                // 水蒸气（82°C 起逐渐明显）
                if (tempC >= 82f) {
                    val steamAlpha = ((tempC - 82f) / 18f).coerceIn(0.15f, 0.75f)
                    for (k in -1..1) {
                        val sx = w * 0.5f + k * 24.dp.toPx()
                        val sway = sin(elapsedSec * 3.5f + k * 1.4f) * 4.dp.toPx()
                        val steam = Path().apply {
                            moveTo(sx, waterTop - 4.dp.toPx())
                            quadraticTo(sx + sway, potTop + 4.dp.toPx(), sx - sway * 0.5f, 4.dp.toPx())
                        }
                        drawPath(
                            path = steam,
                            color = palette.outline.copy(alpha = steamAlpha),
                            style = Stroke(width = (1.2f + heatFrac * 0.8f).dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            // 快捷档位 + 滑块
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(80f to "80°C 蟹眼", 90f to "90°C 鱼眼", 100f to "100°C 大沸").forEach { (preset, label) ->
                    val selected = kotlin.math.abs(tempC - preset) <= 2f
                    Surface(
                        color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { tempC = preset },
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }

            Slider(
                value = tempC,
                onValueChange = { tempC = it },
                valueRange = 75f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = TeaGoColors.PrimaryContainer,
                    activeTrackColor = TeaGoColors.PrimaryContainer,
                    inactiveTrackColor = TeaGoColors.SurfaceContainerHigh,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
            )

            Surface(
                color = TeaGoColors.SecondaryTint,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stageInfo.third,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.Secondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
        }
    }
}
