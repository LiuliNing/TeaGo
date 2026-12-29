package com.teago.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.BuildConfig
import com.teago.data.ai.TeaAiNetworkSecurity
import com.teago.data.ai.TeaAiProviderPreset
import com.teago.data.ai.TeaAiSettings
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * TeaGo 首页设置弹窗：
 * 集成「首页三级喜爱色标自定义」与「AI 拍包装识字多模型配置」。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaAiSettingsDialog(
    currentSettings: TeaAiSettings,
    currentPrefColors: TeaPreferenceColors,
    onDismiss: () -> Unit,
    onSave: (
        baseUrl: String,
        apiKey: String,
        model: String,
        likeArgb: Long,
        neutralArgb: Long,
        dislikeArgb: Long,
    ) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }

    // 喜爱三色编辑状态
    var likeArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.likeArgb) }
    var neutralArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.neutralArgb) }
    var dislikeArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.dislikeArgb) }

    // AI 识图编辑状态
    var baseUrl by remember(currentSettings) { mutableStateOf(currentSettings.visionBaseUrl) }
    var apiKey by remember(currentSettings) { mutableStateOf(currentSettings.visionApiKey) }
    var model by remember(currentSettings) { mutableStateOf(currentSettings.visionModel) }
    var showKey by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }

    val activePreset = TeaAiProviderPreset.fromBaseUrl(
        baseUrl.ifBlank { currentSettings.effectiveBaseUrl },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "TeaGo 设置",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TeaGoColors.TextPrimary,
                )
                Surface(
                    color = TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("喜爱三色标", "AI 包装识图").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                color = if (selected) TeaGoColors.PrimaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (activeTab == 0) {
                    Text(
                        text = "自定义首页茶卡右上角的三级喜爱色标，点击卡片圆点即可一键切换：",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextMuted,
                    )
                    ColorTierPickerRow(
                        label = "一级 · 喜欢",
                        selectedArgb = likeArgb,
                        onSelect = { likeArgb = it },
                    )
                    ColorTierPickerRow(
                        label = "二级 · 一般",
                        selectedArgb = neutralArgb,
                        onSelect = { neutralArgb = it },
                    )
                    ColorTierPickerRow(
                        label = "三级 · 不喜",
                        selectedArgb = dislikeArgb,
                        onSelect = { dislikeArgb = it },
                    )
                    TextButton(
                        onClick = {
                            likeArgb = TeaPreferenceColors.DEFAULT_LIKE_ARGB
                            neutralArgb = TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB
                            dislikeArgb = TeaPreferenceColors.DEFAULT_DISLIKE_ARGB
                        },
                    ) {
                        Text("恢复默认三色（青瓷 / 琥珀 / 朱砂）", fontSize = 11.sp, color = TeaGoColors.Primary)
                    }
                } else {
                    Text(
                        text = if (BuildConfig.VISION_API_KEY.isNotBlank()) {
                            "选择兼容 OpenAI 视觉接口的厂商预设（留空自动回退 local.properties 调试默认值，仅限 https://）："
                        } else {
                            "选择兼容 OpenAI 视觉接口的厂商预设并填写自己的 API Key（仅加密保存于本机且强制 https://）："
                        },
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
                                        urlError = null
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
                        onValueChange = {
                            baseUrl = it
                            urlError = null
                        },
                        singleLine = true,
                        isError = urlError != null,
                        label = { Text("Base URL", fontSize = 11.sp) },
                        placeholder = { Text(currentSettings.effectiveBaseUrl.ifBlank { "https://dashscope.aliyuncs.com/compatible-mode/v1" }, fontSize = 11.sp) },
                        supportingText = urlError?.let { err ->
                            { Text(err, fontSize = 10.sp, color = TeaGoColors.Error) }
                        },
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TeaGoColors.PrimaryContainer,
                            unfocusedBorderColor = TeaGoColors.Border,
                            errorBorderColor = TeaGoColors.Error,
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
                                if (BuildConfig.VISION_API_KEY.isNotBlank()) "已内置调试默认 Key" else "sk-...",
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedUrl = baseUrl.trim()
                    if (trimmedUrl.isNotEmpty() && !TeaAiNetworkSecurity.isValidHttpsBaseUrl(trimmedUrl)) {
                        urlError = "为保护 API Key 安全，Base URL 必须使用 https://"
                        activeTab = 1
                        return@TextButton
                    }
                    onSave(baseUrl, apiKey, model, likeArgb, neutralArgb, dislikeArgb)
                },
            ) {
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

@Composable
private fun ColorTierPickerRow(
    label: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(selectedArgb)),
            )
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TeaPreferenceColors.SWATCH_PALETTE.forEach { (name, argb) ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .then(
                            if (selected) {
                                Modifier.border(2.5.dp, TeaGoColors.TextPrimary, CircleShape)
                            } else {
                                Modifier.border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            },
                        )
                        .clickable { onSelect(argb) },
                )
            }
        }
    }
}
