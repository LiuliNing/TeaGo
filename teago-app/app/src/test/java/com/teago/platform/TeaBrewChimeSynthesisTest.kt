package com.teago.platform

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaBrewChimeSynthesisTest {

    @Test
    fun `synthesizes smooth non-clipping dual-tone chime PCM`() {
        val sampleRate = TeaBrewChimePlayer.SAMPLE_RATE
        val pcm = TeaBrewChimePlayer.synthesizeTeaChimePcm(sampleRate)

        assertTrue("Expected ~1.05s of PCM samples", pcm.size in 45_000..47_000)
        assertEquals("Start sample should be 0 to prevent click", 0, pcm.first().toInt())
        assertTrue("End sample should fade cleanly to near zero", abs(pcm.last().toInt()) <= 20)

        var peak = 0
        for (s in pcm) {
            val a = abs(s.toInt())
            if (a > peak) peak = a
        }
        assertTrue("Peak amplitude should be clearly audible (> 8000), got $peak", peak > 8_000)
        assertTrue("Peak amplitude should avoid clipping (<= 29000), got $peak", peak <= 29_000)
    }
}
