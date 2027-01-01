package com.teago

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.teago.data.prefs.TeaSurfaceTone
import com.teago.data.prefs.TeaThemePreset
import com.teago.ui.theme.TeaGoDefaultDarkPalette
import com.teago.ui.theme.TeaGoDefaultLightPalette
import com.teago.ui.theme.buildTeaGoPalette
import com.teago.ui.theme.colorToHsvTriple
import com.teago.ui.theme.formatColorHex
import com.teago.ui.theme.hsvToComposeColor
import com.teago.ui.theme.isValidHexColor
import com.teago.ui.theme.parseHexColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题多配色与色盘派生核心逻辑单元测试。
 */
class TeaThemePaletteTest {

    @Test
    fun `default celadon paper with warm paper returns exact default palettes`() {
        val light = buildTeaGoPalette(
            preset = TeaThemePreset.CELADON_PAPER,
            customPrimaryHex = "#2F664E",
            surfaceTone = TeaSurfaceTone.WARM_PAPER,
            isDark = false,
        )
        val dark = buildTeaGoPalette(
            preset = TeaThemePreset.CELADON_PAPER,
            customPrimaryHex = "#2F664E",
            surfaceTone = TeaSurfaceTone.WARM_PAPER,
            isDark = true,
        )
        assertEquals(TeaGoDefaultLightPalette, light)
        assertEquals(TeaGoDefaultDarkPalette, dark)
    }

    @Test
    fun `all presets and bright custom colors keep primaryContainer dark enough for white text`() {
        for (isDark in listOf(false, true)) {
            for (preset in TeaThemePreset.entries) {
                val palette = buildTeaGoPalette(
                    preset = preset,
                    customPrimaryHex = "#FFFF00",
                    surfaceTone = TeaSurfaceTone.TINTED,
                    isDark = isDark,
                )
                assertTrue(
                    "preset=${preset.name} isDark=$isDark luminance=${palette.primaryContainer.luminance()}",
                    palette.primaryContainer.luminance() <= 0.25f,
                )
            }
            for (brightHex in listOf("#FFFF00", "#90EE90", "#FFFFFF", "#00FFFF")) {
                val palette = buildTeaGoPalette(
                    preset = TeaThemePreset.CUSTOM,
                    customPrimaryHex = brightHex,
                    surfaceTone = TeaSurfaceTone.WARM_PAPER,
                    isDark = isDark,
                )
                assertTrue(
                    "custom=$brightHex isDark=$isDark luminance=${palette.primaryContainer.luminance()}",
                    palette.primaryContainer.luminance() <= 0.25f,
                )
            }
        }
    }

    @Test
    fun `amber oolong preset switches secondary track to celadon complement`() {
        val light = buildTeaGoPalette(
            preset = TeaThemePreset.AMBER_OOLONG,
            customPrimaryHex = "#9A5518",
            surfaceTone = TeaSurfaceTone.WARM_PAPER,
            isDark = false,
        )
        val dark = buildTeaGoPalette(
            preset = TeaThemePreset.AMBER_OOLONG,
            customPrimaryHex = "#9A5518",
            surfaceTone = TeaSurfaceTone.WARM_PAPER,
            isDark = true,
        )
        assertNotEquals(TeaGoDefaultLightPalette.secondary, light.secondary)
        assertNotEquals(TeaGoDefaultDarkPalette.secondary, dark.secondary)
        assertEquals(Color(0xFF1D5E46), light.secondary)
        assertEquals(Color(0xFF6AD0A2), dark.secondary)
    }

    @Test
    fun `surface tones produce distinct background colors in light and dark modes`() {
        for (isDark in listOf(false, true)) {
            val warm = buildTeaGoPalette(
                preset = TeaThemePreset.INDIGO_PORCELAIN,
                customPrimaryHex = "#2B5B84",
                surfaceTone = TeaSurfaceTone.WARM_PAPER,
                isDark = isDark,
            )
            val crisp = buildTeaGoPalette(
                preset = TeaThemePreset.INDIGO_PORCELAIN,
                customPrimaryHex = "#2B5B84",
                surfaceTone = TeaSurfaceTone.CRISP_NEUTRAL,
                isDark = isDark,
            )
            val tinted = buildTeaGoPalette(
                preset = TeaThemePreset.INDIGO_PORCELAIN,
                customPrimaryHex = "#2B5B84",
                surfaceTone = TeaSurfaceTone.TINTED,
                isDark = isDark,
            )
            assertNotEquals(warm.background, crisp.background)
            assertNotEquals(crisp.background, tinted.background)
            assertNotEquals(warm.background, tinted.background)
        }
    }

    @Test
    fun `hex and hsv color helpers handle valid and invalid inputs`() {
        assertTrue(isValidHexColor("#2F664E"))
        assertTrue(isValidHexColor("#a63a32"))
        assertFalse(isValidHexColor("2F664E"))
        assertFalse(isValidHexColor("#12345"))
        assertFalse(isValidHexColor("#ZZZZZZ"))

        val fallback = Color(0xFF2F664E)
        assertEquals(Color(0xFFA63A32), parseHexColor("#A63A32", fallback))
        assertEquals(fallback, parseHexColor("invalid", fallback))
        assertEquals("#A63A32", formatColorHex(Color(0xFFA63A32)))

        val (h, s, v) = colorToHsvTriple(Color(0xFF2F664E))
        val reconstructed = hsvToComposeColor(h, s, v)
        assertEquals("#2F664E", formatColorHex(reconstructed))
    }
}
