package com.teago

import com.teago.data.codex.TeaCodexRepository
import com.teago.data.codex.TeaCultureCatalog
import com.teago.data.codex.TeaMythVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaCultureCatalogTest {

    @Test
    fun `tea culture catalog contains 16 myths 6 oxidation nodes 5 ratio bands and 7 deep articles`() {
        assertEquals(16, TeaCultureCatalog.myths.size)
        assertEquals(6, TeaCultureCatalog.oxidationNodes.size)
        assertEquals(5, TeaCultureCatalog.phenolAminoBands.size)
        assertEquals(7, TeaCultureCatalog.deepScienceArticles.size)

        // 验证祛魅判定统计：2 属实、8 半真、6 误解/神话
        assertEquals(2, TeaCultureCatalog.myths.count { it.verdict == TeaMythVerdict.TRUE })
        assertEquals(8, TeaCultureCatalog.myths.count { it.verdict == TeaMythVerdict.PARTIAL })
        assertEquals(6, TeaCultureCatalog.myths.count { it.verdict == TeaMythVerdict.MYTH })

        // 验证酚氨比映射边界
        assertTrue(TeaCultureCatalog.bandForRatio(4.5f).title.contains("极低"))
        assertTrue(TeaCultureCatalog.bandForRatio(8.0f).title.contains("低至中"))
        assertTrue(TeaCultureCatalog.bandForRatio(12.0f).title.contains("均衡"))
        assertTrue(TeaCultureCatalog.bandForRatio(16.5f).title.contains("较高"))
        assertTrue(TeaCultureCatalog.bandForRatio(22.0f).title.contains("高酚氨比"))
    }

    @Test
    fun `guideCategoryKeyOf groups deep science articles cleanly`() {
        TeaCultureCatalog.deepScienceArticles.forEach { art ->
            assertEquals("茶学深读", TeaCodexRepository.guideCategoryKeyOf(art))
            assertTrue(art.paragraphs.isNotEmpty())
        }
    }
}
