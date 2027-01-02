package com.example.data.settings

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.components.GlassStyle
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.geetSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "geet_settings_datastore",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Pure helper to determine whether a track's source URI belongs inside any user-excluded
 * SAF tree folder URI. Kept pure for deterministic JVM unit testing.
 */
object ExcludedFolderMatcher {
    fun isUriExcluded(uriString: String, excludedFolderUris: Set<String>): Boolean {
        if (uriString.isBlank() || excludedFolderUris.isEmpty()) return false
        val decodedUri = decodeSafe(uriString).lowercase()
        val uriDocSegment = extractDocumentPath(decodedUri)
        return excludedFolderUris.any { folderRaw ->
            val decodedFolder = decodeSafe(folderRaw).lowercase().trimEnd('/')
            if (decodedFolder.isBlank()) return@any false
            if (decodedUri == decodedFolder || decodedUri.startsWith("$decodedFolder/")) return@any true
            val folderDocSegment = extractDocumentPath(decodedFolder)
            folderDocSegment.isNotBlank() && uriDocSegment.isNotBlank() &&
                (uriDocSegment == folderDocSegment || uriDocSegment.startsWith("$folderDocSegment/"))
        }
    }

    fun formatFolderDisplayName(folderUri: String): String {
        val decoded = decodeSafe(folderUri).trimEnd('/')
        val docPath = extractDocumentPath(decoded)
        if (docPath.isNotBlank()) {
            return docPath.replace("primary:", "Internal Storage/")
        }
        return decoded.substringAfterLast('/').ifBlank { folderUri }
    }

    private fun extractDocumentPath(decoded: String): String {
        val markerTree = "/tree/"
        val markerDoc = "/document/"
        val afterDoc = if (decoded.contains(markerDoc)) {
            decoded.substringAfterLast(markerDoc)
        } else if (decoded.contains(markerTree)) {
            decoded.substringAfterLast(markerTree)
        } else {
            ""
        }
        return afterDoc.trimEnd('/')
    }

    private fun decodeSafe(value: String): String =
        runCatching { java.net.URLDecoder.decode(value.replace("+", "%2B"), "UTF-8") }.getOrDefault(value)
}

/**
 * Singleton Jetpack DataStore repository backing all expanded GEET settings.
 *
 * Exposes a hot [StateFlow] of [GeetSettingsState] and non-blocking mutation helpers
 * so Compose UI, Media3 [com.example.service.PlaybackService], and [com.example.ui.TrackViewModel]
 * stay reactively in sync.
 */
class GeetSettingsRepository private constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isLoaded = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded

    val settings: StateFlow<GeetSettingsState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val mapped = mapPreferencesToState(prefs)
            _isLoaded.value = true
            mapped
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = GeetSettingsState(),
        )

    private fun update(block: (MutablePreferences) -> Unit) {
        scope.launch {
            runCatching { dataStore.edit(block) }
                .onFailure { err ->
                    android.util.Log.e("GeetSettingsRepository", "Settings edit failed", err)
                }
        }
    }

    suspend fun editBlocking(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    // --- Liquid Glass mutations ---
    fun setGlassGlobalEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassGlobalEnabledKey] = enabled
    }

    fun setGlassStyle(style: GlassStyle) = update {
        it[SettingsPreferenceKeys.LiquidGlassStyleKey] = style.name
    }

    fun setGlassVibrancy(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassVibrancyKey] = value.coerceIn(0f, 2f)
    }

    fun setGlassBlurRadius(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassBlurRadiusKey] = value.coerceIn(0f, 12f)
    }

    fun setGlassLensHeight(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassLensHeightKey] = value.coerceIn(0f, 1f)
    }

    fun setGlassLensAmount(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassLensAmountKey] = value.coerceIn(0f, 1f)
    }

    fun setGlassChromaticAberration(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassChromaticAberrationKey] = enabled
    }

    fun setGlassDepthEffect(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassDepthEffectKey] = enabled
    }

    fun setGlassSurfaceOpacity(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassSurfaceOpacityKey] = value.coerceIn(0.10f, 0.95f)
    }

    fun setGlassSurfaceTintArgb(argb: Long) = update {
        it[SettingsPreferenceKeys.LiquidGlassSurfaceTintArgbKey] = argb
    }

    fun setGlassHighlightArgb(argb: Long) = update {
        it[SettingsPreferenceKeys.LiquidGlassHighlightArgbKey] = argb
    }

    fun setGlassHighlightOpacity(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassHighlightOpacityKey] = value.coerceIn(0f, 1f)
    }

    fun setGlassPuckArgb(argb: Long) = update {
        it[SettingsPreferenceKeys.LiquidGlassPuckArgbKey] = argb
    }

    fun setGlassPuckOpacity(value: Float) = update {
        it[SettingsPreferenceKeys.LiquidGlassPuckOpacityKey] = value.coerceIn(0.15f, 1f)
    }

    fun setGlassTextArgb(argb: Long) = update {
        it[SettingsPreferenceKeys.LiquidGlassTextArgbKey] = argb
    }

    fun setGlassAdaptiveContrast(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassAdaptiveContrastKey] = enabled
    }

    fun setGlassNavBarEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassNavBarEnabledKey] = enabled
    }

    fun setGlassMiniPlayerEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassMiniPlayerEnabledKey] = enabled
    }

    fun setGlassPlayerEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LiquidGlassPlayerEnabledKey] = enabled
    }

    fun resetGlassToDefaults() = update { prefs ->
        val defaults = GeetSettingsState()
        prefs[SettingsPreferenceKeys.LiquidGlassGlobalEnabledKey] = defaults.glassGlobalEnabled
        prefs[SettingsPreferenceKeys.LiquidGlassStyleKey] = defaults.glassStyle.name
        prefs[SettingsPreferenceKeys.LiquidGlassVibrancyKey] = defaults.glassVibrancy
        prefs[SettingsPreferenceKeys.LiquidGlassBlurRadiusKey] = defaults.glassBlurRadius
        prefs[SettingsPreferenceKeys.LiquidGlassLensHeightKey] = defaults.glassLensHeight
        prefs[SettingsPreferenceKeys.LiquidGlassLensAmountKey] = defaults.glassLensAmount
        prefs[SettingsPreferenceKeys.LiquidGlassChromaticAberrationKey] = defaults.glassChromaticAberration
        prefs[SettingsPreferenceKeys.LiquidGlassDepthEffectKey] = defaults.glassDepthEffect
        prefs[SettingsPreferenceKeys.LiquidGlassSurfaceOpacityKey] = defaults.glassSurfaceOpacity
        prefs[SettingsPreferenceKeys.LiquidGlassSurfaceTintArgbKey] = defaults.glassSurfaceTintArgb
        prefs[SettingsPreferenceKeys.LiquidGlassHighlightArgbKey] = defaults.glassHighlightArgb
        prefs[SettingsPreferenceKeys.LiquidGlassHighlightOpacityKey] = defaults.glassHighlightOpacity
        prefs[SettingsPreferenceKeys.LiquidGlassPuckArgbKey] = defaults.glassPuckArgb
        prefs[SettingsPreferenceKeys.LiquidGlassPuckOpacityKey] = defaults.glassPuckOpacity
        prefs[SettingsPreferenceKeys.LiquidGlassTextArgbKey] = defaults.glassTextArgb
        prefs[SettingsPreferenceKeys.LiquidGlassAdaptiveContrastKey] = defaults.glassAdaptiveContrast
        prefs[SettingsPreferenceKeys.LiquidGlassNavBarEnabledKey] = defaults.glassNavBarEnabled
        prefs[SettingsPreferenceKeys.LiquidGlassMiniPlayerEnabledKey] = defaults.glassMiniPlayerEnabled
        prefs[SettingsPreferenceKeys.LiquidGlassPlayerEnabledKey] = defaults.glassPlayerEnabled
    }

    /**
     * Applies a curated [AppearancePreset] without touching Player, Audio, Queue,
     * Library, or Privacy preferences.
     */
    fun applyAppearancePreset(preset: AppearancePreset, themePreferences: ThemePreferences) {
        themePreferences.setThemeMode(preset.themeMode)
        themePreferences.setAmoledTheme(preset.amoledBlack)
        themePreferences.setColorPalette(preset.colorPaletteId)
        themePreferences.setReduceBlur(preset.glassStyle == GlassStyle.TRANSPARENT)

        update { prefs ->
            prefs[SettingsPreferenceKeys.LiquidGlassGlobalEnabledKey] = true
            prefs[SettingsPreferenceKeys.LiquidGlassStyleKey] = preset.glassStyle.name
            prefs[SettingsPreferenceKeys.LiquidGlassVibrancyKey] = preset.glassVibrancy
            prefs[SettingsPreferenceKeys.LiquidGlassBlurRadiusKey] = preset.glassBlurRadius
            prefs[SettingsPreferenceKeys.LiquidGlassLensHeightKey] = preset.glassLensHeight
            prefs[SettingsPreferenceKeys.LiquidGlassLensAmountKey] = preset.glassLensAmount
            prefs[SettingsPreferenceKeys.LiquidGlassSurfaceOpacityKey] = preset.glassSurfaceOpacity
            prefs[SettingsPreferenceKeys.LiquidGlassSurfaceTintArgbKey] = preset.surfaceTintArgb
            prefs[SettingsPreferenceKeys.LiquidGlassPuckArgbKey] = preset.puckColorArgb
            prefs[SettingsPreferenceKeys.LiquidGlassHighlightArgbKey] = preset.highlightColorArgb
        }
    }

    // --- Mornye (Beta) App Customisation ---
    fun setMornyeStyleEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.MornyeStyleEnabledKey] = enabled
    }

    fun setMornyeAccent(accent: MornyeAccent) = update {
        it[SettingsPreferenceKeys.MornyeAccentKey] = accent.name
        it[SettingsPreferenceKeys.MornyeUseCustomAccentKey] = true
    }

    fun setMornyeUseCustomAccent(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.MornyeUseCustomAccentKey] = enabled
    }

    fun setMornyeGlassClarity(clarity: Float) = update {
        it[SettingsPreferenceKeys.MornyeGlassClarityKey] = clarity.coerceIn(0f, 1f)
    }

    fun setMornyeGlassOutlines(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.MornyeGlassOutlinesKey] = enabled
    }

    fun setMornyeFullLiquidGlass(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.MornyeFullLiquidGlassKey] = enabled
    }

    fun setAnimationSpeed(speed: Float) = update {
        it[SettingsPreferenceKeys.AnimationSpeedKey] = speed.coerceIn(0.5f, 2.0f)
    }

    fun setAppIconVariant(variantId: String) = update {
        it[SettingsPreferenceKeys.AppIconVariantKey] = variantId
    }

    fun setMatchIconToAccent(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.MatchIconToAccentKey] = enabled
    }

    // --- Appearance & Personalisation ---
    fun setAppAppearance(appearance: AppAppearance) = update {
        it[SettingsPreferenceKeys.AppAppearanceKey] = appearance.name
    }

    fun setAppFontFamily(family: AppFontFamily) = update {
        it[SettingsPreferenceKeys.AppFontFamilyKey] = family.name
    }

    fun setDisplayDensity(density: DisplayDensity) = update {
        it[SettingsPreferenceKeys.DisplayDensityKey] = density.name
    }

    fun setDefaultStartTab(tab: DefaultStartTab) = update {
        it[SettingsPreferenceKeys.DefaultStartTabKey] = tab.name
    }

    fun setLyricsAlignment(alignment: LyricsAlignment) = update {
        it[SettingsPreferenceKeys.LyricsAlignmentKey] = alignment.name
    }

    // --- Player & Audio ---
    fun setHidePlayerVolumeBar(hide: Boolean) = update {
        it[SettingsPreferenceKeys.HidePlayerVolumeBarKey] = hide
    }

    fun setCompactMiniPlayer(compact: Boolean) = update {
        it[SettingsPreferenceKeys.CompactMiniPlayerKey] = compact
    }

    fun setKeepScreenOnPlayer(keepOn: Boolean) = update {
        it[SettingsPreferenceKeys.KeepScreenOnPlayerKey] = keepOn
    }

    fun setHolidaySnowEnabled(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.HolidaySnowEnabledKey] = enabled
    }

    fun setAutoFullscreenLyrics(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.AutoFullscreenLyricsKey] = enabled
    }

    fun setLyricsTextScale(scale: Float) = update {
        it[SettingsPreferenceKeys.LyricsTextScaleKey] = scale.coerceIn(0.75f, 1.50f)
    }

    fun setLyricsBlur(blur: Float) = update {
        it[SettingsPreferenceKeys.LyricsBlurKey] = blur.coerceIn(0f, 1.5f)
    }

    fun setLyricsKeepScreenOn(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsKeepScreenOnKey] = enabled
    }

    fun setLyricsOffsetMs(offsetMs: Int) = update {
        it[SettingsPreferenceKeys.LyricsOffsetMsKey] = offsetMs.coerceIn(-5000, 5000)
    }

    fun setPlayerShowLyricLine(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.PlayerShowLyricLineKey] = enabled
    }

    fun setLyricsShowRomanization(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsShowRomanizationKey] = enabled
    }

    fun setLyricsPreferSynced(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsPreferSyncedKey] = enabled
    }

    fun setLyricsAutoFetchOnline(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsAutoFetchOnlineKey] = enabled
    }

    fun setLyricsEnableZarzLrc(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsEnableZarzLrcKey] = enabled
    }

    fun setLyricsEnableLrcLib(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsEnableLrcLibKey] = enabled
    }

    fun setLyricsEnableLyricsPlus(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.LyricsEnableLyricsPlusKey] = enabled
    }

    fun setSkipSilence(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.SkipSilenceKey] = enabled
    }

    fun setDefaultPlaybackSpeed(speed: Float) = update {
        it[SettingsPreferenceKeys.DefaultPlaybackSpeedKey] = speed.coerceIn(0.5f, 2.0f)
    }

    fun setSeekIntervalSeconds(seconds: Int) = update {
        it[SettingsPreferenceKeys.SeekIntervalSecondsKey] = seconds.coerceIn(5, 60)
    }

    fun setConfirmLoudVolume(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.ConfirmLoudVolumeKey] = enabled
    }

    fun setLoudVolumeThreshold(percent: Int) = update {
        it[SettingsPreferenceKeys.LoudVolumeThresholdKey] = percent.coerceIn(50, 95)
    }

    fun setFinePlayerVolume(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.FinePlayerVolumeKey] = enabled
    }

    // --- Playback & Queue ---
    fun setRememberShuffleRepeat(remember: Boolean) = update {
        it[SettingsPreferenceKeys.RememberShuffleRepeatKey] = remember
    }

    fun saveShuffleState(enabled: Boolean) = update {
        it[SettingsPreferenceKeys.SavedShuffleEnabledKey] = enabled
    }

    fun saveRepeatMode(modeOrdinal: Int) = update {
        it[SettingsPreferenceKeys.SavedRepeatModeKey] = modeOrdinal.coerceIn(0, 2)
    }

    fun setPreventDuplicateQueue(prevent: Boolean) = update {
        it[SettingsPreferenceKeys.PreventDuplicateQueueKey] = prevent
    }

    fun setAutoSkipFailedTracks(autoSkip: Boolean) = update {
        it[SettingsPreferenceKeys.AutoSkipFailedTracksKey] = autoSkip
    }

    fun setStopMusicOnTaskClear(stopOnClear: Boolean) = update {
        it[SettingsPreferenceKeys.StopMusicOnTaskClearKey] = stopOnClear
    }

    // --- Local Music Library ---
    fun addExcludedFolderUri(uriString: String) = update { prefs ->
        val current = prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] ?: emptySet()
        prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] = current + uriString
    }

    fun removeExcludedFolderUri(uriString: String) = update { prefs ->
        val current = prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] ?: emptySet()
        prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] = current - uriString
    }

    fun clearExcludedFolderUris() = update { prefs ->
        prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] = emptySet()
    }

    fun recordLibraryScanTimestamp(timestampMs: Long = System.currentTimeMillis()) = update {
        it[SettingsPreferenceKeys.LastLibraryScanMsKey] = timestampMs
    }

    // --- Privacy & Data ---
    fun setHistoryRetention(retention: HistoryRetention) = update {
        it[SettingsPreferenceKeys.HistoryRetentionKey] = retention.name
    }

    companion object {
        @Volatile
        private var INSTANCE: GeetSettingsRepository? = null

        fun getInstance(context: Context): GeetSettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GeetSettingsRepository(
                    context.applicationContext.geetSettingsDataStore
                ).also { INSTANCE = it }
            }
        }

        internal fun mapPreferencesToState(prefs: Preferences): GeetSettingsState {
            val defaults = GeetSettingsState()
            return GeetSettingsState(
                glassGlobalEnabled = prefs[SettingsPreferenceKeys.LiquidGlassGlobalEnabledKey] ?: defaults.glassGlobalEnabled,
                glassStyle = parseEnum(prefs[SettingsPreferenceKeys.LiquidGlassStyleKey], defaults.glassStyle),
                glassVibrancy = prefs[SettingsPreferenceKeys.LiquidGlassVibrancyKey] ?: defaults.glassVibrancy,
                glassBlurRadius = prefs[SettingsPreferenceKeys.LiquidGlassBlurRadiusKey] ?: defaults.glassBlurRadius,
                glassLensHeight = prefs[SettingsPreferenceKeys.LiquidGlassLensHeightKey] ?: defaults.glassLensHeight,
                glassLensAmount = prefs[SettingsPreferenceKeys.LiquidGlassLensAmountKey] ?: defaults.glassLensAmount,
                glassChromaticAberration = prefs[SettingsPreferenceKeys.LiquidGlassChromaticAberrationKey] ?: defaults.glassChromaticAberration,
                glassDepthEffect = prefs[SettingsPreferenceKeys.LiquidGlassDepthEffectKey] ?: defaults.glassDepthEffect,
                glassSurfaceOpacity = prefs[SettingsPreferenceKeys.LiquidGlassSurfaceOpacityKey] ?: defaults.glassSurfaceOpacity,
                glassSurfaceTintArgb = prefs[SettingsPreferenceKeys.LiquidGlassSurfaceTintArgbKey] ?: defaults.glassSurfaceTintArgb,
                glassHighlightArgb = prefs[SettingsPreferenceKeys.LiquidGlassHighlightArgbKey] ?: defaults.glassHighlightArgb,
                glassHighlightOpacity = prefs[SettingsPreferenceKeys.LiquidGlassHighlightOpacityKey] ?: defaults.glassHighlightOpacity,
                glassPuckArgb = prefs[SettingsPreferenceKeys.LiquidGlassPuckArgbKey] ?: defaults.glassPuckArgb,
                glassPuckOpacity = prefs[SettingsPreferenceKeys.LiquidGlassPuckOpacityKey] ?: defaults.glassPuckOpacity,
                glassTextArgb = prefs[SettingsPreferenceKeys.LiquidGlassTextArgbKey] ?: defaults.glassTextArgb,
                glassAdaptiveContrast = prefs[SettingsPreferenceKeys.LiquidGlassAdaptiveContrastKey] ?: defaults.glassAdaptiveContrast,
                glassNavBarEnabled = prefs[SettingsPreferenceKeys.LiquidGlassNavBarEnabledKey] ?: defaults.glassNavBarEnabled,
                glassMiniPlayerEnabled = prefs[SettingsPreferenceKeys.LiquidGlassMiniPlayerEnabledKey] ?: defaults.glassMiniPlayerEnabled,
                glassPlayerEnabled = prefs[SettingsPreferenceKeys.LiquidGlassPlayerEnabledKey] ?: defaults.glassPlayerEnabled,

                mornyeStyleEnabled = prefs[SettingsPreferenceKeys.MornyeStyleEnabledKey] ?: defaults.mornyeStyleEnabled,
                mornyeAccent = parseEnum(prefs[SettingsPreferenceKeys.MornyeAccentKey], defaults.mornyeAccent),
                mornyeGlassClarity = (prefs[SettingsPreferenceKeys.MornyeGlassClarityKey] ?: defaults.mornyeGlassClarity).coerceIn(0f, 1f),
                mornyeGlassOutlines = prefs[SettingsPreferenceKeys.MornyeGlassOutlinesKey] ?: defaults.mornyeGlassOutlines,
                mornyeFullLiquidGlass = prefs[SettingsPreferenceKeys.MornyeFullLiquidGlassKey] ?: defaults.mornyeFullLiquidGlass,
                mornyeUseCustomAccent = prefs[SettingsPreferenceKeys.MornyeUseCustomAccentKey] ?: defaults.mornyeUseCustomAccent,
                animationSpeed = (prefs[SettingsPreferenceKeys.AnimationSpeedKey] ?: defaults.animationSpeed).coerceIn(0.5f, 2.0f),
                appIconVariant = prefs[SettingsPreferenceKeys.AppIconVariantKey] ?: defaults.appIconVariant,
                matchIconToAccent = prefs[SettingsPreferenceKeys.MatchIconToAccentKey] ?: defaults.matchIconToAccent,

                appAppearance = parseAppAppearance(prefs[SettingsPreferenceKeys.AppAppearanceKey], defaults.appAppearance),
                appFontFamily = parseEnum(prefs[SettingsPreferenceKeys.AppFontFamilyKey], defaults.appFontFamily),
                displayDensity = parseEnum(prefs[SettingsPreferenceKeys.DisplayDensityKey], defaults.displayDensity),
                defaultStartTab = parseEnum(prefs[SettingsPreferenceKeys.DefaultStartTabKey], defaults.defaultStartTab),
                lyricsAlignment = parseEnum(prefs[SettingsPreferenceKeys.LyricsAlignmentKey], defaults.lyricsAlignment),
                holidaySnowEnabled = prefs[SettingsPreferenceKeys.HolidaySnowEnabledKey] ?: defaults.holidaySnowEnabled,
                autoFullscreenLyrics = prefs[SettingsPreferenceKeys.AutoFullscreenLyricsKey] ?: defaults.autoFullscreenLyrics,
                lyricsTextScale = (prefs[SettingsPreferenceKeys.LyricsTextScaleKey] ?: defaults.lyricsTextScale).coerceIn(0.75f, 1.50f),
                lyricsBlur = (prefs[SettingsPreferenceKeys.LyricsBlurKey] ?: defaults.lyricsBlur).coerceIn(0f, 1.5f),
                lyricsKeepScreenOn = prefs[SettingsPreferenceKeys.LyricsKeepScreenOnKey] ?: defaults.lyricsKeepScreenOn,
                lyricsOffsetMs = (prefs[SettingsPreferenceKeys.LyricsOffsetMsKey] ?: defaults.lyricsOffsetMs).coerceIn(-5000, 5000),
                playerShowLyricLine = prefs[SettingsPreferenceKeys.PlayerShowLyricLineKey] ?: defaults.playerShowLyricLine,
                lyricsShowRomanization = prefs[SettingsPreferenceKeys.LyricsShowRomanizationKey] ?: defaults.lyricsShowRomanization,
                lyricsPreferSynced = prefs[SettingsPreferenceKeys.LyricsPreferSyncedKey] ?: defaults.lyricsPreferSynced,
                lyricsAutoFetchOnline = prefs[SettingsPreferenceKeys.LyricsAutoFetchOnlineKey] ?: defaults.lyricsAutoFetchOnline,
                lyricsEnableZarzLrc = prefs[SettingsPreferenceKeys.LyricsEnableZarzLrcKey] ?: defaults.lyricsEnableZarzLrc,
                lyricsEnableLrcLib = prefs[SettingsPreferenceKeys.LyricsEnableLrcLibKey] ?: defaults.lyricsEnableLrcLib,
                lyricsEnableLyricsPlus = prefs[SettingsPreferenceKeys.LyricsEnableLyricsPlusKey] ?: defaults.lyricsEnableLyricsPlus,

                hidePlayerVolumeBar = prefs[SettingsPreferenceKeys.HidePlayerVolumeBarKey] ?: defaults.hidePlayerVolumeBar,
                compactMiniPlayer = prefs[SettingsPreferenceKeys.CompactMiniPlayerKey] ?: defaults.compactMiniPlayer,
                keepScreenOnPlayer = prefs[SettingsPreferenceKeys.KeepScreenOnPlayerKey] ?: defaults.keepScreenOnPlayer,
                skipSilence = prefs[SettingsPreferenceKeys.SkipSilenceKey] ?: defaults.skipSilence,
                defaultPlaybackSpeed = prefs[SettingsPreferenceKeys.DefaultPlaybackSpeedKey] ?: defaults.defaultPlaybackSpeed,
                seekIntervalSeconds = prefs[SettingsPreferenceKeys.SeekIntervalSecondsKey] ?: defaults.seekIntervalSeconds,
                confirmLoudVolume = prefs[SettingsPreferenceKeys.ConfirmLoudVolumeKey] ?: defaults.confirmLoudVolume,
                loudVolumeThreshold = (prefs[SettingsPreferenceKeys.LoudVolumeThresholdKey] ?: defaults.loudVolumeThreshold).coerceIn(50, 95),
                finePlayerVolume = prefs[SettingsPreferenceKeys.FinePlayerVolumeKey] ?: defaults.finePlayerVolume,

                rememberShuffleRepeat = prefs[SettingsPreferenceKeys.RememberShuffleRepeatKey] ?: defaults.rememberShuffleRepeat,
                savedShuffleEnabled = prefs[SettingsPreferenceKeys.SavedShuffleEnabledKey] ?: defaults.savedShuffleEnabled,
                savedRepeatMode = prefs[SettingsPreferenceKeys.SavedRepeatModeKey] ?: defaults.savedRepeatMode,
                preventDuplicateQueue = prefs[SettingsPreferenceKeys.PreventDuplicateQueueKey] ?: defaults.preventDuplicateQueue,
                autoSkipFailedTracks = prefs[SettingsPreferenceKeys.AutoSkipFailedTracksKey] ?: defaults.autoSkipFailedTracks,
                stopMusicOnTaskClear = prefs[SettingsPreferenceKeys.StopMusicOnTaskClearKey] ?: defaults.stopMusicOnTaskClear,

                excludedFolderUris = prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] ?: defaults.excludedFolderUris,
                lastLibraryScanMs = prefs[SettingsPreferenceKeys.LastLibraryScanMsKey] ?: defaults.lastLibraryScanMs,

                historyRetention = parseEnum(prefs[SettingsPreferenceKeys.HistoryRetentionKey], defaults.historyRetention),
            )
        }

        internal fun parseAppAppearance(raw: String?, fallback: AppAppearance): AppAppearance {
            return when (raw?.trim()?.uppercase()) {
                "REGULAR", "LIQUID_GLASS", "LIQUID GLASS", "MORNYE", "CUPERTINO" -> AppAppearance.REGULAR
                "MATERIAL" -> AppAppearance.MATERIAL
                else -> fallback
            }
        }

        private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
            if (raw.isNullOrBlank()) return fallback
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
        }
    }
}
