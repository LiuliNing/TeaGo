package com.teago.data.ai

import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaQuickIdentifyServiceTest {

    @Test
    fun `parseQuickIdentifyJson parses wrapped packaging json with unit numbers`() {
        val raw = """
            ```json
            {
              "isTeaRelated": true,
              "subjectType": "茶叶包装",
              "confidence": "高",
              "teaName": "7542 普洱生茶",
              "category": "PUERH",
              "origin": "云南省西双版纳州勐海县",
              "brand": "大益",
              "harvestYear": "2022年",
              "standardCode": "GB/T 22111",
              "grade": "级外/拼配",
              "netWeightG": "357g",
              "summary": "经典勐海味拼配生饼，结构紧结。",
              "flavorAndCraft": "晒青毛茶蒸压成型，烟香蜜韵初显。",
              "vessel": "GAIWAN",
              "dosageText": "约8g / 110ml",
              "tempText": "95~100℃",
              "firstSteepText": "润茶后首泡5秒",
              "brewTip": "洗茶一次即出，前段快出避免涩感。",
              "buyingAndTastingTip": "关注绵纸印刷与内飞防伪，注意干仓存放。",
              "ingredients": "云南大叶种晒青毛茶",
              "productionLicense": "SC11453282200012",
              "manufacturer": "勐海茶厂",
              "manufacturerAddress": "云南省勐海县",
              "rawMaterialDate": "2022年4月",
              "productionDate": "2022年6月18日",
              "shelfLife": "符合贮存条件适宜长期保存",
              "storageCondition": "清洁、通风、避光、无异味"
            }
            ```
        """.trimIndent()

        val result = TeaQuickIdentifyService.parseQuickIdentifyJson(raw)
        assertTrue(result.isTeaRelated)
        assertEquals("茶叶包装", result.subjectType)
        assertEquals("高", result.confidence)
        assertEquals("7542 普洱生茶", result.teaName)
        assertEquals(TeaCategory.PUERH, result.category)
        assertEquals("云南省西双版纳州勐海县", result.origin)
        assertEquals("大益", result.brand)
        assertEquals(2022, result.harvestYear)
        assertEquals("GB/T 22111", result.standardCode)
        assertEquals(357.0, result.netWeightG!!, 0.001)
        assertEquals(BrewVessel.GAIWAN, result.vesselHint)
        assertEquals("云南大叶种晒青毛茶", result.ingredients)
        assertEquals("SC11453282200012", result.productionLicense)
    }

    @Test
    fun `parseQuickIdentifyJson handles loose dry leaf estimation with null packaging specs`() {
        val raw = """
            {
              "isTeaRelated": true,
              "subjectType": "干茶外形",
              "confidence": "中",
              "teaName": "疑似浓香型铁观音",
              "category": "乌龙茶",
              "origin": "福建安溪",
              "brand": null,
              "harvestYear": null,
              "standardCode": null,
              "grade": null,
              "netWeightG": null,
              "summary": "颗粒紧结重实，色泽砂绿带乌润，推测为安溪传统或炭焙浓香铁观音。",
              "flavorAndCraft": "中足火焙火工艺，兰花香伴轻微焙火焦糖香。",
              "vessel": "盖碗",
              "dosageText": "约7g / 110ml",
              "tempText": "100℃",
              "firstSteepText": "首泡8~12秒",
              "brewTip": "沸水高冲激发焙火香，出汤沥干。",
              "buyingAndTastingTip": "可重点观察冲泡后叶底是否肥厚柔软、红边明显。"
            }
        """.trimIndent()

        val result = TeaQuickIdentifyService.parseQuickIdentifyJson(raw)
        assertTrue(result.isTeaRelated)
        assertEquals("干茶外形", result.subjectType)
        assertEquals("中", result.confidence)
        assertEquals(TeaCategory.OOLONG, result.category)
        assertEquals(BrewVessel.GAIWAN, result.vesselHint)
        assertNull(result.brand)
        assertNull(result.harvestYear)
        assertNull(result.standardCode)
        assertNull(result.netWeightG)
        assertNull(result.productionLicense)
    }

    @Test
    fun `parseQuickIdentifyJson handles non-tea image gracefully`() {
        val raw = """
            {
              "isTeaRelated": false,
              "subjectType": "其他",
              "confidence": "高",
              "teaName": "未识别到茶叶",
              "category": null,
              "summary": "画面中未见茶叶包装、干茶或茶汤，请对准茶叶后重新拍摄。",
              "flavorAndCraft": "",
              "vessel": "GAIWAN",
              "dosageText": "",
              "tempText": "",
              "firstSteepText": "",
              "brewTip": "",
              "buyingAndTastingTip": ""
            }
        """.trimIndent()

        val result = TeaQuickIdentifyService.parseQuickIdentifyJson(raw)
        assertFalse(result.isTeaRelated)
        assertEquals("其他", result.subjectType)
        assertNull(result.category)
        assertTrue(result.summary.contains("重新拍摄"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseQuickIdentifyJson throws when no json object exists`() {
        TeaQuickIdentifyService.parseQuickIdentifyJson("抱歉，我无法识别这张照片。")
    }
}
