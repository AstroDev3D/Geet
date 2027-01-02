package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import com.example.data.settings.AppFontFamily
import com.example.ui.settings.resolveComposeFontFamily

val DarkColorScheme = darkColorScheme(
    primary = GeetIosRoseDark,
    secondary = AccentWhite,
    tertiary = OutlineDark,
    background = DarkBackground,
    surface = DarkBackground,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = SurfaceCardDark,
    surfaceContainer = SurfaceCardDark,
    surfaceContainerHigh = SurfaceElevatedDark,
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = OutlineDark,
    outlineVariant = Color(0xFF2C2C2E),
    onPrimary = Color.White,
    onSecondary = TextBlack,
    onTertiary = TextWhite,
    onBackground = TextWhite,
    onSurface = TextWhite,
    onSurfaceVariant = Color(0xFF9E9EA7),
)

val LightColorScheme = lightColorScheme(
    primary = GeetIosRose,
    secondary = AccentBlack,
    tertiary = OutlineLight,
    background = BeigeBackground,
    surface = BeigeBackground,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SurfaceCardLight,
    surfaceContainer = SurfaceCardLight,
    surfaceContainerHigh = SurfaceElevatedLight,
    surfaceContainerHighest = Color(0xFFDCDCE2),
    outline = OutlineLight,
    outlineVariant = Color(0xFFE5E5EA),
    onPrimary = Color.White,
    onSecondary = TextWhite,
    onTertiary = TextBlack,
    onBackground = TextBlack,
    onSurface = TextBlack,
    onSurfaceVariant = Color(0xFF63636B),
)

private fun expressiveLightColorScheme(): ColorScheme {
    return LightColorScheme
}

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private fun ColorScheme.toAmoled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF101010),
        surfaceContainerHigh = Color(0xFF181818),
        surfaceContainerHighest = Color(0xFF202020)
    )

//@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OfflineMusicTheme(
    darkTheme: Boolean,
    colorPalette: String,
    amoledDark: Boolean,
    fontFamily: AppFontFamily = AppFontFamily.SYSTEM,
    appAppearance: com.example.data.settings.AppAppearance = com.example.data.settings.AppAppearance.REGULAR,
    mornyeStyleEnabled: Boolean = true,
    mornyeAccentOverride: Color? = null,
    materialUseDynamic: Boolean = false,
    materialSeedColor: Color? = null,
    content: @Composable () -> Unit
) {
    val isMaterial = appAppearance == com.example.data.settings.AppAppearance.MATERIAL
    val useDynamic = colorPalette == ThemePreferences.DEFAULT_COLOR_PALETTE

    val resolvedFontFamily = if (fontFamily == AppFontFamily.SYSTEM) {
        InterText
    } else {
        resolveComposeFontFamily(fontFamily)
    }

    val colorScheme: ColorScheme
    val appColors: AppColors
    val resolvedTypography: Typography
    val resolvedShapes: Shapes

    if (isMaterial) {
        val seed = materialSeedColor
            ?: mornyeAccentOverride
            ?: findPaletteInfo(colorPalette)?.primary
            ?: GeetIosRose
        colorScheme = rememberMaterialExpressiveColorScheme(
            darkTheme = darkTheme,
            useDynamic = materialUseDynamic || (useDynamic && mornyeAccentOverride == null && materialSeedColor == null),
            seedColor = seed,
            amoledDark = amoledDark,
        )
        appColors = buildMaterialExpressiveAppColors(colorScheme, darkTheme)
        resolvedTypography = buildMaterialExpressiveTypography(resolvedFontFamily)
        resolvedShapes = MaterialExpressiveShapes
    } else {
        val baseColorScheme = when {
            mornyeStyleEnabled && darkTheme -> {
                val primaryColor = mornyeAccentOverride ?: com.example.data.settings.MornyeAccent.BLUE.colorFor(true)
                DarkColorScheme.copy(
                    primary = primaryColor,
                    background = Color(0xFF000000),
                    surface = Color(0xFF000000),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF1C1C1E),
                    surfaceContainer = Color(0xFF1C1C1E),
                    surfaceContainerHigh = Color(0xFF2C2C2E),
                    surfaceContainerHighest = Color(0xFF3A3A3C),
                    surfaceVariant = Color(0xFF1C1C1E),
                    surfaceTint = Color.Transparent,
                    outline = Color(0xFF98989F),
                    outlineVariant = Color(0xFF38383A),
                    onSurface = Color.White,
                    onBackground = Color.White,
                    onSurfaceVariant = Color(0xFF98989F),
                    onPrimary = cupertinoLabelOn(primaryColor),
                )
            }
            mornyeStyleEnabled && !darkTheme -> {
                val primaryColor = mornyeAccentOverride ?: com.example.data.settings.MornyeAccent.BLUE.colorFor(false)
                LightColorScheme.copy(
                    primary = primaryColor,
                    background = Color(0xFFFFFFFF),
                    surface = Color(0xFFFFFFFF),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFF2F2F7),
                    surfaceContainer = Color(0xFFF2F2F7),
                    surfaceContainerHigh = Color(0xFFF2F2F7),
                    surfaceContainerHighest = Color(0xFFE5E5EA),
                    surfaceVariant = Color(0xFFF2F2F7),
                    surfaceTint = Color.Transparent,
                    outline = Color(0xFF6C6C70),
                    outlineVariant = Color(0xFFC6C6C8),
                    onSurface = Color.Black,
                    onBackground = Color.Black,
                    onSurfaceVariant = Color(0xFF6C6C70),
                    onPrimary = cupertinoLabelOn(primaryColor),
                )
            }
            useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
            }
            darkTheme -> DarkColorScheme
            else -> expressiveLightColorScheme()
        }

        val palettedScheme = if (mornyeStyleEnabled && mornyeAccentOverride != null) {
            baseColorScheme
        } else if (useDynamic) {
            baseColorScheme
        } else {
            findPaletteInfo(colorPalette)?.let {
                buildPaletteColorScheme(it, darkTheme, baseColorScheme)
            } ?: baseColorScheme
        }

        colorScheme = if (darkTheme && amoledDark) {
            palettedScheme.toAmoled()
        } else {
            palettedScheme
        }

        val resolvedAccent = when {
            mornyeStyleEnabled && mornyeAccentOverride != null -> mornyeAccentOverride
            mornyeStyleEnabled -> colorScheme.primary
            useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorScheme.primary
            useDynamic -> AppleRed
            else -> colorScheme.primary
        }

        appColors = (if (darkTheme) PearDarkColors else PearLightColors).copy(
            background = colorScheme.background,
            elevated = if (darkTheme) {
                if (amoledDark) Color(0xFF141416) else Color(0xFF1C1C1E)
            } else {
                Color(0xFFF2F2F7)
            },
            accent = resolvedAccent,
            separator = if (darkTheme) Color(0xFF38383A) else Color(0xFFC6C6C8),
        )
        resolvedTypography = typographyForFontFamily(resolvedFontFamily)
        resolvedShapes = ExpressiveShapes
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var currentContext = view.context
            while (currentContext is android.content.ContextWrapper) {
                if (currentContext is Activity) break
                currentContext = currentContext.baseContext
            }
            val activity = currentContext as? Activity ?: return@SideEffect
            val window = activity.window
            if (android.os.Build.VERSION.SDK_INT < 35) {
                @Suppress("DEPRECATION")
                window.statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = Color.Transparent.toArgb()
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    window.isStatusBarContrastEnforced = false
                }
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalAppAppearance provides appAppearance,
        LocalAppColors provides appColors,
        LocalGlassRefraction provides !isMaterial,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = resolvedShapes,
            typography = resolvedTypography,
            content = content
        )
    }
}
