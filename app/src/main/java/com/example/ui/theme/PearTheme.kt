@file:OptIn(ExperimentalTextApi::class)

package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.glass.PearGlassStyle

// ----------------------------------------------------------------- Pear Music Colors

val AppleRed = Color(0xFFFA2D48)

/** Accent choices (Settings → Accent Color), matching Pear Music's palette. */
val PearAccentPalette = listOf(
    "Red" to AppleRed,
    "Pink" to Color(0xFFFF375F),
    "Orange" to Color(0xFFFF9F0A),
    "Green" to Color(0xFF30D158),
    "Teal" to Color(0xFF40C8E0),
    "Blue" to Color(0xFF0A84FF),
    "Purple" to Color(0xFFBF5AF2),
)

/** Extra accent choice after the palette: extracted from the playing song's cover art. */
val ACCENT_ARTWORK = PearAccentPalette.size

/** Whether Liquid Glass bends light at its edges (Settings → Glass Refraction). */
val LocalGlassRefraction = compositionLocalOf { true }

/** Semantic iOS 26/27 system colors adapted from Pear Music. */
@Immutable
data class AppColors(
    val background: Color,
    val elevated: Color,
    val fill: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val chrome: Color,
    val accent: Color,
    val isDark: Boolean,
)

val PearDarkColors = AppColors(
    background = Color(0xFF000000),
    elevated = Color(0xFF1C1C1E),
    fill = Color(0x3D767680),
    label = Color(0xEBFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x4DEBEBF5),
    separator = Color(0x99545458),
    chrome = Color(0xB3161618),
    accent = AppleRed,
    isDark = true,
)

val PearLightColors = AppColors(
    background = Color(0xFFFFFFFF),
    elevated = Color(0xFFF2F2F7),
    fill = Color(0x1F767680),
    label = Color(0xE6000000),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43),
    separator = Color(0x4A3C3C43),
    chrome = Color(0xBFF9F9F9),
    accent = AppleRed,
    isDark = false,
)

val LocalAppColors = staticCompositionLocalOf { PearDarkColors }

// ------------------------------------------------------------- Pear Music Typography

// Inter (variable) — optical-size axis gives tighter Display letterforms like SF Pro Display.
private fun inter(weight: Int, opticalSize: Float) = Font(
    resId = R.font.inter,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

val InterText: FontFamily = runCatching {
    FontFamily(inter(400, 14f), inter(500, 14f), inter(600, 14f), inter(700, 14f))
}.getOrDefault(FontFamily.Default)

val InterDisplay: FontFamily = runCatching {
    FontFamily(inter(600, 32f), inter(700, 32f), inter(800, 32f))
}.getOrDefault(FontFamily.Default)

/** Exact iOS Dynamic Type scale from Pear Music, tuned for Inter variable font. */
object AppType {
    val largeTitle = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.8).sp)
    val title1 = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp)
    val title2 = TextStyle(fontFamily = InterDisplay, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.45).sp)
    val title3 = TextStyle(fontFamily = InterText, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = (-0.45).sp)
    val headline = TextStyle(fontFamily = InterText, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.4).sp)
    val body = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.4).sp)
    val callout = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp)
    val subhead = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.25).sp)
    val footnote = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = (-0.1).sp)
    val caption = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp)
    val caption2 = TextStyle(fontFamily = InterText, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.1.sp)
}

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current
    val type = AppType
}

// ------------------------------------------------------------- Liquid Glass Presets

/** Liquid Glass material for floating chrome (tab bar, mini-player, search button). */
fun chromeGlass(dark: Boolean) = if (dark) {
    PearGlassStyle(
        tint = Color(0x8A2A2A2E), blur = 16.dp, refraction = 18.dp, band = 22.dp,
        sheen = 0.05f, rim = 0.42f, edge = Color.White.copy(alpha = 0.045f),
    )
} else {
    PearGlassStyle(
        tint = Color(0xC2FBFBFD), blur = 14.dp, refraction = 18.dp, band = 22.dp,
        sheen = 0.25f, rim = 1f, edge = Color.Black.copy(alpha = 0.10f),
    )
}

/** Frosted material for context menus and sheets: heavy blur, light lens, soft rim (0.78f dark). */
fun menuGlass(dark: Boolean) = if (dark) {
    PearGlassStyle(
        tint = Color(0xC728262B.toInt()), blur = 34.dp, refraction = 10.dp, band = 18.dp, chroma = 0.06f,
        sheen = 0.07f, rim = 0.44f, edge = Color.White.copy(alpha = 0.14f),
    )
} else {
    PearGlassStyle(
        tint = Color(0xC7F6F6F8.toInt()), blur = 34.dp, refraction = 10.dp, band = 18.dp, chroma = 0.06f,
        sheen = 0.2f, rim = 0.9f, edge = Color.Black.copy(alpha = 0.06f),
    )
}

/** Glass for small buttons that float over page content (back, more, action buttons). */
fun buttonGlass(dark: Boolean) = if (dark) {
    PearGlassStyle(
        tint = Color(0x732C2C30), blur = 10.dp, refraction = 10.dp, band = 14.dp,
        sheen = 0.05f, rim = 0.45f, edge = Color.White.copy(alpha = 0.05f),
    )
} else {
    PearGlassStyle(
        tint = Color(0xB3FFFFFF), blur = 10.dp, refraction = 10.dp, band = 14.dp,
        sheen = 0.25f, rim = 1f, edge = Color.Black.copy(alpha = 0.08f),
    )
}

// ------------------------------------------------------------- Mornye v5.6.7 Cupertino Tokens

/** Exact design tokens ported from Mornye v5.6.7 `lib/theme/mornye_theme.dart`. */
object CupertinoTokens {
    val radiusBadge = 5.dp
    val radiusThumb = 6.dp
    val radiusCover = 10.dp
    val radiusControl = 12.dp
    val radiusCard = 12.dp
    val radiusSettingsCard = 24.dp
    val radiusSheet = 32.dp
    val coverMini = 38.dp
    val headerExpandedTitleSize = 34.sp
    val headerCollapsedTitleSize = 17.sp
    val headerSubtitleSize = 20.sp
    const val motionFastMs = 180
    const val motionMediumMs = 220
    const val motionSlowMs = 380
    val rowPaddingH = 16.dp
    val rowPaddingV = 10.dp
    val rowPaddingVCompact = 8.dp
    val rowIconGap = 12.dp
    val rowIconDividerIndent = 52.dp
    val rowChevronSize = 18.dp
    val rowMinHeight = 28.dp
    val trackRowPaddingV = 12.dp
    const val lyricsLineHeight = 1.3f
    val lyricsLinePaddingV = 16.dp
    val playerControlGap = 12.dp
    val dialogInsetH = 24.dp
    const val defaultGlassClarity = 0.75f
}

/** Exact Mornye v5.6.7 `_labelOn(fill)`: pure white on dark fills (luminance <= 0.3), else black. */
fun cupertinoLabelOn(fill: Color): Color {
    val r = fill.red.toDouble()
    val g = fill.green.toDouble()
    val b = fill.blue.toDouble()
    fun linearize(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    val luminance = 0.2126 * linearize(r) + 0.7152 * linearize(g) + 0.0722 * linearize(b)
    return if (luminance <= 0.3) Color.White else Color.Black
}

/** Exact Mornye v5.6.7 `MornyeSettingsTheme` grouped palette & corner geometry. */
object CupertinoSettingsTheme {
    val radiusCard = 24.dp

    fun background(dark: Boolean): Color = if (dark) Color(0xFF000000) else Color(0xFFF2F2F7)

    fun group(dark: Boolean, inSheet: Boolean = false): Color = when {
        dark && inSheet -> Color(0xFF2C2C2E)
        dark -> Color(0xFF1C1C1E)
        else -> Color(0xFFFFFFFF)
    }

    fun outlineVariant(dark: Boolean, inSheet: Boolean = false): Color = when {
        dark && inSheet -> Color(0xFF4A4A4D)
        dark -> Color(0xFF38383A)
        else -> Color(0xFFC6C6C8)
    }
}

/** Exact Mornye v5.6.7 `MornyeTheme.controlFill`. */
fun cupertinoControlFill(onSurface: Color, isDark: Boolean, enabled: Boolean = true): Color =
    onSurface.copy(alpha = if (!enabled) 0.04f else if (isDark) 0.10f else 0.07f)

/** Exact Mornye v5.6.7 `MornyeTheme.metadataDividerColor`. */
fun cupertinoMetadataDividerColor(onSurface: Color, isDark: Boolean): Color =
    onSurface.copy(alpha = if (isDark) 0.14f else 0.17f)

/** Exact Mornye v5.6.7 `MornyeTheme.chromeOpacity`. */
fun cupertinoChromeOpacity(isDark: Boolean, hasChromeSurface: Boolean = false): Float = when {
    hasChromeSurface -> 0.36f
    isDark -> 0.60f
    else -> 0.70f
}

/** Exact Mornye v5.6.7 `MornyeTheme.navigationOpacity`. */
fun cupertinoNavigationOpacity(isDark: Boolean, hasChromeSurface: Boolean = false): Float = when {
    hasChromeSurface -> 0.24f
    isDark -> 0.36f
    else -> 0.49f
}

/** Exact Mornye v5.6.7 `_withChromeSurface`: `lerp(chromeSurface, Black, 0.16)`. */
fun cupertinoChromeContainerHigh(chromeSurface: Color): Color =
    androidx.compose.ui.graphics.lerp(chromeSurface, Color.Black, 0.16f)

