package com.teago.data.update

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * TeaGo 应用更新纯规则与安全校验引擎：
 * - 版本号比较（优先 versionCode，降级 SemVer）；
 * - 24 小时冷启动弹窗冷却与「忽略此版本」规则；
 * - update-manifest.json 严格解析、HTTPS 校验与文件名防路径穿越；
 * - APK 流式 SHA-256 摘要计算。
 */
object TeaUpdatePolicy {

    const val DEFAULT_PROMPT_COOLDOWN_MS: Long = 24L * 60L * 60L * 1000L
    const val DEFAULT_CNB_RELEASES_URL: String = "https://cnb.cool/TeaGo-2027/TeaGo/-/releases"
    const val DEFAULT_GITHUB_RELEASES_URL: String = "https://github.com/LiuliNing/TeaGo/releases/latest"

    private val sha256Regex = Regex("^[0-9a-f]{64}$")
    private val apkFileNameRegex = Regex("^[A-Za-z0-9._-]+\\.apk$")

    /**
     * 判断远端清单是否高于当前已安装版本。
     * 当清单携带有效的正数 versionCode 时严格按 versionCode 比较；否则降级比较语义化版本号。
     */
    fun isNewerVersion(
        manifest: TeaUpdateManifest,
        currentVersionCode: Int,
        currentVersionName: String,
    ): Boolean {
        if (manifest.versionCode > 0) {
            return manifest.versionCode > currentVersionCode
        }
        return compareSemVer(manifest.versionName, currentVersionName) > 0
    }

    /**
     * 比较两个语义化版本号（如 v1.3.1 与 1.3.0），返回正数表示 remote 更新。
     */
    fun compareSemVer(remoteVersion: String, localVersion: String): Int {
        val remoteParts = parseSemVerParts(remoteVersion)
        val localParts = parseSemVerParts(localVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (idx in 0 until maxLen) {
            val r = remoteParts.getOrElse(idx) { 0 }
            val l = localParts.getOrElse(idx) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun parseSemVerParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split('.').map { segment ->
            segment.trim().toIntOrNull() ?: 0
        }
    }

    /**
     * 判断冷启动静默检查发现新版本后是否应主动弹出更新提示框。
     * 注意：手动点击「检查更新」不受本冷却与忽略策略限制。
     */
    fun shouldAutoPrompt(
        remoteVersionCode: Int,
        ignoredVersionCode: Int,
        lastPromptAtMs: Long,
        nowMs: Long,
        cooldownMs: Long = DEFAULT_PROMPT_COOLDOWN_MS,
    ): Boolean {
        if (remoteVersionCode <= 0) return false
        if (remoteVersionCode == ignoredVersionCode) return false
        if (lastPromptAtMs <= 0L) return true
        return (nowMs - lastPromptAtMs) >= cooldownMs
    }

    /**
     * 校验 URL 是否为安全的 https:// 地址（非空 host、无内嵌用户名密码）。
     */
    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) &&
            parsed.host.isNotBlank() &&
            parsed.username.isEmpty() &&
            parsed.password.isEmpty()
    }

    /**
     * 校验 APK 文件名是否安全（仅允许单层文件名，禁止斜杠与上级目录引用，且必须以 .apk 结尾）。
     */
    fun isSafeApkFileName(apkName: String): Boolean {
        val trimmed = apkName.trim()
        if (trimmed.isEmpty() || trimmed.contains("..")) return false
        if (trimmed.contains('/') || trimmed.contains('\\')) return false
        return apkFileNameRegex.matches(trimmed)
    }

    /**
     * 严格解析并校验 update-manifest.json 内容，不合法时抛出 [IllegalArgumentException]。
     */
    fun parseManifestJson(rawJson: String): TeaUpdateManifest {
        val root = runCatching { JSONObject(rawJson) }.getOrElse {
            throw IllegalArgumentException("更新清单 JSON 格式无效", it)
        }
        val schemaVersion = root.optInt("schemaVersion", 1)
        val versionCode = root.optInt("versionCode", 0)
        val versionName = root.optString("versionName", "").trim().removePrefix("v").removePrefix("V")
        require(versionName.isNotBlank()) { "更新清单缺少有效的 versionName" }

        val tag = root.optString("tag", "").trim().ifBlank { "v$versionName" }
        val publishedAt = root.optString("publishedAt", "").trim()

        val apkName = root.optString("apkName", "").trim()
        require(isSafeApkFileName(apkName)) { "更新清单中的 apkName 不合法：$apkName" }

        val sizeBytes = root.optLong("sizeBytes", 0L).coerceAtLeast(0L)
        val sha256 = root.optString("sha256", "").trim().lowercase()
        require(sha256Regex.matches(sha256)) { "更新清单中的 sha256 校验值格式无效" }

        val releaseNotes = root.optString("releaseNotes", "").trim()
            .ifBlank { "本次更新包含稳定性改进与体验优化。" }

        val rawUrls = root.optJSONArray("downloadUrls")
            ?: throw IllegalArgumentException("更新清单缺少 downloadUrls 列表")
        val downloadUrls = parseDownloadSources(rawUrls)
        require(downloadUrls.isNotEmpty()) { "更新清单中没有可用的 https:// 下载通道" }

        val releasePageUrl = root.optString("releasePageUrl", "").trim()
            .takeIf(::isSafeHttpsUrl)
            ?: DEFAULT_CNB_RELEASES_URL
        val fallbackReleasePageUrl = root.optString("fallbackReleasePageUrl", "").trim()
            .takeIf(::isSafeHttpsUrl)
            ?: DEFAULT_GITHUB_RELEASES_URL

        return TeaUpdateManifest(
            schemaVersion = schemaVersion,
            tag = tag,
            versionCode = versionCode,
            versionName = versionName,
            publishedAt = publishedAt,
            apkName = apkName,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            releaseNotes = releaseNotes,
            releasePageUrl = releasePageUrl,
            fallbackReleasePageUrl = fallbackReleasePageUrl,
            downloadUrls = downloadUrls,
        )
    }

    private fun parseDownloadSources(array: JSONArray): List<TeaUpdateDownloadSource> {
        val result = mutableListOf<TeaUpdateDownloadSource>()
        for (i in 0 until array.length()) {
            val item = array.opt(i) ?: continue
            when (item) {
                is JSONObject -> {
                    val url = item.optString("url", "").trim()
                    if (!isSafeHttpsUrl(url)) continue
                    val label = item.optString("label", "").trim().ifBlank { inferSourceLabel(url) }
                    result.add(TeaUpdateDownloadSource(label = label, url = url))
                }
                is String -> {
                    val url = item.trim()
                    if (!isSafeHttpsUrl(url)) continue
                    result.add(TeaUpdateDownloadSource(label = inferSourceLabel(url), url = url))
                }
            }
        }
        return result
    }

    private fun inferSourceLabel(url: String): String {
        val host = url.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
        return when {
            host.contains("cnb.cool") -> "CNB 国内高速通道"
            host.contains("github.com") || host.contains("githubusercontent.com") -> "GitHub 官方源"
            else -> host.ifBlank { "备用下载通道" }
        }
    }

    /**
     * 流式计算本地文件的 SHA-256 小写十六进制摘要（64KB 缓冲，避免大文件内存占用）。
     */
    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString(separator = "") { byte ->
            "%02x".format(byte.toInt() and 0xFF)
        }
    }
}
