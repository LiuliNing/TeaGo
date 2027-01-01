package com.teago.data.sync

import android.os.Build
import com.teago.BuildConfig
import com.teago.data.repository.TeaRepository
import com.teago.domain.TastingSession
import com.teago.domain.TeaItem
import com.teago.platform.TeaPhotoEncoder
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** 局域网同步实时进度状态，用于驱动底部抽屉展示。 */
data class SyncProgressSnapshot(
    val vaultName: String = "Obsidian 桌面端",
    val teaCount: Int = 0,
    val tastingCount: Int = 0,
    val totalMediaCount: Int = 0,
    val skippedMediaCount: Int = 0,
    val uploadedMediaCount: Int = 0,
    val missingLocalMediaCount: Int = 0,
    val progressPercent: Int = 0,
    val stageMessage: String = "",
)

/**
 * TeaGo 局域网纯扫码同步客户端：
 * 严格实现 docs/contracts/v0.1-sync-contract.md（v1.1 协议：并发 ping 探测、SHA-256 媒体去重、推送与恢复进度回调）。
 */
class TeaGoLanSyncClient(
    private val repository: TeaRepository,
    private val photoEncoder: TeaPhotoEncoder,
) {
    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(lanOnlyInterceptor())
        .build()

    private val syncClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(lanOnlyInterceptor())
        .build()

    /** 并发探测候选局域网地址，返回最快可用基址与 Vault 名称。 */
    suspend fun probeFastestBaseUrl(candidateBaseUrls: List<String>): Pair<String, String> =
        withContext(Dispatchers.IO) {
            if (candidateBaseUrls.isEmpty()) error("二维码中无可用局域网地址")
            val validUrls = candidateBaseUrls.filter(::isAllowedLanBaseUrl)
            if (validUrls.isEmpty()) error("二维码中不含合法的局域网地址，已拦截非内网连接")
            probeFirstAvailableUrl(validUrls) { trimmed ->
                val req = Request.Builder()
                    .url("$trimmed/api/v1/sync/ping")
                    .get()
                    .build()
                probeClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    val body = resp.body.string()
                    val json = JSONObject(body)
                    if (!json.optBoolean("ok", false)) throw IOException("ping ok=false")
                    json.optString("vaultName").ifBlank { "Obsidian 桌面端" }
                }
            }
        }

    /** 执行 App -> Obsidian 推送同步闭环。 */
    suspend fun pushAllToObsidian(
        payload: QrPayload.PushSession,
        baseUrl: String,
        vaultName: String,
        onProgress: (SyncProgressSnapshot) -> Unit,
    ): CommitResult = withContext(Dispatchers.IO) {
        val bundles = repository.getAllSyncBundle()
        val activeTeas = bundles.filter { !it.first.isDeleted }
        val tastingCount = activeTeas.sumOf { it.second.size }
        val allHashes = collectMediaHashes(bundles)

        onProgress(
            SyncProgressSnapshot(
                vaultName = vaultName,
                teaCount = activeTeas.size,
                tastingCount = tastingCount,
                totalMediaCount = allHashes.size,
                progressPercent = 10,
                stageMessage = "正在与电脑端握手…",
            ),
        )

        // 1. Handshake
        val hsBody = JSONObject()
            .put("deviceName", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("teaCount", activeTeas.size)
            .put("sessionCount", tastingCount)
            .put("mediaCount", allHashes.size)
            .toString()
        postJson(
            "$baseUrl/api/v1/sync/sessions/${payload.sessionId}/handshake",
            payload.token,
            hsBody,
        )

        var uploadedCount = 0
        var missingTotal = 0
        var missingLocalCount = 0
        try {
            // 2. Media check (SHA-256 去重)
            val missingHashes = if (allHashes.isEmpty()) {
                emptyList()
            } else {
                val checkResp = postJson(
                    "$baseUrl/api/v1/sync/sessions/${payload.sessionId}/media/check",
                    payload.token,
                    JSONObject().put("sha256List", JSONArray(allHashes)).toString(),
                )
                val missingArr = JSONObject(checkResp).optJSONArray("missing") ?: JSONArray()
                buildList(missingArr.length()) {
                    for (i in 0 until missingArr.length()) add(missingArr.getString(i))
                }
            }
            missingTotal = missingHashes.size
            val skippedCount = (allHashes.size - missingHashes.size).coerceAtLeast(0)

            // 3. Upload missing WebP photos
            missingHashes.forEachIndexed { idx, sha ->
                val bytes = photoEncoder.readMediaBytes(sha)
                val pct = 20 + ((idx + 1) * 65 / missingHashes.size.coerceAtLeast(1))
                if (bytes != null) {
                    uploadedCount++
                    val msg = "正在同步压缩图片 ${idx + 1} / ${missingHashes.size}"
                    onProgress(
                        SyncProgressSnapshot(
                            vaultName = vaultName,
                            teaCount = activeTeas.size,
                            tastingCount = tastingCount,
                            totalMediaCount = allHashes.size,
                            skippedMediaCount = skippedCount,
                            uploadedMediaCount = uploadedCount,
                            missingLocalMediaCount = missingLocalCount,
                            progressPercent = pct,
                            stageMessage = msg,
                        ),
                    )
                    putBinary(
                        "$baseUrl/api/v1/sync/sessions/${payload.sessionId}/media/$sha",
                        payload.token,
                        bytes,
                    )
                    reportProgress(
                        baseUrl,
                        payload.sessionId,
                        payload.token,
                        "UPLOADING",
                        pct,
                        msg,
                        uploadedCount,
                        missingHashes.size,
                    )
                } else {
                    missingLocalCount++
                }
            }

            // 4. Commit
            val commitMsg = "正在写入 Obsidian 茶叶档案…"
            onProgress(
                SyncProgressSnapshot(
                    vaultName = vaultName,
                    teaCount = activeTeas.size,
                    tastingCount = tastingCount,
                    totalMediaCount = allHashes.size,
                    skippedMediaCount = skippedCount,
                    uploadedMediaCount = uploadedCount,
                    missingLocalMediaCount = missingLocalCount,
                    progressPercent = 92,
                    stageMessage = commitMsg,
                ),
            )
            val commitResp = postJson(
                "$baseUrl/api/v1/sync/sessions/${payload.sessionId}/commit",
                payload.token,
                SyncJsonMapper.encodeCommitBody(bundles),
            )
            val result = SyncJsonMapper.parseCommitResult(commitResp)
            val missingSuffix = if (missingLocalCount > 0) "（跳过 $missingLocalCount 张本地缺失图）" else ""
            onProgress(
                SyncProgressSnapshot(
                    vaultName = vaultName,
                    teaCount = activeTeas.size,
                    tastingCount = tastingCount,
                    totalMediaCount = allHashes.size,
                    skippedMediaCount = skippedCount,
                    uploadedMediaCount = uploadedCount,
                    missingLocalMediaCount = missingLocalCount,
                    progressPercent = 100,
                    stageMessage = "同步完成：新建 ${result.createdNotes} 篇，更新 ${result.updatedNotes} 篇$missingSuffix",
                ),
            )
            result
        } catch (err: Throwable) {
            reportProgress(
                baseUrl,
                payload.sessionId,
                payload.token,
                "FAILED",
                0,
                err.message ?: "手机端同步中断",
                uploadedCount,
                missingTotal,
            )
            throw err
        }
    }

    /** 拉取恢复清单供用户确认。 */
    suspend fun fetchRestoreManifest(
        payload: QrPayload.RestoreBundle,
        baseUrl: String,
    ): RestoreManifest = withContext(Dispatchers.IO) {
        val json = getString(
            "$baseUrl/api/v1/sync/restore-bundles/${payload.bundleId}/manifest",
            payload.token,
        )
        SyncJsonMapper.parseRestoreManifest(json)
    }

    /** 执行 Obsidian -> App 全量恢复闭环，并向 OB 弹窗上报拉图、写库、完成或失败进度。 */
    suspend fun executeRestore(
        payload: QrPayload.RestoreBundle,
        baseUrl: String,
        manifest: RestoreManifest,
        onProgress: (SyncProgressSnapshot) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        var downloadedCount = 0
        var totalToDownload = 0
        try {
            onProgress(
                SyncProgressSnapshot(
                    vaultName = manifest.vaultName,
                    teaCount = manifest.teaCount,
                    tastingCount = manifest.tastingCount,
                    totalMediaCount = manifest.mediaCount,
                    progressPercent = 20,
                    stageMessage = "正在拉取茶卡与评测数据…",
                ),
            )
            val rawPayload = getString(
                "$baseUrl/api/v1/sync/restore-bundles/${payload.bundleId}/payload",
                payload.token,
            )
            val (bundles, mediaRefs) = SyncJsonMapper.parseRestorePayload(rawPayload)
            val missingHashes = mediaRefs
                .mapNotNull { TeaPhotoEncoder.extractSha256(it) }
                .distinct()
                .filter { photoEncoder.resolveMediaFile("media:$it") == null }
            totalToDownload = missingHashes.size
            val skipped = (mediaRefs.size - missingHashes.size).coerceAtLeast(0)

            missingHashes.forEachIndexed { idx, sha ->
                val pct = 30 + ((idx + 1) * 55 / missingHashes.size.coerceAtLeast(1))
                val msg = "正在恢复茶照 ${idx + 1} / ${missingHashes.size}"
                downloadedCount = idx + 1
                onProgress(
                    SyncProgressSnapshot(
                        vaultName = manifest.vaultName,
                        teaCount = manifest.teaCount,
                        tastingCount = manifest.tastingCount,
                        totalMediaCount = mediaRefs.size,
                        skippedMediaCount = skipped,
                        uploadedMediaCount = downloadedCount,
                        progressPercent = pct,
                        stageMessage = msg,
                    ),
                )
                val bytes = getBytes("$baseUrl/api/v1/media/$sha", payload.token)
                photoEncoder.storeRestoredMedia(sha, bytes)
                reportRestoreProgress(
                    baseUrl,
                    payload.bundleId,
                    payload.token,
                    "UPLOADING",
                    pct,
                    msg,
                    downloadedCount,
                    missingHashes.size,
                )
            }

            val writeMsg = "正在写入本地 Room 数据库…"
            onProgress(
                SyncProgressSnapshot(
                    vaultName = manifest.vaultName,
                    teaCount = manifest.teaCount,
                    tastingCount = manifest.tastingCount,
                    totalMediaCount = mediaRefs.size,
                    skippedMediaCount = skipped,
                    uploadedMediaCount = downloadedCount,
                    progressPercent = 92,
                    stageMessage = writeMsg,
                ),
            )
            reportRestoreProgress(
                baseUrl,
                payload.bundleId,
                payload.token,
                "COMMITTING",
                92,
                writeMsg,
                downloadedCount,
                totalToDownload,
            )

            repository.upsertFromRestore(bundles)

            val doneMsg = "已恢复 ${bundles.size} 款茶卡到本地"
            onProgress(
                SyncProgressSnapshot(
                    vaultName = manifest.vaultName,
                    teaCount = bundles.size,
                    tastingCount = manifest.tastingCount,
                    totalMediaCount = mediaRefs.size,
                    skippedMediaCount = skipped,
                    uploadedMediaCount = downloadedCount,
                    progressPercent = 100,
                    stageMessage = doneMsg,
                ),
            )
            reportRestoreProgress(
                baseUrl,
                payload.bundleId,
                payload.token,
                "COMPLETED",
                100,
                doneMsg,
                downloadedCount,
                totalToDownload,
            )
            bundles.size
        } catch (err: Throwable) {
            reportRestoreProgress(
                baseUrl,
                payload.bundleId,
                payload.token,
                "FAILED",
                0,
                err.message ?: "手机端恢复中断",
                downloadedCount,
                totalToDownload,
            )
            throw err
        }
    }

    private fun collectMediaHashes(bundles: List<Pair<TeaItem, List<TastingSession>>>): List<String> {
        val set = LinkedHashSet<String>()
        fun addRef(ref: String?) {
            TeaPhotoEncoder.extractSha256(ref)?.let(set::add)
        }
        for ((tea, sessions) in bundles) {
            addRef(tea.coverDryRef)
            addRef(tea.coverLiquorRef)
            addRef(tea.coverLeafRef)
            tea.packagingPhotoRefs.forEach(::addRef)
            for (s in sessions) {
                addRef(s.dryPhotoRef)
                addRef(s.liquorPhotoRef)
                addRef(s.leafPhotoRef)
            }
        }
        return set.toList()
    }

    private fun reportProgress(
        baseUrl: String,
        sessionId: String,
        token: String,
        status: String,
        percent: Int,
        message: String,
        uploaded: Int,
        total: Int,
    ) {
        runCatching {
            val body = JSONObject()
                .put("status", status)
                .put("progressPercent", percent)
                .put("stageMessage", message)
                .put("uploadedMediaCount", uploaded)
                .put("totalMediaCount", total)
                .toString()
            postJson("$baseUrl/api/v1/sync/sessions/$sessionId/progress", token, body)
        }
    }

    private fun reportRestoreProgress(
        baseUrl: String,
        bundleId: String,
        token: String,
        status: String,
        percent: Int,
        message: String,
        downloaded: Int,
        total: Int,
    ) {
        runCatching {
            val body = JSONObject()
                .put("status", status)
                .put("progressPercent", percent)
                .put("stageMessage", message)
                .put("uploadedMediaCount", downloaded)
                .put("totalMediaCount", total)
                .toString()
            postJson("$baseUrl/api/v1/sync/restore-bundles/$bundleId/progress", token, body)
        }
    }

    private fun getString(url: String, token: String): String {
        val req = Request.Builder()
            .url(url)
            .header("X-Sync-Token", token)
            .get()
            .build()
        syncClient.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) throw IOException("请求失败 (${resp.code})：$body")
            return body
        }
    }

    private fun getBytes(url: String, token: String): ByteArray {
        val req = Request.Builder()
            .url(url)
            .header("X-Sync-Token", token)
            .get()
            .build()
        syncClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("下载图片失败 (${resp.code})")
            return resp.body.bytes()
        }
    }

    private fun postJson(url: String, token: String, json: String): String {
        val req = Request.Builder()
            .url(url)
            .header("X-Sync-Token", token)
            .post(json.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        syncClient.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) throw IOException("请求失败 (${resp.code})：$body")
            return body
        }
    }

    private fun putBinary(url: String, token: String, bytes: ByteArray) {
        val req = Request.Builder()
            .url(url)
            .header("X-Sync-Token", token)
            .put(bytes.toRequestBody(WEBP_MEDIA_TYPE))
            .build()
        syncClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("上传图片失败 (${resp.code})：${resp.body.string()}")
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val WEBP_MEDIA_TYPE = "image/webp".toMediaType()

        private fun lanOnlyInterceptor(): Interceptor = Interceptor { chain ->
            val request = chain.request()
            if (!isAllowedLanBaseUrl(request.url.toString())) {
                throw IOException("局域网同步仅允许连接私网或本机地址，已拦截非内网请求")
            }
            chain.proceed(request)
        }

        /**
         * 并发竞速探测最快成功的局域网基址：
         * 任一路快速失败不会阻断或拖慢其他候选路径，首个成功者即刻返回并取消剩余探测协程。
         */
        internal suspend fun probeFirstAvailableUrl(
            candidateUrls: List<String>,
            probeOne: suspend (String) -> String,
        ): Pair<String, String> = coroutineScope {
            val channel = Channel<Result<Pair<String, String>>>(candidateUrls.size)
            val jobs = candidateUrls.map { rawUrl ->
                val trimmed = rawUrl.trimEnd('/')
                async {
                    val result = runCatching { trimmed to probeOne(trimmed) }
                    channel.send(result)
                }
            }
            try {
                repeat(candidateUrls.size) {
                    val res = channel.receive()
                    res.getOrNull()?.let { winner ->
                        jobs.forEach { it.cancel() }
                        return@coroutineScope winner
                    }
                }
                error("无法连接电脑 Obsidian，请确认手机与电脑处于同一 Wi-Fi 且防火墙已放行")
            } finally {
                channel.close()
                jobs.forEach { it.cancel() }
            }
        }

        /**
         * 校验局域网同步基址是否属于私网或本机回环地址，防止恶意二维码诱导明文外泄至公网。
         * 允许：`localhost`、`::1`、`10.0.0.0/8`、`172.16.0.0/12`、`192.168.0.0/16`、`127.0.0.0/8`、`100.64.0.0/10`。
         * 拦截：`169.254.0.0/16` 链路本地与 `198.18.0.0/15`（代理工具 fake-ip 虚网段）。
         */
        internal fun isAllowedLanBaseUrl(rawUrl: String): Boolean {
            val url = rawUrl.trim().toHttpUrlOrNull() ?: return false
            if (!url.scheme.equals("http", ignoreCase = true) && !url.scheme.equals("https", ignoreCase = true)) {
                return false
            }
            val host = url.host.trim().lowercase()
            if (host == "localhost" || host == "::1") return true
            val parts = host.split('.')
            if (parts.size != 4) return false
            val octets = parts.map { part ->
                val n = part.toIntOrNull() ?: return false
                if (n !in 0..255) return false
                n
            }
            val a = octets[0]
            val b = octets[1]
            return when {
                a == 198 && (b == 18 || b == 19) -> false
                a == 169 && b == 254 -> false
                a == 10 -> true
                a == 172 && b in 16..31 -> true
                a == 192 && b == 168 -> true
                a == 127 -> true
                a == 100 && b in 64..127 -> true
                else -> false
            }
        }
    }
}
