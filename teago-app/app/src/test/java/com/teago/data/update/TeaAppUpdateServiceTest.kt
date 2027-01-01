package com.teago.data.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TeaGo 应用更新策略与清单解析单元测试：
 * 覆盖 update-manifest.json 严格校验、版本号比较、24h 冷却与忽略版本策略以及 SHA-256 摘要校验。
 */
class TeaAppUpdateServiceTest {

    private val validSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

    @Test
    fun `parseManifestJson supports object and string urls and filters insecure http`() {
        val raw = """
            {
              "schemaVersion": 1,
              "tag": "v1.3.1",
              "versionCode": 12,
              "versionName": "1.3.1",
              "publishedAt": "2027-01-02T08:00:00Z",
              "apkName": "TeaGo-v1.3.1-release.apk",
              "sizeBytes": 18432000,
              "sha256": "${validSha256.uppercase()}",
              "releaseNotes": "• 新增自动更新功能",
              "releasePageUrl": "https://cnb.cool/TeaGo-2027/TeaGo/-/releases/tag/v1.3.1",
              "fallbackReleasePageUrl": "https://github.com/LiuliNing/TeaGo/releases/tag/v1.3.1",
              "downloadUrls": [
                {
                  "label": "不安全镜像",
                  "url": "http://mirror.example.com/TeaGo.apk"
                },
                {
                  "label": "CNB 国内高速通道",
                  "url": "https://cnb.cool/TeaGo-2027/TeaGo/-/releases/download/v1.3.1/TeaGo-v1.3.1-release.apk"
                },
                "https://github.com/LiuliNing/TeaGo/releases/download/v1.3.1/TeaGo-v1.3.1-release.apk"
              ]
            }
        """.trimIndent()

        val manifest = TeaUpdatePolicy.parseManifestJson(raw)
        assertEquals(12, manifest.versionCode)
        assertEquals("1.3.1", manifest.versionName)
        assertEquals(validSha256, manifest.sha256)
        assertEquals(2, manifest.downloadUrls.size)
        assertEquals("CNB 国内高速通道", manifest.downloadUrls[0].label)
        assertEquals("GitHub 官方源", manifest.downloadUrls[1].label)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseManifestJson rejects path traversal apkName`() {
        val raw = """
            {
              "versionCode": 12,
              "versionName": "1.3.1",
              "apkName": "../evil.apk",
              "sha256": "$validSha256",
              "downloadUrls": ["https://cnb.cool/TeaGo-2027/TeaGo/-/releases/download/v1.3.1/TeaGo.apk"]
            }
        """.trimIndent()
        TeaUpdatePolicy.parseManifestJson(raw)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseManifestJson rejects invalid sha256 digest`() {
        val raw = """
            {
              "versionCode": 12,
              "versionName": "1.3.1",
              "apkName": "TeaGo-v1.3.1-release.apk",
              "sha256": "not-a-valid-sha",
              "downloadUrls": ["https://cnb.cool/TeaGo-2027/TeaGo/-/releases/download/v1.3.1/TeaGo.apk"]
            }
        """.trimIndent()
        TeaUpdatePolicy.parseManifestJson(raw)
    }

    @Test
    fun `isNewerVersion compares versionCode first and falls back to semver`() {
        val byCode = TeaUpdateManifest(
            schemaVersion = 1,
            tag = "v1.3.1",
            versionCode = 12,
            versionName = "1.3.1",
            publishedAt = "",
            apkName = "TeaGo-v1.3.1-release.apk",
            sizeBytes = 100L,
            sha256 = validSha256,
            releaseNotes = "notes",
            releasePageUrl = TeaUpdatePolicy.DEFAULT_CNB_RELEASES_URL,
            fallbackReleasePageUrl = TeaUpdatePolicy.DEFAULT_GITHUB_RELEASES_URL,
            downloadUrls = listOf(
                TeaUpdateDownloadSource("CNB", "https://cnb.cool/TeaGo-2027/TeaGo/-/releases/download/v1.3.1/TeaGo-v1.3.1-release.apk"),
            ),
        )
        assertTrue(TeaUpdatePolicy.isNewerVersion(byCode, currentVersionCode = 11, currentVersionName = "1.3.0"))
        assertFalse(TeaUpdatePolicy.isNewerVersion(byCode, currentVersionCode = 12, currentVersionName = "1.2.0"))

        val bySemVer = byCode.copy(versionCode = 0, versionName = "v1.3.10")
        assertTrue(TeaUpdatePolicy.isNewerVersion(bySemVer, currentVersionCode = 11, currentVersionName = "1.3.2"))
        assertFalse(TeaUpdatePolicy.isNewerVersion(bySemVer.copy(versionName = "1.3.0"), currentVersionCode = 11, currentVersionName = "1.3.0"))
    }

    @Test
    fun `shouldAutoPrompt enforces 24h cooldown and ignored version`() {
        val oneHourMs = 60L * 60L * 1000L
        val oneDayMs = 24L * oneHourMs
        val baseTime = 1_800_000_000_000L

        // 首次发现新版本 -> 弹出
        assertTrue(
            TeaUpdatePolicy.shouldAutoPrompt(
                remoteVersionCode = 12,
                ignoredVersionCode = 0,
                lastPromptAtMs = 0L,
                nowMs = baseTime,
            ),
        )

        // 24 小时冷却期内 -> 不弹
        assertFalse(
            TeaUpdatePolicy.shouldAutoPrompt(
                remoteVersionCode = 12,
                ignoredVersionCode = 0,
                lastPromptAtMs = baseTime,
                nowMs = baseTime + oneHourMs * 12,
            ),
        )

        // 超过 24 小时冷却 -> 再次弹出
        assertTrue(
            TeaUpdatePolicy.shouldAutoPrompt(
                remoteVersionCode = 12,
                ignoredVersionCode = 0,
                lastPromptAtMs = baseTime,
                nowMs = baseTime + oneDayMs + 1000L,
            ),
        )

        // 已忽略当前版本 -> 不弹
        assertFalse(
            TeaUpdatePolicy.shouldAutoPrompt(
                remoteVersionCode = 12,
                ignoredVersionCode = 12,
                lastPromptAtMs = 0L,
                nowMs = baseTime + oneDayMs * 3,
            ),
        )

        // 发布更高版本 -> 突破旧版本的忽略
        assertTrue(
            TeaUpdatePolicy.shouldAutoPrompt(
                remoteVersionCode = 13,
                ignoredVersionCode = 12,
                lastPromptAtMs = 0L,
                nowMs = baseTime + oneDayMs * 3,
            ),
        )
    }

    @Test
    fun `sha256Hex matches expected digest and detects content change`() {
        val tempFile = File.createTempFile("teago-update-test", ".apk")
        try {
            tempFile.writeText("teago-apk-payload", Charsets.UTF_8)
            val digest1 = TeaUpdatePolicy.sha256Hex(tempFile)
            assertEquals(64, digest1.length)
            assertEquals(digest1, TeaUpdatePolicy.sha256Hex(tempFile))

            tempFile.writeText("teago-apk-payload-modified", Charsets.UTF_8)
            val digest2 = TeaUpdatePolicy.sha256Hex(tempFile)
            assertFalse(digest1 == digest2)
        } finally {
            tempFile.delete()
        }
    }
}
