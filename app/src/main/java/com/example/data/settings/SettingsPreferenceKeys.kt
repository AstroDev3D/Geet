package com.example.data.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/**
 * Centralized DataStore preference keys for GEET's BeatWave-based Settings architecture.
 *
 * All legacy SharedPreferences keys in [com.example.ui.theme.ThemePreferences],
 * [com.example.data.PlaybackPreferences], and `"cache_prefs"` remain untouched so
 * existing user data is preserved across upgrades.
 */
object SettingsPreferenceKeys {
    // Liquid Glass (adapted from BeatWave's PreferenceKeys)
    val LiquidGlassGlobalEnabledKey = booleanPreferencesKey("liquid_glass_global_enabled")
    val LiquidGlassStyleKey = stringPreferencesKey("liquid_glass_style")
    val LiquidGlassVibrancyKey = floatPreferencesKey("liquid_glass_vibrancy")
    val LiquidGlassBlurRadiusKey = floatPreferencesKey("liquid_glass_blur_radius")
    val LiquidGlassLensHeightKey = floatPreferencesKey("liquid_glass_lens_height")
    val LiquidGlassLensAmountKey = floatPreferencesKey("liquid_glass_lens_amount")
    val LiquidGlassChromaticAberrationKey = booleanPreferencesKey("liquid_glass_chromatic_aberration")
    val LiquidGlassDepthEffectKey = booleanPreferencesKey("liquid_glass_depth_effect")
    val LiquidGlassSurfaceOpacityKey = floatPreferencesKey("liquid_glass_surface_opacity")
    val LiquidGlassSurfaceTintArgbKey = longPreferencesKey("liquid_glass_surface_tint_argb")
    val LiquidGlassHighlightArgbKey = longPreferencesKey("liquid_glass_highlight_argb")
    val LiquidGlassHighlightOpacityKey = floatPreferencesKey("liquid_glass_highlight_opacity")
    val LiquidGlassPuckArgbKey = longPreferencesKey("liquid_glass_puck_argb")
    val LiquidGlassPuckOpacityKey = floatPreferencesKey("liquid_glass_puck_opacity")
    val LiquidGlassTextArgbKey = longPreferencesKey("liquid_glass_text_argb")
    val LiquidGlassAdaptiveContrastKey = booleanPreferencesKey("liquid_glass_adaptive_contrast")
    val LiquidGlassNavBarEnabledKey = booleanPreferencesKey("liquid_glass_navbar_enabled")
    val LiquidGlassMiniPlayerEnabledKey = booleanPreferencesKey("liquid_glass_mini_player_enabled")
    val LiquidGlassPlayerEnabledKey = booleanPreferencesKey("liquid_glass_player_enabled")

    // Mornye (Beta) App Customisation
    val MornyeStyleEnabledKey = booleanPreferencesKey("mornye_style_enabled")
    val MornyeAccentKey = stringPreferencesKey("mornye_accent")
    val MornyeGlassClarityKey = floatPreferencesKey("mornye_glass_clarity")
    val MornyeGlassOutlinesKey = booleanPreferencesKey("mornye_glass_outlines")
    val MornyeFullLiquidGlassKey = booleanPreferencesKey("mornye_full_liquid_glass")
    val MornyeUseCustomAccentKey = booleanPreferencesKey("mornye_use_custom_accent")
    val AnimationSpeedKey = floatPreferencesKey("animation_speed")
    val AppIconVariantKey = stringPreferencesKey("app_icon_variant")
    val MatchIconToAccentKey = booleanPreferencesKey("match_icon_to_accent")

    // Appearance & Personalisation
    val AppAppearanceKey = stringPreferencesKey("app_appearance")
    val AppFontFamilyKey = stringPreferencesKey("app_font_family")
    val DisplayDensityKey = stringPreferencesKey("display_density")
    val DefaultStartTabKey = stringPreferencesKey("default_start_tab")
    val LyricsAlignmentKey = stringPreferencesKey("lyrics_alignment")
    val HolidaySnowEnabledKey = booleanPreferencesKey("holiday_snow_enabled")
    val AutoFullscreenLyricsKey = booleanPreferencesKey("auto_fullscreen_lyrics")
    val LyricsTextScaleKey = floatPreferencesKey("lyrics_text_scale")
    val LyricsBlurKey = floatPreferencesKey("lyrics_blur")
    val LyricsKeepScreenOnKey = booleanPreferencesKey("lyrics_keep_screen_on")
    val LyricsOffsetMsKey = intPreferencesKey("lyrics_offset_ms")
    val PlayerShowLyricLineKey = booleanPreferencesKey("player_show_lyric_line")
    val LyricsShowRomanizationKey = booleanPreferencesKey("lyrics_show_romanization")
    val LyricsPreferSyncedKey = booleanPreferencesKey("lyrics_prefer_synced")
    val LyricsAutoFetchOnlineKey = booleanPreferencesKey("lyrics_auto_fetch_online")
    val LyricsEnableZarzLrcKey = booleanPreferencesKey("lyrics_enable_zarz_lrc")
    val LyricsEnableLrcLibKey = booleanPreferencesKey("lyrics_enable_lrclib")
    val LyricsEnableLyricsPlusKey = booleanPreferencesKey("lyrics_enable_lyrics_plus")

    // Player & Audio
    val HidePlayerVolumeBarKey = booleanPreferencesKey("hide_player_volume_bar")
    val CompactMiniPlayerKey = booleanPreferencesKey("compact_mini_player")
    val KeepScreenOnPlayerKey = booleanPreferencesKey("keep_screen_on_player")
    val SkipSilenceKey = booleanPreferencesKey("skip_silence")
    val DefaultPlaybackSpeedKey = floatPreferencesKey("default_playback_speed")
    val SeekIntervalSecondsKey = intPreferencesKey("seek_interval_seconds")
    val ConfirmLoudVolumeKey = booleanPreferencesKey("confirm_loud_volume")
    val LoudVolumeThresholdKey = intPreferencesKey("loud_volume_threshold")
    val FinePlayerVolumeKey = booleanPreferencesKey("fine_player_volume")

    // Playback & Queue
    val RememberShuffleRepeatKey = booleanPreferencesKey("remember_shuffle_repeat")
    val SavedShuffleEnabledKey = booleanPreferencesKey("saved_shuffle_enabled")
    val SavedRepeatModeKey = intPreferencesKey("saved_repeat_mode")
    val PreventDuplicateQueueKey = booleanPreferencesKey("prevent_duplicate_queue")
    val AutoSkipFailedTracksKey = booleanPreferencesKey("auto_skip_failed_tracks")
    val StopMusicOnTaskClearKey = booleanPreferencesKey("stop_music_on_task_clear")

    // Local Music Library
    val ExcludedFolderUrisKey = stringSetPreferencesKey("excluded_folder_uris")
    val LastLibraryScanMsKey = longPreferencesKey("last_library_scan_ms")

    // Privacy & Data
    val HistoryRetentionKey = stringPreferencesKey("history_retention")
}
