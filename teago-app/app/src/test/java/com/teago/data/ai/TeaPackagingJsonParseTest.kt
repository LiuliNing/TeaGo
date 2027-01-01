package com.teago.data.ai

import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaPackagingJsonParseTest {

    @Test
    fun `parses messy web AI reply with preamble markdown fences smart quotes and trailing commas`() {
        val messyReply = """
            好的，我已经帮您识别好了这款茶叶包装信息，以下是提取的 JSON：
            ```json
            {
              “name”: “特级正山小种”,
              “category”: “红茶”,
              “brand”: “元正”,
              “origin”: “福建省武夷山市星村镇桐木村”,
              “harvestYear”: 2026,
              “netWeightG”: “125g”,
            }
            ```
            希望这些信息对您有帮助！
        """.trimIndent()

        val parsed = TeaPackagingVisionService.parsePackagingExtractJson(messyReply)
        assertEquals("特级正山小种", parsed.name)
        assertEquals(TeaCategory.BLACK, parsed.category)
        assertEquals("元正", parsed.brand)
        assertEquals("福建省武夷山市星村镇桐木村", parsed.origin)
        assertEquals(2026, parsed.harvestYear)
        assertNotNull(parsed.netWeightG)
        assertEquals(125.0, parsed.netWeightG!!, 0.001)
    }

    @Test
    fun `manual web AI prompt includes key schema instructions`() {
        val prompt = TeaPackagingVisionService.MANUAL_WEB_AI_PROMPT
        assertTrue(prompt.contains("PUERH"))
        assertTrue(prompt.contains("netWeightG"))
        assertTrue(prompt.contains("JSON"))
    }
}
