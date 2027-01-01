package com.teago.ui.codex

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.codex.CodexTeaEntry
import com.teago.data.codex.TeaCodexMatcher
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 通用图鉴品种搜索绑定弹窗（供茶卡表单与详情页选择《中国茶图鉴》词条）。 */
@Composable
fun CodexPickerDialog(
    allTeas: List<CodexTeaEntry>,
    currentBoundId: String,
    initialQuery: String = "",
    onDismiss: () -> Unit,
    onSelect: (CodexTeaEntry) -> Unit,
    onUnbind: (() -> Unit)? = null,
) {
    var query by remember { mutableStateOf(initialQuery) }
    val filtered = remember(query, allTeas) {
        if (query.trim().isEmpty()) {
            allTeas
        } else {
            TeaCodexMatcher.searchEntries(query, allTeas)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TeaGoColors.SurfaceCard,
        title = {
            Text(
                text = "关联《中国茶图鉴》品种",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TeaGoColors.TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("搜品种名、产地或子类（如：昔归、水仙）", fontSize = 12.sp) },
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TeaGoColors.PrimaryContainer,
                        unfocusedBorderColor = TeaGoColors.Border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (query.trim().isEmpty()) {
                        "共 ${filtered.size} 款名茶（输入关键词按匹配度排序）"
                    } else {
                        "匹配 ${filtered.size} 款（按匹配优先级排序）"
                    },
                    fontSize = 11.sp,
                    color = TeaGoColors.TextMuted,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        val isCurrent = entry.id == currentBoundId
                        Surface(
                            color = if (isCurrent) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceLow,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) TeaGoColors.PrimaryContainer else TeaGoColors.Border,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(entry) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TeaGoColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${entry.subCategory}${if (entry.origin.isNotBlank()) " · ${entry.origin}" else ""}",
                                        fontSize = 11.sp,
                                        color = TeaGoColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                entry.brew.tempText.takeIf { it.isNotBlank() }?.let { temp ->
                                    Text(
                                        text = temp,
                                        style = TeaGoTypographyTokens.MonoTabular,
                                        fontSize = 11.sp,
                                        color = TeaGoColors.Primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentBoundId.isNotBlank() && onUnbind != null) {
                TextButton(onClick = onUnbind) {
                    Text("解除绑定", color = TeaGoColors.Error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = TeaGoColors.TextSecondary)
            }
        },
    )
}
