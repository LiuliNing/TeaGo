package com.teago

import com.teago.data.codex.TeaCodexMatcher
import com.teago.data.codex.TeaCodexRepository
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TeaCodexMatcherTest {

    @Test
    fun `parses builtin codex json and matches classic tea names accurately`() {
        val candidates = listOf(
            File("app/src/main/assets/codex_builtin.json"),
            File("src/main/assets/codex_builtin.json"),
        )
        val builtinFile = candidates.firstOrNull { it.exists() }
        assertNotNull("codex_builtin.json must exist", builtinFile)

        val payload = TeaCodexRepository.parsePayloadJson(builtinFile!!.readText(Charsets.UTF_8))
        assertTrue(payload.teas.size >= 10)

        val shuixian = TeaCodexMatcher.matchBest(
            teaName = "武夷山正岩老枞水仙",
            category = TeaCategory.OOLONG,
            origin = "福建武夷山",
            entries = payload.teas,
        )
        assertEquals("武夷水仙", shuixian?.entry?.name)

        val banzhang = TeaCodexMatcher.matchBest(
            teaName = "老班章 古树生茶饼",
            category = TeaCategory.PUERH,
            origin = "西双版纳勐海",
            entries = payload.teas,
        )
        assertEquals("班章茶", banzhang?.entry?.name)

        val longjing = TeaCodexMatcher.matchBest(
            teaName = "2025特级西湖龙井",
            category = TeaCategory.GREEN,
            origin = "杭州西湖",
            entries = payload.teas,
        )
        assertEquals("西湖龙井", longjing?.entry?.name)
    }
}
