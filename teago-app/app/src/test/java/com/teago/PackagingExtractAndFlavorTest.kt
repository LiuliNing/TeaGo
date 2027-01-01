package com.teago

import com.teago.data.ai.TeaPackagingVisionService
import com.teago.domain.FlavorFamily
import com.teago.domain.TeaCategory
import com.teago.domain.TeaDictionaries
import com.teago.ui.tasting.TastingEvalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun `parses full packaging label JSON with ingredients SC manufacturer and dates`() {
        val raw = """
            {
              "name": "昔归古树 普洱茶（熟茶）紧压茶",
              "category": "DARK",
              "brand": null,
              "origin": "云南省临沧市",
              "harvestYear": 2018,
              "standardCode": "GB/T 22111",
              "grade": null,
              "netWeightG": "357克",
              "ingredients": "云南大叶种晒青毛茶",
              "productionLicense": "SC11453092500033",
              "manufacturer": "双江鼎亿茶业有限公司",
              "manufacturerAddress": "云南省临沧市双江拉祜族佤族布朗族傣族自治县勐库镇城子办事处1-3幢",
              "rawMaterialDate": "2018年9月18日",
              "productionDate": "2022年9月24日",
              "shelfLife": "在符合贮存条件下，适宜长期保存。",
              "storageCondition": "在清洁、通风、避光、干燥、无异味的条件下存放"
            }
        """.trimIndent()
        val parsed = TeaPackagingVisionService.parsePackagingExtractJson(raw)
        assertEquals(TeaCategory.DARK, parsed.category)

        val puerhParsed = TeaPackagingVisionService.parsePackagingExtractJson(
            """{"name":"老班章","category":"普洱茶","harvestYear":2021}""",
        )
        assertEquals(TeaCategory.PUERH, puerhParsed.category)
        assertEquals(2018, parsed.harvestYear)
        assertEquals(357.0, parsed.netWeightG!!, 0.001)
        assertEquals("云南大叶种晒青毛茶", parsed.ingredients)
        assertEquals("SC11453092500033", parsed.productionLicense)
        assertEquals("双江鼎亿茶业有限公司", parsed.manufacturer)
        assertEquals("2018年9月18日", parsed.rawMaterialDate)
        assertEquals("2022年9月24日", parsed.productionDate)
        assertEquals("在符合贮存条件下，适宜长期保存。", parsed.shelfLife)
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

    @Test
    fun `flavor lexicon covers 8 families over 125 unique tags and category recommendations`() {
        assertEquals(8, TeaDictionaries.flavorGroups.size)
        val all = TeaDictionaries.allFlavorTags
        assertTrue(all.size >= 125)
        assertEquals(all.size, all.distinct().size)

        assertEquals(FlavorFamily.FLORAL, TeaDictionaries.familyForTag("兰花香"))
        assertEquals(FlavorFamily.TEXTURE, TeaDictionaries.familyForTag("岩韵"))
        assertEquals(FlavorFamily.DEFECT, TeaDictionaries.familyForTag("堆味"))
        assertNull(TeaDictionaries.familyForTag("未知自定义词"))

        for (cat in TeaCategory.entries) {
            val recs = TeaDictionaries.recommendedFlavorsFor(cat)
            assertTrue("category $cat recommendations >= 12", recs.size >= 12)
            assertTrue("all recommendations belong to lexicon", recs.all { it in all })
        }
    }
}
