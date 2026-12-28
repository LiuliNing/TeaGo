package com.teago.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.teago.data.local.dao.MediaAssetDao
import com.teago.data.local.entity.MediaAssetEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 茶样照片编码与内容寻址去重器：
 * - 读取 EXIF Orientation 自动摆正；
 * - 限制长边最大 1600px 并压缩为 WebP（质量 82）；
 * - 以内容 64 位小写 SHA-256 命名落盘至 `filesDir/media/<sha256>.webp`，返回 `media:<sha256>`。
 */
class TeaPhotoEncoder(
    private val context: Context,
    private val mediaDao: MediaAssetDao,
) {
    private val mediaDir: File = File(context.filesDir, "media").apply { mkdirs() }

    /** 从系统相册或相机临时 Uri 导入、压缩并去重存储图片，返回 `media:<sha256>`。 */
    suspend fun importAndCompress(uri: Uri): String = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取图片输入流")
        val orientation = rawBytes.inputStream().use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)

        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: error("图片解码失败")

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        val scaled = scaleToMaxEdge(oriented, MAX_EDGE_PX)
        if (scaled !== oriented) oriented.recycle()

        val webpBytes = ByteArrayOutputStream().use { out ->
            @Suppress("DEPRECATION")
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            scaled.compress(format, WEBP_QUALITY, out)
            out.toByteArray()
        }
        val finalW = scaled.width
        val finalH = scaled.height
        scaled.recycle()

        storeCompressedWebp(webpBytes, finalW, finalH)
    }

    /** 直接落盘从 Obsidian 恢复包下载的 WebP 字节流并校验哈希一致。 */
    suspend fun storeRestoredMedia(expectedSha256: String, bytes: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            val actualSha = sha256Hex(bytes)
            if (!actualSha.equals(expectedSha256, ignoreCase = true)) return@withContext false
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            storeCompressedWebp(bytes, bounds.outWidth.coerceAtLeast(1), bounds.outHeight.coerceAtLeast(1))
            true
        }

    /** 将 `media:<sha256>` 解析为本地已存在的文件对象。 */
    fun resolveMediaFile(mediaRef: String?): File? {
        val sha = extractSha256(mediaRef) ?: return null
        val file = File(mediaDir, "$sha.webp")
        return file.takeIf { it.exists() }
    }

    fun readMediaBytes(sha256: String): ByteArray? {
        val file = File(mediaDir, "${sha256.lowercase()}.webp")
        return if (file.exists()) file.readBytes() else null
    }

    private suspend fun storeCompressedWebp(bytes: ByteArray, width: Int, height: Int): String {
        val sha = sha256Hex(bytes)
        val target = File(mediaDir, "$sha.webp")
        if (!target.exists()) {
            target.writeBytes(bytes)
        }
        mediaDao.insertIgnore(
            MediaAssetEntity(
                sha256 = sha,
                localPath = "media/$sha.webp",
                mimeType = "image/webp",
                width = width,
                height = height,
                byteSize = bytes.size,
                createdAt = Instant.now().toString(),
            ),
        )
        return "media:$sha"
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (maxOf(w, h) / 2 >= maxEdge) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    private fun scaleToMaxEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxEdge || longest <= 0) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val dstW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val dstH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        const val MAX_EDGE_PX = 1600
        const val WEBP_QUALITY = 82

        fun extractSha256(mediaRef: String?): String? {
            if (mediaRef == null) return null
            val trimmed = mediaRef.trim()
            if (!trimmed.startsWith("media:")) return null
            val sha = trimmed.removePrefix("media:").lowercase()
            return sha.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
        }

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
    }
}
