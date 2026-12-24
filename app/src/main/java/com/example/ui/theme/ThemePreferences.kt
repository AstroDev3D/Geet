package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class PlayerStyle {
    CLASSIC, GESTURE, EDITORIAL, POSTER, BENTO, STICKER, MORPH, DIAL
}

class ThemePreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_AMOLED_THEME = "amoled_theme"
        private const val KEY_COLOR_PALETTE = "color_palette"
        private const val KEY_AMBIENT_BACKGROUND = "ambient_background"
        private const val KEY_SPOTLIGHT_HOME = "spotlight_home"
        private const val KEY_NON_EXPRESSIVE_NAV = "non_expressive_navigation"
        private const val KEY_PLAYER_STYLE = "player_style"
        private const val KEY_PLAYER_ARTWORK_COLORS = "player_artwork_colors"
        private const val KEY_REDUCE_ANIMATIONS = "reduce_animations"
        private const val KEY_REDUCE_BLUR = "reduce_blur"
        private const val KEY_COVER_PHOTO_PATH = "cover_photo_path"
        const val DEFAULT_COLOR_PALETTE = "dynamic"
    }

    private val _themeMode = MutableStateFlow(getThemeModePreference())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _coverPhotoPath = MutableStateFlow(prefs.getString(KEY_COVER_PHOTO_PATH, null))
    val coverPhotoPath: StateFlow<String?> = _coverPhotoPath.asStateFlow()

    private val _amoledTheme = MutableStateFlow(prefs.getBoolean(KEY_AMOLED_THEME, false))
    val amoledTheme: StateFlow<Boolean> = _amoledTheme.asStateFlow()

    private val _reduceAnimations = MutableStateFlow(prefs.getBoolean(KEY_REDUCE_ANIMATIONS, false))
    val reduceAnimations: StateFlow<Boolean> = _reduceAnimations.asStateFlow()

    private val _reduceBlur = MutableStateFlow(prefs.getBoolean(KEY_REDUCE_BLUR, false))
    val reduceBlur: StateFlow<Boolean> = _reduceBlur.asStateFlow()

    private val _colorPalette = MutableStateFlow(prefs.getString(KEY_COLOR_PALETTE, DEFAULT_COLOR_PALETTE) ?: DEFAULT_COLOR_PALETTE)
    val colorPalette: StateFlow<String> = _colorPalette.asStateFlow()

    private val _ambientBackground = MutableStateFlow(prefs.getBoolean(KEY_AMBIENT_BACKGROUND, true))
    val ambientBackground: StateFlow<Boolean> = _ambientBackground.asStateFlow()

    private val _spotlightHome = MutableStateFlow(prefs.getBoolean(KEY_SPOTLIGHT_HOME, false))
    val spotlightHome: StateFlow<Boolean> = _spotlightHome.asStateFlow()

    private val _nonExpressiveNavigation = MutableStateFlow(prefs.getBoolean(KEY_NON_EXPRESSIVE_NAV, false))
    val nonExpressiveNavigation: StateFlow<Boolean> = _nonExpressiveNavigation.asStateFlow()

    private val _playerStyle = MutableStateFlow(getPlayerStylePreference())
    val playerStyle: StateFlow<PlayerStyle> = _playerStyle.asStateFlow()

    private val _playerArtworkColors = MutableStateFlow(prefs.getBoolean(KEY_PLAYER_ARTWORK_COLORS, true))
    val playerArtworkColors: StateFlow<Boolean> = _playerArtworkColors.asStateFlow()

    private fun getThemeModePreference(): ThemeMode {
        val mode = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return try { ThemeMode.valueOf(mode) } catch (e: Exception) { ThemeMode.SYSTEM }
    }

    private fun getPlayerStylePreference(): PlayerStyle {
        val style = prefs.getString(KEY_PLAYER_STYLE, PlayerStyle.CLASSIC.name) ?: PlayerStyle.CLASSIC.name
        return try { PlayerStyle.valueOf(style) } catch (e: Exception) { PlayerStyle.CLASSIC }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setReduceAnimations(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_ANIMATIONS, enabled).apply()
        _reduceAnimations.value = enabled
    }

    fun setReduceBlur(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_BLUR, enabled).apply()
        _reduceBlur.value = enabled
    }

    fun setAmoledTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMOLED_THEME, enabled).apply()
        _amoledTheme.value = enabled
    }

    fun setColorPalette(id: String) {
        prefs.edit().putString(KEY_COLOR_PALETTE, id).apply()
        _colorPalette.value = id
    }

    fun setAmbientBackground(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMBIENT_BACKGROUND, enabled).apply()
        _ambientBackground.value = enabled
    }

    fun setSpotlightHome(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPOTLIGHT_HOME, enabled).apply()
        _spotlightHome.value = enabled
    }

    fun setNonExpressiveNavigation(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NON_EXPRESSIVE_NAV, enabled).apply()
        _nonExpressiveNavigation.value = enabled
    }
    
    fun setPlayerStyle(style: PlayerStyle) {
        prefs.edit().putString(KEY_PLAYER_STYLE, style.name).apply()
        _playerStyle.value = style
    }

    fun setPlayerArtworkColors(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PLAYER_ARTWORK_COLORS, enabled).apply()
        _playerArtworkColors.value = enabled
    }

    fun setCoverPhotoPath(path: String?) {
        if (path == null) {
            prefs.edit().remove(KEY_COVER_PHOTO_PATH).apply()
        } else {
            prefs.edit().putString(KEY_COVER_PHOTO_PATH, path).apply()
        }
        _coverPhotoPath.value = path
    }
}
