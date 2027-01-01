package com.teago.ui.beginner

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.hypot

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
 * 盖碗防烫「三指握法」与出汤月牙缝结构图解。
 */
@Composable
fun GaiwanGripDiagram(modifier: Modifier = Modifier) {
    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val noteStyle = remember(palette.textPrimary) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
    }
    val accentStyle = remember(palette.primary) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.primary)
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
                Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "抓碗沿不抓碗肚",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                val cx = size.width * 0.42f
                val cy = size.height * 0.56f
                val bowlR = 46.dp.toPx()
                val stroke = Stroke(width = 2.dp.toPx())

                // 撇口外翻碗沿
                drawCircle(color = palette.primaryTint, radius = bowlR, center = Offset(cx, cy))
                drawCircle(color = palette.primary, radius = bowlR, center = Offset(cx, cy), style = stroke)
                // 内碗壁
                drawCircle(color = palette.surfaceCard, radius = bowlR * 0.78f, center = Offset(cx, cy))
                drawCircle(color = palette.outlineVariant, radius = bowlR * 0.78f, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))

                // 微错开 2mm 的碗盖（向后上方偏移露出一道出汤月牙缝）
                val lidCenter = Offset(cx - 5.dp.toPx(), cy + 6.dp.toPx())
                drawCircle(color = palette.surfaceLow, radius = bowlR * 0.76f, center = lidCenter)
                drawCircle(color = palette.primaryContainer, radius = bowlR * 0.76f, center = lidCenter, style = stroke)
                // 盖钮
                drawCircle(color = palette.primaryContainer, radius = 9.dp.toPx(), center = lidCenter)

                // 月牙缝出水高亮弧
                val gapPath = Path().apply {
                    moveTo(cx + 16.dp.toPx(), cy - 35.dp.toPx())
                    lineTo(cx + 38.dp.toPx(), cy - 52.dp.toPx())
                }
                drawPath(gapPath, color = palette.secondaryAmber, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

                // 三个指位标注点（食指按盖钮；拇指与中指捏外沿左右两侧）
                val indexFinger = lidCenter
                val thumb = Offset(cx - bowlR * 0.92f, cy - bowlR * 0.10f)
                val middleFinger = Offset(cx + bowlR * 0.92f, cy - bowlR * 0.10f)

                listOf(indexFinger, thumb, middleFinger).forEach { pt ->
                    drawCircle(color = palette.secondary, radius = 5.dp.toPx(), center = pt)
                }

                // 文字标注引线
                val t1 = textMeasurer.measure("① 食指轻压盖钮稳住盖子", style = accentStyle)
                drawText(t1, topLeft = Offset(cx + 58.dp.toPx(), 10.dp.toPx()))

                val t2 = textMeasurer.measure("② 拇指 + 中指捏住最凉的外翻碗沿", style = noteStyle)
                drawText(t2, topLeft = Offset(cx + 58.dp.toPx(), cy - 6.dp.toPx()))

                val t3 = textMeasurer.measure("③ 碗盖错开约 2mm 缝，茶汤顺缝倒出不漏叶", style = noteStyle)
                drawText(t3, topLeft = Offset(cx + 58.dp.toPx(), size.height - 28.dp.toPx()))

                drawLine(palette.primary, indexFinger, Offset(cx + 54.dp.toPx(), 18.dp.toPx()), strokeWidth = 1.dp.toPx())
                drawLine(palette.outline, middleFinger, Offset(cx + 54.dp.toPx(), cy + 2.dp.toPx()), strokeWidth = 1.dp.toPx())
                drawLine(palette.secondaryAmber, Offset(cx + 32.dp.toPx(), cy - 42.dp.toPx()), Offset(cx + 54.dp.toPx(), size.height - 20.dp.toPx()), strokeWidth = 1.dp.toPx())
            }

            Text(
                text = "小技巧：倒茶时保持碗口朝前倾斜，热蒸汽往盖缝上方散走，捏碗沿的两根手指几乎不烫。",
                fontSize = 11.sp,
                color = TeaGoColors.TextSecondary,
                lineHeight = 16.sp,
            )
        }
    }
}
