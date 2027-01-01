package com.teago.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.TeaCategory
import com.teago.domain.TeaStatus

/**
 * TeaGo「宣纸青瓷 (Warm Paper & Celadon)」Design Tokens，严格对齐 Stitch 原型与 UI 设计规范。
 */
object TeaGoColors {
    val Background = Color(0xFFFBF9F4)
    val Surface = Color(0xFFFBF9F4)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFF5F3EE)
    val SurfaceContainer = Color(0xFFF0EEE9)
    val SurfaceContainerHigh = Color(0xFFEAE8E3)
    val Border = Color(0xFFE5E0D5)
    val OutlineVariant = Color(0xFFC0C9C2)
    val Outline = Color(0xFF707973)

    val TextPrimary = Color(0xFF1B1C19)
    val TextSecondary = Color(0xFF404943)
    val TextMuted = Color(0xFF626C65)

    // 青瓷松绿：国标客观分与主按钮
    val Primary = Color(0xFF134E37)
    val PrimaryContainer = Color(0xFF2F664E)
    val PrimaryTint = Color(0xFFE6F1EC)
    val PrimaryFixed = Color(0xFFB5EFD0)
    val ScanBeam = Color(0xFF4E9A78)

    // 琥珀茶汤金：个人喜爱分、复购与单泡成本高亮
    val Secondary = Color(0xFF875300)
    val SecondaryAmber = Color(0xFFB87A28)
    val SecondaryTint = Color(0xFFFBF2E1)
    val SecondaryFixed = Color(0xFFFFDDBA)
    val SecondaryFixedText = Color(0xFF663E00)

    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnErrorContainer = Color(0xFF93000A)
}

/** 茶叶主分类专属语义色标（全色环高区分矿物色：文字色 + 胶囊浅底色）。 */
data class CategoryPillColors(val text: Color, val background: Color)

object TeaGoCategoryPalette {
    fun colorsFor(category: TeaCategory): CategoryPillColors = when (category) {
        TeaCategory.GREEN -> CategoryPillColors(Color(0xFF1F8A4C), Color(0xFFE3F5EA))
        TeaCategory.WHITE -> CategoryPillColors(Color(0xFF4F7B9A), Color(0xFFE8F1F7))
        TeaCategory.YELLOW -> CategoryPillColors(Color(0xFFC78A00), Color(0xFFFDF3D7))
        TeaCategory.OOLONG -> CategoryPillColors(Color(0xFFD9621F), Color(0xFFFCECE1))
        TeaCategory.BLACK -> CategoryPillColors(Color(0xFFC6283B), Color(0xFFFDE8EB))
        TeaCategory.DARK -> CategoryPillColors(Color(0xFF374151), Color(0xFFECEFF3))
        TeaCategory.PUERH -> CategoryPillColors(Color(0xFF7E3554), Color(0xFFF6E9EF))
    }
}

/** 4 档茶叶状态专属语义色标（在喝青瓷绿 / 存茶琥珀金 / 种草松蓝 / 已喝完暖墨灰）。 */
data class StatusPillColors(val accent: Color, val softBackground: Color)

object TeaGoStatusPalette {
    fun colorsFor(status: TeaStatus): StatusPillColors = when (status) {
        TeaStatus.DRINKING -> StatusPillColors(Color(0xFF134E37), Color(0xFFE6F1EC))
        TeaStatus.AGING -> StatusPillColors(Color(0xFF9A6300), Color(0xFFFBF2E1))
        TeaStatus.WISHLIST -> StatusPillColors(Color(0xFF2B6CB0), Color(0xFFEBF4FF))
        TeaStatus.FINISHED -> StatusPillColors(Color(0xFF6B7280), Color(0xFFF3F4F6))
    }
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
