package com.teago.platform

import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 复用 WalkGo 策略的 CameraX + ZXing 实时二维码解析器：
 * 优先裁剪中心 65% 区域解码，每 3 帧回退全幅解码，单次扫码仅触发一次成功回调。
 */
class QrCodeAnalyzer(
    private val onQrDetected: (String) -> Unit,
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to "UTF-8",
                DecodeHintType.TRY_HARDER to true,
            ),
        )
    }

    private val detected = AtomicBoolean(false)
    private var yBuffer = ByteArray(0)
    private var frameCounter = 0

    override fun analyze(imageProxy: ImageProxy) {
        try {
            if (detected.get()) return
            val format = imageProxy.format
            if (format != ImageFormat.YUV_420_888 &&
                format != ImageFormat.NV21 &&
                imageProxy.planes.isEmpty()
            ) {
                return
            }
            val width = imageProxy.width
            val height = imageProxy.height
            if (width <= 0 || height <= 0) return

            val yPlane = imageProxy.planes[0]
            val yBytes = extractTightLuma(
                buffer = yPlane.buffer,
                width = width,
                height = height,
                rowStride = yPlane.rowStride,
                pixelStride = yPlane.pixelStride,
            )

            val cropW = (width * 0.65f).toInt().coerceIn(1, width)
            val cropH = (height * 0.65f).toInt().coerceIn(1, height)
            val cropLeft = ((width - cropW) / 2).coerceAtLeast(0)
            val cropTop = ((height - cropH) / 2).coerceAtLeast(0)

            var rawText = decodeRegion(yBytes, width, height, cropLeft, cropTop, cropW, cropH)
            frameCounter++
            if (rawText == null && frameCounter % 3 == 0) {
                rawText = decodeRegion(yBytes, width, height, 0, 0, width, height)
            }

            if (!rawText.isNullOrBlank() && detected.compareAndSet(false, true)) {
                onQrDetected(rawText)
            }
        } finally {
            imageProxy.close()
        }
    }

    private fun decodeRegion(
        yuvData: ByteArray,
        dataWidth: Int,
        dataHeight: Int,
        left: Int,
        top: Int,
        regionWidth: Int,
        regionHeight: Int,
    ): String? {
        return try {
            val source = PlanarYUVLuminanceSource(
                yuvData,
                dataWidth,
                dataHeight,
                left,
                top,
                regionWidth,
                regionHeight,
                false,
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decodeWithState(bitmap)?.text?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    private fun extractTightLuma(
        buffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
    ): ByteArray {
        val needed = width * height
        if (yBuffer.size < needed) {
            yBuffer = ByteArray(needed)
        }
        val dup = buffer.duplicate().apply { rewind() }
        if (rowStride == width && pixelStride == 1 && dup.remaining() >= needed) {
            dup.get(yBuffer, 0, needed)
            return yBuffer
        }

        var dstOffset = 0
        for (row in 0 until height) {
            val rowStart = row * rowStride
            if (rowStart >= dup.limit()) break
            dup.position(rowStart)
            if (pixelStride == 1) {
                val copyLen = minOf(width, dup.remaining())
                dup.get(yBuffer, dstOffset, copyLen)
                if (copyLen < width) {
                    yBuffer.fill(0, dstOffset + copyLen, dstOffset + width)
                }
            } else {
                for (col in 0 until width) {
                    val idx = rowStart + col * pixelStride
                    yBuffer[dstOffset + col] = if (idx < dup.limit()) dup.get(idx) else 0
                }
            }
            dstOffset += width
        }
        return yBuffer
    }
}
