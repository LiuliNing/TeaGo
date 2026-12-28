package com.teago

import com.teago.domain.GbFactorScores
import com.teago.domain.GbScoringEngine
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class GbScoringEngineTest {

    @Test
    fun `oolong uses 20 10 30 30 10 weights and rounds to 1 decimal`() {
        val scores = GbFactorScores(shape = 88, liquorColor = 88, aroma = 90, taste = 88, infusedLeaf = 87)
        // 88*0.2 + 88*0.1 + 90*0.3 + 88*0.3 + 87*0.1 = 17.6 + 8.8 + 27.0 + 26.4 + 8.7 = 88.5
        val weighted = GbScoringEngine.calculateWeightedScore(TeaCategory.OOLONG, scores)
        assertEquals(88.5, weighted, 0.001)
    }

    @Test
    fun `green white yellow black dark use 25 10 25 30 10 weights`() {
        val scores = GbFactorScores(shape = 90, liquorColor = 85, aroma = 92, taste = 91, infusedLeaf = 86)
        // 90*0.25 + 85*0.1 + 92*0.25 + 91*0.3 + 86*0.1 = 22.5 + 8.5 + 23.0 + 27.3 + 8.6 = 89.9
        listOf(
            TeaCategory.GREEN,
            TeaCategory.WHITE,
            TeaCategory.YELLOW,
            TeaCategory.BLACK,
            TeaCategory.DARK,
        ).forEach { cat ->
            assertEquals(89.9, GbScoringEngine.calculateWeightedScore(cat, scores), 0.001)
        }
    }

    @Test
    fun `boundary scores 60 and 100 produce exact bounds`() {
        val minScores = GbFactorScores(60, 60, 60, 60, 60)
        val maxScores = GbFactorScores(100, 100, 100, 100, 100)
        assertEquals(60.0, GbScoringEngine.calculateWeightedScore(TeaCategory.OOLONG, minScores), 0.001)
        assertEquals(100.0, GbScoringEngine.calculateWeightedScore(TeaCategory.GREEN, maxScores), 0.001)
    }
}
