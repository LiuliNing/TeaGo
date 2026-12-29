package com.teago.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.ui.theme.TeaGoColors

/**
 * 首页茶卡固定 2×2 四图拼凑封面组件：
 * - 四槽位（包装 / 干茶 / 汤色 / 茶底）均为空时显示单格宣纸占位叶标；
 * - 只要有任意 1~4 张图，固定展示 2×2 四宫格（左上包装、右上干茶、左下汤色、右下茶底），
 *   缺图格子采用浅宣纸底展示极简「包 / 干 / 汤 / 底」文字占位。
 */
@Composable
fun TeaQuadPhotoCollage(
    packagingRef: String?,
    dryRef: String?,
    liquorRef: String?,
    leafRef: String?,
    contentDescription: String,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    val hasAny = listOf(packagingRef, dryRef, liquorRef, leafRef).any { !it.isNullOrBlank() }
    if (!hasAny) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(TeaGoColors.SurfaceLow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = TeaGoIcons.EcoLeaf,
                contentDescription = contentDescription,
                tint = TeaGoColors.PrimaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.size(28.dp),
            )
        }
        return
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(TeaGoColors.Border.copy(alpha = 0.45f)),
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            CollageCell(
                mediaRef = packagingRef,
                placeholder = "包",
                contentDescription = "$contentDescription 包装",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CollageCell(
                mediaRef = dryRef,
                placeholder = "干",
                contentDescription = "$contentDescription 干茶",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            CollageCell(
                mediaRef = liquorRef,
                placeholder = "汤",
                contentDescription = "$contentDescription 汤色",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CollageCell(
                mediaRef = leafRef,
                placeholder = "底",
                contentDescription = "$contentDescription 茶底",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun CollageCell(
    mediaRef: String?,
    placeholder: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    if (!mediaRef.isNullOrBlank()) {
        TeaMediaImage(
            mediaRef = mediaRef,
            contentDescription = contentDescription,
            cornerRadius = 0.dp,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(TeaGoColors.SurfaceLow),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = placeholder,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TeaGoColors.TextMuted.copy(alpha = 0.7f),
            )
        }
    }
}
