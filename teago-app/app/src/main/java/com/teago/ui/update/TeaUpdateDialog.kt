package com.teago.ui.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.teago.BuildConfig
import com.teago.data.update.TeaAppUpdateUiState
import com.teago.data.update.TeaUpdateDownloadPhase
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * TeaGo 应用内更新提示与流式下载弹窗：
 * - 宣纸青瓷卡片风格，全面适配浅/深色及自定义茶席主题；
 * - 展示新版本摘要、体积、国内高速/GitHub 兜底通道状态与进度条；
 * - 下载或校验中支持「后台继续」，防止误触打断。
 */
@Composable
fun TeaUpdateDialog(
    state: TeaAppUpdateUiState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onOpenBrowserFallback: (String) -> Unit,
    onDismiss: () -> Unit,
    onIgnoreVersion: () -> Unit,
) {
    val manifest = state.availableManifest ?: return
    val phase = state.downloadPhase
    val isBusyTransfer = phase is TeaUpdateDownloadPhase.Downloading || phase is TeaUpdateDownloadPhase.Verifying

    Dialog(
        onDismissRequest = {
            if (!isBusyTransfer) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isBusyTransfer,
            dismissOnClickOutside = !isBusyTransfer,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            color = TeaGoColors.SurfaceCard,
            shape = RoundedCornerShape(TeaGoRadii.Card),
            border = BorderStroke(1.dp, TeaGoColors.Border),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 头部标题与版本号胶囊
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.3f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = TeaGoIcons.EcoLeaf,
                                contentDescription = null,
                                tint = TeaGoColors.Primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "发现新版本",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TeaGoColors.TextPrimary,
                            )
                            Surface(
                                color = TeaGoColors.PrimaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "v${manifest.versionName}",
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        val sizeText = if (manifest.sizeBytes > 0L) formatUpdateBytes(manifest.sizeBytes) else "体积未知"
                        val datePart = manifest.publishedAt.take(10).takeIf { it.isNotBlank() }
                        val metaLine = buildString {
                            append("当前 v${BuildConfig.VERSION_NAME} · 安装包 $sizeText")
                            if (datePart != null) append(" · $datePart")
                        }
                        Text(
                            text = metaLine,
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.TextMuted,
                        )
                    }
                }

                // 通道提示条
                Surface(
                    color = TeaGoColors.SurfaceLow,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "优先通过 CNB 国内高速通道下载，失败自动回退 GitHub 官方源，并进行 SHA-256 完整性校验。",
                        fontSize = 11.sp,
                        color = TeaGoColors.TextSecondary,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }

                // 更新日志内容区
                Surface(
                    color = TeaGoColors.SurfaceLow,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(min = 84.dp, max = 220.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "更新内容",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.TextPrimary,
                        )
                        Text(
                            text = manifest.releaseNotes,
                            fontSize = 12.sp,
                            color = TeaGoColors.TextSecondary,
                            lineHeight = 18.sp,
                        )
                    }
                }

                // Debug 构建签名提醒
                if (state.isDebugBuild) {
                    Surface(
                        color = TeaGoColors.SecondaryTint,
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        border = BorderStroke(1.dp, TeaGoColors.Secondary.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "提示：当前运行的是本地 Debug 构建，若签名与正式 Release 不一致，系统安装器会提示无法直接覆盖安装。",
                            fontSize = 11.sp,
                            color = TeaGoColors.Secondary,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }

                HorizontalDivider(color = TeaGoColors.Border.copy(alpha = 0.6f))

                // 底部阶段交互区
                when (phase) {
                    is TeaUpdateDownloadPhase.Idle -> {
                        Button(
                            onClick = onStartDownload,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeaGoColors.PrimaryContainer,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                        ) {
                            Text("立即更新", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onIgnoreVersion,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Text("忽略此版本", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Text("稍后再说", fontSize = 12.sp, color = TeaGoColors.TextPrimary)
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "改用浏览器打开下载页 →",
                                fontSize = 11.sp,
                                color = TeaGoColors.Primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenBrowserFallback(manifest.releasePageUrl) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    is TeaUpdateDownloadPhase.Downloading -> {
                        val hasTotal = phase.totalBytes > 0L
                        val progress = if (hasTotal) {
                            (phase.downloadedBytes.toFloat() / phase.totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val percentText = if (hasTotal) "${(progress * 100).toInt()}%" else "下载中"
                        val bytesText = if (hasTotal) {
                            "${formatUpdateBytes(phase.downloadedBytes)} / ${formatUpdateBytes(phase.totalBytes)}"
                        } else {
                            formatUpdateBytes(phase.downloadedBytes)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "正在从 ${phase.sourceLabel} 下载",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TeaGoColors.TextPrimary,
                                )
                                Text(
                                    text = percentText,
                                    style = TeaGoTypographyTokens.MonoTabular,
                                    fontSize = 12.sp,
                                    color = TeaGoColors.Primary,
                                )
                            }
                            if (hasTotal) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = TeaGoColors.PrimaryContainer,
                                    trackColor = TeaGoColors.SurfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = TeaGoColors.PrimaryContainer,
                                    trackColor = TeaGoColors.SurfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                            }
                            Text(
                                text = bytesText,
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 11.sp,
                                color = TeaGoColors.TextMuted,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                Text("取消下载", fontSize = 12.sp, color = TeaGoColors.Error)
                            }
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TeaGoColors.PrimaryTint,
                                    contentColor = TeaGoColors.Primary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                Text("后台继续", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    is TeaUpdateDownloadPhase.Verifying -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "已通过 ${phase.sourceLabel} 下载完成，正在校验 SHA-256 完整性…",
                                fontSize = 12.sp,
                                color = TeaGoColors.TextPrimary,
                            )
                            LinearProgressIndicator(
                                color = TeaGoColors.PrimaryContainer,
                                trackColor = TeaGoColors.SurfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                            ) {
                                Text("后台继续", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }

                    is TeaUpdateDownloadPhase.ReadyToInstall -> {
                        if (phase.needsUnknownSourcesPermission) {
                            Text(
                                text = "安装包已通过 SHA-256 校验，安装前需先授予 TeaGo「安装未知应用」权限。",
                                fontSize = 12.sp,
                                color = TeaGoColors.TextPrimary,
                                lineHeight = 18.sp,
                            )
                            Button(
                                onClick = onOpenUnknownSourcesSettings,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TeaGoColors.PrimaryContainer,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            ) {
                                Text("前往开启安装权限", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onInstallReadyApk,
                                    shape = RoundedCornerShape(TeaGoRadii.Control),
                                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                ) {
                                    Text("我已开启，立即安装", fontSize = 12.sp, color = TeaGoColors.Primary)
                                }
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.height(38.dp),
                                ) {
                                    Text("稍后", fontSize = 12.sp, color = TeaGoColors.TextMuted)
                                }
                            }
                        } else {
                            Text(
                                text = "安装包已就绪且通过 SHA-256 校验，点击下方按钮呼起系统安装界面。",
                                fontSize = 12.sp,
                                color = TeaGoColors.Primary,
                                lineHeight = 18.sp,
                            )
                            Button(
                                onClick = onInstallReadyApk,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TeaGoColors.PrimaryContainer,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            ) {
                                Text("立即安装", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                            ) {
                                Text("稍后安装", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }

                    is TeaUpdateDownloadPhase.Failed -> {
                        Surface(
                            color = TeaGoColors.Error.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            border = BorderStroke(1.dp, TeaGoColors.Error.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = phase.message,
                                fontSize = 12.sp,
                                color = TeaGoColors.Error,
                                lineHeight = 17.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                            )
                        }
                        Button(
                            onClick = onStartDownload,
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TeaGoColors.PrimaryContainer,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                        ) {
                            Text("重试下载", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onOpenBrowserFallback(manifest.releasePageUrl) },
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Text("浏览器打开下载页", fontSize = 12.sp, color = TeaGoColors.TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(TeaGoRadii.Control),
                                border = BorderStroke(1.dp, TeaGoColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Text("关闭", fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatUpdateBytes(bytes: Long): String = when {
    bytes < 1024L -> "${bytes}B"
    bytes < 1024L * 1024L -> "${String.format("%.1f", bytes / 1024.0)}KB"
    else -> "${String.format("%.1f", bytes / (1024.0 * 1024.0))}MB"
}
