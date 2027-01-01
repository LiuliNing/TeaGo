package com.teago.ui.cabinet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.TeaCategory
import com.teago.domain.TeaSampleCatalog.TeaSamplePack
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii

/**
 * 方案 C 新用户示例茶偏好引导与按茶类自由选样弹窗：
 * 支持一键导入「普洱专场（3 款）」或「七大茶类全体验（7 款）」，也支持按单茶类勾兑 1~7 款。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeaSampleOnboardingDialog(
    isFirstLaunch: Boolean,
    existingSampleCount: Int = 0,
    onImportPack: (TeaSamplePack) -> Unit,
    onImportCategories: (Set<TeaCategory>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategories by remember { mutableStateOf<Set<TeaCategory>>(emptySet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TeaGoColors.SurfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = TeaGoIcons.EcoLeaf,
                            contentDescription = null,
                            tint = TeaGoColors.Primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isFirstLaunch) "欢迎来到 TeaGo · 先挑一组示例茶体验" else "导入示例茶体验包",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.Primary,
                    )
                    Text(
                        text = if (existingSampleCount > 0) {
                            "当前已有 $existingSampleCount 款示例茶，选择新包将直接替换示例区，不影响自建茶卡"
                        } else {
                            "零门槛直接体验茶卡档案、国标五因子审评、茶桌多泡计时与茶账本洞察"
                        },
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        lineHeight = 16.sp,
                    )
                }
            }

            // 推荐预设体验包（普洱专场 / 七大茶类全体验）
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "推荐体验包（点击即刻导入）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeaGoColors.TextPrimary,
                )
                TeaSamplePack.entries.forEach { pack ->
                    val recommended = pack == TeaSamplePack.PUERH_SHOWCASE
                    Surface(
                        color = if (recommended) TeaGoColors.PrimaryTint.copy(alpha = 0.45f) else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(TeaGoRadii.Card),
                        border = BorderStroke(
                            1.dp,
                            if (recommended) TeaGoColors.PrimaryContainer.copy(alpha = 0.55f) else TeaGoColors.Border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onImportPack(pack) },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pack.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TeaGoColors.TextPrimary,
                                )
                                Surface(
                                    color = if (recommended) TeaGoColors.PrimaryContainer else TeaGoColors.SecondaryTint,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = pack.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (recommended) Color.White else TeaGoColors.Secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = pack.subtitle,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }

            // 按茶类自由挑选（七大茶类每类 1 款）
            Surface(
                color = TeaGoColors.SurfaceLow,
                shape = RoundedCornerShape(TeaGoRadii.Card),
                border = BorderStroke(1.dp, TeaGoColors.Border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "或按茶类自由挑选（每类 1 款）",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TeaGoColors.TextPrimary,
                        )
                        if (selectedCategories.isNotEmpty()) {
                            Text(
                                text = "已选 ${selectedCategories.size} 类",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        TeaCategory.entries.forEach { category ->
                            val selected = category in selectedCategories
                            val palette = TeaGoCategoryPalette.colorsFor(category)
                            Surface(
                                color = if (selected) palette.background else TeaGoColors.SurfaceCard,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.text else TeaGoColors.Border,
                                ),
                                modifier = Modifier.clickable {
                                    selectedCategories = if (selected) {
                                        selectedCategories - category
                                    } else {
                                        selectedCategories + category
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.text),
                                    )
                                    Text(
                                        text = "${category.shortLabel} · ${sampleShortTitle(category)}",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) palette.text else TeaGoColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        enabled = selectedCategories.isNotEmpty(),
                        onClick = { onImportCategories(selectedCategories) },
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeaGoColors.PrimaryContainer,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                    ) {
                        Text(
                            text = if (selectedCategories.isEmpty()) {
                                "请先点选上方任意茶类"
                            } else {
                                "导入已选 ${selectedCategories.size} 款示例茶"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Text(
                text = "提示：示例茶自带「示例」标记，不参与电脑 Obsidian 同步，也不混入你的真实买茶账本，随时可一键清空。",
                fontSize = 11.sp,
                color = TeaGoColors.TextMuted,
                lineHeight = 16.sp,
            )

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(TeaGoRadii.Control),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                Text(
                    text = if (isFirstLaunch) "暂不导入，自己记第一款茶" else "取消",
                    fontSize = 12.sp,
                    color = TeaGoColors.TextPrimary,
                )
            }
        }
    }
}

private fun sampleShortTitle(category: TeaCategory): String = when (category) {
    TeaCategory.GREEN -> "西湖龙井"
    TeaCategory.WHITE -> "白牡丹"
    TeaCategory.YELLOW -> "君山银针"
    TeaCategory.OOLONG -> "老枞水仙"
    TeaCategory.BLACK -> "古树滇红"
    TeaCategory.DARK -> "金花茯砖"
    TeaCategory.PUERH -> "易武生普"
}
