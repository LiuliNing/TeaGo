package com.teago.ui.beginner

import com.teago.data.codex.BeginnerBrewPath
import com.teago.data.codex.TeaBeginnerCatalog
import com.teago.domain.BrewVessel
import com.teago.domain.TeaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
