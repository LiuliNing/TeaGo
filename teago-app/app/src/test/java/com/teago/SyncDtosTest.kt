package com.teago

import com.teago.data.sync.QrPayload
import com.teago.data.sync.SyncJsonMapper
import com.teago.domain.AftertasteLevel
import com.teago.domain.BrewVessel
import com.teago.domain.CaffeineLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelection
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.GbQualityTier
import com.teago.domain.RepurchaseIntent
import com.teago.domain.SteepCurveRecord
import com.teago.domain.TastingEvalMode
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
            packagingPhotoRefs = listOf("media:" + "f".repeat(64)),
            ingredients = "武夷山大叶乌龙鲜叶",
            productionLicense = "SC11435070200123",
            manufacturer = "示例茶业有限公司",
            manufacturerAddress = "福建省武夷山市茶场1号",
            rawMaterialDate = "2025年4月",
            productionDate = "2025年6月",
            shelfLife = "36个月",
            storageCondition = "避光防潮密封",
            codexEntryId = "codex_builtin_wuyi_shuixian",
            codexEntryName = "武夷水仙",
            purchaseChannel = "线上官旗",
            craftFeatures = "春茶 足火",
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
            endurance = EnduranceLevel.THREE_PLUS,
            aftertaste = AftertasteLevel.NONE,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("兰花香", "岩韵"),
            notes = "醇厚回甘",
            dryPhotoRef = null,
            liquorPhotoRef = null,
            leafPhotoRef = null,
            updatedAt = "2026-12-28T14:20:00Z",
            gbEvalProfile = GbEvalProfile.OOLONG,
            factorSelections = GbFactorSelectionMap(
                aroma = GbFactorSelection(
                    tier = GbQualityTier.GRADE_A,
                    selectedTags = listOf("兰花/果香高扬"),
                    summary = "甲 · 品种花果香·浓郁优雅（兰花/果香高扬）",
                ),
            ),
            evalMode = TastingEvalMode.DAILY,
            waterType = "山泉水",
            wakingState = "温润泡1次",
            steepCurve = SteepCurveRecord(earlySeconds = "5s/8s", earlyNotes = "兰花高扬"),
            isBestBrew = true,
        )

        val commitJson = SyncJsonMapper.encodeCommitBody(listOf(tea to listOf(sess)))
        assertTrue(commitJson.contains("\"repurchaseIntent\":\"MUST_BUY\""))
        val restoreJson = commitJson.dropLast(1) + ",\"mediaRefs\":[]}"
        val (decoded, refs) = SyncJsonMapper.parseRestorePayload(restoreJson)
        assertTrue(refs.isEmpty())
        assertEquals(1, decoded.size)
        assertEquals(tea.teaId, decoded[0].first.teaId)
        assertEquals(tea.packagingPhotoRefs, decoded[0].first.packagingPhotoRefs)
        assertEquals("SC11435070200123", decoded[0].first.productionLicense)
        assertEquals("示例茶业有限公司", decoded[0].first.manufacturer)
        assertEquals("codex_builtin_wuyi_shuixian", decoded[0].first.codexEntryId)
        assertEquals("武夷水仙", decoded[0].first.codexEntryName)
        assertEquals("线上官旗", decoded[0].first.purchaseChannel)
        assertEquals("春茶 足火", decoded[0].first.craftFeatures)
        val restoredSess = decoded[0].second[0]
        assertEquals(89.5, restoredSess.gbWeightedScore, 0.001)
        assertEquals(EnduranceLevel.THREE_PLUS, restoredSess.endurance)
        assertEquals(AftertasteLevel.NONE, restoredSess.aftertaste)
        assertEquals(GbEvalProfile.OOLONG, restoredSess.gbEvalProfile)
        assertEquals(GbQualityTier.GRADE_A, restoredSess.factorSelections.aroma.tier)
        assertEquals(listOf("兰花/果香高扬"), restoredSess.factorSelections.aroma.selectedTags)
        assertEquals(TastingEvalMode.DAILY, restoredSess.evalMode)
        assertEquals("山泉水", restoredSess.waterType)
        assertEquals("温润泡1次", restoredSess.wakingState)
        assertEquals("5s/8s", restoredSess.steepCurve.earlySeconds)
        assertTrue(restoredSess.isBestBrew)
    }

    @Test
    fun `restores legacy AVOID tea status cleanly as FINISHED with AVOID intent`() {
        val legacyJson = """
            {
              "teas": [
                {
                  "teaId": "tea_legacy_avoid_sync",
                  "name": "旧避雷茶",
                  "category": "DARK",
                  "status": "AVOID",
                  "repurchaseIntent": "UNDECIDED",
                  "tastings": []
                }
              ],
              "mediaRefs": []
            }
        """.trimIndent()
        val (decoded, _) = SyncJsonMapper.parseRestorePayload(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(TeaStatus.FINISHED, decoded[0].first.status)
        assertEquals(RepurchaseIntent.AVOID, decoded[0].first.repurchaseIntent)
    }

    @Test
    fun `preserves PUERH category and UNDECIDED session intent without coercing to NEUTRAL`() {
        val tea = TeaItem(
            teaId = "tea_puerh_sync",
            name = "老班章生普",
            category = TeaCategory.PUERH,
            status = TeaStatus.AGING,
            repurchaseIntent = RepurchaseIntent.DAILY,
            createdAt = "2027-01-01T00:00:00Z",
            updatedAt = "2027-01-01T00:00:00Z",
        )
        val sess = TastingSession(
            sessionId = "sess_undecided_1",
            teaId = tea.teaId,
            tastedAt = "2027-01-01T10:00:00+08:00",
            vessel = BrewVessel.GAIWAN,
            leafGrams = 7.0,
            waterTempC = 100,
            volumeMl = 110,
            factorScores = GbFactorScores(),
            gbWeightedScore = 85.0,
            personalScore = 88,
            endurance = EnduranceLevel.FIVE_PLUS,
            aftertaste = AftertasteLevel.MEDIUM,
            caffeineLevel = CaffeineLevel.LOW,
            repurchaseIntent = RepurchaseIntent.UNDECIDED,
            flavorTags = emptyList(),
            notes = "",
            dryPhotoRef = null,
            liquorPhotoRef = null,
            leafPhotoRef = null,
            updatedAt = "2027-01-01T10:00:00Z",
            evalMode = TastingEvalMode.DAILY,
        )

        val commitJson = SyncJsonMapper.encodeCommitBody(listOf(tea to listOf(sess)))
        val restoreJson = commitJson.dropLast(1) + ",\"mediaRefs\":[]}"
        val (decoded, _) = SyncJsonMapper.parseRestorePayload(restoreJson)
        assertEquals(TeaCategory.PUERH, decoded[0].first.category)
        assertEquals(RepurchaseIntent.DAILY, decoded[0].first.repurchaseIntent)
        assertEquals(RepurchaseIntent.UNDECIDED, decoded[0].second[0].repurchaseIntent)
        assertEquals(TastingEvalMode.DAILY, decoded[0].second[0].evalMode)
    }
}
