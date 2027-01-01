package com.teago.ui.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/**
 * 扫码同步底部 24dp 圆角进度与确认抽屉，延续 Stitch 扫码页规划。
 */
@Composable
fun TeaGoSyncSheet(
    phase: SyncPhase,
    onConfirmRestore: () -> Unit,
    onRetryScan: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (phase is SyncPhase.Scanning) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(topStart = TeaGoRadii.Sheet, topEnd = TeaGoRadii.Sheet),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(TeaGoColors.OutlineVariant),
            )

            when (phase) {
                is SyncPhase.Connecting -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(TeaGoColors.PrimaryContainer))
                        Text("正在局域网并发探测电脑 Obsidian…", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                    }
                    LinearProgressIndicator(
                        color = TeaGoColors.PrimaryContainer,
                        trackColor = TeaGoColors.SurfaceContainer,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                }

                is SyncPhase.Syncing -> {
                    val s = phase.snapshot
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(TeaGoColors.ScanBeam))
                        Text("已连接电脑：${s.vaultName} · 局域网直连", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextPrimary)
                    }
                    Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(TeaGoRadii.Control)) {
                        Text(
                            text = "${s.teaCount} 款茶 · ${s.tastingCount} 次评测 · ${s.totalMediaCount} 张图（跳过 ${s.skippedMediaCount} 张已存在）",
                            style = TeaGoTypographyTokens.MonoTabular,
                            fontSize = 11.sp,
                            color = TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (s.progressPercent / 100f).coerceIn(0f, 1f) },
                        color = TeaGoColors.PrimaryContainer,
                        trackColor = TeaGoColors.SurfaceContainer,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.stageMessage, fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                        Text("${s.progressPercent}%", style = TeaGoTypographyTokens.MonoTabular, fontSize = 12.sp, color = TeaGoColors.Primary)
                    }
                }

                is SyncPhase.RestoreConfirm -> {
                    val m = phase.manifest
                    Text("确认从 ${m.vaultName} 恢复到手机", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Surface(color = TeaGoColors.SurfaceLow, shape = RoundedCornerShape(TeaGoRadii.Control)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "共 ${m.teaCount} 款茶 · ${m.tastingCount} 条评测 · ${m.mediaCount} 张照片\n按 tea_id 覆盖恢复，不会误删手机上其他茶卡。",
                                fontSize = 12.sp,
                                color = TeaGoColors.TextSecondary,
                            )
                            if (m.teaPreviews.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    m.teaPreviews.take(6).forEach { preview ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "• ${preview.name}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = TeaGoColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${preview.category.shortLabel} · ${preview.status.label}",
                                                fontSize = 11.sp,
                                                color = TeaGoColors.TextSecondary,
                                            )
                                        }
                                    }
                                    if (m.teaPreviews.size > 6) {
                                        Text(
                                            text = "…等共 ${m.teaPreviews.size} 款茶",
                                            fontSize = 11.sp,
                                            color = TeaGoColors.TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onClose,
                            border = BorderStroke(1.dp, TeaGoColors.Border),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("取消", color = TeaGoColors.TextSecondary)
                        }
                        Button(
                            onClick = onConfirmRestore,
                            colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer, contentColor = Color.White),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text("开始恢复", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                is SyncPhase.Completed -> {
                    Text("同步成功", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Primary)
                    Text(phase.summaryText, fontSize = 13.sp, color = TeaGoColors.TextPrimary)
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer, contentColor = Color.White),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Text("完成并返回茶柜", fontWeight = FontWeight.SemiBold)
                    }
                }

                is SyncPhase.Failed -> {
                    Text("同步未完成", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.Error)
                    Text(phase.message, fontSize = 12.sp, color = TeaGoColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                            Text("退出", color = TeaGoColors.TextSecondary)
                        }
                        Button(
                            onClick = onRetryScan,
                            colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer, contentColor = Color.White),
                            shape = RoundedCornerShape(TeaGoRadii.Control),
                            modifier = Modifier.weight(1.4f),
                        ) {
                            Text("重新扫码", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                SyncPhase.Scanning -> Unit
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
