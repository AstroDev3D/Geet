package com.example.data.settings

import android.content.Context
import android.net.Uri
import com.example.data.AppDatabase
import com.example.data.PlaybackPreferences
import com.example.data.TrackRepository
import com.example.ui.components.GlassStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Pure data snapshot serialized to/from JSON for GEET's offline Backup & Restore feature.
 * Contains ONLY settings, Liquid Glass customization, playlists + track URI references,
 * and favorite/pinned metadata — NEVER copies raw audio files.
 */
data class BackupEqualizerDto(
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Off",
    val eqBandCount: Int = 5,
    val eqBands: List<Float> = emptyList(),
    val eqParametricMode: Boolean = false,
    val eqParametricFilters: List<String> = emptyList(),
    val eqPreampDb: Float = 0f,
    val globalGainDb: Float = 0f,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val soundCheckEnabled: Boolean = false,
    val customPresets: Map<String, List<Float>> = emptyMap(),
)

data class GeetBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val appVersionName: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val amoledTheme: Boolean = false,
    val colorPalette: String = ThemePreferences.DEFAULT_COLOR_PALETTE,
    val reduceAnimations: Boolean = false,
    val reduceBlur: Boolean = false,
    val playerArtworkColors: Boolean = true,
    val crossfadeEnabled: Boolean = false,
    val crossfadeDurationMs: Int = 5000,
    val autoLoadQueue: Boolean = true,
    val saveMusicHistory: Boolean = true,
    val equalizer: BackupEqualizerDto = BackupEqualizerDto(),
    val settings: GeetSettingsState = GeetSettingsState(),
    val playlists: List<BackupPlaylistEntry> = emptyList(),
    val favoriteTrackUris: List<String> = emptyList(),
    val pinnedTrackUris: List<String> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class BackupPlaylistEntry(
    val name: String,
    val artworkUri: String? = null,
    val trackSourceUris: List<String> = emptyList(),
)

data class BackupRestoreSummary(
    val playlistsRestored: Int,
    val favoritesRestored: Int,
    val pinnedRestored: Int,
    val settingsRestored: Boolean,
)

private data class BackupThemeDto(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val amoledTheme: Boolean = false,
    val colorPalette: String = ThemePreferences.DEFAULT_COLOR_PALETTE,
    val reduceAnimations: Boolean = false,
    val reduceBlur: Boolean = false,
    val playerArtworkColors: Boolean = true,
)

private data class BackupPlaybackLegacyDto(
    val crossfadeEnabled: Boolean = false,
    val crossfadeDurationMs: Int = 5000,
    val autoLoadQueue: Boolean = true,
    val saveMusicHistory: Boolean = true,
)

private data class BackupSettingsDto(
    val glassGlobalEnabled: Boolean = true,
    val glassStyle: String = GlassStyle.LIQUID.name,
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
    val appAppearance: String = AppAppearance.REGULAR.name,
    val appFontFamily: String = AppFontFamily.SYSTEM.name,
    val displayDensity: String = DisplayDensity.COMFORTABLE.name,
    val defaultStartTab: String = DefaultStartTab.HOME.name,
    val lyricsAlignment: String = LyricsAlignment.CENTER.name,
    val animationSpeed: Float = 1.0f,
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
    val hidePlayerVolumeBar: Boolean = false,
    val compactMiniPlayer: Boolean = false,
    val keepScreenOnPlayer: Boolean = false,
    val skipSilence: Boolean = false,
    val defaultPlaybackSpeed: Float = 1.0f,
    val seekIntervalSeconds: Int = 10,
    val confirmLoudVolume: Boolean = false,
    val loudVolumeThreshold: Int = 80,
    val finePlayerVolume: Boolean = false,
    val rememberShuffleRepeat: Boolean = true,
    val preventDuplicateQueue: Boolean = true,
    val autoSkipFailedTracks: Boolean = true,
    val stopMusicOnTaskClear: Boolean = false,
    val excludedFolderUris: List<String> = emptyList(),
    val historyRetention: String = HistoryRetention.FOREVER.name,
    val mornyeStyleEnabled: Boolean = true,
    val mornyeAccent: String = MornyeAccent.BLUE.name,
    val mornyeGlassClarity: Float = 0.75f,
    val mornyeGlassOutlines: Boolean = true,
    val mornyeFullLiquidGlass: Boolean = false,
    val mornyeUseCustomAccent: Boolean = true,
    val appIconVariant: String = "brand",
    val matchIconToAccent: Boolean = false,
    val savedShuffleEnabled: Boolean = false,
    val savedRepeatMode: Int = 0,
)

private data class BackupDocumentDto(
    val app: String? = null,
    val schemaVersion: Int = -1,
    val exportedAtMs: Long = 0L,
    val appVersionName: String = "",
    val theme: BackupThemeDto? = null,
    val playbackLegacy: BackupPlaybackLegacyDto? = null,
    val equalizer: BackupEqualizerDto? = null,
    val settings: BackupSettingsDto? = null,
    val playlists: List<BackupPlaylistEntry>? = null,
    val favoriteTrackUris: List<String>? = null,
    val pinnedTrackUris: List<String>? = null,
)

/**
 * Schema-versioned Moshi JSON serializer/validator & SAF Backup/Restore manager for GEET.
 */
object BackupRestoreManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val documentAdapter = moshi.adapter(BackupDocumentDto::class.java).indent("  ")

    fun serialize(payload: GeetBackupPayload): String {
        val s = payload.settings
        val dto = BackupDocumentDto(
            app = "GEET",
            schemaVersion = payload.schemaVersion,
            exportedAtMs = payload.exportedAtMs,
            appVersionName = payload.appVersionName,
            theme = BackupThemeDto(
                themeMode = payload.themeMode,
                amoledTheme = payload.amoledTheme,
                colorPalette = payload.colorPalette,
                reduceAnimations = payload.reduceAnimations,
                reduceBlur = payload.reduceBlur,
                playerArtworkColors = payload.playerArtworkColors,
            ),
            playbackLegacy = BackupPlaybackLegacyDto(
                crossfadeEnabled = payload.crossfadeEnabled,
                crossfadeDurationMs = payload.crossfadeDurationMs,
                autoLoadQueue = payload.autoLoadQueue,
                saveMusicHistory = payload.saveMusicHistory,
            ),
            equalizer = payload.equalizer,
            settings = BackupSettingsDto(
                glassGlobalEnabled = s.glassGlobalEnabled,
                glassStyle = s.glassStyle.name,
                glassVibrancy = s.glassVibrancy,
                glassBlurRadius = s.glassBlurRadius,
                glassLensHeight = s.glassLensHeight,
                glassLensAmount = s.glassLensAmount,
                glassChromaticAberration = s.glassChromaticAberration,
                glassDepthEffect = s.glassDepthEffect,
                glassSurfaceOpacity = s.glassSurfaceOpacity,
                glassSurfaceTintArgb = s.glassSurfaceTintArgb,
                glassHighlightArgb = s.glassHighlightArgb,
                glassHighlightOpacity = s.glassHighlightOpacity,
                glassPuckArgb = s.glassPuckArgb,
                glassPuckOpacity = s.glassPuckOpacity,
                glassTextArgb = s.glassTextArgb,
                glassAdaptiveContrast = s.glassAdaptiveContrast,
                glassNavBarEnabled = s.glassNavBarEnabled,
                glassMiniPlayerEnabled = s.glassMiniPlayerEnabled,
                glassPlayerEnabled = s.glassPlayerEnabled,
                appAppearance = s.appAppearance.name,
                appFontFamily = s.appFontFamily.name,
                displayDensity = s.displayDensity.name,
                defaultStartTab = s.defaultStartTab.name,
                lyricsAlignment = s.lyricsAlignment.name,
                animationSpeed = s.animationSpeed,
                holidaySnowEnabled = s.holidaySnowEnabled,
                autoFullscreenLyrics = s.autoFullscreenLyrics,
                lyricsTextScale = s.lyricsTextScale,
                lyricsBlur = s.lyricsBlur,
                lyricsKeepScreenOn = s.lyricsKeepScreenOn,
                lyricsOffsetMs = s.lyricsOffsetMs,
                playerShowLyricLine = s.playerShowLyricLine,
                lyricsShowRomanization = s.lyricsShowRomanization,
                lyricsPreferSynced = s.lyricsPreferSynced,
                lyricsAutoFetchOnline = s.lyricsAutoFetchOnline,
                lyricsEnableZarzLrc = s.lyricsEnableZarzLrc,
                lyricsEnableLrcLib = s.lyricsEnableLrcLib,
                lyricsEnableLyricsPlus = s.lyricsEnableLyricsPlus,
                hidePlayerVolumeBar = s.hidePlayerVolumeBar,
                compactMiniPlayer = s.compactMiniPlayer,
                keepScreenOnPlayer = s.keepScreenOnPlayer,
                skipSilence = s.skipSilence,
                defaultPlaybackSpeed = s.defaultPlaybackSpeed,
                seekIntervalSeconds = s.seekIntervalSeconds,
                confirmLoudVolume = s.confirmLoudVolume,
                loudVolumeThreshold = s.loudVolumeThreshold,
                finePlayerVolume = s.finePlayerVolume,
                rememberShuffleRepeat = s.rememberShuffleRepeat,
                preventDuplicateQueue = s.preventDuplicateQueue,
                autoSkipFailedTracks = s.autoSkipFailedTracks,
                stopMusicOnTaskClear = s.stopMusicOnTaskClear,
                excludedFolderUris = s.excludedFolderUris.toList(),
                historyRetention = s.historyRetention.name,
                mornyeStyleEnabled = s.mornyeStyleEnabled,
                mornyeAccent = s.mornyeAccent.name,
                mornyeGlassClarity = s.mornyeGlassClarity,
                mornyeGlassOutlines = s.mornyeGlassOutlines,
                mornyeFullLiquidGlass = s.mornyeFullLiquidGlass,
                mornyeUseCustomAccent = s.mornyeUseCustomAccent,
                appIconVariant = s.appIconVariant,
                matchIconToAccent = s.matchIconToAccent,
                savedShuffleEnabled = s.savedShuffleEnabled,
                savedRepeatMode = s.savedRepeatMode,
            ),
            playlists = payload.playlists,
            favoriteTrackUris = payload.favoriteTrackUris,
            pinnedTrackUris = payload.pinnedTrackUris,
        )
        return documentAdapter.toJson(dto)
    }

    private fun finiteIn(value: Float, default: Float, min: Float, max: Float): Float =
        if (value.isFinite()) value.coerceIn(min, max) else default

    fun parseAndValidate(jsonText: String): Result<GeetBackupPayload> = runCatching {
        require(jsonText.isNotBlank()) { "Backup file is empty." }
        val doc = documentAdapter.fromJson(jsonText)
            ?: error("Unable to parse JSON backup document.")
        require(doc.app == "GEET") { "File is not a valid GEET backup." }
        require(doc.schemaVersion in 1..GeetBackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version (${doc.schemaVersion})."
        }

        val theme = doc.theme
        val legacy = doc.playbackLegacy
        val sDto = doc.settings
        val defaults = GeetSettingsState()

        val parsedSettings = if (sDto != null) {
            GeetSettingsState(
                glassGlobalEnabled = sDto.glassGlobalEnabled,
                glassStyle = parseEnum(sDto.glassStyle, defaults.glassStyle),
                glassVibrancy = finiteIn(sDto.glassVibrancy, defaults.glassVibrancy, 0f, 2f),
                glassBlurRadius = finiteIn(sDto.glassBlurRadius, defaults.glassBlurRadius, 0f, 12f),
                glassLensHeight = finiteIn(sDto.glassLensHeight, defaults.glassLensHeight, 0f, 1f),
                glassLensAmount = finiteIn(sDto.glassLensAmount, defaults.glassLensAmount, 0f, 1f),
                glassChromaticAberration = sDto.glassChromaticAberration,
                glassDepthEffect = sDto.glassDepthEffect,
                glassSurfaceOpacity = finiteIn(sDto.glassSurfaceOpacity, defaults.glassSurfaceOpacity, 0.10f, 0.95f),
                glassSurfaceTintArgb = sDto.glassSurfaceTintArgb,
                glassHighlightArgb = sDto.glassHighlightArgb,
                glassHighlightOpacity = finiteIn(sDto.glassHighlightOpacity, defaults.glassHighlightOpacity, 0f, 1f),
                glassPuckArgb = sDto.glassPuckArgb,
                glassPuckOpacity = finiteIn(sDto.glassPuckOpacity, defaults.glassPuckOpacity, 0.15f, 1f),
                glassTextArgb = sDto.glassTextArgb,
                glassAdaptiveContrast = sDto.glassAdaptiveContrast,
                glassNavBarEnabled = sDto.glassNavBarEnabled,
                glassMiniPlayerEnabled = sDto.glassMiniPlayerEnabled,
                glassPlayerEnabled = sDto.glassPlayerEnabled,
                mornyeStyleEnabled = sDto.mornyeStyleEnabled,
                mornyeAccent = parseEnum(sDto.mornyeAccent, defaults.mornyeAccent),
                mornyeGlassClarity = finiteIn(sDto.mornyeGlassClarity, defaults.mornyeGlassClarity, 0f, 1f),
                mornyeGlassOutlines = sDto.mornyeGlassOutlines,
                mornyeFullLiquidGlass = sDto.mornyeFullLiquidGlass,
                mornyeUseCustomAccent = sDto.mornyeUseCustomAccent,
                appIconVariant = com.example.util.AppIcons.normalize(sDto.appIconVariant),
                matchIconToAccent = sDto.matchIconToAccent,
                appAppearance = GeetSettingsRepository.parseAppAppearance(sDto.appAppearance, defaults.appAppearance),
                appFontFamily = parseEnum(sDto.appFontFamily, defaults.appFontFamily),
                displayDensity = parseEnum(sDto.displayDensity, defaults.displayDensity),
                defaultStartTab = parseEnum(sDto.defaultStartTab, defaults.defaultStartTab),
                lyricsAlignment = parseEnum(sDto.lyricsAlignment, defaults.lyricsAlignment),
                animationSpeed = finiteIn(sDto.animationSpeed, defaults.animationSpeed, 0.5f, 2.0f),
                holidaySnowEnabled = sDto.holidaySnowEnabled,
                autoFullscreenLyrics = sDto.autoFullscreenLyrics,
                lyricsTextScale = finiteIn(sDto.lyricsTextScale, defaults.lyricsTextScale, 0.75f, 1.50f),
                lyricsBlur = finiteIn(sDto.lyricsBlur, defaults.lyricsBlur, 0f, 1.5f),
                lyricsKeepScreenOn = sDto.lyricsKeepScreenOn,
                lyricsOffsetMs = sDto.lyricsOffsetMs.coerceIn(-5000, 5000),
                playerShowLyricLine = sDto.playerShowLyricLine,
                lyricsShowRomanization = sDto.lyricsShowRomanization,
                lyricsPreferSynced = sDto.lyricsPreferSynced,
                lyricsAutoFetchOnline = sDto.lyricsAutoFetchOnline,
                lyricsEnableZarzLrc = sDto.lyricsEnableZarzLrc,
                lyricsEnableLrcLib = sDto.lyricsEnableLrcLib,
                lyricsEnableLyricsPlus = sDto.lyricsEnableLyricsPlus,
                hidePlayerVolumeBar = sDto.hidePlayerVolumeBar,
                compactMiniPlayer = sDto.compactMiniPlayer,
                keepScreenOnPlayer = sDto.keepScreenOnPlayer,
                skipSilence = sDto.skipSilence,
                defaultPlaybackSpeed = finiteIn(sDto.defaultPlaybackSpeed, defaults.defaultPlaybackSpeed, 0.5f, 2.0f),
                seekIntervalSeconds = sDto.seekIntervalSeconds.coerceIn(5, 60),
                confirmLoudVolume = sDto.confirmLoudVolume,
                loudVolumeThreshold = sDto.loudVolumeThreshold.coerceIn(50, 95),
                finePlayerVolume = sDto.finePlayerVolume,
                rememberShuffleRepeat = sDto.rememberShuffleRepeat,
                savedShuffleEnabled = sDto.savedShuffleEnabled,
                savedRepeatMode = sDto.savedRepeatMode.coerceIn(0, 2),
                preventDuplicateQueue = sDto.preventDuplicateQueue,
                autoSkipFailedTracks = sDto.autoSkipFailedTracks,
                stopMusicOnTaskClear = sDto.stopMusicOnTaskClear,
                excludedFolderUris = sDto.excludedFolderUris.filter { it.isNotBlank() }.toSet(),
                historyRetention = parseEnum(sDto.historyRetention, defaults.historyRetention),
            )
        } else {
            defaults
        }

        val eq = doc.equalizer?.let { raw ->
            BackupEqualizerDto(
                eqEnabled = raw.eqEnabled,
                eqPreset = raw.eqPreset.ifBlank { "Off" },
                eqBandCount = com.example.service.EqBandTables.normalizeCount(raw.eqBandCount),
                eqBands = raw.eqBands.map { finiteIn(it, 0f, -12f, 12f) },
                eqParametricMode = raw.eqParametricMode,
                eqParametricFilters = raw.eqParametricFilters.filter { it.isNotBlank() }.take(32),
                eqPreampDb = finiteIn(raw.eqPreampDb, 0f, -12f, 12f),
                globalGainDb = finiteIn(raw.globalGainDb, 0f, -12f, 12f),
                bassBoostStrength = raw.bassBoostStrength.coerceIn(0, 1000),
                virtualizerStrength = raw.virtualizerStrength.coerceIn(0, 1000),
                soundCheckEnabled = raw.soundCheckEnabled,
                customPresets = raw.customPresets.mapValues { (_, vals) -> vals.map { finiteIn(it, 0f, -12f, 12f) } },
            )
        } ?: BackupEqualizerDto()

        GeetBackupPayload(
            schemaVersion = doc.schemaVersion,
            exportedAtMs = doc.exportedAtMs,
            appVersionName = doc.appVersionName,
            themeMode = theme?.themeMode ?: ThemeMode.SYSTEM.name,
            amoledTheme = theme?.amoledTheme ?: false,
            colorPalette = theme?.colorPalette ?: ThemePreferences.DEFAULT_COLOR_PALETTE,
            reduceAnimations = theme?.reduceAnimations ?: false,
            reduceBlur = theme?.reduceBlur ?: false,
            playerArtworkColors = theme?.playerArtworkColors ?: true,
            crossfadeEnabled = legacy?.crossfadeEnabled ?: false,
            crossfadeDurationMs = legacy?.crossfadeDurationMs ?: 5000,
            autoLoadQueue = legacy?.autoLoadQueue ?: true,
            saveMusicHistory = legacy?.saveMusicHistory ?: true,
            equalizer = eq,
            settings = parsedSettings,
            playlists = doc.playlists.orEmpty().filter { it.name.isNotBlank() },
            favoriteTrackUris = doc.favoriteTrackUris.orEmpty().filter { it.isNotBlank() },
            pinnedTrackUris = doc.pinnedTrackUris.orEmpty().filter { it.isNotBlank() },
        )
    }

    suspend fun exportToUri(
        context: Context,
        destinationUri: Uri,
        settingsRepository: GeetSettingsRepository,
    ): Result<GeetBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val themePrefs = ThemePreferences(context)
            val playbackPrefs = PlaybackPreferences(context)
            val db = AppDatabase.getDatabase(context)
            val trackRepo = TrackRepository(db.trackDao(), db.playlistDao())

            val allTracks = trackRepo.allTracks.first()
            val allPlaylists = trackRepo.allPlaylists.first()
            val backupPlaylists = allPlaylists.map { pl ->
                val tracksInPl = trackRepo.getTracksForPlaylist(pl.id).first()
                BackupPlaylistEntry(
                    name = pl.name,
                    artworkUri = pl.customArtworkUri,
                    trackSourceUris = tracksInPl.mapNotNull { track -> track.sourceUri?.takeIf { it.isNotBlank() } },
                )
            }
            val appVersion = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
            }.getOrDefault("")

            val bandCount = com.example.service.EqBandTables.normalizeCount(playbackPrefs.eqBandCount.value)
            val eqDto = BackupEqualizerDto(
                eqEnabled = playbackPrefs.eqEnabled.value,
                eqPreset = playbackPrefs.eqPreset.value,
                eqBandCount = bandCount,
                eqBands = playbackPrefs.getEqBandGains(bandCount),
                eqParametricMode = playbackPrefs.eqParametricMode.value,
                eqParametricFilters = playbackPrefs.getParametricFilters().map {
                    "${it.type.wireName},${it.frequency},${it.gainDb},${it.q}"
                },
                eqPreampDb = playbackPrefs.eqPreampDb.value,
                globalGainDb = playbackPrefs.globalGainDb.value,
                bassBoostStrength = playbackPrefs.bassBoostStrength.value,
                virtualizerStrength = playbackPrefs.virtualizerStrength.value,
                soundCheckEnabled = playbackPrefs.soundCheckEnabled.value,
                customPresets = playbackPrefs.getCustomEqPresets(),
            )

            val payload = GeetBackupPayload(
                appVersionName = appVersion,
                themeMode = themePrefs.themeMode.value.name,
                amoledTheme = themePrefs.amoledTheme.value,
                colorPalette = themePrefs.colorPalette.value,
                reduceAnimations = themePrefs.reduceAnimations.value,
                reduceBlur = themePrefs.reduceBlur.value,
                playerArtworkColors = themePrefs.playerArtworkColors.value,
                crossfadeEnabled = playbackPrefs.crossfadeEnabled.value,
                crossfadeDurationMs = playbackPrefs.crossfadeDurationMs.value,
                autoLoadQueue = playbackPrefs.autoLoadQueue.value,
                saveMusicHistory = playbackPrefs.saveMusicHistory.value,
                equalizer = eqDto,
                settings = settingsRepository.settings.value,
                playlists = backupPlaylists,
                favoriteTrackUris = allTracks.filter { it.isFavorite }.mapNotNull { track -> track.sourceUri?.takeIf { it.isNotBlank() } },
                pinnedTrackUris = allTracks.filter { it.isPinned }.mapNotNull { track -> track.sourceUri?.takeIf { it.isNotBlank() } },
            )

            val serialized = serialize(payload)
            val stream = runCatching {
                context.contentResolver.openOutputStream(destinationUri, "wt")
            }.getOrNull() ?: context.contentResolver.openOutputStream(destinationUri)
            stream?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(serialized)
            } ?: error("Unable to open destination file for writing.")

            payload
        }
    }

    suspend fun readFromUri(context: Context, sourceUri: Uri): Result<GeetBackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val maxBytes = 10 * 1024 * 1024
                val text = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        require(total <= maxBytes) { "Backup file exceeds 10 MB limit." }
                        out.write(buf, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                } ?: error("Unable to read selected backup file.")
                parseAndValidate(text).getOrThrow()
            }
        }

    suspend fun applyPayload(
        context: Context,
        payload: GeetBackupPayload,
        settingsRepository: GeetSettingsRepository,
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val themePrefs = ThemePreferences.getInstance(context)
            val playbackPrefs = PlaybackPreferences.getInstance(context)

            themePrefs.setThemeMode(parseEnum(payload.themeMode, ThemeMode.SYSTEM))
            themePrefs.setAmoledTheme(payload.amoledTheme)
            themePrefs.setColorPalette(payload.colorPalette.ifBlank { ThemePreferences.DEFAULT_COLOR_PALETTE })
            themePrefs.setReduceAnimations(payload.reduceAnimations)
            themePrefs.setReduceBlur(payload.reduceBlur)
            themePrefs.setPlayerArtworkColors(payload.playerArtworkColors)

            playbackPrefs.setCrossfadeEnabled(payload.crossfadeEnabled)
            playbackPrefs.setCrossfadeDuration(payload.crossfadeDurationMs)
            playbackPrefs.setAutoLoadQueue(payload.autoLoadQueue)
            playbackPrefs.setSaveMusicHistory(payload.saveMusicHistory)

            val eq = payload.equalizer
            val eqCount = com.example.service.EqBandTables.normalizeCount(eq.eqBandCount)
            playbackPrefs.setEqEnabled(eq.eqEnabled)
            playbackPrefs.setEqPreset(eq.eqPreset)
            playbackPrefs.setEqBandCount(eqCount)
            if (eq.eqBands.isNotEmpty()) {
                playbackPrefs.setEqBandGains(eqCount, eq.eqBands)
            }
            playbackPrefs.setEqParametricMode(eq.eqParametricMode)
            if (eq.eqParametricFilters.isNotEmpty()) {
                val parsedFilters = eq.eqParametricFilters.mapNotNull { entry ->
                    val parts = entry.split(",")
                    if (parts.size != 4) return@mapNotNull null
                    val f = parts[1].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
                    val g = parts[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
                    val q = parts[3].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
                    com.example.service.ParametricFilter(
                        type = com.example.service.EqFilterType.fromWire(parts[0]),
                        frequency = f,
                        gainDb = g,
                        q = q,
                    ).clamped()
                }
                if (parsedFilters.isNotEmpty()) {
                    playbackPrefs.saveParametricFilters(parsedFilters)
                }
            }
            playbackPrefs.setEqPreampDb(eq.eqPreampDb)
            playbackPrefs.setGlobalGainDb(eq.globalGainDb)
            playbackPrefs.setBassBoostStrength(eq.bassBoostStrength)
            playbackPrefs.setVirtualizerStrength(eq.virtualizerStrength)
            playbackPrefs.setSoundCheckEnabled(eq.soundCheckEnabled)
            if (eq.customPresets.isNotEmpty()) {
                playbackPrefs.saveCustomEqPresets(eq.customPresets)
            }
            com.example.service.GeetDspController.getInstance(context).apply {
                prefs.reloadFromDisk()
                reloadFromPreferences()
            }

            val s = payload.settings
            settingsRepository.editBlocking { prefs ->
                prefs[SettingsPreferenceKeys.LiquidGlassGlobalEnabledKey] = s.glassGlobalEnabled
                prefs[SettingsPreferenceKeys.LiquidGlassStyleKey] = s.glassStyle.name
                prefs[SettingsPreferenceKeys.LiquidGlassVibrancyKey] = s.glassVibrancy
                prefs[SettingsPreferenceKeys.LiquidGlassBlurRadiusKey] = s.glassBlurRadius
                prefs[SettingsPreferenceKeys.LiquidGlassLensHeightKey] = s.glassLensHeight
                prefs[SettingsPreferenceKeys.LiquidGlassLensAmountKey] = s.glassLensAmount
                prefs[SettingsPreferenceKeys.LiquidGlassChromaticAberrationKey] = s.glassChromaticAberration
                prefs[SettingsPreferenceKeys.LiquidGlassDepthEffectKey] = s.glassDepthEffect
                prefs[SettingsPreferenceKeys.LiquidGlassSurfaceOpacityKey] = s.glassSurfaceOpacity
                prefs[SettingsPreferenceKeys.LiquidGlassSurfaceTintArgbKey] = s.glassSurfaceTintArgb
                prefs[SettingsPreferenceKeys.LiquidGlassHighlightArgbKey] = s.glassHighlightArgb
                prefs[SettingsPreferenceKeys.LiquidGlassHighlightOpacityKey] = s.glassHighlightOpacity
                prefs[SettingsPreferenceKeys.LiquidGlassPuckArgbKey] = s.glassPuckArgb
                prefs[SettingsPreferenceKeys.LiquidGlassPuckOpacityKey] = s.glassPuckOpacity
                prefs[SettingsPreferenceKeys.LiquidGlassTextArgbKey] = s.glassTextArgb
                prefs[SettingsPreferenceKeys.LiquidGlassAdaptiveContrastKey] = s.glassAdaptiveContrast
                prefs[SettingsPreferenceKeys.LiquidGlassNavBarEnabledKey] = s.glassNavBarEnabled
                prefs[SettingsPreferenceKeys.LiquidGlassMiniPlayerEnabledKey] = s.glassMiniPlayerEnabled
                prefs[SettingsPreferenceKeys.LiquidGlassPlayerEnabledKey] = s.glassPlayerEnabled
                prefs[SettingsPreferenceKeys.MornyeStyleEnabledKey] = s.mornyeStyleEnabled
                prefs[SettingsPreferenceKeys.MornyeAccentKey] = s.mornyeAccent.name
                prefs[SettingsPreferenceKeys.MornyeGlassClarityKey] = s.mornyeGlassClarity
                prefs[SettingsPreferenceKeys.MornyeGlassOutlinesKey] = s.mornyeGlassOutlines
                prefs[SettingsPreferenceKeys.MornyeFullLiquidGlassKey] = s.mornyeFullLiquidGlass
                prefs[SettingsPreferenceKeys.MornyeUseCustomAccentKey] = s.mornyeUseCustomAccent
                prefs[SettingsPreferenceKeys.AppIconVariantKey] = s.appIconVariant
                prefs[SettingsPreferenceKeys.MatchIconToAccentKey] = s.matchIconToAccent
                prefs[SettingsPreferenceKeys.AppAppearanceKey] = s.appAppearance.name
                prefs[SettingsPreferenceKeys.AppFontFamilyKey] = s.appFontFamily.name
                prefs[SettingsPreferenceKeys.DisplayDensityKey] = s.displayDensity.name
                prefs[SettingsPreferenceKeys.DefaultStartTabKey] = s.defaultStartTab.name
                prefs[SettingsPreferenceKeys.LyricsAlignmentKey] = s.lyricsAlignment.name
                prefs[SettingsPreferenceKeys.AnimationSpeedKey] = s.animationSpeed
                prefs[SettingsPreferenceKeys.HolidaySnowEnabledKey] = s.holidaySnowEnabled
                prefs[SettingsPreferenceKeys.AutoFullscreenLyricsKey] = s.autoFullscreenLyrics
                prefs[SettingsPreferenceKeys.LyricsTextScaleKey] = s.lyricsTextScale
                prefs[SettingsPreferenceKeys.LyricsKeepScreenOnKey] = s.lyricsKeepScreenOn
                prefs[SettingsPreferenceKeys.LyricsOffsetMsKey] = s.lyricsOffsetMs
                prefs[SettingsPreferenceKeys.PlayerShowLyricLineKey] = s.playerShowLyricLine
                prefs[SettingsPreferenceKeys.LyricsShowRomanizationKey] = s.lyricsShowRomanization
                prefs[SettingsPreferenceKeys.LyricsPreferSyncedKey] = s.lyricsPreferSynced
                prefs[SettingsPreferenceKeys.LyricsAutoFetchOnlineKey] = s.lyricsAutoFetchOnline
                prefs[SettingsPreferenceKeys.LyricsEnableZarzLrcKey] = s.lyricsEnableZarzLrc
                prefs[SettingsPreferenceKeys.LyricsEnableLrcLibKey] = s.lyricsEnableLrcLib
                prefs[SettingsPreferenceKeys.LyricsEnableLyricsPlusKey] = s.lyricsEnableLyricsPlus
                prefs[SettingsPreferenceKeys.HidePlayerVolumeBarKey] = s.hidePlayerVolumeBar
                prefs[SettingsPreferenceKeys.CompactMiniPlayerKey] = s.compactMiniPlayer
                prefs[SettingsPreferenceKeys.KeepScreenOnPlayerKey] = s.keepScreenOnPlayer
                prefs[SettingsPreferenceKeys.SkipSilenceKey] = s.skipSilence
                prefs[SettingsPreferenceKeys.DefaultPlaybackSpeedKey] = s.defaultPlaybackSpeed
                prefs[SettingsPreferenceKeys.SeekIntervalSecondsKey] = s.seekIntervalSeconds
                prefs[SettingsPreferenceKeys.ConfirmLoudVolumeKey] = s.confirmLoudVolume
                prefs[SettingsPreferenceKeys.LoudVolumeThresholdKey] = s.loudVolumeThreshold
                prefs[SettingsPreferenceKeys.FinePlayerVolumeKey] = s.finePlayerVolume
                prefs[SettingsPreferenceKeys.RememberShuffleRepeatKey] = s.rememberShuffleRepeat
                prefs[SettingsPreferenceKeys.SavedShuffleEnabledKey] = s.savedShuffleEnabled
                prefs[SettingsPreferenceKeys.SavedRepeatModeKey] = s.savedRepeatMode
                prefs[SettingsPreferenceKeys.PreventDuplicateQueueKey] = s.preventDuplicateQueue
                prefs[SettingsPreferenceKeys.AutoSkipFailedTracksKey] = s.autoSkipFailedTracks
                prefs[SettingsPreferenceKeys.StopMusicOnTaskClearKey] = s.stopMusicOnTaskClear
                prefs[SettingsPreferenceKeys.ExcludedFolderUrisKey] = s.excludedFolderUris
                prefs[SettingsPreferenceKeys.HistoryRetentionKey] = s.historyRetention.name
            }

            // Non-destructively restore playlist links and favorite/pinned flags for existing tracks
            val db = AppDatabase.getDatabase(context)
            val trackRepo = TrackRepository(db.trackDao(), db.playlistDao())
            val existingTracksByUri = trackRepo.allTracks.first()
                .mapNotNull { track -> track.sourceUri?.takeIf { it.isNotBlank() }?.let { it to track } }
                .toMap()
            val playlistIdsByName = trackRepo.allPlaylists.first()
                .associate { it.name.lowercase(java.util.Locale.ROOT) to (it.id to it.customArtworkUri) }
                .toMutableMap()
            val appFilesCanonical = runCatching { context.filesDir.canonicalPath }.getOrNull()

            var playlistsRestored = 0
            for (pl in payload.playlists) {
                val key = pl.name.trim().lowercase(java.util.Locale.ROOT)
                val existingPair = playlistIdsByName[key]
                val targetPlaylistId = existingPair?.first ?: run {
                    val createdId = trackRepo.createPlaylist(pl.name.trim()).toInt()
                    playlistIdsByName[key] = createdId to null
                    playlistsRestored++
                    createdId
                }
                val safeArt = pl.artworkUri?.takeIf { raw ->
                    isSafeBackupArtworkUri(raw, appFilesCanonical)
                }
                if (safeArt != null && existingPair?.second.isNullOrBlank()) {
                    trackRepo.updatePlaylistArtwork(targetPlaylistId, safeArt)
                }
                pl.trackSourceUris.forEach { uri ->
                    existingTracksByUri[uri]?.let { track ->
                        runCatching { trackRepo.addTrackToPlaylist(targetPlaylistId, track.id) }
                    }
                }
            }

            var favoritesRestored = 0
            payload.favoriteTrackUris.forEach { uri ->
                existingTracksByUri[uri]?.let { track ->
                    if (!track.isFavorite) {
                        trackRepo.updateFavorite(track.id, true)
                        favoritesRestored++
                    }
                }
            }

            var pinnedRestored = 0
            payload.pinnedTrackUris.forEach { uri ->
                existingTracksByUri[uri]?.let { track ->
                    if (!track.isPinned) {
                        trackRepo.updatePinned(track.id, true)
                        pinnedRestored++
                    }
                }
            }

            BackupRestoreSummary(
                playlistsRestored = playlistsRestored,
                favoritesRestored = favoritesRestored,
                pinnedRestored = pinnedRestored,
                settingsRestored = true,
            )
        }
    }

    private fun isSafeBackupArtworkUri(raw: String, appFilesCanonical: String?): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        return when (parsed.scheme?.lowercase(java.util.Locale.ROOT)) {
            "content", "android.resource" -> true
            "file" -> {
                val path = parsed.path ?: return false
                if (appFilesCanonical == null) return false
                runCatching { java.io.File(path).canonicalPath.startsWith(appFilesCanonical) }.getOrDefault(false)
            }
            else -> false
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
