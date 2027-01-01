package com.teago.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.data.prefs.TeaSurfaceTone
import com.teago.data.prefs.TeaThemePreset
import com.teago.data.prefs.TeaThemeSettings
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus
import kotlin.math.roundToInt

/**
 * TeaGo 完整视觉色盘 Token（支持多预设方案、自定义主色派生与浅/深色「墨松茶室」模式）。
 */
@Immutable
data class TeaGoPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val border: Color,
    val outlineVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryContainer: Color,
    val primaryTint: Color,
    val primaryFixed: Color,
    val scanBeam: Color,
    val secondary: Color,
    val secondaryAmber: Color,
    val secondaryTint: Color,
    val secondaryFixed: Color,
    val secondaryFixedText: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
)

/** 默认浅色「宣纸青瓷 (Warm Paper & Celadon)」色盘。 */
val TeaGoDefaultLightPalette = TeaGoPalette(
    isDark = false,
    background = Color(0xFFFBF9F4),
    surface = Color(0xFFFBF9F4),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFF5F3EE),
    surfaceContainer = Color(0xFFF0EEE9),
    surfaceContainerHigh = Color(0xFFEAE8E3),
    border = Color(0xFFE5E0D5),
    outlineVariant = Color(0xFFC0C9C2),
    outline = Color(0xFF707973),
    textPrimary = Color(0xFF1B1C19),
    textSecondary = Color(0xFF404943),
    textMuted = Color(0xFF626C65),
    primary = Color(0xFF134E37),
    primaryContainer = Color(0xFF2F664E),
    primaryTint = Color(0xFFE6F1EC),
    primaryFixed = Color(0xFFB5EFD0),
    scanBeam = Color(0xFF4E9A78),
    secondary = Color(0xFF875300),
    secondaryAmber = Color(0xFFB87A28),
    secondaryTint = Color(0xFFFBF2E1),
    secondaryFixed = Color(0xFFFFDDBA),
    secondaryFixedText = Color(0xFF663E00),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
)

/** 默认深色「墨松茶室 (Ink Pine Tea Room)」色盘。 */
val TeaGoDefaultDarkPalette = TeaGoPalette(
    isDark = true,
    background = Color(0xFF161A18),
    surface = Color(0xFF161A18),
    surfaceCard = Color(0xFF1F2522),
    surfaceLow = Color(0xFF262D29),
    surfaceContainer = Color(0xFF2C342F),
    surfaceContainerHigh = Color(0xFF343D37),
    border = Color(0xFF39423D),
    outlineVariant = Color(0xFF47524C),
    outline = Color(0xFF8C9890),
    textPrimary = Color(0xFFEDF2EE),
    textSecondary = Color(0xFFB7C3BB),
    textMuted = Color(0xFF8C9991),
    primary = Color(0xFF6AD0A2),
    primaryContainer = Color(0xFF2F664E),
    primaryTint = Color(0xFF1B2E25),
    primaryFixed = Color(0xFF233E32),
    scanBeam = Color(0xFF5DC495),
    secondary = Color(0xFFE5B05C),
    secondaryAmber = Color(0xFFD99B3E),
    secondaryTint = Color(0xFF322515),
    secondaryFixed = Color(0xFF47341B),
    secondaryFixedText = Color(0xFFFFDDBA),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** 当前生效的主题色盘 CompositionLocal。 */
val LocalTeaGoPalette = staticCompositionLocalOf { TeaGoDefaultLightPalette }

/**
 * TeaGo 设计令牌统一入口：通过 [LocalTeaGoPalette] 动态读取当前色盘，全应用自动响应配色与深浅切换。
 *
 * 注意：所有颜色属性均为 `@Composable @ReadOnlyComposable`，切勿在 `Canvas` / `drawBehind` 内部直接访问，
 * 需先在外部 `@Composable` 作用域提取为局部变量。
 */
object TeaGoColors {
    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.background
    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.surface
    val SurfaceCard: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.surfaceCard
    val SurfaceLow: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.surfaceLow
    val SurfaceContainer: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.surfaceContainer
    val SurfaceContainerHigh: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.surfaceContainerHigh
    val Border: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.border
    val OutlineVariant: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.outlineVariant
    val Outline: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.outline

    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.textPrimary
    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.textSecondary
    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.textMuted

    val Primary: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.primary
    val PrimaryContainer: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.primaryContainer
    val PrimaryTint: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.primaryTint
    val PrimaryFixed: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.primaryFixed
    val ScanBeam: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.scanBeam

    val Secondary: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.secondary
    val SecondaryAmber: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.secondaryAmber
    val SecondaryTint: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.secondaryTint
    val SecondaryFixed: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.secondaryFixed
    val SecondaryFixedText: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.secondaryFixedText

    val Error: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.error
    val ErrorContainer: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.errorContainer
    val OnErrorContainer: Color
        @Composable @ReadOnlyComposable get() = LocalTeaGoPalette.current.onErrorContainer
}

/** 根据 [TeaThemeSettings] 与深浅模式派生完整 [TeaGoPalette]。 */
fun buildTeaGoPalette(settings: TeaThemeSettings, isDark: Boolean): TeaGoPalette = buildTeaGoPalette(
    preset = settings.preset,
    customPrimaryHex = settings.customPrimaryHex,
    surfaceTone = settings.surfaceTone,
    isDark = isDark,
)

/**
 * 根据配色预设、自定义主色、底色风格与深浅模式动态派生完整 [TeaGoPalette]。
 *
 * 默认的「宣纸青瓷 + 宣纸暖白」直接返回精调的 [TeaGoDefaultLightPalette] / [TeaGoDefaultDarkPalette]。
 */
fun buildTeaGoPalette(
    preset: TeaThemePreset,
    customPrimaryHex: String,
    surfaceTone: TeaSurfaceTone,
    isDark: Boolean,
): TeaGoPalette {
    if (preset == TeaThemePreset.CELADON_PAPER && surfaceTone == TeaSurfaceTone.WARM_PAPER) {
        return if (isDark) TeaGoDefaultDarkPalette else TeaGoDefaultLightPalette
    }

    val defaultSeed = Color(0xFF2F664E)
    val rawSeed = if (preset == TeaThemePreset.CUSTOM) {
        parseHexColor(customPrimaryHex, defaultSeed)
    } else {
        parseHexColor(preset.primaryHex, defaultSeed)
    }

    val (hue, sat, valSeed) = colorToHsvTriple(rawSeed)

    // 实心主容器色：压低过亮色调以保证 Color.White 按钮文字清晰可读
    var containerVal = valSeed.coerceIn(0.26f, 0.68f)
    var primaryContainer = hsvToComposeColor(hue, sat.coerceIn(0.14f, 0.88f), containerVal)
    while (primaryContainer.luminance() > 0.24f && containerVal > 0.16f) {
        containerVal = (containerVal - 0.04f).coerceAtLeast(0.16f)
        primaryContainer = hsvToComposeColor(hue, sat.coerceIn(0.14f, 0.88f), containerVal)
    }

    // 主文字/强调色：浅色深沉高对比，深色柔和提亮
    val primary = if (isDark) {
        hsvToComposeColor(hue, (sat * 0.52f).coerceIn(0.16f, 0.52f), 0.94f)
    } else {
        var textVal = valSeed.coerceIn(0.22f, 0.52f)
        var candidate = hsvToComposeColor(hue, sat.coerceIn(0.16f, 0.92f), textVal)
        while (candidate.luminance() > 0.18f && textVal > 0.14f) {
            textVal = (textVal - 0.04f).coerceAtLeast(0.14f)
            candidate = hsvToComposeColor(hue, sat.coerceIn(0.16f, 0.92f), textVal)
        }
        candidate
    }

    val base = if (isDark) TeaGoDefaultDarkPalette else TeaGoDefaultLightPalette

    val background: Color
    val surfaceCard: Color
    val surfaceLow: Color
    val surfaceContainer: Color
    val surfaceContainerHigh: Color
    val border: Color
    val outlineVariant: Color
    val outline: Color
    val textPrimary: Color
    val textSecondary: Color
    val textMuted: Color

    when (surfaceTone) {
        TeaSurfaceTone.WARM_PAPER -> {
            background = base.background
            surfaceCard = base.surfaceCard
            surfaceLow = base.surfaceLow
            surfaceContainer = base.surfaceContainer
            surfaceContainerHigh = base.surfaceContainerHigh
            border = base.border
            outlineVariant = base.outlineVariant
            outline = base.outline
            textPrimary = base.textPrimary
            textSecondary = base.textSecondary
            textMuted = base.textMuted
        }
        TeaSurfaceTone.CRISP_NEUTRAL -> {
            if (isDark) {
                background = Color(0xFF121316)
                surfaceCard = Color(0xFF1C1D21)
                surfaceLow = Color(0xFF23252B)
                surfaceContainer = Color(0xFF2A2C33)
                surfaceContainerHigh = Color(0xFF32353E)
                border = Color(0xFF353841)
                outlineVariant = Color(0xFF474B57)
                outline = Color(0xFF8B909D)
                textPrimary = Color(0xFFF4F4F5)
                textSecondary = Color(0xFFB8BBC4)
                textMuted = Color(0xFF8B909B)
            } else {
                background = Color(0xFFF6F7F8)
                surfaceCard = Color(0xFFFFFFFF)
                surfaceLow = Color(0xFFF1F2F4)
                surfaceContainer = Color(0xFFECEDF0)
                surfaceContainerHigh = Color(0xFFE4E5E9)
                border = Color(0xFFE4E4E7)
                outlineVariant = Color(0xFFC8C9CF)
                outline = Color(0xFF71717A)
                textPrimary = Color(0xFF18181B)
                textSecondary = Color(0xFF484950)
                textMuted = Color(0xFF6B6D76)
            }
        }
        TeaSurfaceTone.TINTED -> {
            if (isDark) {
                background = lerp(Color(0xFF131517), rawSeed, 0.09f)
                surfaceCard = lerp(Color(0xFF1C1E22), rawSeed, 0.09f)
                surfaceLow = lerp(Color(0xFF23262B), rawSeed, 0.11f)
                surfaceContainer = lerp(Color(0xFF2A2D33), rawSeed, 0.12f)
                surfaceContainerHigh = lerp(Color(0xFF32363E), rawSeed, 0.13f)
                border = lerp(Color(0xFF353942), rawSeed, 0.18f)
                outlineVariant = lerp(Color(0xFF474C56), rawSeed, 0.18f)
                outline = lerp(Color(0xFF8B909C), rawSeed, 0.15f)
                textPrimary = Color(0xFFF3F4F6)
                textSecondary = lerp(Color(0xFFB8BCC4), rawSeed, 0.14f)
                textMuted = lerp(Color(0xFF8B909A), rawSeed, 0.14f)
            } else {
                background = lerp(Color(0xFFF7F7F7), rawSeed, 0.055f)
                surfaceCard = Color(0xFFFFFFFF)
                surfaceLow = lerp(Color(0xFFF1F2F4), rawSeed, 0.065f)
                surfaceContainer = lerp(Color(0xFFECEEF1), rawSeed, 0.075f)
                surfaceContainerHigh = lerp(Color(0xFFE4E6EA), rawSeed, 0.085f)
                border = lerp(Color(0xFFE3E5E8), rawSeed, 0.15f)
                outlineVariant = lerp(Color(0xFFC6C9CE), rawSeed, 0.18f)
                outline = lerp(Color(0xFF70747D), rawSeed, 0.16f)
                textPrimary = Color(0xFF1B1C1E)
                textSecondary = lerp(Color(0xFF4A4D54), rawSeed, 0.12f)
                textMuted = lerp(Color(0xFF6B6F78), rawSeed, 0.12f)
            }
        }
    }

    val primaryTint = if (isDark) {
        lerp(background, rawSeed, 0.22f)
    } else {
        lerp(Color.White, primaryContainer, 0.11f)
    }
    val primaryFixed = if (isDark) {
        lerp(background, rawSeed, 0.30f)
    } else {
        lerp(Color.White, primaryContainer, 0.22f)
    }
    val scanBeam = if (isDark) {
        hsvToComposeColor(hue, sat.coerceIn(0.24f, 0.72f), 0.80f)
    } else {
        hsvToComposeColor(hue, sat.coerceIn(0.24f, 0.76f), 0.62f)
    }

    // 「琥珀岩韵」主色本身属于琥珀色系，将副轨自动切换为互补青瓷绿，保持双轨视觉区隔
    val useCeladonAsSecondary = preset == TeaThemePreset.AMBER_OOLONG
    val secondary: Color
    val secondaryAmber: Color
    val secondaryTint: Color
    val secondaryFixed: Color
    val secondaryFixedText: Color
    if (useCeladonAsSecondary) {
        if (isDark) {
            secondary = Color(0xFF6AD0A2)
            secondaryAmber = Color(0xFF4E9A78)
            secondaryTint = Color(0xFF1B2E25)
            secondaryFixed = Color(0xFF233E32)
            secondaryFixedText = Color(0xFFB5EFD0)
        } else {
            secondary = Color(0xFF1D5E46)
            secondaryAmber = Color(0xFF2F664E)
            secondaryTint = Color(0xFFE6F1EC)
            secondaryFixed = Color(0xFFB5EFD0)
            secondaryFixedText = Color(0xFF134E37)
        }
    } else {
        secondary = base.secondary
        secondaryAmber = base.secondaryAmber
        secondaryTint = base.secondaryTint
        secondaryFixed = base.secondaryFixed
        secondaryFixedText = base.secondaryFixedText
    }

    return base.copy(
        background = background,
        surface = background,
        surfaceCard = surfaceCard,
        surfaceLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        border = border,
        outlineVariant = outlineVariant,
        outline = outline,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        primary = primary,
        primaryContainer = primaryContainer,
        primaryTint = primaryTint,
        primaryFixed = primaryFixed,
        scanBeam = scanBeam,
        secondary = secondary,
        secondaryAmber = secondaryAmber,
        secondaryTint = secondaryTint,
        secondaryFixed = secondaryFixed,
        secondaryFixedText = secondaryFixedText,
    )
}

/** 校验 `#RRGGBB` 6 位 HEX 色值是否合法。 */
fun isValidHexColor(hex: String): Boolean = Regex("^#[0-9A-Fa-f]{6}$").matches(hex.trim())

/** 解析 `#RRGGBB` 或 `#AARRGGBB` 字符串为 Compose [Color]，非法时返回 [fallback]。 */
fun parseHexColor(hex: String?, fallback: Color): Color {
    val clean = hex?.trim()?.removePrefix("#") ?: return fallback
    val value = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
    }
}

/** 将 Compose [Color] 格式化为 `#RRGGBB` 大写字符串。 */
fun formatColorHex(color: Color): String {
    val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

/** 将 HSV 三分量 `(hue[0..360], sat[0..1], value[0..1])` 转换为 Compose [Color]。 */
fun hsvToComposeColor(hue: Float, sat: Float, value: Float): Color = Color.hsv(
    hue = ((hue % 360f) + 360f) % 360f,
    saturation = sat.coerceIn(0f, 1f),
    value = value.coerceIn(0f, 1f),
)

/** 提取 Compose [Color] 的 HSV 三元组 `(hue[0..360], sat[0..1], value[0..1])`（纯 Kotlin 实现）。 */
fun colorToHsvTriple(color: Color): Triple<Float, Float, Float> {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min

    val hue = when {
        delta < 1e-6f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val sat = if (max < 1e-6f) 0f else delta / max
    return Triple(hue, sat, max)
}

/** 茶叶主分类专属语义色标（全色环高区分矿物色：文字色 + 胶囊浅底色）。 */
data class CategoryPillColors(val text: Color, val background: Color)

object TeaGoCategoryPalette {
    /** 返回指定浅/深模式下的茶叶分类配色。 */
    fun colorsFor(category: TeaCategory, isDark: Boolean): CategoryPillColors {
        val light = when (category) {
            TeaCategory.GREEN -> CategoryPillColors(Color(0xFF1F8A4C), Color(0xFFE3F5EA))
            TeaCategory.WHITE -> CategoryPillColors(Color(0xFF4F7B9A), Color(0xFFE8F1F7))
            TeaCategory.YELLOW -> CategoryPillColors(Color(0xFFC78A00), Color(0xFFFDF3D7))
            TeaCategory.OOLONG -> CategoryPillColors(Color(0xFFD9621F), Color(0xFFFCECE1))
            TeaCategory.BLACK -> CategoryPillColors(Color(0xFFC6283B), Color(0xFFFDE8EB))
            TeaCategory.DARK -> CategoryPillColors(Color(0xFF374151), Color(0xFFECEFF3))
            TeaCategory.PUERH -> CategoryPillColors(Color(0xFF7E3554), Color(0xFFF6E9EF))
        }
        if (!isDark) return light
        return CategoryPillColors(
            text = lerp(light.text, Color.White, 0.44f),
            background = lerp(Color(0xFF1F2522), light.text, 0.24f),
        )
    }

    @Composable
    @ReadOnlyComposable
    fun colorsFor(category: TeaCategory): CategoryPillColors =
        colorsFor(category, LocalTeaGoPalette.current.isDark)
}

/** 4 档茶叶状态专属语义色标（在喝青瓷绿 / 存茶琥珀金 / 种草松蓝 / 已喝完暖墨灰）。 */
data class StatusPillColors(val accent: Color, val softBackground: Color)

object TeaGoStatusPalette {
    /** 返回指定浅/深模式下的茶叶状态配色。 */
    fun colorsFor(status: TeaStatus, isDark: Boolean): StatusPillColors {
        val light = when (status) {
            TeaStatus.DRINKING -> StatusPillColors(Color(0xFF134E37), Color(0xFFE6F1EC))
            TeaStatus.AGING -> StatusPillColors(Color(0xFF9A6300), Color(0xFFFBF2E1))
            TeaStatus.WISHLIST -> StatusPillColors(Color(0xFF2B6CB0), Color(0xFFEBF4FF))
            TeaStatus.FINISHED -> StatusPillColors(Color(0xFF6B7280), Color(0xFFF3F4F6))
        }
        if (!isDark) return light
        return StatusPillColors(
            accent = lerp(light.accent, Color.White, 0.44f),
            softBackground = lerp(Color(0xFF1F2522), light.accent, 0.24f),
        )
    }

    @Composable
    @ReadOnlyComposable
    fun colorsFor(status: TeaStatus): StatusPillColors =
        colorsFor(status, LocalTeaGoPalette.current.isDark)
}

object TeaGoRadii {
    val Sheet = 24.dp
    val Card = 16.dp
    val Control = 12.dp
    val Micro = 6.dp
}

object TeaGoTypographyTokens {
    val MonoTabular = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.SemiBold,
    )

    val HeroScore = MonoTabular.copy(
        fontSize = 26.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
    )
}
