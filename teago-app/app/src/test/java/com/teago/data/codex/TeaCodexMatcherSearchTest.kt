package com.teago.data.codex

import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaCodexMatcherSearchTest {

    private fun entry(
        id: String,
        name: String,
        sub: String = "名茶",
        origin: String = "中国",
        group: String = "绿茶",
    ) = CodexTeaEntry(
        id = id,
        name = name,
        group = group,
        subCategory = sub,
        teaCategory = TeaCategory.GREEN,
        origin = origin,
        intro = "",
        sensory = CodexSensory(),
        brew = CodexBrewParams(),
        guide = CodexGuideSections(),
    )

    @Test
    fun `searchEntries returns all matching entries ordered by strict match priority`() {
        val entries = listOf(
            entry("1", "大佛龙井", origin = "浙江新昌"),
            entry("2", "西湖龙井", origin = "浙江杭州"),
            entry("3", "龙井43", origin = "浙江杭州"),
            entry("4", "龙井", origin = "浙江杭州"),
            entry("5", "碧螺春", origin = "江苏苏州"),
            entry("6", "西山茶", origin = "浙江湖州"),
            entry("7", "安吉白茶", origin = "浙江安吉"),
        )

        val longjingResults = TeaCodexMatcher.searchEntries("龙井", entries)
        // 包含「龙」或「井」的词条都被包含且按完全 > 前缀 > 包含排序
        assertEquals(listOf("4", "3", "1", "2"), longjingResults.map { it.id })

        // 多字分散匹配：搜索「西湖龙」应同时命中「西湖龙井」（全部3字命中）与只含部分字的词条，且西湖龙井排第一
        val splitResults = TeaCodexMatcher.searchEntries("西湖龙", entries)
        assertEquals("2", splitResults.first().id)
        assertTrue(splitResults.any { it.id == "6" }) // 含「西」+ origin 含「湖」
        assertTrue(splitResults.none { it.id == "5" }) // 碧螺春完全不含西/湖/龙
    }
}
