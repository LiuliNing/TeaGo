package com.teago.ui.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.prefs.TeaSurfaceTone
import com.teago.data.prefs.TeaThemeMode
import com.teago.data.prefs.TeaThemePreset
import com.teago.data.prefs.TeaThemeSettings
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.LocalTeaGoPalette
import com.teago.ui.theme.TeaGoCategoryPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoStatusPalette
import com.teago.ui.theme.TeaGoTypographyTokens
import com.teago.ui.theme.buildTeaGoPalette
import com.teago.ui.theme.colorToHsvTriple
import com.teago.ui.theme.formatColorHex
import com.teago.ui.theme.hsvToComposeColor
import com.teago.ui.theme.isValidHexColor
import com.teago.ui.theme.parseHexColor

private val QUICK_TEA_SWATCHES = listOf(
    "#2F664E",
    "#9A5518",
    "#A63A32",
    "#2B5B84",
    "#6E3E4F",
    "#3F4A47",
    "#0F766E",
    "#6D4C41",
)

/**
 * 全屏设置页「外观配色」分段：
 * 1. 实时迷你茶卡预览；
 * 2. 显示模式（浅色 / 深色「墨松茶室」/ 跟随系统）与 6 套预设 + 自定义 HSV/HEX 调节器；
 * 3. 页面底色风格（宣纸暖白 / 素雅纯净 / 主色微染）与一键恢复默认。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaThemeSettingsSection(
    settings: TeaThemeSettings,
    onUpdateSettings: (persist: Boolean, (TeaThemeSettings) -> TeaThemeSettings) -> Unit,
    onResetDefaults: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalTeaGoPalette.current.isDark

    // 1. 实时效果预览卡
    ThemeLivePreviewCard(settings = settings)

    // 2. 显示模式与预设配色方案
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("显示模式与茶席配色", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Text(
                    "支持「墨松茶室」深色模式、6 套东方茶席预设与任意主色实时派生",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                    lineHeight = 15.sp,
                )
            }

            // 显示模式三选一
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("显示模式", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeaThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Surface(
                            color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(
                                1.dp,
                                if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(TeaGoRadii.Control))
                                .clickable {
                                    onUpdateSettings(true) { it.copy(themeMode = mode) }
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))

            // 预设配色方案 2 列网格
            Text("预设配色方案", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
            val presetRows = remember { TeaThemePreset.entries.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = settings.preset == preset
                            val previewPalette = remember(
                                preset,
                                settings.customPrimaryHex,
                                settings.surfaceTone,
                                isDark,
                            ) {
                                buildTeaGoPalette(
                                    preset = preset,
                                    customPrimaryHex = settings.customPrimaryHex,
                                    surfaceTone = settings.surfaceTone,
                                    isDark = isDark,
                                )
                            }
                            Surface(
                                color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(TeaGoRadii.Control))
                                    .clickable {
                                        onUpdateSettings(true) { it.copy(preset = preset) }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    // 3 色圆点预览
                                    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                        SwatchDot(color = previewPalette.primaryContainer, borderColor = TeaGoColors.Border)
                                        SwatchDot(color = previewPalette.primaryTint, borderColor = TeaGoColors.Border)
                                        SwatchDot(color = previewPalette.background, borderColor = TeaGoColors.Border)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) TeaGoColors.Primary else TeaGoColors.TextPrimary,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = preset.desc,
                                            fontSize = 10.sp,
                                            color = TeaGoColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = TeaGoIcons.Check,
                                            contentDescription = "已选中",
                                            tint = TeaGoColors.Primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (rowPresets.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 自定义主色调节器
            if (settings.preset == TeaThemePreset.CUSTOM) {
                CustomPrimaryColorEditor(
                    currentHex = settings.customPrimaryHex,
                    onLiveHexChange = { hex ->
                        onUpdateSettings(false) { it.copy(customPrimaryHex = hex) }
                    },
                    onCommitHexChange = { hex ->
                        onUpdateSettings(true) { it.copy(customPrimaryHex = hex) }
                    },
                    onNotify = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                )
            }
        }
    }

    // 3. 页面底色风格与重置
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("页面底色风格", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                Text("控制页面画布与次级卡片底色的冷暖与浸染程度", fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TeaSurfaceTone.entries.forEach { tone ->
                    val selected = settings.surfaceTone == tone
                    Surface(
                        color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(
                            1.dp,
                            if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(TeaGoRadii.Control))
                            .clickable {
                                onUpdateSettings(true) { it.copy(surfaceTone = tone) }
                            },
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                            Text(
                                text = tone.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else TeaGoColors.TextPrimary,
                            )
                            Text(
                                text = tone.desc,
                                fontSize = 10.sp,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else TeaGoColors.TextMuted,
                            )
                        }
                    }
                }
            }

            if (!settings.isDefault) {
                HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                OutlinedButton(
                    onClick = {
                        onResetDefaults()
                        Toast.makeText(context, "已恢复默认宣纸青瓷配色", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                ) {
                    Text(
                        text = "恢复默认宣纸青瓷配色",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(settings: TeaThemeSettings) {
    val categoryColors = TeaGoCategoryPalette.colorsFor(TeaCategory.OOLONG)
    val statusColors = TeaGoStatusPalette.colorsFor(TeaStatus.DRINKING)

    Surface(
        color = TeaGoColors.Background,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "实时预览 · ${settings.preset.label}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TeaGoColors.TextMuted,
                )
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(TeaGoRadii.Micro),
                ) {
                    Text(
                        text = settings.surfaceTone.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            // 迷你茶卡预览
            Surface(
                color = TeaGoColors.SurfaceCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "武夷老枞水仙",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TeaGoColors.TextPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(color = categoryColors.background, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = TeaCategory.OOLONG.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = categoryColors.text,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Surface(color = statusColors.softBackground, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = TeaStatus.DRINKING.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColors.accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(TeaGoRadii.Micro)) {
                            Text(
                                text = "国标 91.5",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        Surface(color = TeaGoColors.SecondaryTint, shape = RoundedCornerShape(TeaGoRadii.Micro)) {
                            Text(
                                text = "¥1.80/g · ¥9.0/泡",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Secondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(TeaGoColors.PrimaryTint),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(TeaGoColors.PrimaryContainer),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = TeaGoColors.PrimaryContainer,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+ 新增品饮评测",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                        Surface(
                            color = TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "编辑茶卡",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TeaGoColors.TextPrimary,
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
private fun CustomPrimaryColorEditor(
    currentHex: String,
    onLiveHexChange: (String) -> Unit,
    onCommitHexChange: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val parsedColor = remember(currentHex) {
        parseHexColor(currentHex, Color(0xFF2F664E))
    }
    val (initH, initS, initV) = remember(parsedColor) {
        colorToHsvTriple(parsedColor)
    }
    var hue by remember(currentHex) { mutableFloatStateOf(initH) }
    var sat by remember(currentHex) { mutableFloatStateOf(initS.coerceIn(0.15f, 0.90f)) }
    var value by remember(currentHex) { mutableFloatStateOf(initV.coerceIn(0.28f, 0.72f)) }
    var hexInput by remember(currentHex) { mutableStateOf(currentHex.uppercase()) }

    val sliderColor = hsvToComposeColor(hue, sat, value)
    val sliderHex = formatColorHex(sliderColor)

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "自定义主色（自动派生整套浅/深色盘）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeaGoColors.TextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(sliderColor)
                            .border(1.dp, TeaGoColors.Border, CircleShape),
                    )
                    Text(
                        text = sliderHex,
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                    )
                }
            }

            // 茶席快捷色点
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                QUICK_TEA_SWATCHES.forEach { hex ->
                    val swatchColor = parseHexColor(hex, Color(0xFF2F664E))
                    val isCurrent = currentHex.equals(hex, ignoreCase = true)
                    Surface(
                        color = swatchColor,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = if (isCurrent) 2.5.dp else 1.dp,
                            color = if (isCurrent) TeaGoColors.TextPrimary else TeaGoColors.Border,
                        ),
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                hexInput = hex
                                onCommitHexChange(hex)
                            },
                    ) {}
                }
            }

            // HSV 三轴微调滑块
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "色相 ${hue.toInt()}°",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Slider(
                    value = hue,
                    onValueChange = { next ->
                        hue = next
                        val nextHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                        hexInput = nextHex
                        onLiveHexChange(nextHex)
                    },
                    onValueChangeFinished = {
                        val finalHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                        onCommitHexChange(finalHex)
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = sliderColor,
                        activeTrackColor = sliderColor,
                    ),
                )

                Text(
                    text = "饱和度 ${(sat * 100).toInt()}%  ·  明度 ${(value * 100).toInt()}%",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Slider(
                        value = sat,
                        onValueChange = { next ->
                            sat = next
                            val nextHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                            hexInput = nextHex
                            onLiveHexChange(nextHex)
                        },
                        onValueChangeFinished = {
                            val finalHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                            onCommitHexChange(finalHex)
                        },
                        valueRange = 0.15f..0.90f,
                        colors = SliderDefaults.colors(
                            thumbColor = sliderColor,
                            activeTrackColor = sliderColor,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Slider(
                        value = value,
                        onValueChange = { next ->
                            value = next
                            val nextHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                            hexInput = nextHex
                            onLiveHexChange(nextHex)
                        },
                        onValueChangeFinished = {
                            val finalHex = formatColorHex(hsvToComposeColor(hue, sat, value))
                            onCommitHexChange(finalHex)
                        },
                        valueRange = 0.28f..0.72f,
                        colors = SliderDefaults.colors(
                            thumbColor = sliderColor,
                            activeTrackColor = sliderColor,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // HEX 输入与应用
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it.take(7).uppercase() },
                    label = { Text("HEX 色值 (#RRGGBB)", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TeaGoColors.SurfaceCard,
                        unfocusedContainerColor = TeaGoColors.SurfaceCard,
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val normalized = hexInput.trim().let { if (it.startsWith("#")) it else "#$it" }.uppercase()
                        if (isValidHexColor(normalized)) {
                            hexInput = normalized
                            onCommitHexChange(normalized)
                            onNotify("已应用自定义主色 $normalized")
                        } else {
                            onNotify("请输入合法 6 位 HEX 色值，例如 #2F664E")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TeaGoColors.PrimaryContainer,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("应用", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SwatchDot(color: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, borderColor, CircleShape),
    )
}
