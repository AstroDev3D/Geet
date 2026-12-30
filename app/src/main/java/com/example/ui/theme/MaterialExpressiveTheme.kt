package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.settings.AppAppearance

/**
 * Active top-level visual appearance system.
 * Defaults to [AppAppearance.REGULAR] so existing and fresh installs preserve Geet's UI verbatim.
 */
val LocalAppAppearance = staticCompositionLocalOf { AppAppearance.REGULAR }

/**
 * True when the user has selected Mornye's Material 3 Expressive appearance.
 */
val isMaterialAppearance: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAppearance.current == AppAppearance.MATERIAL

/**
 * Shared Material 3 Expressive design tokens modeled on Mornye's `AppTokens.standard`.
 * Every Material surface, card, control, artwork, header, and floating bar reads from here.
 */
object MaterialTokens {
    // Corner radii
    val radiusBadge = 6.dp
    val radiusThumb = 8.dp
    val radiusCover = 12.dp
    val radiusControl = 16.dp
    val radiusCard = 20.dp
    val radiusSheet = 28.dp

    // Spacing scale
    val gapXs = 4.dp
    val gapSm = 8.dp
    val gapMd = 12.dp
    val gapLg = 16.dp
    val gapXl = 24.dp

    // Artwork sizes
    val coverMini = 44.dp
    val coverCompact = 48.dp
    val materialRowCoverSize = 52.dp
    val coverList = 56.dp

    // Connected row & floating card metrics (Mornye app_tokens.dart & settings_group.dart)
    val connectedRowInnerRadius = 4.dp
    val connectedRowGap = 2.dp
    val rowCoverRadius = 10.dp
    val floatingCardRadius = 20.dp
    val floatingCoverRadius = 10.dp
    val tileCoverRadius = 16.dp
    val genreCardRadius = 26.dp

    // Touch target & header metrics
    val minTouchTarget = 48.dp
    val headerExpandedHeight = 120.dp
    val headerCollapsedTitleSize = 20.sp
    val headerExpandedTitleSize = 28.sp
    val phoneRootTitleSize = 34.sp

    // Floating navigation & mini-player chrome
    val navBarHeight = 64.dp
    val navInnerInset = 8.dp
    val navPillHeight = 48.dp
    val navPillHPadding = 16.dp
    val navLabelGap = 8.dp
    val navIconSize = 24.dp
    val navSideMargin = 12.dp
    val navBottomMargin = 8.dp
    val miniBarGap = 8.dp
    val miniBarHeight = 60.dp

    // Motion durations (ms)
    const val motionFastMs = 150
    const val motionMediumMs = 250
    const val motionSlowMs = 400
}

val MaterialExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(MaterialTokens.radiusBadge),
    small = RoundedCornerShape(MaterialTokens.radiusCover),
    medium = RoundedCornerShape(MaterialTokens.radiusCard),
    large = RoundedCornerShape(MaterialTokens.radiusSheet),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Derives a calibrated Material 3 Expressive [ColorScheme] from either Android 12+ wallpaper
 * dynamic colors or a seed color (Mornye accent / curated palette).
 * Applies Mornye's `refreshedScheme` rule (`surface = surfaceDim` in dark, `surfaceBright` in light)
 * and keeps pure AMOLED black orthogonal to the appearance choice.
 */
@Composable
fun rememberMaterialExpressiveColorScheme(
    darkTheme: Boolean,
    useDynamic: Boolean,
    seedColor: Color,
    amoledDark: Boolean,
): ColorScheme {
    val context = LocalContext.current
    val base = if (useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        buildSeededMaterialColorScheme(seed = seedColor, darkTheme = darkTheme)
    }

    val refreshed = if (darkTheme) {
        base.copy(surface = base.surfaceDim)
    } else {
        base.copy(surface = base.surfaceBright)
    }

    return if (darkTheme && amoledDark) {
        refreshed.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0E0E11),
            surfaceContainer = Color(0xFF141418),
            surfaceContainerHigh = Color(0xFF1D1D22),
            surfaceContainerHighest = Color(0xFF26262D),
        )
    } else {
        refreshed
    }
}

/**
 * Pure HSL-derived Material 3 tonal palette generator requiring zero external color libraries.
 */
fun buildSeededMaterialColorScheme(seed: Color, darkTheme: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.18f, 0.92f)
    val neutralSat = (sat * 0.14f).coerceIn(0.03f, 0.10f)
    val secHue = (hue + 14f) % 360f
    val tertHue = (hue + 68f) % 360f

    fun tone(h: Float, s: Float, l: Float): Color =
        Color(ColorUtils.HSLToColor(floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

    return if (darkTheme) {
        val primary = tone(hue, sat.coerceAtMost(0.86f), 0.78f)
        val onPrimary = tone(hue, sat.coerceAtMost(0.75f), 0.16f)
        val primaryContainer = tone(hue, sat.coerceAtMost(0.68f), 0.28f)
        val onPrimaryContainer = tone(hue, sat.coerceAtMost(0.72f), 0.90f)
        val secondary = tone(secHue, (sat * 0.42f).coerceIn(0.14f, 0.42f), 0.78f)
        val onSecondary = tone(secHue, (sat * 0.45f).coerceIn(0.14f, 0.45f), 0.18f)
        val secondaryContainer = tone(secHue, (sat * 0.36f).coerceIn(0.12f, 0.38f), 0.26f)
        val onSecondaryContainer = tone(secHue, (sat * 0.48f).coerceIn(0.14f, 0.50f), 0.90f)
        val tertiary = tone(tertHue, (sat * 0.56f).coerceIn(0.18f, 0.56f), 0.79f)
        val onTertiary = tone(tertHue, (sat * 0.55f).coerceIn(0.18f, 0.55f), 0.17f)
        val tertiaryContainer = tone(tertHue, (sat * 0.48f).coerceIn(0.15f, 0.48f), 0.28f)
        val onTertiaryContainer = tone(tertHue, (sat * 0.58f).coerceIn(0.18f, 0.58f), 0.91f)
        val surfDim = tone(hue, neutralSat, 0.08f)
        val surfLowest = tone(hue, neutralSat, 0.05f)
        val surfLow = tone(hue, neutralSat, 0.11f)
        val surf = tone(hue, neutralSat, 0.135f)
        val surfHigh = tone(hue, neutralSat, 0.175f)
        val surfHighest = tone(hue, neutralSat, 0.22f)
        val onSurface = tone(hue, neutralSat * 0.6f, 0.92f)
        val onSurfaceVariant = tone(hue, neutralSat * 1.1f, 0.75f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = surfDim,
            onBackground = onSurface,
            surface = surfDim,
            onSurface = onSurface,
            surfaceVariant = surfHigh,
            onSurfaceVariant = onSurfaceVariant,
            surfaceDim = surfDim,
            surfaceBright = tone(hue, neutralSat, 0.24f),
            surfaceContainerLowest = surfLowest,
            surfaceContainerLow = surfLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHighest,
            outline = tone(hue, neutralSat * 0.9f, 0.52f),
            outlineVariant = tone(hue, neutralSat * 0.9f, 0.27f),
            inverseSurface = tone(hue, neutralSat * 0.6f, 0.90f),
            inverseOnSurface = tone(hue, neutralSat, 0.17f),
            inversePrimary = tone(hue, sat.coerceAtMost(0.80f), 0.42f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
        )
    } else {
        val primary = tone(hue, sat.coerceAtMost(0.82f), 0.40f)
        val onPrimary = Color.White
        val primaryContainer = tone(hue, sat.coerceAtMost(0.72f), 0.90f)
        val onPrimaryContainer = tone(hue, sat.coerceAtMost(0.78f), 0.15f)
        val secondary = tone(secHue, (sat * 0.36f).coerceIn(0.12f, 0.38f), 0.38f)
        val onSecondary = Color.White
        val secondaryContainer = tone(secHue, (sat * 0.42f).coerceIn(0.14f, 0.44f), 0.89f)
        val onSecondaryContainer = tone(secHue, (sat * 0.46f).coerceIn(0.14f, 0.48f), 0.15f)
        val tertiary = tone(tertHue, (sat * 0.48f).coerceIn(0.16f, 0.48f), 0.38f)
        val onTertiary = Color.White
        val tertiaryContainer = tone(tertHue, (sat * 0.52f).coerceIn(0.18f, 0.52f), 0.90f)
        val onTertiaryContainer = tone(tertHue, (sat * 0.56f).coerceIn(0.18f, 0.56f), 0.14f)
        val surfBright = tone(hue, neutralSat * 0.6f, 0.98f)
        val surfLow = tone(hue, neutralSat * 0.7f, 0.955f)
        val surf = tone(hue, neutralSat * 0.8f, 0.935f)
        val surfHigh = tone(hue, neutralSat * 0.85f, 0.91f)
        val surfHighest = tone(hue, neutralSat * 0.9f, 0.885f)
        val onSurface = tone(hue, neutralSat, 0.11f)
        val onSurfaceVariant = tone(hue, neutralSat * 1.1f, 0.32f)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = surfBright,
            onBackground = onSurface,
            surface = surfBright,
            onSurface = onSurface,
            surfaceVariant = surfHighest,
            onSurfaceVariant = onSurfaceVariant,
            surfaceDim = tone(hue, neutralSat, 0.865f),
            surfaceBright = surfBright,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = surfLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHighest,
            outline = tone(hue, neutralSat * 0.8f, 0.48f),
            outlineVariant = tone(hue, neutralSat * 0.8f, 0.77f),
            inverseSurface = tone(hue, neutralSat, 0.18f),
            inverseOnSurface = tone(hue, neutralSat * 0.6f, 0.94f),
            inversePrimary = tone(hue, sat.coerceAtMost(0.84f), 0.78f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
        )
    }
}

/**
 * Maps a Material 3 Expressive [ColorScheme] onto Geet's legacy [AppColors] composition local
 * so every shared screen seamlessly reflects tonal Material 3 tokens when Material mode is active.
 */
fun buildMaterialExpressiveAppColors(scheme: ColorScheme, isDark: Boolean): AppColors = AppColors(
    background = scheme.background,
    elevated = scheme.surfaceContainerLow,
    fill = scheme.surfaceContainerHigh,
    label = scheme.onSurface,
    secondaryLabel = scheme.onSurfaceVariant,
    tertiaryLabel = scheme.onSurfaceVariant.copy(alpha = 0.66f),
    separator = scheme.outlineVariant.copy(alpha = if (isDark) 0.7f else 0.85f),
    chrome = scheme.surfaceContainerHigh,
    accent = scheme.primary,
    isDark = isDark,
)

/**
 * Returns the active navigation pill container/content pair mirroring Mornye's
 * `ExpressiveNavigationBar` (`secondaryContainer`/`onSecondaryContainer` in dark,
 * slightly deeper tonal pill in light mode).
 */
fun materialNavPillColors(scheme: ColorScheme): Pair<Color, Color> {
    val isDark = scheme.surface.luminance() < 0.5f
    return if (isDark) {
        scheme.secondaryContainer to scheme.onSecondaryContainer
    } else {
        // Stronger light-mode pill contrast analogous to Material's secondaryFixedDim
        val blended = androidx.compose.ui.graphics.lerp(scheme.secondaryContainer, scheme.primary, 0.14f)
        blended to scheme.onSecondaryContainer
    }
}

/**
 * Exact Mornye `settingsGroupColor` formula (from `lib/widgets/settings_group.dart`):
 * - Light mode on a modal sheet: `surfaceContainerHigh`.
 * - Dark mode non-AMOLED on a page: `5%` white blended over `surface`.
 * - Dark mode AMOLED or on a sheet: `8%` white blended over `surface`.
 * - Light mode on a page: `4%` black blended over `surface`.
 */
fun materialGroupColor(
    scheme: ColorScheme,
    onSheet: Boolean = false,
): Color {
    val isDark = scheme.surface.luminance() < 0.5f
    if (!isDark && onSheet) return scheme.surfaceContainerHigh
    val overlay = when {
        isDark && scheme.surface != Color.Black && !onSheet -> Color.White.copy(alpha = 0.05f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.04f)
    }
    return overlay.let {
        with(androidx.compose.ui.graphics.Color.Companion) {
            androidx.compose.ui.graphics.Color(
                androidx.core.graphics.ColorUtils.compositeColors(it.toArgb(), scheme.surface.toArgb())
            )
        }
    }
}

/**
 * Exact Mornye `connectedRowRadius` shape (`20.dp` outer corners, `4.dp` inner corners).
 */
fun connectedRowShape(
    index: Int,
    count: Int,
    outerRadius: androidx.compose.ui.unit.Dp = MaterialTokens.radiusCard,
    innerRadius: androidx.compose.ui.unit.Dp = MaterialTokens.connectedRowInnerRadius,
): RoundedCornerShape {
    val first = index <= 0
    val last = index >= count - 1
    return RoundedCornerShape(
        topStart = if (first) outerRadius else innerRadius,
        topEnd = if (first) outerRadius else innerRadius,
        bottomStart = if (last) outerRadius else innerRadius,
        bottomEnd = if (last) outerRadius else innerRadius,
    )
}

/**
 * Expressive Material 3 typography hierarchy modeled on Mornye's `app_theme.dart`:
 * bold tight display & headline styles (-0.02em tracking) paired with crisp body/label weights.
 */
fun buildMaterialExpressiveTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.1).sp,
        ),
        displayMedium = base.displayMedium.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.9).sp,
        ),
        displaySmall = base.displaySmall.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.7).sp,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.64).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.56).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.48).sp,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.44).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = base.titleSmall.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.05.sp,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontFamily = fontFamily,
            letterSpacing = 0.1.sp,
        ),
        bodySmall = base.bodySmall.copy(
            fontFamily = fontFamily,
            letterSpacing = 0.15.sp,
        ),
        labelLarge = base.labelLarge.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.05.sp,
        ),
        labelMedium = base.labelMedium.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.25.sp,
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.35.sp,
        ),
    )
}
