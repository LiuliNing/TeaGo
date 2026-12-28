package com.teago

import com.teago.data.ai.TeaPackagingVisionService
import com.teago.domain.TeaCategory
import com.teago.ui.tasting.TastingEvalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PackagingExtractAndFlavorTest {

    @Test
    fun `parses markdown-fenced packaging OCR JSON with Chinese category and unit weight`() {
        val raw = """
            ```json
            {
              "name": "武夷正岩老枞水仙",
              "category": "乌龙茶",
              "brand": "海堤",
              "origin": "福建武夷山",
              "harvestYear": "2025年",
              "standardCode": "GB/T 18745-2006",
              "grade": "一级",
              "netWeightG": "100g"
            }
            ```
        """.trimIndent()
        val parsed = TeaPackagingVisionService.parsePackagingExtractJson(raw)
        assertEquals("武夷正岩老枞水仙", parsed.name)
        assertEquals(TeaCategory.OOLONG, parsed.category)
        assertEquals("海堤", parsed.brand)
        assertEquals("福建武夷山", parsed.origin)
        assertEquals(2025, parsed.harvestYear)
        assertEquals("GB/T 18745-2006", parsed.standardCode)
        assertEquals("一级", parsed.grade)
        assertEquals(100.0, parsed.netWeightG!!, 0.001)
    }

    @Test
    fun `preserves nulls when fields are absent on packaging`() {
        val raw = """{"name":"西湖龙井","category":"GREEN","brand":null,"origin":null,"harvestYear":null,"standardCode":null,"grade":"null","netWeightG":null}"""
        val parsed = TeaPackagingVisionService.parsePackagingExtractJson(raw)
        assertEquals("西湖龙井", parsed.name)
        assertEquals(TeaCategory.GREEN, parsed.category)
        assertNull(parsed.brand)
        assertNull(parsed.grade)
        assertNull(parsed.netWeightG)
    }

    @Test
    fun `double tap appends flavor tag cleanly with Chinese pause mark`() {
        assertEquals("兰花香", TastingEvalViewModel.appendFlavorToNotes("", "兰花香"))
        assertEquals("兰花香、焙火香", TastingEvalViewModel.appendFlavorToNotes("兰花香", "焙火香"))
        assertEquals("兰花香、焙火香", TastingEvalViewModel.appendFlavorToNotes("兰花香、", "焙火香"))
        assertEquals("前三泡清甜，岩韵", TastingEvalViewModel.appendFlavorToNotes("前三泡清甜，", "岩韵"))
    }
}
