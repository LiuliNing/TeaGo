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
import com.teago.data.ai.TeaAiChatProviderPreset
import com.teago.data.ai.TeaAiNetworkSecurity
import com.teago.data.ai.TeaAiProviderPreset
import com.teago.data.ai.TeaAiSettings
import com.teago.data.prefs.TeaPreferenceColors
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * TeaGo 设置弹窗：
 * 集成「口碑四色标自定义」「识图模型 (Vision)」「问茶模型 (DeepSeek 文本 + 多维度提示词)」。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaAiSettingsDialog(
    currentSettings: TeaAiSettings,
    currentPrefColors: TeaPreferenceColors,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onSave: (
        visionBaseUrl: String,
        visionApiKey: String,
        visionModel: String,
        chatBaseUrl: String,
        chatApiKey: String,
        chatModel: String,
        chatSystemPrompt: String,
        mustBuyArgb: Long,
        dailyArgb: Long,
        neutralArgb: Long,
        avoidArgb: Long,
    ) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    // 口碑四色编辑状态
    var mustBuyArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.mustBuyArgb) }
    var dailyArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.dailyArgb) }
    var neutralArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.neutralArgb) }
    var avoidArgb by remember(currentPrefColors) { mutableLongStateOf(currentPrefColors.avoidArgb) }

    // AI 识图编辑状态
    var baseUrl by remember(currentSettings) { mutableStateOf(currentSettings.visionBaseUrl) }
    var apiKey by remember(currentSettings) { mutableStateOf(currentSettings.visionApiKey) }
    var model by remember(currentSettings) { mutableStateOf(currentSettings.visionModel) }
    var showKey by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }

    // AI 问茶（DeepSeek）文本通道编辑状态
    var chatBaseUrl by remember(currentSettings) { mutableStateOf(currentSettings.chatBaseUrl) }
    var chatApiKey by remember(currentSettings) { mutableStateOf(currentSettings.chatApiKey) }
    var chatModel by remember(currentSettings) { mutableStateOf(currentSettings.chatModel) }
    var chatSystemPrompt by remember(currentSettings) {
        mutableStateOf(currentSettings.chatSystemPrompt.ifBlank { TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT })
    }
    var showChatKey by remember { mutableStateOf(false) }
    var chatUrlError by remember { mutableStateOf<String?>(null) }

    val activePreset = TeaAiProviderPreset.fromBaseUrl(
        baseUrl.ifBlank { currentSettings.effectiveBaseUrl },
    )
    val activeChatPreset = TeaAiChatProviderPreset.fromBaseUrl(
        chatBaseUrl.ifBlank { TeaAiSettings.DEFAULT_CHAT_BASE_URL },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TeaGo 设置",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                    )
                    Surface(color = TeaGoColors.SurfaceContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 10.sp,
                            color = TeaGoColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Surface(
                    color = TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("口碑四色", "识图模型", "问茶(DS)").forEachIndexed { idx, label ->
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
                                        fontSize = 11.sp,
                                        maxLines = 1,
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
                when (activeTab) {
                    0 -> {
                        Text(
                            text = "自定义首页与评茶页的四档主观口碑色标（必囤 / 口粮 / 无感 / 避坑）：",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextMuted,
                        )
                        ColorTierPickerRow("一档 · 必囤", mustBuyArgb) { mustBuyArgb = it }
                        ColorTierPickerRow("二档 · 口粮", dailyArgb) { dailyArgb = it }
                        ColorTierPickerRow("三档 · 无感", neutralArgb) { neutralArgb = it }
                        ColorTierPickerRow("四档 · 避坑", avoidArgb) { avoidArgb = it }
                        TextButton(
                            onClick = {
                                mustBuyArgb = TeaPreferenceColors.DEFAULT_MUST_BUY_ARGB
                                dailyArgb = TeaPreferenceColors.DEFAULT_DAILY_ARGB
                                neutralArgb = TeaPreferenceColors.DEFAULT_NEUTRAL_ARGB
                                avoidArgb = TeaPreferenceColors.DEFAULT_AVOID_ARGB
                            },
                        ) {
                            Text("恢复默认四色（青瓷 / 琥珀 / 浅黛 / 朱砂）", fontSize = 11.sp, color = TeaGoColors.Primary)
                        }
                    }
                    1 -> {
                        Text(
                            text = if (BuildConfig.VISION_API_KEY.isNotBlank()) {
                                "专供拍包装填表与快速识茶（留空回退调试默认值，仅限 https://）："
                            } else {
                                "专供拍包装填表与快速识茶（加密保存在本机，仅限 https://）："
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
                                        border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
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
                            supportingText = urlError?.let { err -> { Text(err, fontSize = 10.sp, color = TeaGoColors.Error) } },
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
                                Text(if (BuildConfig.VISION_API_KEY.isNotBlank()) "已内置调试默认 Key" else "sk-...", fontSize = 11.sp)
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
                    else -> {
                        Text(
                            text = "专供全局「AI 问茶」、茶情速查与冲泡排障（默认推荐 DeepSeek；若均留空则自动复用识图配置）：",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextMuted,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TeaAiChatProviderPreset.entries.forEach { preset ->
                                val selected = preset == activeChatPreset
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable {
                                        if (preset.defaultBaseUrl.isNotEmpty()) {
                                            chatBaseUrl = preset.defaultBaseUrl
                                            chatUrlError = null
                                            preset.chatModels.firstOrNull()?.let { chatModel = it.id }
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

                        if (activeChatPreset.chatModels.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                activeChatPreset.chatModels.forEach { opt ->
                                    val selected = chatModel.trim() == opt.id
                                    Surface(
                                        color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                                        modifier = Modifier.clickable { chatModel = opt.id },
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
                            value = chatBaseUrl,
                            onValueChange = {
                                chatBaseUrl = it
                                chatUrlError = null
                            },
                            singleLine = true,
                            isError = chatUrlError != null,
                            label = { Text("问茶 Base URL", fontSize = 11.sp) },
                            placeholder = { Text(TeaAiSettings.DEFAULT_CHAT_BASE_URL, fontSize = 11.sp) },
                            supportingText = chatUrlError?.let { err -> { Text(err, fontSize = 10.sp, color = TeaGoColors.Error) } },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TeaGoColors.PrimaryContainer,
                                unfocusedBorderColor = TeaGoColors.Border,
                                errorBorderColor = TeaGoColors.Error,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = chatApiKey,
                            onValueChange = { chatApiKey = it },
                            singleLine = true,
                            label = { Text("问茶 API Key（DeepSeek Key）", fontSize = 11.sp) },
                            placeholder = {
                                Text(
                                    if (currentSettings.isConfigured) "留空默认复用识图 Key" else "sk-...",
                                    fontSize = 11.sp,
                                )
                            },
                            visualTransformation = if (showChatKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showChatKey = !showChatKey }) {
                                    Text(if (showChatKey) "隐藏" else "显示", fontSize = 11.sp, color = TeaGoColors.Primary)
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
                            value = chatModel,
                            onValueChange = { chatModel = it },
                            singleLine = true,
                            label = { Text("问茶模型 (Chat Model)", fontSize = 11.sp) },
                            placeholder = { Text(TeaAiSettings.DEFAULT_CHAT_MODEL, fontSize = 11.sp) },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TeaGoColors.PrimaryContainer,
                                unfocusedBorderColor = TeaGoColors.Border,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("多维度专业评茶师提示词", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                            Text(
                                text = "恢复专业默认",
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.clickable {
                                    chatSystemPrompt = TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT
                                },
                            )
                        }
                        OutlinedTextField(
                            value = chatSystemPrompt,
                            onValueChange = { chatSystemPrompt = it },
                            minLines = 3,
                            maxLines = 5,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TeaGoColors.PrimaryContainer,
                                unfocusedBorderColor = TeaGoColors.Border,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedVisionUrl = baseUrl.trim()
                    if (trimmedVisionUrl.isNotEmpty() && !TeaAiNetworkSecurity.isValidHttpsBaseUrl(trimmedVisionUrl)) {
                        urlError = "为保护 API Key 安全，Base URL 必须使用 https://"
                        activeTab = 1
                        return@TextButton
                    }
                    val trimmedChatUrl = chatBaseUrl.trim()
                    if (trimmedChatUrl.isNotEmpty() && !TeaAiNetworkSecurity.isValidHttpsBaseUrl(trimmedChatUrl)) {
                        chatUrlError = "为保护 API Key 安全，Base URL 必须使用 https://"
                        activeTab = 2
                        return@TextButton
                    }
                    val storedPrompt = if (chatSystemPrompt.trim() == TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT.trim()) {
                        ""
                    } else {
                        chatSystemPrompt.trim()
                    }
                    onSave(
                        baseUrl,
                        apiKey,
                        model,
                        chatBaseUrl,
                        chatApiKey,
                        chatModel,
                        storedPrompt,
                        mustBuyArgb,
                        dailyArgb,
                        neutralArgb,
                        avoidArgb,
                    )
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
            TeaPreferenceColors.SWATCH_PALETTE.forEach { (_, argb) ->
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
