package com.teago

import com.teago.data.ai.TeaAiAdvisorService
import com.teago.data.ai.TeaAiChatMessage
import com.teago.data.ai.TeaAiKnowledgeStore
import com.teago.domain.BrewVessel
import com.teago.domain.TeaCostCalculator
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaAiAdvisorAndStoreTest {

    @Test
    fun `parseQuickCardJson handles markdown code fence and unit strings`() {
        val raw = """
            ```json
            {
              "summary": "武夷正岩老枞水仙，工艺足火耐泡，具有兰花香与苔藓木质枞味。",
              "vessel": "GAIWAN",
              "leafGrams": "7.5g",
              "dosageText": "约7.5g / 110ml",
              "waterTempC": "100℃",
              "tempText": "100℃沸水",
              "firstSteepText": "首泡即冲即出",
              "brewTip": "高冲低斟，前五泡快出汤。",
              "sensoryHighlights": "香气清幽带老枞木味，汤感醇滑回甘"
            }
            ```
        """.trimIndent()

        val card = TeaAiAdvisorService.parseQuickCardJson(raw, "2026-12-29T00:00:00Z")
        assertEquals(BrewVessel.GAIWAN, card.vesselHint)
        assertEquals(7.5, card.leafGrams!!, 0.001)
        assertEquals(100, card.waterTempC)
        assertEquals("约7.5g / 110ml", card.dosageText)
        assertTrue(card.summary.contains("老枞水仙"))
    }

    @Test
    fun `teaAiKnowledgeStore persists quick card and chat messages and supports clear and delete`() {
        val tempDir = Files.createTempDirectory("teago_ai_store_test").toFile()
        try {
            val store = TeaAiKnowledgeStore(tempDir)
            val teaId = "tea_1798500000000_ab12"

            assertNull(store.load(teaId).quickCard)
            assertTrue(store.load(teaId).messages.isEmpty())

            val card = TeaAiAdvisorService.parseQuickCardJson(
                """{"summary":"测试茶情","vessel":"ZISHA","leafGrams":8,"waterTempC":95,"brewTip":"紫砂闷泡"}""",
                "2026-12-29T00:00:00Z",
            )
            store.saveQuickCard(teaId, card)

            val msgs = listOf(
                TeaAiChatMessage("user", "怎么泡更甜？", "2026-12-29T00:01:00Z"),
                TeaAiChatMessage("assistant", "建议 95℃ 沿壁注水快出。", "2026-12-29T00:01:05Z"),
            )
            store.saveMessages(teaId, msgs)

            val loaded = store.load(teaId)
            assertNotNull(loaded.quickCard)
            assertEquals(BrewVessel.ZISHA, loaded.quickCard?.vesselHint)
            assertEquals(2, loaded.messages.size)
            assertEquals("怎么泡更甜？", loaded.messages[0].content)

            // 清空对话应保留速查卡
            val afterClear = store.clearMessages(teaId)
            assertNotNull(afterClear.quickCard)
            assertTrue(afterClear.messages.isEmpty())

            // 删除茶品缓存后应全部清空
            store.deleteForTea(teaId)
            val afterDelete = store.load(teaId)
            assertNull(afterDelete.quickCard)
            assertTrue(afterDelete.messages.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `cost summary calculates pricePerJin accurately`() {
        val summary = TeaCostCalculator.calculate(purchasePrice = 165.0, netWeightG = 100.0)
        assertNotNull(summary)
        assertEquals(1.65, summary!!.pricePerGram, 0.001)
        assertEquals(825.0, summary.pricePerJin, 0.001)
    }
}
