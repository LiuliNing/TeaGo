package com.teago.ui.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 顶部「包装照片与 AI 识字（1~2 张正反面）」卡片：
 * 零弹窗直达相机/相册，持久化保存包装图，点击缩略图看大图；
 * 底部收纳折叠式「免费网页 AI 识图导入」兜底入口（复制提示词 + 粘贴 JSON 导入）。
 */
@Composable
fun PackagingOcrCard(
    mediaRefs: List<String>,
    isImportingPhoto: Boolean,
    isRecognizing: Boolean,
    isAiConfigured: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPreviewPhoto: (Int) -> Unit,
    onRemoveMediaRef: (String) -> Unit,
    onRecognize: () -> Unit,
    onCopyManualPrompt: () -> Unit,
    onOpenImportJson: () -> Unit,
) {
    var manualExpanded by remember { mutableStateOf(false) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(TeaGoIcons.Sparkles, contentDescription = null, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(16.dp))
                    Text("包装照片与 AI 识字", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                }
                Text("1~2张正反面，随茶卡保存", fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCaptureCamera,
                    enabled = mediaRefs.size < 2 && !isRecognizing && !isImportingPhoto,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(40.dp),
                ) {
                    Icon(TeaGoIcons.CameraAdd, contentDescription = null, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("拍包装", fontSize = 12.sp, color = TeaGoColors.Primary)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    enabled = mediaRefs.size < 2 && !isRecognizing && !isImportingPhoto,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.weight(1f).height(40.dp),
                ) {
                    Icon(TeaGoIcons.Gallery, contentDescription = null, tint = TeaGoColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("选相册", fontSize = 12.sp, color = TeaGoColors.TextPrimary)
                }
            }

            if (mediaRefs.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    mediaRefs.forEachIndexed { idx, ref ->
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TeaGoColors.SurfaceLow)
                                .clickable { onPreviewPhoto(idx) },
                        ) {
                            TeaMediaImage(
                                mediaRef = ref,
                                contentDescription = "包装图 ${idx + 1}",
                                cornerRadius = 10.dp,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable(enabled = !isRecognizing) { onRemoveMediaRef(ref) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(TeaGoIcons.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                    Button(
                        onClick = onRecognize,
                        enabled = !isRecognizing && !isImportingPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer, contentColor = Color.White),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(if (isRecognizing) "正在识别…" else "AI 识别填表", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isRecognizing || isImportingPhoto) {
                LinearProgressIndicator(
                    color = TeaGoColors.PrimaryContainer,
                    trackColor = TeaGoColors.SurfaceContainer,
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                )
            }
            statusMessage?.let { msg ->
                Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(8.dp)) {
                    Text(msg, fontSize = 11.sp, color = TeaGoColors.Primary, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            errorMessage?.let { err ->
                Surface(color = TeaGoColors.ErrorContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(err, fontSize = 11.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }

            // 折叠式无 Key 网页 AI 兜底入口
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { manualExpanded = !manualExpanded }
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (!isAiConfigured) {
                        "未配 API Key？用免费网页 AI 识图导入"
                    } else {
                        "或用网页 AI 复制提示词 / 粘贴 JSON 导入"
                    },
                    fontSize = 11.sp,
                    fontWeight = if (!isAiConfigured) FontWeight.Medium else FontWeight.Normal,
                    color = if (!isAiConfigured) TeaGoColors.Primary else TeaGoColors.TextMuted,
                )
                Text(
                    text = if (manualExpanded) "收起 ▴" else "展开 ▾",
                    fontSize = 11.sp,
                    color = if (!isAiConfigured) TeaGoColors.Primary else TeaGoColors.TextMuted,
                )
            }
            AnimatedVisibility(visible = manualExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "把包装照发给豆包 / Kimi / ChatGPT 等免费网页版，附带以下提示词生成 JSON 后粘贴回来：",
                        fontSize = 10.sp,
                        color = TeaGoColors.TextSecondary,
                        lineHeight = 14.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCopyManualPrompt,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f).height(36.dp),
                        ) {
                            Text("复制识图提示词", fontSize = 11.sp, color = TeaGoColors.Primary)
                        }
                        OutlinedButton(
                            onClick = onOpenImportJson,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier.weight(1f).height(36.dp),
                        ) {
                            Text("粘贴 JSON 导入", fontSize = 11.sp, color = TeaGoColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

/** Card 04: 可折叠「包装详细标签」（图 2 全部 8 项，AI 识图后自动展开）。 */
@Composable
fun PackagingDetailSectionCard(
    state: TeaCardFormUiState,
    onToggleExpand: () -> Unit,
    onIngredientsChange: (String) -> Unit,
    onProductionLicenseChange: (String) -> Unit,
    onManufacturerChange: (String) -> Unit,
    onManufacturerAddressChange: (String) -> Unit,
    onRawMaterialDateChange: (String) -> Unit,
    onProductionDateChange: (String) -> Unit,
    onShelfLifeChange: (String) -> Unit,
    onStorageConditionChange: (String) -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 5.dp, height = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(TeaGoColors.PrimaryContainer),
                    )
                    Text("包装详细标签", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    if (state.filledDetailCount > 0) {
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "已填 ${state.filledDetailCount}/8",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 10.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (state.isDetailExpanded) "收起" else "展开填写",
                        fontSize = 12.sp,
                        color = TeaGoColors.Primary,
                        fontWeight = FontWeight.Medium,
                    )
                    Text("04", style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextMuted)
                }
            }

            AnimatedVisibility(visible = state.isDetailExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormTextField("配料", state.ingredients, onIngredientsChange, "如：云南大叶种晒青毛茶")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormTextField("原料日期", state.rawMaterialDate, onRawMaterialDateChange, "如：2018年9月18日", Modifier.weight(1f))
                        FormTextField("生产日期", state.productionDate, onProductionDateChange, "如：2022年9月24日", Modifier.weight(1f))
                    }
                    FormTextField("食品生产许可证号", state.productionLicense, onProductionLicenseChange, "如：SC11453092500033")
                    FormTextField("生产厂名", state.manufacturer, onManufacturerChange, "如：双江鼎亿茶业有限公司")
                    FormTextField(
                        label = "生产地址",
                        value = state.manufacturerAddress,
                        onValueChange = onManufacturerAddressChange,
                        placeholder = "印刷完整厂址",
                        singleLine = false,
                        maxLines = 3,
                    )
                    FormTextField("保质期", state.shelfLife, onShelfLifeChange, "如：在符合贮存条件的环境下，适宜长期保存。")
                    FormTextField(
                        label = "贮存条件",
                        value = state.storageCondition,
                        onValueChange = onStorageConditionChange,
                        placeholder = "如：清洁、通风、避光、干燥、无异味条件下存放",
                        singleLine = false,
                        maxLines = 3,
                    )
                }
            }
        }
    }
}

@Composable
fun FormSectionCard(
    title: String,
    number: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 5.dp, height = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                }
                Text(number, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }
            content()
        }
    }
}

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else maxLines,
            isError = isError,
            placeholder = { Text(placeholder, fontSize = 13.sp, color = TeaGoColors.TextMuted.copy(alpha = 0.65f)) },
            supportingText = supportingText?.let { msg -> { Text(msg, fontSize = 11.sp) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(TeaGoRadii.Control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TeaGoColors.SurfaceCard,
                unfocusedContainerColor = TeaGoColors.SurfaceLow,
                focusedBorderColor = TeaGoColors.PrimaryContainer,
                unfocusedBorderColor = TeaGoColors.Border,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
