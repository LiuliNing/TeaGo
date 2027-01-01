package com.teago

import com.teago.domain.GbEvalProfile
import com.teago.domain.GbFactorScores
import com.teago.domain.GbScoringEngine
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class GbScoringEngineTest {

    @Test
    fun `oolong uses 20 5 30 35 10 weights per GB_T 23776-2018`() {
        val scores = GbFactorScores(shape = 88, liquorColor = 88, aroma = 90, taste = 88, infusedLeaf = 87)
        // 88*0.2 + 88*0.05 + 90*0.3 + 88*0.35 + 87*0.1 = 17.6 + 4.4 + 27.0 + 30.8 + 8.7 = 88.5
        val weighted = GbScoringEngine.calculateWeightedScore(TeaCategory.OOLONG, scores)
        assertEquals(88.5, weighted, 0.001)
    }

    @Test
    fun `green white yellow congou_black use 25 10 25 30 10 weights`() {
        val scores = GbFactorScores(shape = 90, liquorColor = 85, aroma = 92, taste = 91, infusedLeaf = 86)
        // 90*0.25 + 85*0.1 + 92*0.25 + 91*0.3 + 86*0.1 = 22.5 + 8.5 + 23.0 + 27.3 + 8.6 = 89.9
        listOf(
            TeaCategory.GREEN,
            TeaCategory.WHITE,
            TeaCategory.YELLOW,
            TeaCategory.BLACK,
        ).forEach { cat ->
            assertEquals(89.9, GbScoringEngine.calculateWeightedScore(cat, scores), 0.001)
        }
    }

    @Test
    fun `dark loose and puerh loose teas use 20 15 25 30 10 weights`() {
        val scores = GbFactorScores(shape = 80, liquorColor = 90, aroma = 84, taste = 88, infusedLeaf = 86)
        // 80*0.2 + 90*0.15 + 84*0.25 + 88*0.3 + 86*0.1 = 16.0 + 13.5 + 21.0 + 26.4 + 8.6 = 85.5
        assertEquals(85.5, GbScoringEngine.calculateWeightedScore(TeaCategory.DARK, scores), 0.001)
        assertEquals(85.5, GbScoringEngine.calculateWeightedScore(TeaCategory.PUERH, scores), 0.001)
        assertEquals(85.5, GbScoringEngine.calculateWeightedScore(GbEvalProfile.DARK_LOOSE, scores), 0.001)
    }

    @Test
    fun `compressed scented teabag and powder profiles use exact table 4 weights`() {
        val scores = GbFactorScores(shape = 80, liquorColor = 90, aroma = 86, taste = 88, infusedLeaf = 70)
        // 紧压茶 20/10/30/35/5 = 16 + 9 + 25.8 + 30.8 + 3.5 = 85.1
        assertEquals(85.1, GbScoringEngine.calculateWeightedScore(GbEvalProfile.COMPRESSED, scores), 0.001)
        // 花茶 20/5/35/30/10 = 16 + 4.5 + 30.1 + 26.4 + 7.0 = 84.0
        assertEquals(84.0, GbScoringEngine.calculateWeightedScore(GbEvalProfile.SCENTED, scores), 0.001)
        // 袋泡茶 10/20/30/30/10 = 8 + 18 + 25.8 + 26.4 + 7.0 = 85.2
        assertEquals(85.2, GbScoringEngine.calculateWeightedScore(GbEvalProfile.TEABAG, scores), 0.001)
        // 粉茶 10/20/35/35/0 = 8 + 18 + 30.1 + 30.8 + 0 = 86.9
        assertEquals(86.9, GbScoringEngine.calculateWeightedScore(GbEvalProfile.POWDER, scores), 0.001)
    }

    @Test
    fun `inferProfile maps compressed scented teabag powder and loose teas accurately`() {
        assertEquals(
            GbEvalProfile.COMPRESSED,
            GbScoringEngine.inferProfile(TeaCategory.PUERH, "勐海茶厂7542熟饼", "普洱茶", "普洱熟茶"),
        )
        assertEquals(
            GbEvalProfile.SCENTED,
            GbScoringEngine.inferProfile(TeaCategory.GREEN, "福州茉莉花茶", "花茶", "茉莉花茶"),
        )
        assertEquals(
            GbEvalProfile.POWDER,
            GbScoringEngine.inferProfile(TeaCategory.GREEN, "宇治抹茶", "世界名茶", "日本绿茶"),
        )
        assertEquals(
            GbEvalProfile.TEABAG,
            GbScoringEngine.inferProfile(TeaCategory.BLACK, "立顿红茶袋泡装"),
        )
        assertEquals(
            GbEvalProfile.OOLONG,
            GbScoringEngine.inferProfile(TeaCategory.OOLONG, "正岩肉桂", "乌龙茶", "闽北乌龙"),
        )
    }

    @Test
    fun `all 11 profiles sum to 100 percent and boundary scores produce exact bounds`() {
        GbEvalProfile.entries.forEach { profile ->
            val sum = profile.shapePct + profile.liquorColorPct + profile.aromaPct + profile.tastePct + profile.infusedLeafPct
            assertEquals("Profile ${profile.name} weights must sum to 100", 100, sum)
            assertEquals(60.0, GbScoringEngine.calculateWeightedScore(profile, GbFactorScores(60, 60, 60, 60, 60)), 0.001)
            assertEquals(100.0, GbScoringEngine.calculateWeightedScore(profile, GbFactorScores(100, 100, 100, 100, 100)), 0.001)
        }
    }
}
