package com.teago

import com.teago.data.sync.QrPayload
import com.teago.data.sync.SyncJsonMapper
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbFactorScores
import com.teago.domain.RepurchaseIntent
import com.teago.domain.TastingSession
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncDtosTest {

    @Test
    fun `parses push and restore QR payloads and rejects unknown payloads`() {
        val pushRaw = """
            {"type":"teago-push-session","version":1,"sessionId":"s1","token":"t1","candidateBaseUrls":["http://192.168.1.10:18765"],"expiresAt":"2026-12-28T22:00:00Z"}
        """.trimIndent()
        val push = SyncJsonMapper.parseQrPayload(pushRaw)
        assertTrue(push is QrPayload.PushSession)
        assertEquals("s1", (push as QrPayload.PushSession).sessionId)

        val restoreRaw = """
            {"type":"teago-restore-bundle","version":1,"bundleId":"b1","token":"t2","candidateBaseUrls":["http://192.168.1.10:18765"],"expiresAt":"2026-12-28T22:30:00Z"}
        """.trimIndent()
        val restore = SyncJsonMapper.parseQrPayload(restoreRaw)
        assertTrue(restore is QrPayload.RestoreBundle)
        assertEquals("b1", (restore as QrPayload.RestoreBundle).bundleId)

        assertNull(SyncJsonMapper.parseQrPayload("https://example.com"))
    }

    @Test
    fun `round trips commit and restore payload JSON cleanly`() {
        val tea = TeaItem(
            teaId = "tea_100_abcd",
            name = "武夷山正岩老枞水仙",
            category = TeaCategory.OOLONG,
            status = TeaStatus.DRINKING,
            brand = "海堤",
            origin = "武夷山",
            harvestYear = 2025,
            standardCode = "GB/T 18745-2006",
            grade = "一级",
            purchasePrice = 165.0,
            netWeightG = 100.0,
            remainingWeightG = 35.0,
            latestGbScore = 89.5,
            latestPersonalScore = 92,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("兰花香", "岩韵"),
            createdAt = "2026-12-28T06:00:00Z",
            updatedAt = "2026-12-28T14:20:00Z",
        )
        val sess = TastingSession(
            sessionId = "sess_100_11aa",
            teaId = tea.teaId,
            tastedAt = "2026-12-28T14:15:00+08:00",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 7.0,
            waterTempC = 100,
            volumeMl = 110,
            factorScores = GbFactorScores(88, 90, 91, 90, 86),
            gbWeightedScore = 89.5,
            personalScore = 92,
            endurance = EnduranceLevel.EIGHT_PLUS,
            aftertaste = AftertasteLevel.STRONG,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("兰花香", "岩韵"),
            notes = "醇厚回甘",
            dryPhotoRef = null,
            liquorPhotoRef = null,
            leafPhotoRef = null,
            updatedAt = "2026-12-28T14:20:00Z",
        )

        val commitJson = SyncJsonMapper.encodeCommitBody(listOf(tea to listOf(sess)))
        val restoreJson = commitJson.dropLast(1) + ",\"mediaRefs\":[]}"
        val (decoded, refs) = SyncJsonMapper.parseRestorePayload(restoreJson)
        assertTrue(refs.isEmpty())
        assertEquals(1, decoded.size)
        assertEquals(tea.teaId, decoded[0].first.teaId)
        assertEquals(89.5, decoded[0].second[0].gbWeightedScore, 0.001)
    }
}
