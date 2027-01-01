package com.teago.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.BuildConfig
import com.teago.data.ai.TeaAiChatProviderPreset
import com.teago.data.ai.TeaAiNetworkSecurity
import com.teago.data.ai.TeaAiProviderPreset
import com.teago.data.ai.TeaAiSettings
import com.teago.data.prefs.TeaThemeSettings
import com.teago.data.repository.TeaRepository
import com.teago.data.update.TeaAppUpdateUiState
import com.teago.data.update.TeaUpdateDownloadPhase
import com.teago.data.update.TeaUpdatePolicy
import com.teago.domain.TeaReleaseNotesCatalog
import com.teago.domain.TeaSampleCatalog
import com.teago.domain.isSample
import com.teago.ui.cabinet.TeaSampleOnboardingDialog
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val URL_WEBSITE = "https://liulining.github.io/TeaGo/"
private const val URL_GITHUB = "https://github.com/LiuliNing/TeaGo"
private const val URL_CNB_RELEASES = TeaUpdatePolicy.DEFAULT_CNB_RELEASES_URL
private const val URL_RELEASES = "https://github.com/LiuliNing/TeaGo/releases/latest"

/**
 * TeaGo 全屏设置与关于中心：
 * - 分段 0「AI 配置」：双通道配置（识图 Vision + 问茶 DeepSeek 与多维度评茶师提示词）；
 * - 分段 1「外观配色」：浅/深色「墨松茶室」、6 套茶席预设、自定义主色 HSV/HEX 与页面底色风格；
 * - 分段 2「关于 TeaGo」：品牌简介、本地数据概览与安全清缓存、产品向版本历程、参考国标、书目致谢与隐私声明、项目外链与 GPL-3.0 协议。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeaSettingsScreen(
    currentSettings: TeaAiSettings,
    themeSettings: TeaThemeSettings,
    teaRepository: TeaRepository,
    updateState: TeaAppUpdateUiState = TeaAppUpdateUiState(),
    initialSection: Int = 0,
    initialAiChannel: Int = 0,
    onBack: () -> Unit,
    onCheckAppUpdate: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onSaveAiSettings: (
        visionBaseUrl: String,
        visionApiKey: String,
        visionModel: String,
        chatBaseUrl: String,
        chatApiKey: String,
        chatModel: String,
        chatSystemPrompt: String,
    ) -> Unit,
    onUpdateThemeSettings: (persist: Boolean, (TeaThemeSettings) -> TeaThemeSettings) -> Unit,
    onResetThemeDefaults: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 2)) }
    var activeAiChannel by remember(initialAiChannel) { mutableIntStateOf(initialAiChannel.coerceIn(0, 1)) }

    // 识图模型状态
    var visionBaseUrl by remember(currentSettings) { mutableStateOf(currentSettings.visionBaseUrl) }
    var visionApiKey by remember(currentSettings) { mutableStateOf(currentSettings.visionApiKey) }
    var visionModel by remember(currentSettings) { mutableStateOf(currentSettings.visionModel) }
    var showVisionKey by remember { mutableStateOf(false) }
    var visionUrlError by remember { mutableStateOf<String?>(null) }

    // 问茶模型状态
    var chatBaseUrl by remember(currentSettings) { mutableStateOf(currentSettings.chatBaseUrl) }
    var chatApiKey by remember(currentSettings) { mutableStateOf(currentSettings.chatApiKey) }
    var chatModel by remember(currentSettings) { mutableStateOf(currentSettings.chatModel) }
    var chatSystemPrompt by remember(currentSettings) {
        mutableStateOf(currentSettings.chatSystemPrompt.ifBlank { TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT })
    }
    var showChatKey by remember { mutableStateOf(false) }
    var chatUrlError by remember { mutableStateOf<String?>(null) }

    // 关于页本地数据与版本展开状态
    val activeTeas by teaRepository.observeActiveTeas().collectAsStateWithLifecycle(initialValue = emptyList())
    val allTastings by teaRepository.observeAllTastings().collectAsStateWithLifecycle(initialValue = emptyList())
    var mediaBytes by remember { mutableLongStateOf(0L) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }
    var showSampleSheet by remember { mutableStateOf(false) }
    var expandedVersion by remember {
        mutableStateOf(TeaReleaseNotesCatalog.releases.firstOrNull()?.version)
    }

    LaunchedEffect(activeSection) {
        if (activeSection == 2) {
            val (mSize, cSize) = withContext(Dispatchers.IO) {
                dirSizeBytes(File(context.filesDir, "media")) to dirSizeBytes(context.cacheDir)
            }
            mediaBytes = mSize
            cacheBytes = cSize
        }
    }

    Scaffold(
        containerColor = TeaGoColors.Background,
        topBar = {
            Surface(color = TeaGoColors.Surface, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                                Icon(TeaGoIcons.ArrowBack, contentDescription = "返回", tint = TeaGoColors.TextPrimary, modifier = Modifier.size(20.dp))
                            }
                            Text("设置", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                        }
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // 顶部三段切换条：AI 配置 | 外观配色 | 关于 TeaGo
                    Surface(
                        color = TeaGoColors.SurfaceContainer,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("AI 配置", "外观配色", "关于 TeaGo").forEachIndexed { idx, label ->
                                val selected = activeSection == idx
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeSection = idx },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) Color.White else TeaGoColors.TextSecondary,
                                            )
                                            if (idx == 2 && updateState.hasAvailableUpdate) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (selected) Color.White else TeaGoColors.Error),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (activeSection == 0) {
                Surface(color = TeaGoColors.SurfaceCard, border = BorderStroke(1.dp, TeaGoColors.Border)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Button(
                            onClick = {
                                val trimmedVision = visionBaseUrl.trim()
                                if (trimmedVision.isNotEmpty() && !TeaAiNetworkSecurity.isValidHttpsBaseUrl(trimmedVision)) {
                                    visionUrlError = "为保护 API Key 安全，Base URL 必须使用 https://"
                                    activeAiChannel = 0
                                    return@Button
                                }
                                val trimmedChat = chatBaseUrl.trim()
                                if (trimmedChat.isNotEmpty() && !TeaAiNetworkSecurity.isValidHttpsBaseUrl(trimmedChat)) {
                                    chatUrlError = "为保护 API Key 安全，Base URL 必须使用 https://"
                                    activeAiChannel = 1
                                    return@Button
                                }
                                val storedPrompt = if (chatSystemPrompt.trim() == TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT.trim()) {
                                    ""
                                } else {
                                    chatSystemPrompt.trim()
                                }
                                onSaveAiSettings(
                                    visionBaseUrl,
                                    visionApiKey,
                                    visionModel,
                                    chatBaseUrl,
                                    chatApiKey,
                                    chatModel,
                                    storedPrompt,
                                )
                                Toast.makeText(context, "已保存 AI 配置", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeaGoColors.PrimaryContainer,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                        ) {
                            Icon(TeaGoIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("保存 AI 配置", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (activeSection != 0) Modifier.navigationBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (activeSection == 0) {
                // 二段通道切换：识图模型 | 问茶(DS)
                Surface(
                    color = TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("识图模型 (Vision)", "问茶模型 (DeepSeek)").forEachIndexed { idx, label ->
                            val selected = activeAiChannel == idx
                            Surface(
                                color = if (selected) TeaGoColors.SurfaceCard else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeAiChannel = idx },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeAiChannel == 0) {
                    val activePreset = TeaAiProviderPreset.fromBaseUrl(
                        visionBaseUrl.ifBlank { currentSettings.effectiveBaseUrl },
                    )
                    SettingsCard(title = "包装识字与快速识茶模型", subtitle = "所有配置与 API Key 均经 Keystore AES-256-GCM 加密保存在本机，强制 https://") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TeaAiProviderPreset.entries.forEach { preset ->
                                val selected = preset == activePreset
                                Surface(
                                    color = if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable {
                                        if (preset.defaultBaseUrl.isNotEmpty()) {
                                            visionBaseUrl = preset.defaultBaseUrl
                                            visionUrlError = null
                                            preset.visionModels.firstOrNull()?.let { visionModel = it.id }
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activePreset.visionModels.forEach { opt ->
                                    val selected = visionModel.trim() == opt.id
                                    Surface(
                                        color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                                        modifier = Modifier.clickable { visionModel = opt.id },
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
                            value = visionBaseUrl,
                            onValueChange = {
                                visionBaseUrl = it
                                visionUrlError = null
                            },
                            singleLine = true,
                            isError = visionUrlError != null,
                            label = { Text("Base URL", fontSize = 11.sp) },
                            placeholder = { Text(currentSettings.effectiveBaseUrl.ifBlank { "https://dashscope.aliyuncs.com/compatible-mode/v1" }, fontSize = 11.sp) },
                            supportingText = visionUrlError?.let { err -> { Text(err, fontSize = 10.sp, color = TeaGoColors.Error) } },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = visionApiKey,
                            onValueChange = { visionApiKey = it },
                            singleLine = true,
                            label = { Text("API Key", fontSize = 11.sp) },
                            placeholder = {
                                Text(if (BuildConfig.VISION_API_KEY.isNotBlank()) "已内置调试默认 Key" else "sk-...", fontSize = 11.sp)
                            },
                            visualTransformation = if (showVisionKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showVisionKey = !showVisionKey }) {
                                    Text(if (showVisionKey) "隐藏" else "显示", fontSize = 11.sp, color = TeaGoColors.Primary)
                                }
                            },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = visionModel,
                            onValueChange = { visionModel = it },
                            singleLine = true,
                            label = { Text("视觉模型 (Vision Model)", fontSize = 11.sp) },
                            placeholder = { Text(currentSettings.effectiveModel.ifBlank { "qwen-vl-plus / deepseek-flash" }, fontSize = 11.sp) },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    val activeChatPreset = TeaAiChatProviderPreset.fromBaseUrl(
                        chatBaseUrl.ifBlank { TeaAiSettings.DEFAULT_CHAT_BASE_URL },
                    )
                    SettingsCard(title = "全局「AI 问茶」与排障调参模型", subtitle = "默认推荐 DeepSeek 官方；若均留空则自动复用识图通道配置") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = chatApiKey,
                            onValueChange = { chatApiKey = it },
                            singleLine = true,
                            label = { Text("问茶 API Key（DeepSeek Key）", fontSize = 11.sp) },
                            placeholder = {
                                Text(if (currentSettings.isConfigured) "留空默认复用识图 Key" else "sk-...", fontSize = 11.sp)
                            },
                            visualTransformation = if (showChatKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showChatKey = !showChatKey }) {
                                    Text(if (showChatKey) "隐藏" else "显示", fontSize = 11.sp, color = TeaGoColors.Primary)
                                }
                            },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = chatModel,
                            onValueChange = { chatModel = it },
                            singleLine = true,
                            label = { Text("问茶模型 (Chat Model)", fontSize = 11.sp) },
                            placeholder = { Text(TeaAiSettings.DEFAULT_CHAT_MODEL, fontSize = 11.sp) },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("多维度专业评茶师提示词 (System Prompt)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                            Text(
                                text = "恢复专业默认",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.clickable {
                                    chatSystemPrompt = TeaAiSettings.DEFAULT_TEA_CHAT_SYSTEM_PROMPT
                                },
                            )
                        }
                        OutlinedTextField(
                            value = chatSystemPrompt,
                            onValueChange = { chatSystemPrompt = it },
                            minLines = 5,
                            maxLines = 9,
                            textStyle = TextStyle(fontSize = 11.sp, lineHeight = 17.sp),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = settingsFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (activeSection == 1) {
                TeaThemeSettingsSection(
                    settings = themeSettings,
                    onUpdateSettings = onUpdateThemeSettings,
                    onResetDefaults = onResetThemeDefaults,
                )
            } else {
                // 关于 TeaGo 分段
                // 1. 品牌头卡与项目简介
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    shadowElevation = 1.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(TeaGoIcons.EcoLeaf, contentDescription = "TeaGo", tint = TeaGoColors.Primary, modifier = Modifier.size(26.dp))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("TeaGo · ${themeSettings.preset.label}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_DATE}",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 11.sp,
                                    color = TeaGoColors.TextSecondary,
                                )
                            }
                        }
                        Text(
                            text = "一款面向爱茶人的「离线随身茶室与手账」——App 负责茶柜台账、功夫泡计时、GB/T 23776 国标审评与 AI 问茶识茶；配合 Obsidian 插件通过纯扫码实现零后端长期知识沉淀。离线优先 · 零广告 · 无需云端账号。",
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 18.sp,
                        )
                    }
                }

                // 1.5 应用版本与更新检查
                SettingsCard(
                    title = "应用版本与更新",
                    subtitle = "优先经 CNB 国内高速通道检查，自动回退 GitHub 官方源",
                ) {
                    val phase = updateState.downloadPhase
                    val statusMessage = when {
                        updateState.isChecking -> "正在连接更新通道检查最新版本…"
                        phase is TeaUpdateDownloadPhase.Downloading -> {
                            val pct = if (phase.totalBytes > 0L) {
                                "（${((phase.downloadedBytes * 100L) / phase.totalBytes).coerceIn(0L, 100L)}%）"
                            } else {
                                ""
                            }
                            "正在从 ${phase.sourceLabel} 下载安装包$pct"
                        }
                        phase is TeaUpdateDownloadPhase.Verifying -> "正在校验安装包 SHA-256 完整性…"
                        phase is TeaUpdateDownloadPhase.ReadyToInstall -> "新版本安装包已就绪，点击「查看更新」立即安装"
                        updateState.hasAvailableUpdate -> {
                            val remote = updateState.availableManifest
                            "发现新版本 v${remote?.versionName ?: ""}（点击查看详情与安装）"
                        }
                        !updateState.lastStatusHint.isNullOrBlank() -> updateState.lastStatusHint
                        else -> "当前版本 v${BuildConfig.VERSION_NAME} · 每次冷启动自动静默检查"
                    }
                    val statusColor = when {
                        updateState.hasAvailableUpdate -> TeaGoColors.Primary
                        !updateState.lastStatusHint.isNullOrBlank() && (
                            updateState.lastStatusHint.startsWith("无法") ||
                                updateState.lastStatusHint.contains("失败")
                            ) -> TeaGoColors.Error
                        else -> TeaGoColors.TextSecondary
                    }
                    Text(
                        text = statusMessage,
                        fontSize = 12.sp,
                        color = statusColor,
                        lineHeight = 17.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (updateState.hasAvailableUpdate) {
                            Button(
                                onClick = onOpenUpdateDialog,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TeaGoColors.PrimaryContainer,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                val btnText = when (phase) {
                                    is TeaUpdateDownloadPhase.Downloading -> "查看下载进度"
                                    is TeaUpdateDownloadPhase.Verifying -> "校验中…"
                                    is TeaUpdateDownloadPhase.ReadyToInstall -> "立即安装"
                                    else -> "查看更新 v${updateState.availableManifest?.versionName ?: ""}"
                                }
                                Text(btnText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            enabled = !updateState.isChecking,
                            onClick = onCheckAppUpdate,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                        ) {
                            Text(
                                text = if (updateState.isChecking) "正在检查…" else "检查更新",
                                fontSize = 12.sp,
                                color = TeaGoColors.TextPrimary,
                            )
                        }
                    }
                }

                // 2. 本地数据概览与缓存清理
                SettingsCard(title = "本地数据概览", subtitle = "所有茶卡、评测与压缩照片均保存在本机私有存储") {
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            AboutMetricCol("茶卡数", "${activeTeas.size} 款")
                            AboutMetricCol("品饮记录", "${allTastings.size} 次")
                            AboutMetricCol("茶样照片", formatBytes(mediaBytes))
                            AboutMetricCol("临时缓存", formatBytes(cacheBytes))
                        }
                    }
                    OutlinedButton(
                        enabled = !isClearingCache,
                        onClick = {
                            isClearingCache = true
                            scope.launch {
                                val cleaned = withContext(Dispatchers.IO) {
                                    val before = dirSizeBytes(context.cacheDir)
                                    clearCacheDirSafely(context.cacheDir)
                                    val after = dirSizeBytes(context.cacheDir)
                                    cacheBytes = after
                                    (before - after).coerceAtLeast(0L)
                                }
                                isClearingCache = false
                                val msg = if (cleaned > 0L) "已清理 ${formatBytes(cleaned)} 临时缓存" else "临时缓存已很干净"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    ) {
                        Text(
                            text = if (isClearingCache) "正在清理…" else "清理临时缓存（不影响茶卡与已保存照片）",
                            fontSize = 12.sp,
                            color = TeaGoColors.TextPrimary,
                        )
                    }
                    HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.5f))
                    val sampleCount = activeTeas.count { it.isSample }
                    Text(
                        text = if (sampleCount > 0) {
                            "示例茶体验管理（当前含 $sampleCount 款示例茶，不同步至电脑）"
                        } else {
                            "示例茶体验管理（随时导入七大茶类或普洱专场示范卡）"
                        },
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showSampleSheet = true },
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).height(40.dp),
                        ) {
                            Text(
                                text = if (sampleCount > 0) "切换示例茶包" else "导入示例茶包",
                                fontSize = 12.sp,
                                color = TeaGoColors.Primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (sampleCount > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        teaRepository.clearAllSampleTeas()
                                        Toast.makeText(context, "已清空全部示例茶", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f).height(40.dp),
                            ) {
                                Text(
                                    text = "清空示例（$sampleCount 款）",
                                    fontSize = 12.sp,
                                    color = TeaGoColors.Secondary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // 3. 版本更新历程
                SettingsCard(title = "版本更新历程", subtitle = "默认展开最新版，点击版本条目可折叠或展开") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeaReleaseNotesCatalog.releases.forEach { note ->
                            val expanded = expandedVersion == note.version
                            Surface(
                                color = if (note.isLatest) TeaGoColors.PrimaryTint.copy(alpha = 0.5f) else TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(
                                    1.dp,
                                    if (expanded) TeaGoColors.PrimaryContainer.copy(alpha = 0.45f) else TeaGoColors.Border,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedVersion = if (expanded) null else note.version
                                    },
                            ) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = if (note.isLatest) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = note.version,
                                                    style = TeaGoTypographyTokens.MonoTabular,
                                                    fontSize = 11.sp,
                                                    color = if (note.isLatest) Color.White else TeaGoColors.TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = note.date,
                                                style = TeaGoTypographyTokens.MonoTabular,
                                                fontSize = 10.sp,
                                                color = TeaGoColors.TextMuted,
                                            )
                                        }
                                        Text(
                                            text = if (expanded) "收起" else "展开",
                                            fontSize = 10.sp,
                                            color = TeaGoColors.Primary,
                                        )
                                    }
                                    Text(
                                        text = note.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TeaGoColors.TextPrimary,
                                    )
                                    AnimatedVisibility(visible = expanded) {
                                        Column(
                                            modifier = Modifier.padding(top = 2.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            note.highlights.forEach { bullet ->
                                                Text(
                                                    text = "• $bullet",
                                                    fontSize = 11.sp,
                                                    color = TeaGoColors.TextSecondary,
                                                    lineHeight = 16.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. 参考标准、书目致谢与隐私声明
                SettingsCard(title = "参考标准、书目致谢与隐私说明", subtitle = null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "• 审评与分类依据：GB/T 23776-2018《茶叶感官审评方法》、GB/T 30766-2014《茶叶分类》、GB/T 22111-2008《地理标志产品 普洱茶》、GB/T 14487-2017《茶叶感官审评术语》、T/CTSS 58-2022《中国茶风味轮》与 GB/T 30375-2026《茶叶贮存》。",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 16.sp,
                        )
                        Text(
                            text = "• 参考书目致谢：名茶图鉴分类体系、产区与基础冲泡参考致谢李韬著《中国茶图鉴》（江苏凤凰科学技术出版社，2021 年 3 月，ISBN 978-7-5713-1380-7）。仓库仅内置客观精简词条与本地解析脚本，支持正版请购买原书。",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 16.sp,
                        )
                        Text(
                            text = "• 开源茶学致谢：茶谱「茶学深读」「氧化光谱仪」「酚氨比标尺」与「16 条茶学祛魅」整理参考开源项目 AetheriaCosmi/tea-culture。",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 16.sp,
                        )
                        Text(
                            text = "• 数据隐私与安全：所有茶叶档案、图片与对话默认仅存储在本机；不设任何第三方统计 SDK；AI 模型接口与 API Key 经 Android Keystore AES-256-GCM 硬件级加密保存，并仅在用户主动触发时直连配置的 https:// 模型端。",
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 16.sp,
                        )
                    }
                }

                // 5. 项目外链与开源协议
                SettingsCard(title = "项目主页与开源协议", subtitle = "点击即可在浏览器中打开，或长按/复制链接") {
                    ExternalLinkRow("交互式官网（功能演示）", URL_WEBSITE) { openExternalUrl(context, URL_WEBSITE) }
                    HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.5f))
                    ExternalLinkRow("GitHub 开源仓库", URL_GITHUB) { openExternalUrl(context, URL_GITHUB) }
                    HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.5f))
                    ExternalLinkRow("CNB 国内下载镜像（高速）", URL_CNB_RELEASES) { openExternalUrl(context, URL_CNB_RELEASES) }
                    HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.5f))
                    ExternalLinkRow("GitHub Releases（备用）", URL_RELEASES) { openExternalUrl(context, URL_RELEASES) }
                    HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("开源许可证", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                        Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "GNU GPL-3.0",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSampleSheet) {
        val sampleCount = activeTeas.count { it.isSample }
        TeaSampleOnboardingDialog(
            isFirstLaunch = false,
            existingSampleCount = sampleCount,
            onImportPack = { pack ->
                showSampleSheet = false
                val bundles = TeaSampleCatalog.bundlesForPack(pack)
                scope.launch {
                    teaRepository.importSampleBundles(bundles, replaceExistingSamples = true)
                    Toast.makeText(context, "已导入「${pack.title}」（${bundles.size} 款）", Toast.LENGTH_SHORT).show()
                }
            },
            onImportCategories = { cats ->
                showSampleSheet = false
                val bundles = TeaSampleCatalog.bundlesForCategories(cats)
                scope.launch {
                    teaRepository.importSampleBundles(bundles, replaceExistingSamples = true)
                    Toast.makeText(context, "已导入 ${bundles.size} 款示例茶", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showSampleSheet = false },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String?,
    content: @Composable () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, fontSize = 11.sp, color = TeaGoColors.TextMuted, lineHeight = 15.sp)
                }
            }
            content()
        }
    }
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = TeaGoColors.SurfaceCard,
    unfocusedContainerColor = TeaGoColors.SurfaceLow,
    focusedBorderColor = TeaGoColors.PrimaryContainer,
    unfocusedBorderColor = TeaGoColors.Border,
    errorBorderColor = TeaGoColors.Error,
)

@Composable
private fun AboutMetricCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = TeaGoTypographyTokens.MonoTabular, fontSize = 14.sp, color = TeaGoColors.Primary)
        Text(label, fontSize = 10.sp, color = TeaGoColors.TextMuted)
    }
}

@Composable
private fun ExternalLinkRow(
    title: String,
    url: String,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
            Text(url, style = TeaGoTypographyTokens.MonoTabular, fontSize = 10.sp, color = TeaGoColors.TextMuted)
        }
        Text("打开 →", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.Primary)
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }.onFailure {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("TeaGo URL", url))
        Toast.makeText(context, "无法拉起浏览器，已复制链接到剪贴板", Toast.LENGTH_SHORT).show()
    }
}

private fun dirSizeBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    var sum = 0L
    dir.listFiles()?.forEach { child ->
        sum += dirSizeBytes(child)
    }
    return sum
}

private fun clearCacheDirSafely(dir: File) {
    if (!dir.exists()) return
    dir.listFiles()?.forEach { child ->
        if (child.isDirectory) {
            clearCacheDirSafely(child)
            runCatching { child.delete() }
        } else {
            runCatching { child.delete() }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "${bytes}B"
    bytes < 1024L * 1024L -> "${String.format("%.1f", bytes / 1024.0)}KB"
    else -> "${String.format("%.1f", bytes / (1024.0 * 1024.0))}MB"
}
