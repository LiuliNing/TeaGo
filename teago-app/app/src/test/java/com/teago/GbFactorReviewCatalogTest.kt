package com.teago

import com.teago.domain.AftertasteLevel
import com.teago.domain.EnduranceLevel
import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorKey
import com.teago.domain.GbFactorReviewCatalog
import com.teago.domain.GbFactorScores
import com.teago.domain.GbFactorSelection
import com.teago.domain.GbFactorSelectionMap
import com.teago.domain.GbQualityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GbFactorReviewCatalogTest {

    @Test
    fun `all 11 profiles provide complete 4-tier options and valid positive or defect tags`() {
        GbEvalProfile.entries.forEach { profile ->
            GbFactorKey.entries.forEach { factor ->
                if (GbFactorReviewCatalog.isFactorEvaluated(profile, factor)) {
                    val spec = GbFactorReviewCatalog.specFor(profile, factor)
                    assertEquals(
                        "Profile ${profile.name} factor ${factor.name} must have 4 tiers",
                        4,
                        spec.tiers.size,
                    )
                    assertEquals(
                        listOf(
                            GbQualityTier.GRADE_A,
                            GbQualityTier.GRADE_B,
                            GbQualityTier.GRADE_C,
                            GbQualityTier.BELOW,
                        ),
                        spec.tiers.map { it.tier },
                    )
                    assertTrue(
                        "Profile ${profile.name} ${factor.name} needs positive tags",
                        spec.positiveTags.isNotEmpty() && spec.positiveTags.all { it.delta > 0 && it.isPositive },
                    )
                    assertTrue(
                        "Profile ${profile.name} ${factor.name} needs defect tags",
                        spec.defectTags.isNotEmpty() && spec.defectTags.all { it.delta < 0 && !it.isPositive },
                    )
                }
            }
        }
        assertFalse(GbFactorReviewCatalog.isFactorEvaluated(GbEvalProfile.POWDER, GbFactorKey.INFUSED_LEAF))
        assertEquals(4, GbFactorSelectionMap().evaluatedFactorCount(GbEvalProfile.POWDER))
        assertEquals(5, GbFactorSelectionMap().evaluatedFactorCount(GbEvalProfile.OOLONG))
    }

    @Test
    fun `calculateScore computes tier plus tags plus offset with 60 to 100 clamping`() {
        // 未选档位默认 84 分
        assertEquals(
            84,
            GbFactorReviewCatalog.calculateScore(GbEvalProfile.OOLONG, GbFactorKey.AROMA, GbFactorSelection()),
        )

        // 甲档(92) + 兰花/果香高扬(+3) + 岩韵/山场气显(+3) + 微调(+1) = 99
        val highSel = GbFactorSelection(
            tier = GbQualityTier.GRADE_A,
            selectedTags = listOf("兰花/果香高扬", "岩韵/山场气显"),
            manualOffset = 1,
        )
        assertEquals(99, GbFactorReviewCatalog.calculateScore(GbEvalProfile.OOLONG, GbFactorKey.AROMA, highSel))

        // 上限钳位 100
        assertEquals(
            100,
            GbFactorReviewCatalog.calculateScore(
                GbEvalProfile.OOLONG,
                GbFactorKey.AROMA,
                highSel.copy(manualOffset = 10),
            ),
        )

        // 欠佳(64) + 返青闷杂(-4) + 微调(-5) -> 钳位 60
        val lowSel = GbFactorSelection(
            tier = GbQualityTier.BELOW,
            selectedTags = listOf("返青闷杂"),
            manualOffset = -5,
        )
        assertEquals(60, GbFactorReviewCatalog.calculateScore(GbEvalProfile.OOLONG, GbFactorKey.AROMA, lowSel))
    }

    @Test
    fun `fromLegacyScores restores exact factor scores with zero drift`() {
        val legacy = GbFactorScores(shape = 63, liquorColor = 78, aroma = 85, taste = 96, infusedLeaf = 89)
        val restored = GbFactorSelectionMap.fromLegacyScores(legacy, GbEvalProfile.GREEN)

        assertEquals(GbQualityTier.BELOW, restored.shape.tier)
        assertEquals(GbQualityTier.GRADE_C, restored.liquorColor.tier)
        assertEquals(GbQualityTier.GRADE_B, restored.aroma.tier)
        assertEquals(GbQualityTier.GRADE_A, restored.taste.tier)
        assertEquals(legacy, restored.computeFactorScores(GbEvalProfile.GREEN))
    }

    @Test
    fun `encodeJson decodeJson round trips and sanitizeForProfile filters mismatched tags`() {
        val map = GbFactorSelectionMap(
            aroma = GbFactorSelection(
                tier = GbQualityTier.GRADE_A,
                selectedTags = listOf("兰花/果香高扬", "冷杯留香持久"),
                manualOffset = 1,
                summary = "甲 · 品种花果香·浓郁优雅（兰花/果香高扬、冷杯留香持久）",
            ),
            taste = GbFactorSelection(
                tier = GbQualityTier.GRADE_B,
                selectedTags = listOf("微涩或锁喉"),
                manualOffset = 0,
            ),
        ).withResolvedSummaries(GbEvalProfile.OOLONG)

        val encoded = map.encodeJson()
        assertTrue(encoded.isNotBlank())
        val decoded = GbFactorSelectionMap.decodeJson(encoded)
        assertEquals(map, decoded)

        // 切换为绿茶后，保留甲/乙档位，乌龙专属标签自动过滤
        val sanitized = decoded.sanitizeForProfile(GbEvalProfile.GREEN)
        assertEquals(GbQualityTier.GRADE_A, sanitized.aroma.tier)
        assertEquals(GbQualityTier.GRADE_B, sanitized.taste.tier)
        assertTrue(sanitized.aroma.selectedTags.isEmpty())
        assertTrue(sanitized.taste.selectedTags.isEmpty())
    }

    @Test
    fun `endurance and aftertaste enums include THREE_PLUS and NONE`() {
        assertEquals("3泡+", EnduranceLevel.THREE_PLUS.label)
        assertEquals(EnduranceLevel.THREE_PLUS, EnduranceLevel.fromCode("THREE_PLUS"))
        assertEquals("无", AftertasteLevel.NONE.label)
        assertEquals(AftertasteLevel.NONE, AftertasteLevel.fromCode("NONE"))
    }
}
