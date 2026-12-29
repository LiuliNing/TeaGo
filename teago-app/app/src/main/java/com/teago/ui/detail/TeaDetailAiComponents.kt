package com.teago.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.ai.TeaAiChatMessage
import com.teago.data.ai.TeaAiQuickCard
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii

/**
 * 详情页「AI 茶情速查」卡片：
 * 仅在已生成缓存、正在生成或报错时展示，提供简介、冲泡三联参数、感官要点与「按 AI 参数开评」联动。
 */
@Composable
fun TeaAiQuickCardSection(
    quickCard: TeaAiQuickCard?,
    isGenerating: Boolean,
    errorMessage: String?,
    messageCount: Int,
    onRegenerate: () -> Unit,
    onOpenChat: () -> Unit,
    onBrewWithAiPreset: () -> Unit,
) {
    if (quickCard == null && !isGenerating && errorMessage.isNullOrBlank()) return

    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = TeaGoIcons.Sparkles,
                        contentDescription = null,
                        tint = TeaGoColors.Primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "AI 茶情速查",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isGenerating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.clickable(onClick = onRegenerate),
                        ) {
                            Icon(
                                imageVector = TeaGoIcons.Refresh,
                                contentDescription = "重新生成",
                                tint = TeaGoColors.TextMuted,
                                modifier = Modifier.size(12.dp),
                            )
                            Text("刷新", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                        }
                    }
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onOpenChat),
                    ) {
                        Text(
                            text = if (messageCount > 0) "问 AI ($messageCount) →" else "继续问 AI →",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (isGenerating) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    CircularProgressIndicator(
                        color = TeaGoColors.PrimaryContainer,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "正在向大模型查询茶情与冲泡建议…",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = TeaGoColors.ErrorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = errorMessage,
                            fontSize = 11.sp,
                            color = TeaGoColors.OnErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isGenerating) {
                            Text(
                                text = "重试",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable(onClick = onRegenerate),
                            )
                        }
                    }
                }
            }

            if (quickCard != null) {
                Text(
                    text = quickCard.summary,
                    fontSize = 12.sp,
                    color = TeaGoColors.TextPrimary,
                    lineHeight = 17.sp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BrewSpecChip(
                        label = "器皿/投茶",
                        value = "${quickCard.vesselHint.label} · ${quickCard.dosageText}",
                        modifier = Modifier.weight(1.1f),
                    )
                    BrewSpecChip(
                        label = "水温",
                        value = quickCard.tempText,
                        modifier = Modifier.weight(0.75f),
                    )
                    BrewSpecChip(
                        label = "首泡",
                        value = quickCard.firstSteepText,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (quickCard.sensoryHighlights.isNotBlank()) {
                    Text(
                        text = "感官要点：${quickCard.sensoryHighlights}",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        lineHeight = 16.sp,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = quickCard.brewTip.ifBlank { "可按 AI 推荐参数快速开评" },
                        fontSize = 11.sp,
                        color = TeaGoColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Surface(
                        color = TeaGoColors.PrimaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable(onClick = onBrewWithAiPreset),
                    ) {
                        Text(
                            text = "按 AI 参数开评",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

private val QUICK_QUESTIONS = listOf(
    "这款茶有什么特点与背景？",
    "推荐怎么泡最好喝？",
    "品饮重点关注哪些风味？",
    "如何辨别品质与存放？",
)

/**
 * 详情页多轮「AI 问茶」底部抽屉（定高防跳动，支持一键快问、气泡复制、清空对话与持续追问）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeaAiChatBottomSheet(
    teaName: String,
    messages: List<TeaAiChatMessage>,
    isSending: Boolean,
    errorMessage: String?,
    onSend: (String) -> Unit,
    onClearHistory: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    introText: String? = null,
    quickQuestions: List<String> = QUICK_QUESTIONS,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TeaGoColors.SurfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = TeaGoIcons.Sparkles,
                        contentDescription = null,
                        tint = TeaGoColors.Primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "AI 问茶 · $teaName",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TeaGoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        TextButton(onClick = onClearHistory, enabled = !isSending) {
                            Text("清空", fontSize = 12.sp, color = TeaGoColors.TextMuted)
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("完成", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
                    }
                }
            }

            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = TeaGoColors.SurfaceLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = introText ?: "已自动载入「$teaName」的产地、年份、执行标准与风味档案。若图鉴未收录或匹配有误，可直接向大模型提问：",
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Text("快捷提问", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        quickQuestions.forEach { q ->
                            Surface(
                                color = TeaGoColors.PrimaryTint,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable(enabled = !isSending) { onSend(q) },
                            ) {
                                Text(
                                    text = q,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TeaGoColors.Primary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(messages) { msg ->
                        val isUser = msg.role == "user"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                        ) {
                            Surface(
                                color = if (isUser) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isUser) TeaGoColors.PrimaryContainer.copy(alpha = 0.35f) else TeaGoColors.Border,
                                ),
                                modifier = Modifier.widthIn(max = 290.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!isUser) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("茶学顾问", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.Primary)
                                            Icon(
                                                imageVector = TeaGoIcons.Copy,
                                                contentDescription = "复制回答",
                                                tint = TeaGoColors.TextMuted,
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { onCopyMessage(msg.content) },
                                            )
                                        }
                                    }
                                    Text(
                                        text = msg.content,
                                        fontSize = 12.sp,
                                        color = TeaGoColors.TextPrimary,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }
                        }
                    }

                    if (isSending) {
                        item(key = "ai_typing") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = TeaGoColors.PrimaryContainer,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text("正在思考回答…", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = TeaGoColors.ErrorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        fontSize = 11.sp,
                        color = TeaGoColors.OnErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    maxLines = 3,
                    placeholder = { Text("继续追问（如：前几泡该怎么闷？）", fontSize = 12.sp) },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TeaGoColors.SurfaceLow,
                        unfocusedContainerColor = TeaGoColors.SurfaceLow,
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.weight(1f),
                )
                val canSend = inputText.trim().isNotEmpty() && !isSending
                Surface(
                    color = if (canSend) TeaGoColors.PrimaryContainer else TeaGoColors.SurfaceContainer,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(enabled = canSend) {
                            val toSend = inputText.trim()
                            inputText = ""
                            onSend(toSend)
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = TeaGoIcons.Send,
                            contentDescription = "发送",
                            tint = if (canSend) Color.White else TeaGoColors.TextMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}
