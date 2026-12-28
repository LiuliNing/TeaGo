package com.teago.ui.form

import android.net.Uri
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** 顶部「拍包装识字（支持正反面 1~2 张）」卡片，零弹窗直达相机/相册。 */
@Composable
fun PackagingOcrCard(
    uris: List<Uri>,
    isRecognizing: Boolean,
    isAiConfigured: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onRemoveUri: (Uri) -> Unit,
    onRecognize: () -> Unit,
    onOpenAiSettings: () -> Unit,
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
                    Text("拍包装识字", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                    Text("1~2张正反面", fontSize = 11.sp, color = TeaGoColors.TextMuted)
                }
                Surface(
                    color = if (isAiConfigured) TeaGoColors.PrimaryTint else TeaGoColors.SecondaryTint,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable(onClick = onOpenAiSettings),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            TeaGoIcons.Settings,
                            contentDescription = "AI 配置",
                            tint = if (isAiConfigured) TeaGoColors.Primary else TeaGoColors.Secondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (isAiConfigured) "AI 配置" else "未配 AI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isAiConfigured) TeaGoColors.Primary else TeaGoColors.Secondary,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCaptureCamera,
                    enabled = uris.size < 2 && !isRecognizing,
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
                    enabled = uris.size < 2 && !isRecognizing,
                    shape = RoundedCornerShape(TeaGoRadii.Control),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier.weight(1f).height(40.dp),
                ) {
                    Icon(TeaGoIcons.Gallery, contentDescription = null, tint = TeaGoColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("选相册", fontSize = 12.sp, color = TeaGoColors.TextPrimary)
                }
            }

            if (uris.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    uris.forEachIndexed { idx, uri ->
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TeaGoColors.SurfaceLow),
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "包装图 ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable(enabled = !isRecognizing) { onRemoveUri(uri) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(TeaGoIcons.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                    Button(
                        onClick = onRecognize,
                        enabled = !isRecognizing,
                        colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer, contentColor = Color.White),
                        shape = RoundedCornerShape(TeaGoRadii.Control),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(if (isRecognizing) "正在识别…" else "开始识别填表", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isRecognizing) {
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
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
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
