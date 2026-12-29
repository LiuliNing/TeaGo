package com.teago.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.teago.ui.theme.TeaGoColors
import kotlin.math.roundToInt

/**
 * 宣纸青瓷圆点式滑块（高保真还原 Stitch `03-tasting-evaluation` 原型）：
 * 6dp 圆角轨道 + 纯色圆形拇指（18dp + 2dp 白色描边与轻投影），替代 Material3 默认竖条滑块。
 */
@Composable
fun TeaGoCircleSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: IntRange,
    activeColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = TeaGoColors.SurfaceContainerHigh,
) {
    val min = valueRange.first
    val max = valueRange.last.coerceAtLeast(min + 1)
    val clamped = value.coerceIn(min, max)
    val currentOnChange by rememberUpdatedState(onValueChange)
    var widthPx by remember { mutableIntStateOf(0) }

    fun mapOffsetToValue(xPx: Float, totalWidthPx: Int): Int {
        if (totalWidthPx <= 0) return clamped
        val thumbRadiusEstimate = totalWidthPx * 0.03f
        val usable = (totalWidthPx - thumbRadiusEstimate * 2).coerceAtLeast(1f)
        val frac = ((xPx - thumbRadiusEstimate) / usable).coerceIn(0f, 1f)
        return (min + (max - min) * frac).roundToInt().coerceIn(min, max)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(min, max) {
                detectTapGestures { offset ->
                    currentOnChange(mapOffsetToValue(offset.x, widthPx))
                }
            }
            .pointerInput(min, max) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    currentOnChange(mapOffsetToValue(change.position.x, widthPx))
                }
            },
    ) {
        val trackHeight = 6.dp.toPx()
        val thumbRadius = 9.dp.toPx()
        val borderWidth = 2.dp.toPx()
        val centerY = size.height / 2f
        val usableWidth = (size.width - thumbRadius * 2).coerceAtLeast(1f)
        val fraction = (clamped - min).toFloat() / (max - min).toFloat()
        val thumbCenterX = thumbRadius + usableWidth * fraction

        // 背景轨道
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
            size = Size(usableWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
        )

        // 已激活轨道
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
            size = Size((thumbCenterX - thumbRadius).coerceAtLeast(0f), trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
        )

        // 轻阴影
        drawCircle(
            color = activeColor.copy(alpha = 0.24f),
            radius = thumbRadius + 2.dp.toPx(),
            center = Offset(thumbCenterX, centerY + 1.dp.toPx()),
        )

        // 白色外描边环
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(thumbCenterX, centerY),
        )

        // 实心圆点拇指
        drawCircle(
            color = activeColor,
            radius = (thumbRadius - borderWidth).coerceAtLeast(2.dp.toPx()),
            center = Offset(thumbCenterX, centerY),
        )
    }
}
