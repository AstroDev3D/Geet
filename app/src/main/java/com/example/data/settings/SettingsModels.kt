package com.example.data.settings

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.ui.components.GlassEffectConfig
import com.example.ui.components.GlassStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences

/**
 * Top-level visual appearance system selectable in Settings → Appearance.
 * [REGULAR] renders Mornye v5.6.7's Cupertino (iOS 27 Liquid Glass) design system;
 * [MATERIAL] applies Mornye's Material 3 Expressive design system app-wide.
 *
 * The enum constant stays [REGULAR] so persisted preferences migrate seamlessly.
 */
enum class AppAppearance(val label: String, val subtitle: String) {
    REGULAR("Cupertino", "Apple-inspired Liquid Glass design"),
    MATERIAL("Material", "Mornye's Material 3 Expressive design"),
}

/**
 * Typography family options persisted by GEET's Appearance settings and applied
 * globally in [com.example.ui.theme.OfflineMusicTheme].
 */
enum class AppFontFamily(val label: String, val subtitle: String) {
    SYSTEM("System Default", "Follows your device font"),
    SANS_SERIF("Clean Sans", "Crisp modern sans-serif"),
    SERIF("Editorial Serif", "Classic book-style serif"),
    MONOSPACE("Studio Mono", "Technical fixed-width type"),
    CURSIVE_ACCENT("Warm Rounded", "Soft expressive reading feel"),
}

/**
 * UI spacing density preference applied across Settings and adaptable lists.
 */
enum class DisplayDensity(val label: String, val verticalPaddingScale: Float) {
    COMPACT("Compact", 0.85f),
    COMFORTABLE("Comfortable", 1.0f),
    SPACIOUS("Spacious", 1.18f),
}

/**
 * Default start tab when launching GEET.
 */
enum class DefaultStartTab(val route: String, val label: String) {
    HOME("home", "Home"),
    LIBRARY("downloaded", "Library"),
    PLAYLISTS("playlists", "Playlists"),
    LIKED("liked", "Liked"),
    RECENT("recent", "Recent"),
}

/**
 * Horizontal text alignment for embedded lyrics in the full-screen player.
 */
enum class LyricsAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
}

/**
 * Local listening history retention window.
 */
enum class HistoryRetention(val label: String, val days: Int?) {
    FOREVER("Keep forever", null),
    DAYS_30("30 days", 30),
    DAYS_90("90 days", 90),
    DAYS_365("1 year", 365),
}

/**
 * Curated appearance + liquid glass presets. Applying a preset updates only visual theme,
 * color palette, and glass styling — never player/audio/library/privacy settings.
 */
enum class AppearancePreset(
    val title: String,
    val subtitle: String,
    val themeMode: ThemeMode,
    val amoledBlack: Boolean,
    val colorPaletteId: String,
    val glassStyle: GlassStyle,
    val glassVibrancy: Float,
    val glassBlurRadius: Float,
    val glassLensHeight: Float,
    val glassLensAmount: Float,
    val glassSurfaceOpacity: Float,
    val surfaceTintArgb: Long,
    val puckColorArgb: Long,
    val highlightColorArgb: Long,
    val accentPreviewHex: Long,
    val backgroundPreviewHex: Long,
) {
    GEET_LIQUID(
        title = "Geet Liquid",
        subtitle = "Adaptive liquid glass with vibrant refraction",
        themeMode = ThemeMode.SYSTEM,
        amoledBlack = false,
        colorPaletteId = ThemePreferences.DEFAULT_COLOR_PALETTE,
        glassStyle = GlassStyle.LIQUID,
        glassVibrancy = 1.2f,
        glassBlurRadius = 3.0f,
        glassLensHeight = 0.42f,
        glassLensAmount = 0.58f,
        glassSurfaceOpacity = 0.50f,
        surfaceTintArgb = COLOR_UNSPECIFIED_ARG,
        puckColorArgb = COLOR_UNSPECIFIED_ARG,
        highlightColorArgb = COLOR_UNSPECIFIED_ARG,
        accentPreviewHex = 0xFFFA2D48,
        backgroundPreviewHex = 0xFF0A0A0D,
    ),
    AMOLED_OBSIDIAN(
        title = "Obsidian Glass",
        subtitle = "Pure AMOLED black with crisp frosted chrome",
        themeMode = ThemeMode.DARK,
        amoledBlack = true,
        colorPaletteId = "indigo",
        glassStyle = GlassStyle.LIQUID,
        glassVibrancy = 1.45f,
        glassBlurRadius = 4.5f,
        glassLensHeight = 0.46f,
        glassLensAmount = 0.65f,
        glassSurfaceOpacity = 0.46f,
        surfaceTintArgb = 0xFF121218L,
        puckColorArgb = 0xFF7B8BFFL,
        highlightColorArgb = 0xFFE5ECFFL,
        accentPreviewHex = 0xFF7B8BFF,
        backgroundPreviewHex = 0xFF000000,
    ),
    FROSTED_DAYLIGHT(
        title = "Daylight Frost",
        subtitle = "Bright airy frost with soft blurred glass",
        themeMode = ThemeMode.LIGHT,
        amoledBlack = false,
        colorPaletteId = "ocean",
        glassStyle = GlassStyle.BLUR,
        glassVibrancy = 1.1f,
        glassBlurRadius = 5.0f,
        glassLensHeight = 0.30f,
        glassLensAmount = 0.40f,
        glassSurfaceOpacity = 0.60f,
        surfaceTintArgb = 0xFFF7F9FCL,
        puckColorArgb = 0xFFFFFFFFL,
        highlightColorArgb = 0xFFFFFFFFL,
        accentPreviewHex = 0xFF0077B6,
        backgroundPreviewHex = 0xFFF4F7FB,
    ),
    EMERALD_STUDIO(
        title = "Emerald Studio",
        subtitle = "Rich dark emerald with luminous specular rim",
        themeMode = ThemeMode.DARK,
        amoledBlack = false,
        colorPaletteId = "emerald",
        glassStyle = GlassStyle.LIQUID,
        glassVibrancy = 1.35f,
        glassBlurRadius = 3.5f,
        glassLensHeight = 0.45f,
        glassLensAmount = 0.62f,
        glassSurfaceOpacity = 0.48f,
        surfaceTintArgb = 0xFF12231CL,
        puckColorArgb = 0xFF4ADE80L,
        highlightColorArgb = 0xFFD1FAE5L,
        accentPreviewHex = 0xFF10B981,
        backgroundPreviewHex = 0xFF0D1713,
    ),
    SUNSET_MINIMAL(
        title = "Sunset Clear",
        subtitle = "Ultra-light translucent mode with minimal GPU use",
        themeMode = ThemeMode.DARK,
        amoledBlack = false,
        colorPaletteId = "citrus",
        glassStyle = GlassStyle.TRANSPARENT,
        glassVibrancy = 1.0f,
        glassBlurRadius = 0f,
        glassLensHeight = 0f,
        glassLensAmount = 0f,
        glassSurfaceOpacity = 0.62f,
        surfaceTintArgb = 0xFF261A16L,
        puckColorArgb = 0xFFFF8A50L,
        highlightColorArgb = 0xFFFFD8C2L,
        accentPreviewHex = 0xFFFF7A00,
        backgroundPreviewHex = 0xFF1C1412,
    ),
}

const val COLOR_UNSPECIFIED_ARG: Long = -1L

fun Long.toComposeColorOrUnspecified(): Color =
    if (this == COLOR_UNSPECIFIED_ARG) Color.Unspecified else Color(this.toULong() shl 32)

fun Color.toPersistedArgb(): Long =
    if (this == Color.Unspecified) COLOR_UNSPECIFIED_ARG else ((this.value shr 32).toLong() and 0xFFFFFFFFL)

fun argbIntToColor(argb: Long): Color =
    if (argb == COLOR_UNSPECIFIED_ARG) Color.Unspecified else Color(argb.toInt())

fun colorToArgbLong(color: Color): Long =
    if (color == Color.Unspecified) {
        COLOR_UNSPECIFIED_ARG
    } else {
        val a = (color.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()) and 0xFFFFFFFFL
    }

/**
 * Mornye (Beta) accent palette choices mapped to calibrated Light/Dark swatches.
 * Matches Mornye's `MornyeAccent` tokens and Geet's switchable custom app icons.
 */
enum class MornyeAccent(
    val id: String,
    val label: String,
    val lightHex: Long,
    val darkHex: Long,
    val iconId: String,
) {
    RED("red", "Coral Red", 0xFFCC2E33, 0xFFFF453A, "red"),
    ORANGE("orange", "Sunset Orange", 0xFFC93400, 0xFFFF9F0A, "orange"),
    GREEN("green", "Emerald Green", 0xFF24863D, 0xFF30D158, "green"),
    TEAL("teal", "Ocean Teal", 0xFF0071A4, 0xFF40C8E0, "teal"),
    BLUE("blue", "Royal Blue", 0xFF0071E3, 0xFF0A84FF, "blue"),
    PURPLE("purple", "Iris Purple", 0xFF8944AB, 0xFFBF5AF2, "purple"),
    PINK("pink", "Rose Pink", 0xFFD30F45, 0xFFFF375F, "pink");

    fun colorFor(isDark: Boolean): Color = Color(if (isDark) darkHex else lightHex)
}

/**
 * Returns true during Mornye's winter holiday snowfall window (Dec 15 through Dec 31).
 */
fun isHolidaySnowSeason(): Boolean {
    val cal = java.util.Calendar.getInstance()
    return cal.get(java.util.Calendar.MONTH) == java.util.Calendar.DECEMBER &&
        cal.get(java.util.Calendar.DAY_OF_MONTH) >= 15
}

/**
 * Immutable snapshot of all DataStore-persisted GEET settings.
 */
@Immutable
data class GeetSettingsState(
    // Liquid Glass (BeatWave architecture)
    val glassGlobalEnabled: Boolean = true,
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val glassVibrancy: Float = 1.2f,
    val glassBlurRadius: Float = 3.0f,
    val glassLensHeight: Float = 0.42f,
    val glassLensAmount: Float = 0.58f,
    val glassChromaticAberration: Boolean = false,
    val glassDepthEffect: Boolean = false,
    val glassSurfaceOpacity: Float = 0.50f,
    val glassSurfaceTintArgb: Long = COLOR_UNSPECIFIED_ARG,
    val glassHighlightArgb: Long = COLOR_UNSPECIFIED_ARG,
    val glassHighlightOpacity: Float = 0.55f,
    val glassPuckArgb: Long = COLOR_UNSPECIFIED_ARG,
    val glassPuckOpacity: Float = 0.80f,
    val glassTextArgb: Long = COLOR_UNSPECIFIED_ARG,
    val glassAdaptiveContrast: Boolean = true,
    val glassNavBarEnabled: Boolean = true,
    val glassMiniPlayerEnabled: Boolean = true,
    val glassPlayerEnabled: Boolean = true,

    // Cupertino (formerly Mornye Beta) App Customisation — defaults calibrated to Mornye v5.6.7
    val mornyeStyleEnabled: Boolean = true,
    val mornyeAccent: MornyeAccent = MornyeAccent.BLUE,
    val mornyeGlassClarity: Float = 0.75f,
    val mornyeGlassOutlines: Boolean = true,
    val mornyeFullLiquidGlass: Boolean = false,
    val mornyeUseCustomAccent: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val appIconVariant: String = "brand",
    val matchIconToAccent: Boolean = false,

    // Appearance & Personalisation
    val appAppearance: AppAppearance = AppAppearance.REGULAR,
    val appFontFamily: AppFontFamily = AppFontFamily.SYSTEM,
    val displayDensity: DisplayDensity = DisplayDensity.COMFORTABLE,
    val defaultStartTab: DefaultStartTab = DefaultStartTab.HOME,
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    val holidaySnowEnabled: Boolean = isHolidaySnowSeason(),
    val autoFullscreenLyrics: Boolean = true,
    val lyricsTextScale: Float = 1.0f,
    val lyricsBlur: Float = 1.0f,
    val lyricsKeepScreenOn: Boolean = false,
    val lyricsOffsetMs: Int = 0,
    val playerShowLyricLine: Boolean = true,
    val lyricsShowRomanization: Boolean = true,
    val lyricsPreferSynced: Boolean = true,
    val lyricsAutoFetchOnline: Boolean = true,
    val lyricsEnableZarzLrc: Boolean = true,
    val lyricsEnableLrcLib: Boolean = true,
    val lyricsEnableLyricsPlus: Boolean = true,

    // Player & Audio
    val hidePlayerVolumeBar: Boolean = false,
    val compactMiniPlayer: Boolean = false,
    val keepScreenOnPlayer: Boolean = false,
    val skipSilence: Boolean = false,
    val defaultPlaybackSpeed: Float = 1.0f,
    val seekIntervalSeconds: Int = 10,
    val confirmLoudVolume: Boolean = false,
    val loudVolumeThreshold: Int = 80,
    val finePlayerVolume: Boolean = false,

    // Playback & Queue
    val rememberShuffleRepeat: Boolean = true,
    val savedShuffleEnabled: Boolean = false,
    val savedRepeatMode: Int = 0, // 0 = OFF, 1 = ALL, 2 = ONE
    val preventDuplicateQueue: Boolean = true,
    val autoSkipFailedTracks: Boolean = true,
    val stopMusicOnTaskClear: Boolean = false,

    // Local Music Library
    val excludedFolderUris: Set<String> = emptySet(),
    val lastLibraryScanMs: Long = 0L,

    // Privacy & Data
    val historyRetention: HistoryRetention = HistoryRetention.FOREVER,
) {
    /**
     * Converts the persisted settings into BeatWave's live [GlassEffectConfig].
     * When [reduceBlurOverride] is enabled in GEET's Appearance settings, every glass
     * surface gracefully drops to [GlassStyle.TRANSPARENT] with zero backdrop capture.
     */
    fun toGlassEffectConfig(reduceBlurOverride: Boolean = false): GlassEffectConfig {
        val effectiveStyle = when {
            !glassGlobalEnabled -> GlassStyle.TRANSPARENT
            reduceBlurOverride -> GlassStyle.TRANSPARENT
            else -> glassStyle
        }
        return GlassEffectConfig(
            globalEnabled = glassGlobalEnabled,
            vibrancy = glassVibrancy.coerceIn(0f, 2f),
            blurRadius = glassBlurRadius.coerceIn(0f, 12f),
            lensHeight = glassLensHeight.coerceIn(0f, 1f),
            lensAmount = glassLensAmount.coerceIn(0f, 1f),
            chromaticAberration = glassChromaticAberration,
            depthEffect = glassDepthEffect,
            surfaceTintColor = argbIntToColor(glassSurfaceTintArgb),
            highlightColor = argbIntToColor(glassHighlightArgb),
            highlightOpacity = glassHighlightOpacity.coerceIn(0f, 1f),
            style = effectiveStyle,
            puckColor = argbIntToColor(glassPuckArgb),
            puckOpacity = glassPuckOpacity.coerceIn(0.15f, 1f),
            surfaceOpacity = glassSurfaceOpacity.coerceIn(0.10f, 0.95f),
            textColor = if (glassAdaptiveContrast || glassTextArgb == COLOR_UNSPECIFIED_ARG) {
                Color.Unspecified
            } else {
                argbIntToColor(glassTextArgb)
            },
            playerEnabled = glassPlayerEnabled,
            miniPlayerEnabled = glassMiniPlayerEnabled,
            navBarEnabled = glassNavBarEnabled,
            sidePanelEnabled = glassGlobalEnabled,
        )
    }
}

val LocalGeetSettings = staticCompositionLocalOf { GeetSettingsState() }
