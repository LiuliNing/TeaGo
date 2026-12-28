package com.teago.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus
import com.teago.platform.TeaPhotoEncoder
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File

/** 茶类语义色胶囊，严格避免仅靠颜色传达分类。 */
@Composable
fun TeaCategoryPill(
    category: TeaCategory,
    useShortLabel: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = TeaGoCategoryPalette.colorsFor(category)
    Surface(
        modifier = modifier,
        color = palette.background,
        shape = RoundedCornerShape(TeaGoRadii.Micro),
    ) {
        Text(
            text = if (useShortLabel) category.shortLabel else category.label,
            color = palette.text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** 卡片右侧双轨评分胶囊（国标青瓷绿 vs 个人琥珀金，未评时显示待评）。 */
@Composable
fun DualTrackScoreColumn(
    gbScore: Double?,
    personalScore: Int?,
    modifier: Modifier = Modifier,
) {
    if (gbScore == null && personalScore == null) {
        Surface(
            modifier = modifier,
            color = TeaGoColors.SurfaceContainer,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = "待评",
                color = TeaGoColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        return
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (gbScore != null) {
            Surface(
                color = TeaGoColors.PrimaryTint,
                shape = RoundedCornerShape(8.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("国标", fontSize = 9.sp, color = TeaGoColors.Primary.copy(alpha = 0.85f))
                    Text(
                        text = String.format("%.1f", gbScore),
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 12.sp,
                        color = TeaGoColors.Primary,
                    )
                }
            }
        }
        if (personalScore != null) {
            Surface(
                color = TeaGoColors.SecondaryTint,
                shape = RoundedCornerShape(8.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("喜爱", fontSize = 9.sp, color = TeaGoColors.Secondary.copy(alpha = 0.85f))
                    Text(
                        text = personalScore.toString(),
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 12.sp,
                        color = TeaGoColors.Secondary,
                    )
                }
            }
        }
    }
}

/** 渲染 `media:<sha256>` 本地 WebP 图片；无图片时展示宣纸暖底茶叶占位符。 */
@Composable
fun TeaMediaImage(
    mediaRef: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val context = LocalContext.current
    val file = remember(mediaRef) {
        val sha = TeaPhotoEncoder.extractSha256(mediaRef) ?: return@remember null
        File(File(context.filesDir, "media"), "$sha.webp").takeIf { it.exists() }
    }
    if (file != null) {
        AsyncImage(
            model = file,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(TeaGoColors.SurfaceContainer),
        )
    } else {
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
    }
}

/** 茶品状态显性标签。 */
@Composable
fun TeaStatusChip(status: TeaStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        TeaStatus.DRINKING -> TeaGoColors.PrimaryTint to TeaGoColors.Primary
        TeaStatus.WISHLIST -> TeaGoColors.SecondaryTint to TeaGoColors.Secondary
        TeaStatus.AGING -> TeaGoColors.SurfaceContainer to TeaGoColors.TextSecondary
        TeaStatus.FINISHED -> TeaGoColors.SurfaceLow to TeaGoColors.TextMuted
        TeaStatus.AVOID -> TeaGoColors.ErrorContainer to TeaGoColors.OnErrorContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.16f)),
    ) {
        Text(
            text = status.label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
