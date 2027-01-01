package com.teago

import com.teago.data.codex.TeaCodexRepository
import com.teago.domain.GbStandardsCatalog
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class TeaCodexRepositoryTest {

    @Test
    fun `parsePayloadJson inherits subCategories and maps process subCategories accurately`() {
        val raw = """
            {
              "edition": "local_full",
              "sourceBook": "中国茶图鉴",
              "teas": [
                {"id": "1", "name": "西湖龙井", "group": "绿茶", "subCategory": "绿茶", "teaCategory": "GREEN", "origin": "杭州", "intro": "炒青扁形绿茶"},
                {"id": "2", "name": "黄山毛峰", "group": "绿茶", "subCategory": "绿茶", "teaCategory": "GREEN", "origin": "黄山", "intro": "烘青绿茶"},
                {"id": "3", "name": "大红袍", "group": "乌龙茶", "subCategory": "闽北乌龙", "teaCategory": "OOLONG", "origin": "武夷山"},
                {"id": "4", "name": "武夷肉桂", "group": "乌龙茶", "subCategory": "乌龙茶", "teaCategory": "OOLONG", "origin": "武夷山"},
                {"id": "5", "name": "铁观音", "group": "乌龙茶", "subCategory": "闽南乌龙", "teaCategory": "OOLONG", "origin": "安溪"},
                {"id": "6", "name": "班章茶", "group": "普洱茶", "subCategory": "普洱生茶", "teaCategory": "DARK", "origin": "西双版纳"},
                {"id": "7", "name": "易武茶", "group": "普洱茶", "subCategory": "普洱茶", "teaCategory": "DARK", "origin": "易武"},
                {"id": "8", "name": "玄米茶", "group": "世界名茶", "subCategory": "世界非茶之茶", "teaCategory": "", "origin": "日本"}
              ],
              "guides": [
                {"id": "g1", "section": "茶类概述", "subSection": "青茶（乌龙茶）", "title": "青茶工艺分类", "summary": "综述", "paragraphs": ["正文"]}
              ]
            }
        """.trimIndent()

        val payload = TeaCodexRepository.parsePayloadJson(raw)
        val byId = payload.teas.associateBy { it.id }

        assertEquals("炒青绿茶", byId["1"]?.subCategory)
        assertEquals("烘青绿茶", byId["2"]?.subCategory)
        assertEquals("闽北乌龙", byId["3"]?.subCategory)
        assertEquals("闽北乌龙", byId["4"]?.subCategory)
        assertEquals("闽南乌龙", byId["5"]?.subCategory)
        assertEquals("普洱生茶", byId["6"]?.subCategory)
        assertEquals(TeaCategory.PUERH, byId["6"]?.teaCategory)
        assertEquals("普洱生茶", byId["7"]?.subCategory)
        assertEquals(TeaCategory.PUERH, byId["7"]?.teaCategory)
        assertEquals("日本绿茶", byId["8"]?.subCategory)
        assertEquals(TeaCategory.GREEN, byId["8"]?.teaCategory)

        // 验证茶类概述名称归一化匹配（乌龙茶 <-> 青茶（乌龙茶））
        val oolongOverview = payload.guides.filter {
            it.section == "茶类概述" && it.subSection.contains("乌龙")
        }
        assertEquals(1, oolongOverview.size)
    }

    @Test
    fun `gb standards catalog covers all 11 rubrics 28 product standards and 9 storage rules`() {
        assertEquals(11, GbStandardsCatalog.appendixBRubrics.size)
        assertEquals(28, GbStandardsCatalog.productStandards.size)
        assertEquals(9, GbStandardsCatalog.storageRules.size)
        assertEquals(32, GbStandardsCatalog.totalStandardCount)

        assertEquals("GB/T 30357.5-2015", GbStandardsCatalog.findMatchingProductStandard("GB/T 30357.5", "武夷肉桂")?.code)
        assertEquals("GB/T 30357.5-2015", GbStandardsCatalog.findMatchingProductStandard("", "武夷肉桂")?.code)
        assertEquals("GB/T 18650-2008", GbStandardsCatalog.findMatchingProductStandard("", "西湖龙井")?.code)
        assertEquals("GB/T 18957-2008", GbStandardsCatalog.findMatchingProductStandard("", "洞庭碧螺春")?.code)
        assertEquals("GB/T 19460-2008", GbStandardsCatalog.findMatchingProductStandard("", "黄山毛峰")?.code)
        assertEquals("GB/T 18745-2026", GbStandardsCatalog.findMatchingProductStandard("", "武夷大红袍")?.code)
        assertEquals("GB/T 19598-2025", GbStandardsCatalog.findMatchingProductStandard("", "安溪铁观音")?.code)
        assertEquals("GB/T 32719.4-2016", GbStandardsCatalog.findMatchingProductStandard("", "广西六堡茶")?.code)
        assertEquals("GB/T 32719.5-2018", GbStandardsCatalog.findMatchingProductStandard("", "湖南茯砖")?.code)
        assertEquals("GB/T 22292-2017", GbStandardsCatalog.findMatchingProductStandard("", "福州茉莉花茶")?.code)
        assertEquals("GB/T 34778-2017", GbStandardsCatalog.findMatchingProductStandard("", "宇治抹茶")?.code)
        assertEquals("GB/T 13738.2-2017", GbStandardsCatalog.findMatchingProductStandard("", "祁门工夫")?.code)
        assertNotNull(GbStandardsCatalog.findMatchingProductStandard("", "凤凰单丛鸭屎香"))
    }
}
