package com.teago.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.ai.TeaAiProviderPreset
import com.teago.data.ai.TeaAiSettings
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 轻量 AI 视觉识图配置弹窗（沿用 WalkGo 多厂商预设，支持 local.properties 默认值回退）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaAiSettingsDialog(
    currentSettings: TeaAiSettings,
    onDismiss: () -> Unit,
    onSave: (baseUrl: String, apiKey: String, model: String) -> Unit,
) {
    var baseUrl by remember(currentSettings) { mutableStateOf(currentSettings.visionBaseUrl) }
    var apiKey by remember(currentSettings) { mutableStateOf(currentSettings.visionApiKey) }
    var model by remember(currentSettings) { mutableStateOf(currentSettings.visionModel) }
    var showKey by remember { mutableStateOf(false) }

    val activePreset = TeaAiProviderPreset.fromBaseUrl(
        baseUrl.ifBlank { currentSettings.effectiveBaseUrl },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = {
            Text(
                text = "AI 拍包装识字配置",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "选择兼容 OpenAI 视觉接口的厂商预设（留空时自动回退 local.properties 默认值）：",
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TeaAiProviderPreset.entries.forEach { preset ->
                        val selected = preset == activePreset
                        Surface(
                            color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable {
                                if (preset.defaultBaseUrl.isNotEmpty()) {
                                    baseUrl = preset.defaultBaseUrl
                                    preset.visionModels.firstOrNull()?.let { model = it.id }
                                }
                            },
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                if (activePreset.visionModels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        activePreset.visionModels.forEach { opt ->
                            val selected = model.trim() == opt.id
                            Surface(
                                color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                                ),
                                modifier = Modifier.clickable { model = opt.id },
                            ) {
                                Text(
                                    text = "${opt.id} · ${opt.label}",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 10.sp,
                                    color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    singleLine = true,
                    label = { Text("Base URL", fontSize = 11.sp) },
                    placeholder = { Text(currentSettings.effectiveBaseUrl.ifBlank { "https://dashscope.aliyuncs.com/compatible-mode/v1" }, fontSize = 11.sp) },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    singleLine = true,
                    label = { Text("API Key", fontSize = 11.sp) },
                    placeholder = {
                        Text(
                            if (currentSettings.effectiveApiKey.isNotBlank()) "已内置 local.properties 默认 Key" else "sk-...",
                            fontSize = 11.sp,
                        )
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "隐藏" else "显示", fontSize = 11.sp, color = TeaGoColors.Primary)
                        }
                    },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    singleLine = true,
                    label = { Text("视觉模型 (Vision Model)", fontSize = 11.sp) },
                    placeholder = { Text(currentSettings.effectiveModel.ifBlank { "qwen-vl-plus / deepseek-flash" }, fontSize = 11.sp) },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(baseUrl, apiKey, model) }) {
                Text("保存", fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TeaGoColors.TextSecondary)
            }
        },
    )
}
