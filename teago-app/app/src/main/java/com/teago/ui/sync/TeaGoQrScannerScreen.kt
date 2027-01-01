package com.teago.ui.sync

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Size
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teago.platform.QrCodeAnalyzer
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.theme.TeaGoColors
import java.util.concurrent.Executors

/**
 * 微信风格全屏二维码扫描器（复用 WalkGo CameraX + Compose 自绘取景层，切换为青瓷绿）。
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun TeaGoQrScannerRoute(
    viewModel: TeaGoSyncViewModel,
    onBack: () -> Unit,
) {
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val beamProgress by rememberInfiniteTransition(label = "scanBeam").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beamProgress",
    )

    DisposableEffect(hasPermission, phase is SyncPhase.Scanning) {
        if (!hasPermission || phase !is SyncPhase.Scanning) {
            return@DisposableEffect onDispose {}
        }
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null

        future.addListener({
            runCatching {
                val camProvider = future.get()
                provider = camProvider
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                            )
                            .build(),
                    )
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imgAnalysis ->
                        imgAnalysis.setAnalyzer(
                            executor,
                            QrCodeAnalyzer { rawText ->
                                ContextCompat.getMainExecutor(context).execute {
                                    vibrateLight(context)
                                    viewModel.onQrScanned(rawText)
                                }
                            },
                        )
                    }
                camProvider.unbindAll()
                val cam = camProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
                cameraRef = cam
                hasFlash = cam.cameraInfo.hasFlashUnit()
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            runCatching { provider?.unbindAll() }
            executor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(
                factory = {
                    previewView.apply {
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                val point = meteringPointFactory.createPoint(event.x, event.y)
                                cameraRef?.cameraControl?.startFocusAndMetering(
                                    FocusMeteringAction.Builder(point).build(),
                                )
                                v.performClick()
                            }
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // 暗色镂空遮罩 + 青瓷绿 L 型框 + 流动光束
            val scanBeamColor = TeaGoColors.ScanBeam
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
            ) {
                drawRect(Color.Black.copy(alpha = 0.62f))
                val boxSize = (size.minDimension * 0.64f).coerceIn(220.dp.toPx(), 280.dp.toPx())
                val left = (size.width - boxSize) / 2f
                val top = size.height * 0.24f
                val radius = 16.dp.toPx()

                val holePath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(Offset(left, top), ComposeSize(boxSize, boxSize)),
                            cornerRadius = CornerRadius(radius, radius),
                        ),
                    )
                }
                drawPath(path = holePath, color = Color.Transparent, blendMode = BlendMode.Clear)

                val cornerLen = 24.dp.toPx()
                val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val cornerColor = scanBeamColor
                val right = left + boxSize
                val bottom = top + boxSize

                val corners = Path().apply {
                    moveTo(left, top + cornerLen); lineTo(left, top + radius * 0.5f); lineTo(left + cornerLen, top)
                    moveTo(right - cornerLen, top); lineTo(right, top + radius * 0.5f); lineTo(right, top + cornerLen)
                    moveTo(left, bottom - cornerLen); lineTo(left, bottom - radius * 0.5f); lineTo(left + cornerLen, bottom)
                    moveTo(right - cornerLen, bottom); lineTo(right, bottom - radius * 0.5f); lineTo(right, bottom - cornerLen)
                }
                drawPath(corners, color = cornerColor, style = stroke)

                if (phase is SyncPhase.Scanning) {
                    val beamY = top + 14.dp.toPx() + (boxSize - 28.dp.toPx()) * beamProgress
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, scanBeamColor, Color.Transparent),
                            startX = left + 12.dp.toPx(),
                            endX = right - 12.dp.toPx(),
                        ),
                        topLeft = Offset(left + 12.dp.toPx(), beamY),
                        size = ComposeSize(boxSize - 24.dp.toPx(), 2.5.dp.toPx()),
                    )
                }
            }

            if (phase is SyncPhase.Scanning) {
                Text(
                    text = "扫描电脑 Obsidian 的 TeaGo 同步 / 恢复二维码",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 150.dp, start = 32.dp, end = 32.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("需要相机权限才能扫描同步二维码", color = Color.White, fontSize = 14.sp)
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = TeaGoColors.PrimaryContainer),
                ) {
                    Text("授予相机权限")
                }
            }
        }

        // 顶部返回与手电筒按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp).clickable(onClick = onBack),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(TeaGoIcons.Close, contentDescription = "关闭", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            if (hasFlash) {
                Surface(
                    color = if (torchEnabled) TeaGoColors.PrimaryContainer else Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            torchEnabled = !torchEnabled
                            cameraRef?.cameraControl?.enableTorch(torchEnabled)
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.FlashOn, contentDescription = "手电筒", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        TeaGoSyncSheet(
            phase = phase,
            onConfirmRestore = viewModel::confirmRestore,
            onRetryScan = viewModel::retryScan,
            onClose = onBack,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private fun vibrateLight(context: Context) {
    runCatching {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
