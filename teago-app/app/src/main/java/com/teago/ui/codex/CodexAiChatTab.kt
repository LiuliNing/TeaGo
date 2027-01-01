package com.teago.ui.codex

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiChatMessage
import com.teago.data.ai.TeaAiSettings
import com.teago.data.ai.TeaGlobalChatStore
import com.teago.data.repository.TeaRepository
import com.teago.domain.TeaItem
import com.teago.ui.components.TeaCategoryPill
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val GLOBAL_QUICK_PROMPTS = listOf(
    "买茶防坑指南" to "我想买这款茶或这类茶，有哪些常见虚标年份、做旧、拼配或高价低质踩坑信号？",
    "冲泡苦涩排障" to "冲泡时容易苦涩或锁喉，通常可以从投茶量、水温、注水和出汤秒数上怎么调？",
    "按口味选茶" to "如果偏爱高香、顺滑回甘强且不刺激胃的茶，在六大茶类中推荐哪几类代表茶？",
    "国标审评要点" to "按 GB/T 23776-2018 做感官审评时，外形、汤色、香气、滋味、叶底分别看什么关键点？",
    "老茶存茶建议" to "白茶、生普、黑茶和武夷岩茶长期存茶，温湿度、密封和避味有什么区别？",
)

/**
 * 茶谱 Tab 0「AI 问茶（DeepSeek 文本通道）」：
 * - 注入多维度专业评茶师默认提示词；
 * - 支持 `@引用茶柜中的茶` 带入完整档案与最近评测；
 * - 仅本地保存对话（不写入 Obsidian）。
 */
@Composable
fun CodexAiChatTab(
    aiSettings: TeaAiSettings,
    aiAdvisorService: TeaAiAdvisorService,
    globalChatStore: TeaGlobalChatStore,
    teaRepository: TeaRepository,
    activeTeas: List<TeaItem>,
    onOpenAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember { mutableStateOf(globalChatStore.loadMessages()) }
    var referencedTeaId by remember { mutableStateOf(globalChatStore.loadReferencedTeaId()) }
    var draftText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showTeaPicker by remember { mutableStateOf(false) }

    val referencedTea = remember(referencedTeaId, activeTeas) {
        referencedTeaId?.let { id -> activeTeas.firstOrNull { it.teaId == id } }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun submitQuestion(rawQuestion: String) {
        val clean = rawQuestion.trim()
        if (clean.isEmpty() || isSending) return
        val priorHistory = messages
        val userMsg = TeaAiChatMessage(
            role = "user",
            content = clean,
            createdAt = Instant.now().toString(),
        )
        val updatedWithUser = priorHistory + userMsg
        messages = updatedWithUser
        draftText = ""
        errorMsg = null
        isSending = true

        scope.launch {
            withContext(Dispatchers.IO) {
                globalChatStore.saveMessages(updatedWithUser)
            }
            val refSessions = if (referencedTea != null) {
                runCatching { teaRepository.observeTastingsForTea(referencedTea.teaId).first() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            aiAdvisorService.askGlobalTeaQuestion(
                referencedTea = referencedTea,
                referencedSessions = refSessions,
                history = priorHistory,
                question = clean,
            ).onSuccess { reply ->
                val assistantMsg = TeaAiChatMessage(
                    role = "assistant",
                    content = reply,
                    createdAt = Instant.now().toString(),
                )
                val full = messages + assistantMsg
                messages = full
                isSending = false
                withContext(Dispatchers.IO) {
                    globalChatStore.saveMessages(full)
                }
            }.onFailure { err ->
                isSending = false
                errorMsg = err.message ?: "问茶请求失败，请检查模型配置或网络"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部状态栏：模型名 + 配置/提示词 + 清空
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = if (aiSettings.isChatConfigured) TeaGoColors.PrimaryTint else TeaGoColors.ErrorContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = if (aiSettings.isChatConfigured) {
                            "模型 ${aiSettings.effectiveChatModel}"
                        } else {
                            "未配置问茶模型"
                        },
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = if (aiSettings.isChatConfigured) TeaGoColors.Primary else TeaGoColors.OnErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (activeTeas.isNotEmpty()) {
                    Surface(
                        color = if (referencedTea != null) TeaGoColors.SecondaryTint else TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (referencedTea != null) TeaGoColors.Secondary else TeaGoColors.Border,
                        ),
                        modifier = Modifier.clickable { showTeaPicker = true },
                    ) {
                        Text(
                            text = if (referencedTea != null) "@ ${referencedTea.name}" else "@ 引用茶卡",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (referencedTea != null) TeaGoColors.Secondary else TeaGoColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 120.dp)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = TeaGoColors.SurfaceLow,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.clickable(onClick = onOpenAiSettings),
                ) {
                    Text(
                        text = "配置/提示词",
                        fontSize = 10.sp,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (messages.isNotEmpty()) {
                    Text(
                        text = "清空",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextMuted,
                        modifier = Modifier.clickable {
                            messages = emptyList()
                            errorMsg = null
                            globalChatStore.clearMessages()
                        },
                    )
                }
            }
        }

        // 场景快捷提问胶囊
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GLOBAL_QUICK_PROMPTS.forEach { (label, prompt) ->
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.clickable(enabled = !isSending) {
                        val prefix = referencedTea?.let { "关于我的茶「${it.name}」：" } ?: ""
                        submitQuestion(prefix + prompt)
                    },
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        errorMsg?.let { err ->
            Surface(
                color = TeaGoColors.ErrorContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(err, fontSize = 11.sp, color = TeaGoColors.OnErrorContainer, modifier = Modifier.weight(1f))
                    Text(
                        text = "去设置",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.OnErrorContainer,
                        modifier = Modifier.clickable(onClick = onOpenAiSettings),
                    )
                }
            }
        }

        // 对话消息列表
        if (messages.isEmpty() && !isSending) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = RoundedCornerShape(TeaGoRadii.Card),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(TeaGoIcons.Sparkles, contentDescription = null, tint = TeaGoColors.Primary, modifier = Modifier.size(16.dp))
                            Text("AI 评茶顾问已就绪", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                        }
                        Text(
                            text = "已内置多维度评茶师提示词（工艺风味 · 冲泡调参 · 选购避坑 · 存茶体感）。点击上方快捷问题或直接输入，也可 `@ 引用茶卡` 结合你茶柜里的茶叶档案作答。",
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            color = if (isUser) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isUser) null else BorderStroke(1.dp, TeaGoColors.Border),
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("AI问茶", msg.content))
                                    Toast.makeText(context, "已复制内容", Toast.LENGTH_SHORT).show()
                                },
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = msg.content,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = if (isUser) Color.White else TeaGoColors.TextPrimary,
                                )
                                if (!isUser) {
                                    Text(
                                        text = "轻点气泡可复制",
                                        fontSize = 9.sp,
                                        color = TeaGoColors.TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
                if (isSending) {
                    item(key = "loading_bubble") {
                        Surface(
                            color = TeaGoColors.SurfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TeaGoColors.Primary)
                                Text("正在思考茶情…", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // 底部提问输入条
        Surface(
            color = TeaGoColors.SurfaceCard,
            border = BorderStroke(1.dp, TeaGoColors.Border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    singleLine = false,
                    maxLines = 3,
                    placeholder = {
                        Text(
                            text = if (referencedTea != null) {
                                "向 DeepSeek 提问关于「${referencedTea.name}」的问题…"
                            } else {
                                "问茶类工艺、冲泡水温、买茶避坑或口感排障…"
                            },
                            fontSize = 12.sp,
                        )
                    },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TeaGoColors.SurfaceLow,
                        unfocusedContainerColor = TeaGoColors.SurfaceLow,
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = if (draftText.isNotBlank() && !isSending) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp),
                ) {
                    IconButton(
                        onClick = { submitQuestion(draftText) },
                        enabled = draftText.isNotBlank() && !isSending,
                    ) {
                        Icon(
                            imageVector = TeaGoIcons.Send,
                            contentDescription = "发送",
                            tint = if (draftText.isNotBlank() && !isSending) Color.White else TeaGoColors.TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    if (showTeaPicker) {
        AlertDialog(
            onDismissRequest = { showTeaPicker = false },
            containerColor = TeaGoColors.SurfaceCard,
            title = { Text("引用茶柜中的茶卡", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (referencedTea != null) {
                        item(key = "clear_ref") {
                            Surface(
                                color = TeaGoColors.ErrorContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        referencedTeaId = null
                                        globalChatStore.saveReferencedTeaId(null)
                                        showTeaPicker = false
                                    },
                            ) {
                                Text(
                                    text = "取消当前引用（改为通用问茶）",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TeaGoColors.OnErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                    items(activeTeas, key = { it.teaId }) { tea ->
                        val selected = tea.teaId == referencedTeaId
                        Surface(
                            color = if (selected) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) TeaGoColors.PrimaryContainer else TeaGoColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    referencedTeaId = tea.teaId
                                    globalChatStore.saveReferencedTeaId(tea.teaId)
                                    showTeaPicker = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tea.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
                                TeaCategoryPill(category = tea.category)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTeaPicker = false }) {
                    Text("关闭", color = TeaGoColors.TextSecondary)
                }
            },
        )
    }
}
