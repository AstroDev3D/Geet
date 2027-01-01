package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.WeakHashMap

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class PlayerStyle {
    CLASSIC, GESTURE, EDITORIAL, POSTER, BENTO, STICKER, MORPH, DIAL
}

enum class CoverBannerHeight(val label: String, val heightDp: Int) {
    COMPACT("Compact", 176),
    BALANCED("Balanced", 216),
    TALL("Tall", 260),
}

private class SharedThemeState(val prefs: SharedPreferences) {
    private fun readThemeMode(): ThemeMode {
        val mode = prefs.getString(ThemePreferences.KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return try { ThemeMode.valueOf(mode) } catch (_: Exception) { ThemeMode.SYSTEM }
    }

    private fun readPlayerStyle(): PlayerStyle {
        val style = prefs.getString(ThemePreferences.KEY_PLAYER_STYLE, PlayerStyle.CLASSIC.name) ?: PlayerStyle.CLASSIC.name
        return try { PlayerStyle.valueOf(style) } catch (_: Exception) { PlayerStyle.CLASSIC }
    }

    private fun readCoverBannerHeight(): CoverBannerHeight {
        val raw = prefs.getString(ThemePreferences.KEY_COVER_BANNER_HEIGHT, CoverBannerHeight.BALANCED.name)
            ?: CoverBannerHeight.BALANCED.name
        return try { CoverBannerHeight.valueOf(raw) } catch (_: Exception) { CoverBannerHeight.BALANCED }
    }

    private fun safeFloat(key: String, default: Float, min: Float, max: Float): Float {
        val raw = prefs.getFloat(key, default)
        return if (raw.isFinite()) raw.coerceIn(min, max) else default
    }

    val themeMode = MutableStateFlow(readThemeMode())
    val coverPhotoPath = MutableStateFlow(prefs.getString(ThemePreferences.KEY_COVER_PHOTO_PATH, null))
    val coverBannerEnabled = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_COVER_BANNER_ENABLED, true))
    val coverEdgeFade = MutableStateFlow(safeFloat(ThemePreferences.KEY_COVER_EDGE_FADE, 0.72f, 0f, 1f))
    val coverEdgeBlur = MutableStateFlow(safeFloat(ThemePreferences.KEY_COVER_EDGE_BLUR, 0.65f, 0f, 1f))
    val coverBannerOpacity = MutableStateFlow(safeFloat(ThemePreferences.KEY_COVER_BANNER_OPACITY, 0.96f, 0.3f, 1f))
    val coverBannerHeight = MutableStateFlow(readCoverBannerHeight())
    val amoledTheme = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_AMOLED_THEME, false))
    val reduceAnimations = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_REDUCE_ANIMATIONS, false))
    val reduceBlur = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_REDUCE_BLUR, false))
    val colorPalette = MutableStateFlow(
        prefs.getString(ThemePreferences.KEY_COLOR_PALETTE, ThemePreferences.DEFAULT_COLOR_PALETTE)
            ?: ThemePreferences.DEFAULT_COLOR_PALETTE
    )
    val ambientBackground = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_AMBIENT_BACKGROUND, true))
    val spotlightHome = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_SPOTLIGHT_HOME, false))
    val nonExpressiveNavigation = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_NON_EXPRESSIVE_NAV, false))
    val playerStyle = MutableStateFlow(readPlayerStyle())
    val playerArtworkColors = MutableStateFlow(prefs.getBoolean(ThemePreferences.KEY_PLAYER_ARTWORK_COLORS, true))

    // Strong reference prevents SharedPreferences WeakHashMap from GC'ing this listener.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null) {
            reloadAll()
            return@OnSharedPreferenceChangeListener
        }
        when (key) {
            ThemePreferences.KEY_THEME_MODE -> themeMode.value = readThemeMode()
            ThemePreferences.KEY_COVER_PHOTO_PATH -> coverPhotoPath.value = prefs.getString(ThemePreferences.KEY_COVER_PHOTO_PATH, null)
            ThemePreferences.KEY_COVER_BANNER_ENABLED -> coverBannerEnabled.value = prefs.getBoolean(ThemePreferences.KEY_COVER_BANNER_ENABLED, true)
            ThemePreferences.KEY_COVER_EDGE_FADE -> coverEdgeFade.value = safeFloat(ThemePreferences.KEY_COVER_EDGE_FADE, 0.72f, 0f, 1f)
            ThemePreferences.KEY_COVER_EDGE_BLUR -> coverEdgeBlur.value = safeFloat(ThemePreferences.KEY_COVER_EDGE_BLUR, 0.65f, 0f, 1f)
            ThemePreferences.KEY_COVER_BANNER_OPACITY -> coverBannerOpacity.value = safeFloat(ThemePreferences.KEY_COVER_BANNER_OPACITY, 0.96f, 0.3f, 1f)
            ThemePreferences.KEY_COVER_BANNER_HEIGHT -> coverBannerHeight.value = readCoverBannerHeight()
            ThemePreferences.KEY_AMOLED_THEME -> amoledTheme.value = prefs.getBoolean(ThemePreferences.KEY_AMOLED_THEME, false)
            ThemePreferences.KEY_REDUCE_ANIMATIONS -> reduceAnimations.value = prefs.getBoolean(ThemePreferences.KEY_REDUCE_ANIMATIONS, false)
            ThemePreferences.KEY_REDUCE_BLUR -> reduceBlur.value = prefs.getBoolean(ThemePreferences.KEY_REDUCE_BLUR, false)
            ThemePreferences.KEY_COLOR_PALETTE -> colorPalette.value = prefs.getString(ThemePreferences.KEY_COLOR_PALETTE, ThemePreferences.DEFAULT_COLOR_PALETTE)
                ?: ThemePreferences.DEFAULT_COLOR_PALETTE
            ThemePreferences.KEY_AMBIENT_BACKGROUND -> ambientBackground.value = prefs.getBoolean(ThemePreferences.KEY_AMBIENT_BACKGROUND, true)
            ThemePreferences.KEY_SPOTLIGHT_HOME -> spotlightHome.value = prefs.getBoolean(ThemePreferences.KEY_SPOTLIGHT_HOME, false)
            ThemePreferences.KEY_NON_EXPRESSIVE_NAV -> nonExpressiveNavigation.value = prefs.getBoolean(ThemePreferences.KEY_NON_EXPRESSIVE_NAV, false)
            ThemePreferences.KEY_PLAYER_STYLE -> playerStyle.value = readPlayerStyle()
            ThemePreferences.KEY_PLAYER_ARTWORK_COLORS -> playerArtworkColors.value = prefs.getBoolean(ThemePreferences.KEY_PLAYER_ARTWORK_COLORS, true)
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun reloadAll() {
        themeMode.value = readThemeMode()
        coverPhotoPath.value = prefs.getString(ThemePreferences.KEY_COVER_PHOTO_PATH, null)
        coverBannerEnabled.value = prefs.getBoolean(ThemePreferences.KEY_COVER_BANNER_ENABLED, true)
        coverEdgeFade.value = safeFloat(ThemePreferences.KEY_COVER_EDGE_FADE, 0.72f, 0f, 1f)
        coverEdgeBlur.value = safeFloat(ThemePreferences.KEY_COVER_EDGE_BLUR, 0.65f, 0f, 1f)
        coverBannerOpacity.value = safeFloat(ThemePreferences.KEY_COVER_BANNER_OPACITY, 0.96f, 0.3f, 1f)
        coverBannerHeight.value = readCoverBannerHeight()
        amoledTheme.value = prefs.getBoolean(ThemePreferences.KEY_AMOLED_THEME, false)
        reduceAnimations.value = prefs.getBoolean(ThemePreferences.KEY_REDUCE_ANIMATIONS, false)
        reduceBlur.value = prefs.getBoolean(ThemePreferences.KEY_REDUCE_BLUR, false)
        colorPalette.value = prefs.getString(ThemePreferences.KEY_COLOR_PALETTE, ThemePreferences.DEFAULT_COLOR_PALETTE)
            ?: ThemePreferences.DEFAULT_COLOR_PALETTE
        ambientBackground.value = prefs.getBoolean(ThemePreferences.KEY_AMBIENT_BACKGROUND, true)
        spotlightHome.value = prefs.getBoolean(ThemePreferences.KEY_SPOTLIGHT_HOME, false)
        nonExpressiveNavigation.value = prefs.getBoolean(ThemePreferences.KEY_NON_EXPRESSIVE_NAV, false)
        playerStyle.value = readPlayerStyle()
        playerArtworkColors.value = prefs.getBoolean(ThemePreferences.KEY_PLAYER_ARTWORK_COLORS, true)
    }
}

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val prefs: SharedPreferences = appContext.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
    private val shared: SharedThemeState = getSharedState(prefs)

    companion object {
        internal const val KEY_THEME_MODE = "theme_mode"
        internal const val KEY_AMOLED_THEME = "amoled_theme"
        internal const val KEY_COLOR_PALETTE = "color_palette"
        internal const val KEY_AMBIENT_BACKGROUND = "ambient_background"
        internal const val KEY_SPOTLIGHT_HOME = "spotlight_home"
        internal const val KEY_NON_EXPRESSIVE_NAV = "non_expressive_navigation"
        internal const val KEY_PLAYER_STYLE = "player_style"
        internal const val KEY_PLAYER_ARTWORK_COLORS = "player_artwork_colors"
        internal const val KEY_REDUCE_ANIMATIONS = "reduce_animations"
        internal const val KEY_REDUCE_BLUR = "reduce_blur"
        internal const val KEY_COVER_PHOTO_PATH = "cover_photo_path"
        internal const val KEY_COVER_BANNER_ENABLED = "cover_banner_enabled"
        internal const val KEY_COVER_EDGE_FADE = "cover_edge_fade"
        internal const val KEY_COVER_EDGE_BLUR = "cover_edge_blur"
        internal const val KEY_COVER_BANNER_OPACITY = "cover_banner_opacity"
        internal const val KEY_COVER_BANNER_HEIGHT = "cover_banner_height"
        const val DEFAULT_COLOR_PALETTE = "dynamic"

        private val lock = Any()
        private val states = WeakHashMap<SharedPreferences, SharedThemeState>()

        private fun getSharedState(prefs: SharedPreferences): SharedThemeState =
            synchronized(lock) {
                states.getOrPut(prefs) { SharedThemeState(prefs) }
            }

        @Volatile
        private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences {
            return instance ?: synchronized(lock) {
                instance ?: ThemePreferences(context.applicationContext ?: context).also { instance = it }
            }
        }
    }

    val themeMode: StateFlow<ThemeMode> = shared.themeMode.asStateFlow()
    val coverPhotoPath: StateFlow<String?> = shared.coverPhotoPath.asStateFlow()
    val coverBannerEnabled: StateFlow<Boolean> = shared.coverBannerEnabled.asStateFlow()
    val coverEdgeFade: StateFlow<Float> = shared.coverEdgeFade.asStateFlow()
    val coverEdgeBlur: StateFlow<Float> = shared.coverEdgeBlur.asStateFlow()
    val coverBannerOpacity: StateFlow<Float> = shared.coverBannerOpacity.asStateFlow()
    val coverBannerHeight: StateFlow<CoverBannerHeight> = shared.coverBannerHeight.asStateFlow()
    val amoledTheme: StateFlow<Boolean> = shared.amoledTheme.asStateFlow()
    val reduceAnimations: StateFlow<Boolean> = shared.reduceAnimations.asStateFlow()
    val reduceBlur: StateFlow<Boolean> = shared.reduceBlur.asStateFlow()
    val colorPalette: StateFlow<String> = shared.colorPalette.asStateFlow()
    val ambientBackground: StateFlow<Boolean> = shared.ambientBackground.asStateFlow()
    val spotlightHome: StateFlow<Boolean> = shared.spotlightHome.asStateFlow()
    val nonExpressiveNavigation: StateFlow<Boolean> = shared.nonExpressiveNavigation.asStateFlow()
    val playerStyle: StateFlow<PlayerStyle> = shared.playerStyle.asStateFlow()
    val playerArtworkColors: StateFlow<Boolean> = shared.playerArtworkColors.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
        shared.themeMode.value = mode
    }

    fun setReduceAnimations(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REDUCE_ANIMATIONS, enabled) }
        shared.reduceAnimations.value = enabled
    }

    fun setReduceBlur(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REDUCE_BLUR, enabled) }
        shared.reduceBlur.value = enabled
    }

    fun setAmoledTheme(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AMOLED_THEME, enabled) }
        shared.amoledTheme.value = enabled
    }

    fun setColorPalette(id: String) {
        prefs.edit { putString(KEY_COLOR_PALETTE, id) }
        shared.colorPalette.value = id
    }

    fun setAmbientBackground(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AMBIENT_BACKGROUND, enabled) }
        shared.ambientBackground.value = enabled
    }

    fun setSpotlightHome(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SPOTLIGHT_HOME, enabled) }
        shared.spotlightHome.value = enabled
    }

    fun setNonExpressiveNavigation(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NON_EXPRESSIVE_NAV, enabled) }
        shared.nonExpressiveNavigation.value = enabled
    }

    fun setPlayerStyle(style: PlayerStyle) {
        prefs.edit { putString(KEY_PLAYER_STYLE, style.name) }
        shared.playerStyle.value = style
    }

    fun setPlayerArtworkColors(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PLAYER_ARTWORK_COLORS, enabled) }
        shared.playerArtworkColors.value = enabled
    }

    fun setCoverPhotoPath(path: String?) {
        prefs.edit {
            if (path == null) remove(KEY_COVER_PHOTO_PATH) else putString(KEY_COVER_PHOTO_PATH, path)
        }
        shared.coverPhotoPath.value = path
    }

    fun setCoverBannerEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_COVER_BANNER_ENABLED, enabled) }
        shared.coverBannerEnabled.value = enabled
    }

    fun setCoverEdgeFade(value: Float) {
        val clamped = if (value.isFinite()) value.coerceIn(0f, 1f) else 0.72f
        prefs.edit { putFloat(KEY_COVER_EDGE_FADE, clamped) }
        shared.coverEdgeFade.value = clamped
    }

    fun setCoverEdgeBlur(value: Float) {
        val clamped = if (value.isFinite()) value.coerceIn(0f, 1f) else 0.65f
        prefs.edit { putFloat(KEY_COVER_EDGE_BLUR, clamped) }
        shared.coverEdgeBlur.value = clamped
    }

    fun setCoverBannerOpacity(value: Float) {
        val clamped = if (value.isFinite()) value.coerceIn(0.3f, 1f) else 0.96f
        prefs.edit { putFloat(KEY_COVER_BANNER_OPACITY, clamped) }
        shared.coverBannerOpacity.value = clamped
    }

    fun setCoverBannerHeight(height: CoverBannerHeight) {
        prefs.edit { putString(KEY_COVER_BANNER_HEIGHT, height.name) }
        shared.coverBannerHeight.value = height
    }

    fun resetCoverBannerAdjustments() {
        setCoverBannerEnabled(true)
        setCoverEdgeFade(0.72f)
        setCoverEdgeBlur(0.65f)
        setCoverBannerOpacity(0.96f)
        setCoverBannerHeight(CoverBannerHeight.BALANCED)
    }

    fun reloadFromDisk() {
        shared.reloadAll()
    }
}
