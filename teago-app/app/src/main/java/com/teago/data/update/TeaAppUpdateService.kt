package com.teago.data.update

import android.content.Context
import com.teago.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 远端更新清单与 APK 下载结果封装（同时保留原始 JSON 文本供本地缓存）。
 */
data class TeaFetchedManifest(
    val manifest: TeaUpdateManifest,
    val rawJson: String,
    val sourceLabel: String,
)

/**
 * 应用内更新网络服务：
 * - 元数据查询：按「CNB 国内高速通道 -> GitHub 官方源」顺序拉取 update-manifest.json；
 * - APK 流式下载：支持实时进度回调、协程取消、多通道自动回退与强制 SHA-256 校验；
 * - 安全约束：允许 HTTPS 到 HTTPS 的 CDN 重定向（如对象存储），禁止跨协议降级到 HTTP。
 */
class TeaAppUpdateService(
    context: Context,
    private val cnbRepoSlug: String = BuildConfig.UPDATE_CNB_REPO_SLUG,
    private val githubRepo: String = BuildConfig.UPDATE_GITHUB_REPO,
) {
    private val appContext = context.applicationContext

    private val metadataClient: OkHttpClient = buildSecureUpdateClient(
        connectTimeoutSec = 6L,
        readTimeoutSec = 8L,
        callTimeoutSec = 10L,
    )

    private val downloadClient: OkHttpClient = buildSecureUpdateClient(
        connectTimeoutSec = 10L,
        readTimeoutSec = 20L,
        callTimeoutSec = 180L,
    )

    /**
     * 构造按优先级排列的更新清单查询通道。
     */
    fun buildManifestSources(): List<TeaUpdateDownloadSource> {
        val sources = mutableListOf<TeaUpdateDownloadSource>()
        val cnbSlug = cnbRepoSlug.trim().trim('/')
        if (cnbSlug.isNotEmpty()) {
            sources.add(
                TeaUpdateDownloadSource(
                    label = "CNB 国内高速通道",
                    url = "https://cnb.cool/$cnbSlug/-/releases/latest/download/update-manifest.json",
                ),
            )
        }
        val ghSlug = githubRepo.trim().trim('/')
        if (ghSlug.isNotEmpty()) {
            sources.add(
                TeaUpdateDownloadSource(
                    label = "GitHub 官方源",
                    url = "https://github.com/$ghSlug/releases/latest/download/update-manifest.json",
                ),
            )
        }
        return sources
    }

    /**
     * 按配置顺序查询最新 update-manifest.json；单源失败或超时自动回退下一个源。
     */
    suspend fun fetchLatestManifest(): Result<TeaFetchedManifest> = withContext(Dispatchers.IO) {
        val sources = buildManifestSources()
        if (sources.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("未配置有效的更新源"))
        }

        val errors = mutableListOf<String>()
        for (source in sources) {
            try {
                val request = Request.Builder()
                    .url(source.url)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache")
                    .header("User-Agent", "TeaGo-Android/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                metadataClient.newCall(request).awaitExecute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("响应体为空")
                    val contentLength = body.contentLength()
                    if (contentLength > MAX_MANIFEST_BYTES) {
                        throw IOException("清单文件体积异常")
                    }
                    val rawBytes = body.source().use { buffered ->
                        val textBytes = buffered.readByteArray()
                        if (textBytes.size > MAX_MANIFEST_BYTES) {
                            throw IOException("清单文件超出上限")
                        }
                        textBytes
                    }
                    val rawJson = rawBytes.toString(Charsets.UTF_8)
                    val manifest = TeaUpdatePolicy.parseManifestJson(rawJson)
                    return@withContext Result.success(
                        TeaFetchedManifest(
                            manifest = manifest,
                            rawJson = rawJson,
                            sourceLabel = source.label,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errors.add("${source.label}（${e.message ?: "连接失败"}）")
            }
        }

        Result.failure(IOException("无法连接更新服务：${errors.joinToString("；")}"))
    }

    /**
     * 按清单中的下载源顺序下载并校验 APK；校验通过后返回可安装本地文件。
     */
    suspend fun downloadAndVerifyApk(
        manifest: TeaUpdateManifest,
        onProgress: (sourceLabel: String, downloadedBytes: Long, totalBytes: Long) -> Unit,
        onVerifying: (sourceLabel: String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = getUpdatesDir()
        val targetFile = File(updatesDir, manifest.apkName)

        // 若本地已有同名 APK 且 SHA-256 完全匹配，直接复用（避免开启安装权限后重复耗流下载）
        if (targetFile.isFile && targetFile.length() > 0L) {
            val cachedDigest = runCatching { TeaUpdatePolicy.sha256Hex(targetFile) }.getOrNull()
            if (cachedDigest != null && cachedDigest.equals(manifest.sha256, ignoreCase = true)) {
                cleanupOtherUpdates(updatesDir, keepName = manifest.apkName)
                return@withContext Result.success(targetFile)
            }
        }

        cleanupOtherUpdates(updatesDir, keepName = null)
        val partFile = File(updatesDir, "${manifest.apkName}.part")
        val errors = mutableListOf<String>()

        for (source in manifest.downloadUrls) {
            partFile.delete()
            try {
                val request = Request.Builder()
                    .url(source.url)
                    .header("User-Agent", "TeaGo-Android/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                onProgress(source.label, 0L, manifest.sizeBytes.coerceAtLeast(0L))

                downloadClient.newCall(request).awaitExecute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("下载响应体为空")
                    val reportedLength = body.contentLength()
                    val totalBytes = when {
                        reportedLength > 0L -> reportedLength
                        manifest.sizeBytes > 0L -> manifest.sizeBytes
                        else -> -1L
                    }
                    if (reportedLength > MAX_APK_BYTES) {
                        throw IOException("安装包体积超过安全上限")
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastNotifyBytes = 0L
                            var lastNotifyTimeMs = 0L

                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (read == 0) continue

                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    throw IOException("安装包下载体积超过安全上限")
                                }
                                output.write(buffer, 0, read)

                                val now = System.currentTimeMillis()
                                if (downloaded - lastNotifyBytes >= PROGRESS_STEP_BYTES ||
                                    now - lastNotifyTimeMs >= PROGRESS_INTERVAL_MS
                                ) {
                                    lastNotifyBytes = downloaded
                                    lastNotifyTimeMs = now
                                    onProgress(source.label, downloaded, totalBytes)
                                }
                            }
                            output.flush()
                            onProgress(source.label, downloaded, totalBytes)
                        }
                    }
                }

                onVerifying(source.label)
                val actualDigest = TeaUpdatePolicy.sha256Hex(partFile)
                if (!actualDigest.equals(manifest.sha256, ignoreCase = true)) {
                    throw IOException("SHA-256 校验未通过")
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                return@withContext Result.success(targetFile)
            } catch (e: CancellationException) {
                partFile.delete()
                throw e
            } catch (e: Exception) {
                partFile.delete()
                errors.add("${source.label}（${e.message ?: "下载失败"}）")
            }
        }

        Result.failure(IOException("下载安装包失败：${errors.joinToString("；")}"))
    }

    /**
     * 清理更新缓存目录中的全部旧 APK 与未完成分片文件（用于已升级后释放空间）。
     */
    fun cleanupAllCachedUpdates() {
        val dir = File(appContext.cacheDir, UPDATES_DIR_NAME)
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    private fun getUpdatesDir(): File =
        File(appContext.cacheDir, UPDATES_DIR_NAME).apply { mkdirs() }

    private fun cleanupOtherUpdates(dir: File, keepName: String?) {
        dir.listFiles()?.forEach { file ->
            if (keepName == null || file.name != keepName) {
                runCatching { file.delete() }
            }
        }
    }

    private fun buildSecureUpdateClient(
        connectTimeoutSec: Long,
        readTimeoutSec: Long,
        callTimeoutSec: Long,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
        .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .addInterceptor { chain ->
            val request = chain.request()
            if (!request.url.isHttps) {
                throw IOException("安全限制：仅允许通过 https:// 下载更新")
            }
            chain.proceed(request)
        }
        .build()

    private suspend fun Call.awaitExecute(): Response =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cancel() }
            enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (cont.isActive) {
                            cont.resumeWithException(e)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        if (cont.isActive) {
                            cont.resume(response)
                        } else {
                            response.close()
                        }
                    }
                },
            )
        }

    companion object {
        private const val UPDATES_DIR_NAME = "updates"
        private const val MAX_MANIFEST_BYTES = 256 * 1024
        private const val MAX_APK_BYTES = 150L * 1024L * 1024L
        private const val PROGRESS_STEP_BYTES = 64L * 1024L
        private const val PROGRESS_INTERVAL_MS = 120L
    }
}
