package com.teago.domain

import com.teago.domain.TeaSampleCatalog.TeaSamplePack
import com.teago.platform.TeaPhotoEncoder
import com.teago.ui.cabinet.TeaCabinetViewModel
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaSampleCatalogTest {

    @Test
    fun `all 7 tea categories have exactly one representative sample tea`() {
        val bundles = TeaSampleCatalog.allCategoryRepresentativeBundles()
        assertEquals(TeaCategory.entries.size, bundles.size)
        assertEquals(TeaCategory.entries.toSet(), bundles.map { it.tea.category }.toSet())

        for (category in TeaCategory.entries) {
            val single = TeaSampleCatalog.bundleForCategory(category)
            assertEquals(category, single.tea.category)
            assertTrue(single.tea.isSample)
        }
    }

    @Test
    fun `puerh showcase pack contains 3 puerh teas with multi-session and best brew`() {
        val puerhPack = TeaSampleCatalog.bundlesForPack(TeaSamplePack.PUERH_SHOWCASE)
        assertEquals(3, puerhPack.size)
        assertTrue(puerhPack.all { it.tea.category == TeaCategory.PUERH })

        val yiwu = puerhPack.first()
        assertEquals("${TeaSampleCatalog.SAMPLE_TEA_ID_PREFIX}puerh_yiwu", yiwu.tea.teaId)
        assertEquals(2, yiwu.sessions.size)
        assertTrue(yiwu.sessions.any { it.evalMode == TastingEvalMode.GB_STANDARD })
        assertTrue(yiwu.sessions.any { it.evalMode == TastingEvalMode.DAILY && it.isBestBrew })

        // 第 3 款试喝样无评测记录，用于体验种草转开泡
        val banzhang = puerhPack.last()
        assertEquals(TeaStatus.WISHLIST, banzhang.tea.status)
        assertTrue(banzhang.sessions.isEmpty())
    }

    @Test
    fun `all sample ids use sample prefixes and gb weighted scores match engine`() {
        val allBundles = (
            TeaSampleCatalog.bundlesForPack(TeaSamplePack.ALL_CATEGORIES) +
                TeaSampleCatalog.bundlesForPack(TeaSamplePack.PUERH_SHOWCASE)
            ).distinctBy { it.tea.teaId }

        assertEquals(9, allBundles.size)
        for (bundle in allBundles) {
            assertTrue(bundle.tea.teaId.startsWith(TeaSampleCatalog.SAMPLE_TEA_ID_PREFIX))
            assertTrue(bundle.tea.isSample)
            for (session in bundle.sessions) {
                assertTrue(session.sessionId.startsWith(TeaSampleCatalog.SAMPLE_SESSION_ID_PREFIX))
                assertEquals(bundle.tea.teaId, session.teaId)
                if (session.evalMode == TastingEvalMode.GB_STANDARD) {
                    val profile = session.gbEvalProfile ?: GbEvalProfile.defaultFor(bundle.tea.category)
                    val expected = GbScoringEngine.calculateWeightedScore(profile, session.factorScores)
                    assertEquals(expected, session.gbWeightedScore, 0.001)
                    assertEquals(5, session.factorSelections.ratedCount(profile))
                }
            }
        }
    }

    @Test
    fun `bundlesForCategories deduplicates and preserves enum order`() {
        val picked = TeaSampleCatalog.bundlesForCategories(
            listOf(TeaCategory.PUERH, TeaCategory.GREEN, TeaCategory.PUERH),
        )
        assertEquals(listOf(TeaCategory.GREEN, TeaCategory.PUERH), picked.map { it.tea.category })
    }

    @Test
    fun `cabinet insights marks sample-only and excludes samples once real tea exists`() {
        val sampleTeas = TeaSampleCatalog.bundlesForPack(TeaSamplePack.PUERH_SHOWCASE).map { it.tea }
        val sampleOnlyInsights = TeaCabinetViewModel.computeInsights(sampleTeas)
        assertTrue(sampleOnlyInsights.isSampleOnly)
        assertEquals(0, sampleOnlyInsights.excludedSampleCount)
        assertEquals(3, sampleOnlyInsights.totalCount)

        val realTea = TeaItem(
            teaId = "tea_1799000000000_real",
            name = "冰岛老寨自建生普",
            category = TeaCategory.PUERH,
            status = TeaStatus.DRINKING,
            purchasePrice = 500.0,
            netWeightG = 100.0,
            repurchaseIntent = RepurchaseIntent.MUST_BUY,
            flavorTags = listOf("冰糖甜"),
            createdAt = "2027-01-01T12:00:00Z",
            updatedAt = "2027-01-01T12:00:00Z",
        )
        val mixedInsights = TeaCabinetViewModel.computeInsights(sampleTeas + realTea)
        assertFalse(mixedInsights.isSampleOnly)
        assertEquals(3, mixedInsights.excludedSampleCount)
        assertEquals(1, mixedInsights.totalCount)
        assertEquals(500.0, mixedInsights.totalSpent, 0.001)
        assertEquals(listOf("冰糖甜" to 1), mixedInsights.topFlavors)
    }

    @Test
    fun `all 9 sample teas have complete 4-slot asset photos existing on disk without sha256`() {
        val allBundles = (
            TeaSampleCatalog.bundlesForPack(TeaSamplePack.ALL_CATEGORIES) +
                TeaSampleCatalog.bundlesForPack(TeaSamplePack.PUERH_SHOWCASE)
            ).distinctBy { it.tea.teaId }

        assertEquals(9, allBundles.size)
        val assetsRoot = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .first { it.exists() }

        for (bundle in allBundles) {
            val tea = bundle.tea
            assertEquals(1, tea.packagingPhotoRefs.size)
            val refs = listOf(
                tea.packagingPhotoRefs.first(),
                tea.coverDryRef,
                tea.coverLiquorRef,
                tea.coverLeafRef,
            )
            for (ref in refs) {
                val nonNullRef = requireNotNull(ref) { "Missing photo ref for ${tea.teaId}" }
                assertTrue("Expected asset: prefix for $nonNullRef", nonNullRef.startsWith("asset:sample_media/"))
                assertNull("Sample asset must not map to media sha256: $nonNullRef", TeaPhotoEncoder.extractSha256(nonNullRef))
                val relPath = nonNullRef.removePrefix("asset:")
                assertTrue("Asset file missing: $relPath", File(assetsRoot, relPath).isFile)
            }
            for (session in bundle.sessions) {
                assertEquals(tea.coverDryRef, session.dryPhotoRef)
                assertEquals(tea.coverLiquorRef, session.liquorPhotoRef)
                assertEquals(tea.coverLeafRef, session.leafPhotoRef)
            }
        }
    }
}
