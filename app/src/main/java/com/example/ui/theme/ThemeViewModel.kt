package com.example.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted

class ThemeViewModel(private val themePreferences: ThemePreferences) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
    val reduceAnimations: StateFlow<Boolean> = themePreferences.reduceAnimations
    val reduceBlur: StateFlow<Boolean> = themePreferences.reduceBlur
    val amoledTheme: StateFlow<Boolean> = themePreferences.amoledTheme
    val colorPalette: StateFlow<String> = themePreferences.colorPalette
    val ambientBackground: StateFlow<Boolean> = themePreferences.ambientBackground
    val spotlightHome: StateFlow<Boolean> = themePreferences.spotlightHome
    val nonExpressiveNavigation: StateFlow<Boolean> = themePreferences.nonExpressiveNavigation
    val playerStyle: StateFlow<PlayerStyle> = themePreferences.playerStyle
    val playerArtworkColors: StateFlow<Boolean> = themePreferences.playerArtworkColors
    val coverPhotoPath: StateFlow<String?> = themePreferences.coverPhotoPath
    val coverBannerEnabled: StateFlow<Boolean> = themePreferences.coverBannerEnabled
    val coverEdgeFade: StateFlow<Float> = themePreferences.coverEdgeFade
    val coverEdgeBlur: StateFlow<Float> = themePreferences.coverEdgeBlur
    val coverBannerOpacity: StateFlow<Float> = themePreferences.coverBannerOpacity
    val coverBannerHeight: StateFlow<CoverBannerHeight> = themePreferences.coverBannerHeight

    fun setThemeMode(mode: ThemeMode) { themePreferences.setThemeMode(mode) }
    fun setReduceAnimations(reduce: Boolean) { themePreferences.setReduceAnimations(reduce) }
    fun setReduceBlur(reduce: Boolean) { themePreferences.setReduceBlur(reduce) }
    fun setAmoledTheme(enabled: Boolean) { themePreferences.setAmoledTheme(enabled) }
    fun setColorPalette(id: String) { themePreferences.setColorPalette(id) }
    fun setAmbientBackground(enabled: Boolean) { themePreferences.setAmbientBackground(enabled) }
    fun setSpotlightHome(enabled: Boolean) { themePreferences.setSpotlightHome(enabled) }
    fun setNonExpressiveNavigation(enabled: Boolean) { themePreferences.setNonExpressiveNavigation(enabled) }
    fun setPlayerStyle(style: PlayerStyle) { themePreferences.setPlayerStyle(style) }
    fun setPlayerArtworkColors(enabled: Boolean) { themePreferences.setPlayerArtworkColors(enabled) }
    fun setCoverPhotoPath(path: String?) { themePreferences.setCoverPhotoPath(path) }
    fun setCoverBannerEnabled(enabled: Boolean) { themePreferences.setCoverBannerEnabled(enabled) }
    fun setCoverEdgeFade(value: Float) { themePreferences.setCoverEdgeFade(value) }
    fun setCoverEdgeBlur(value: Float) { themePreferences.setCoverEdgeBlur(value) }
    fun setCoverBannerOpacity(value: Float) { themePreferences.setCoverBannerOpacity(value) }
    fun setCoverBannerHeight(height: CoverBannerHeight) { themePreferences.setCoverBannerHeight(height) }
    fun resetCoverBannerAdjustments() { themePreferences.resetCoverBannerAdjustments() }
}
