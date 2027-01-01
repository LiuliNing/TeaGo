package com.teago.ui.beginner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
 * 交互式俯视茶席摆台图：点选席上任意器皿位置，立刻选中对应条目联动上方 3D/矢量舞台与讲解卡。
 */
@Composable
fun InteractiveTeaTableMap(
    vessels: List<BeginnerVesselItem>,
    selectedVesselId: String,
    onSelectVessel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val normalTextStyle = remember(palette.textSecondary) {
        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
    }
    val activeTextStyle = remember(palette.primary) {
        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.primary)
    }
    val zoneHintStyle = remember(palette.textMuted) {
        TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Normal, color = palette.textMuted)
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
                Text("茶席俯视摆台（点哪件讲哪件）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Text("左简泡 · 中功夫 · 右工具", fontSize = 10.sp, color = TeaGoColors.TextMuted)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .pointerInput(vessels) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            // 优先匹配小半径的具体器皿，再匹配较大的茶盘壶承底座
                            val hit = vessels
                                .sortedBy { it.tableZone.radius }
                                .firstOrNull { item ->
                                    val zx = item.tableZone.x * w
                                    val zy = item.tableZone.y * h
                                    val hitR = (item.tableZone.radius * minOf(w, h)).coerceAtLeast(24.dp.toPx())
                                    hypot(offset.x - zx, offset.y - zy) <= hitR
                                }
                            if (hit != null) {
                                onSelectVessel(hit.id)
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                // 左区：日常简泡区虚线框
                drawRoundRect(
                    color = palette.surfaceLow,
                    topLeft = Offset(w * 0.03f, h * 0.06f),
                    size = Size(w * 0.27f, h * 0.88f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.border,
                    topLeft = Offset(w * 0.03f, h * 0.06f),
                    size = Size(w * 0.27f, h * 0.88f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = dash),
                )

                // 右区：功夫茶席桌垫背景
                drawRoundRect(
                    color = palette.surfaceLow.copy(alpha = 0.72f),
                    topLeft = Offset(w * 0.33f, h * 0.06f),
                    size = Size(w * 0.64f, h * 0.88f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = palette.border,
                    topLeft = Offset(w * 0.33f, h * 0.06f),
                    size = Size(w * 0.64f, h * 0.88f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )

                val lazyHint = textMeasurer.measure("懒人单杯区", style = zoneHintStyle)
                drawText(lazyHint, topLeft = Offset(w * 0.06f, h * 0.09f))

                // 先绘制较大底托（tea_tray），再绘制各器皿节点避免覆盖
                val ordered = vessels.sortedByDescending { it.tableZone.radius }
                for (item in ordered) {
                    val active = item.id == selectedVesselId
                    val cx = item.tableZone.x * w
                    val cy = item.tableZone.y * h
                    val r = (item.tableZone.radius * minOf(w, h) * 0.86f).coerceIn(13.dp.toPx(), 34.dp.toPx())

                    if (item.id == "tea_tray") {
                        drawRoundRect(
                            color = if (active) palette.primaryTint else palette.surfaceCard.copy(alpha = 0.75f),
                            topLeft = Offset(cx - r * 1.45f, cy - r * 1.05f),
                            size = Size(r * 2.9f, r * 2.1f),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                        )
                        drawRoundRect(
                            color = if (active) palette.primary else palette.outlineVariant,
                            topLeft = Offset(cx - r * 1.45f, cy - r * 1.05f),
                            size = Size(r * 2.9f, r * 2.1f),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = if (active) 2.dp.toPx() else 1.dp.toPx(), pathEffect = if (active) null else dash),
                        )
                    } else {
                        if (active) {
                            drawCircle(
                                color = palette.primaryContainer.copy(alpha = 0.18f),
                                radius = r + 5.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }
                        drawCircle(
                            color = if (active) palette.primaryTint else palette.surfaceCard,
                            radius = r,
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            color = if (active) palette.primary else palette.outlineVariant,
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = if (active) 2.dp.toPx() else 1.2.dp.toPx()),
                        )
                        // 器皿简化俯视轮廓细节
                        when (item.id) {
                            "gaiwan" -> drawCircle(
                                color = if (active) palette.primary else palette.outline,
                                radius = r * 0.34f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                            "zisha", "kettle" -> drawLine(
                                color = if (active) palette.primary else palette.outline,
                                start = Offset(cx - r * 0.6f, cy),
                                end = Offset(cx - r * 1.25f, cy - r * 0.25f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            "strainer" -> drawLine(
                                color = if (active) palette.primary else palette.outline,
                                start = Offset(cx + r * 0.7f, cy),
                                end = Offset(cx + r * 1.4f, cy),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    val labelY = if (item.id == "tea_tray") cy + r * 1.08f else cy + r + 2.dp.toPx()
                    val m = textMeasurer.measure(item.tableZone.shortLabel, style = if (active) activeTextStyle else normalTextStyle)
                    drawText(
                        m,
                        topLeft = Offset(
                            (cx - m.size.width / 2f).coerceIn(4.dp.toPx(), w - m.size.width - 4.dp.toPx()),
                            labelY.coerceAtMost(h - m.size.height - 2.dp.toPx()),
                        ),
                    )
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
