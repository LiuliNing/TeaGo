package com.teago.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.teago.platform.TeaPhotoEncoder
import com.teago.ui.theme.TeaGoTypographyTokens
import java.io.File
import kotlin.math.abs

/** 全屏大图查看器条目模型。 */
data class LightboxPhotoItem(
    val mediaRef: String,
    val label: String,
)

/**
 * 通用全屏图片大图查看器：
 * 支持双指捏合缩放（1x~4x）、双击放大/还原、左右滑动切换同组照片，
 * 未放大时点击图片或遮罩直接退出，并支持在底部注入操作栏（如评茶重拍/换相册/删除）。
 */
@Composable
fun TeaImageLightboxDialog(
    photos: List<LightboxPhotoItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
    bottomActions: (@Composable (LightboxPhotoItem) -> Unit)? = null,
) {
    if (photos.isEmpty()) return
    val safeInitial = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    var currentScale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
    }

    val currentItem = photos.getOrNull(pagerState.currentPage) ?: photos.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f)),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentScale <= 1.02f,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = photos[page]
                ZoomableLightboxPage(
                    mediaRef = item.mediaRef,
                    label = item.label,
                    isActivePage = page == pagerState.currentPage,
                    onScaleChanged = { scale ->
                        if (page == pagerState.currentPage) {
                            currentScale = scale
                        }
                    },
                    onSingleTap = onDismiss,
                )
            }

            // 顶部标签与关闭按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currentItem.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                        if (photos.size > 1) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${photos.size}",
                                style = TeaGoTypographyTokens.MonoTabular,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onDismiss),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = TeaGoIcons.Close,
                            contentDescription = "关闭大图",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // 底部自定义操作区（例如评茶页：重拍 / 换相册 / 删除）
            if (bottomActions != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    bottomActions(currentItem)
                }
            }
        }
    }
}

@Composable
private fun ZoomableLightboxPage(
    mediaRef: String,
    label: String,
    isActivePage: Boolean,
    onScaleChanged: (Float) -> Unit,
    onSingleTap: () -> Unit,
) {
    val context = LocalContext.current
    val imageModel: Any? = remember(mediaRef) {
        if (mediaRef.startsWith("asset:")) {
            val assetPath = mediaRef.removePrefix("asset:").trimStart('/')
            if (assetPath.isNotEmpty()) "file:///android_asset/$assetPath" else null
        } else if (mediaRef.startsWith("file://")) {
            runCatching { File(java.net.URI(mediaRef)).takeIf { it.exists() } }.getOrNull()
        } else {
            val sha = TeaPhotoEncoder.extractSha256(mediaRef) ?: return@remember null
            File(File(context.filesDir, "media"), "$sha.webp").takeIf { it.exists() }
        }
    }
    var scale by remember(mediaRef) { mutableFloatStateOf(1f) }
    var offset by remember(mediaRef) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1.01f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = containerSize.width * (targetScale - 1f) / 2f
        val maxY = containerSize.height * (targetScale - 1f) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(mediaRef) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        val next = if (scale > 1.2f) 1f else 2.5f
                        scale = next
                        offset = if (next <= 1f) Offset.Zero else clampOffset(offset, next)
                        onScaleChanged(next)
                    },
                )
            }
            .pointerInput(mediaRef) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()

                        if (pointerCount >= 2 || scale > 1.02f) {
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                            val nextOffset = if (nextScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                clampOffset(offset + panChange, nextScale)
                            }
                            if (abs(nextScale - scale) > 0.001f || panChange != Offset.Zero) {
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                            scale = nextScale
                            offset = nextOffset
                            onScaleChanged(nextScale)
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        } else {
            Text("图片文件不存在", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
}
