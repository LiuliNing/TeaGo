package com.teago.ui.beginner

import com.teago.data.codex.BeginnerBrewPath
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class TeaBeginnerGuideTest {

    @Test
    fun `catalog contains 12 unique vessels and 8 valid 3D meshes`() {
        val vessels = TeaBeginnerCatalog.vessels
        assertEquals(12, vessels.size)
        assertEquals(12, vessels.map { it.id }.toSet().size)

        val vessels3D = vessels.filter { it.supports3D }
        assertEquals(8, vessels3D.size)
        assertTrue(vessels3D.all { it.id in TeaVessel3DMeshFactory.supportedIds })

        vessels3D.forEach { item ->
            val mesh = TeaVessel3DMeshFactory.buildMesh(item.id)
            assertTrue("mesh parts empty for ${item.id}", mesh.parts.isNotEmpty())
            mesh.parts.forEach { part ->
                assertTrue("profile too short for ${part.id}", part.profile.size >= 2)
            }
        }

        // 验证评茶页器具到指南器皿映射
        assertEquals("gaiwan", TeaBeginnerCatalog.findVesselIdForBrewVessel(BrewVessel.GAIWAN))
        assertEquals("zisha", TeaBeginnerCatalog.findVesselIdForBrewVessel(BrewVessel.ZISHA))
        assertEquals("mug", TeaBeginnerCatalog.findVesselIdForBrewVessel(BrewVessel.MUG))
    }

    @Test
    fun `all 7 tea categories produce valid recipes and dual path steps`() {
        assertEquals(TeaCategory.entries.size, TeaBeginnerCatalog.recipes.size)
        TeaCategory.entries.forEach { category ->
            val recipe = TeaBeginnerCatalog.recipeFor(category)
            assertTrue("firstSteepSec must be positive for $category", recipe.firstSteepSec > 0)
            assertTrue(recipe.waterTempC.isNotBlank())

            val lazySteps = TeaBeginnerCatalog.buildStepsFor(BeginnerBrewPath.LAZY, category)
            val gongfuSteps = TeaBeginnerCatalog.buildStepsFor(BeginnerBrewPath.GONGFU, category)
            assertEquals(3, lazySteps.size)
            assertEquals(6, gongfuSteps.size)
            assertTrue(lazySteps.all { it.title.isNotBlank() && it.actionDesc.isNotBlank() })
            assertTrue(gongfuSteps.all { it.title.isNotBlank() && it.actionDesc.isNotBlank() })
        }

        assertFalse(TeaBeginnerCatalog.hacks.isEmpty())
        assertFalse(TeaBeginnerCatalog.pitfalls.isEmpty())
    }

    @Test
    fun `3D rotation and perspective projection stay finite across full angles and explode states`() {
        val yaws = listOf(-180f, -45f, 0f, 90f, 180f, 359f)
        val pitches = listOf(-48f, -15f, 0f, 24f, 62f)
        val explodes = listOf(0f, 0.5f, 1f)

        val gaiwanMesh = TeaVessel3DMeshFactory.buildMesh("gaiwan")
        for (yaw in yaws) {
            for (pitch in pitches) {
                for (exp in explodes) {
                    gaiwanMesh.parts.forEach { part ->
                        part.profile.forEach { (r, y) ->
                            val rot = rotateVec3(Vec3(r, y + part.explodeOffsetY * exp, r * 0.5f), yaw, pitch)
                            val proj = projectPoint(rot, centerX = 500f, centerY = 350f, scalePx = 220f)
                            assertTrue(proj.x.isFinite())
                            assertTrue(proj.y.isFinite())
                            assertTrue(proj.zCam.isFinite() && proj.zCam > 0f)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `tea table zones stay inside bounds and never overlap`() {
        val leftZoneIds = setOf("mug", "easy_cup")
        val pointNodes = TeaBeginnerCatalog.vessels.filter { it.id != "tea_tray" }
        assertEquals(11, pointNodes.size)

        for (node in pointNodes) {
            if (node.id in leftZoneIds) {
                assertTrue("${node.id} x out of left zone", node.tableZone.x in 0.06f..0.22f)
                assertTrue("${node.id} y out of left zone", node.tableZone.y in 0.20f..0.85f)
            } else {
                assertTrue("${node.id} x out of right zone", node.tableZone.x in 0.34f..0.92f)
                assertTrue("${node.id} y out of right zone", node.tableZone.y in 0.18f..0.88f)
            }
        }

        for (i in pointNodes.indices) {
            for (j in i + 1 until pointNodes.size) {
                val a = pointNodes[i]
                val b = pointNodes[j]
                val dist = hypot(a.tableZone.x - b.tableZone.x, a.tableZone.y - b.tableZone.y)
                assertTrue("overlap between ${a.id} and ${b.id}: dist=$dist", dist >= 0.20f)
            }
        }
    }
}
