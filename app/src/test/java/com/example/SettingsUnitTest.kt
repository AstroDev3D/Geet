package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.settings.AppFontFamily
import com.example.data.settings.AppearancePreset
import com.example.data.settings.BackupPlaylistEntry
import com.example.data.settings.BackupRestoreManager
import com.example.data.settings.COLOR_UNSPECIFIED_ARG
import com.example.data.settings.DefaultStartTab
import com.example.data.settings.DisplayDensity
import com.example.data.settings.ExcludedFolderMatcher
import com.example.data.settings.GeetBackupPayload
import com.example.data.settings.GeetSettingsState
import com.example.data.settings.HistoryRetention
import com.example.data.settings.LyricsAlignment
import com.example.data.settings.colorToArgbLong
import com.example.ui.components.GlassComponent
import com.example.ui.components.GlassStyle
import com.example.ui.settings.SettingsRoute
import com.example.ui.settings.SettingsSearchCatalog
import com.example.ui.theme.APP_PALETTES
import com.example.ui.theme.ThemePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests validating GEET's upgraded BeatWave-based Settings architecture:
 * - Central searchable Settings catalog (nested lookup, unique IDs, valid routes)
 * - Liquid Glass state -> GlassEffectConfig mapping and reduceBlur override
 * - Curated AppearancePreset palette integrity
 * - Backup & Restore JSON schema validation & round-trip fidelity
 * - SAF Excluded Folder URI matching
 */
class SettingsUnitTest {

    @Test
    fun settingsSearchCatalog_hasUniqueIdsAndValidRoutes() {
        val entries = SettingsSearchCatalog.entries
        assertTrue("Catalog should index all settings", entries.size >= 25)
        assertEquals(
            "Every catalog entry must have a unique id",
            entries.size,
            entries.map { it.id }.toSet().size,
        )
        assertTrue(
            "No catalog entry should point back to HOME",
            entries.none { it.route == SettingsRoute.HOME },
        )
    }

    @Test
    fun settingsSearchCatalog_findsNestedPreferencesAccurately() {
        assertTrue(
            SettingsSearchCatalog.search("AMOLED").any { it.route == SettingsRoute.APPEARANCE }
        )
        assertTrue(
            SettingsSearchCatalog.search("puck").any { it.route == SettingsRoute.LIQUID_GLASS }
        )
        assertTrue(
            SettingsSearchCatalog.search("refraction").any { it.route == SettingsRoute.LIQUID_GLASS }
        )
        assertTrue(
            SettingsSearchCatalog.search("skip silence").any { it.route == SettingsRoute.PLAYER_AUDIO }
        )
        assertTrue(
            SettingsSearchCatalog.search("equalizer").any { it.route == SettingsRoute.PLAYER_AUDIO }
        )
        assertTrue(
            SettingsSearchCatalog.search("excluded folders").any { it.route == SettingsRoute.LOCAL_LIBRARY }
        )
        assertTrue(
            SettingsSearchCatalog.search("task clear").any { it.route == SettingsRoute.PLAYBACK_QUEUE }
        )
        assertTrue(
            SettingsSearchCatalog.search("backup").any { it.route == SettingsRoute.BACKUP_RESTORE }
        )
        assertTrue(
            SettingsSearchCatalog.search("version").any { it.route == SettingsRoute.ABOUT }
        )
        assertTrue(SettingsSearchCatalog.search("   ").isEmpty())
    }

    @Test
    fun glassEffectConfigMapping_respectsReduceBlurAndPerComponentToggles() {
        val customTint = colorToArgbLong(Color(0xFF1A2233))
        val state = GeetSettingsState(
            glassGlobalEnabled = true,
            glassStyle = GlassStyle.LIQUID,
            glassVibrancy = 1.6f,
            glassBlurRadius = 6.5f,
            glassLensHeight = 0.55f,
            glassLensAmount = 0.72f,
            glassChromaticAberration = true,
            glassDepthEffect = true,
            glassSurfaceOpacity = 0.45f,
            glassSurfaceTintArgb = customTint,
            glassNavBarEnabled = true,
            glassMiniPlayerEnabled = false,
            glassPlayerEnabled = true,
        )

        val liveConfig = state.toGlassEffectConfig(reduceBlurOverride = false)
        assertEquals(GlassStyle.LIQUID, liveConfig.style)
        assertEquals(1.6f, liveConfig.vibrancy, 0.001f)
        assertEquals(6.5f, liveConfig.blurRadius, 0.001f)
        assertTrue(liveConfig.isEnabledFor(GlassComponent.NAV_BAR))
        assertFalse(liveConfig.isEnabledFor(GlassComponent.MINI_PLAYER))
        assertTrue(liveConfig.isEnabledFor(GlassComponent.PLAYER))

        // Reduce Dynamic Blur must force TRANSPARENT gracefully
        val reducedConfig = state.toGlassEffectConfig(reduceBlurOverride = true)
        assertEquals(GlassStyle.TRANSPARENT, reducedConfig.style)

        // Disabling global toggle disables all components
        val disabledConfig = state.copy(glassGlobalEnabled = false).toGlassEffectConfig(false)
        assertFalse(disabledConfig.isEnabledFor(GlassComponent.NAV_BAR))
        assertFalse(disabledConfig.anyComponentEnabled)
    }

    @Test
    fun appearancePresets_allReferenceValidGeetPalettes() {
        val validIds = APP_PALETTES.map { it.id }.toSet() + ThemePreferences.DEFAULT_COLOR_PALETTE
        AppearancePreset.entries.forEach { preset ->
            assertTrue(
                "Preset ${preset.name} uses unknown palette '${preset.colorPaletteId}'",
                preset.colorPaletteId in validIds,
            )
        }
    }

    @Test
    fun backupRestoreManager_roundTripAndValidation() {
        val original = GeetBackupPayload(
            appVersionName = "1.3.0",
            themeMode = "DARK",
            amoledTheme = true,
            colorPalette = "indigo",
            reduceAnimations = true,
            reduceBlur = false,
            playerArtworkColors = true,
            crossfadeEnabled = true,
            crossfadeDurationMs = 7000,
            autoLoadQueue = true,
            saveMusicHistory = false,
            equalizer = com.example.data.settings.BackupEqualizerDto(
                eqEnabled = true,
                eqPreset = "Custom",
                eqBandCount = 10,
                eqBands = listOf(4f, 3f, 2f, 1f, 0f, -1f, 0f, 2f, 3f, 4f),
                eqParametricMode = false,
                eqPreampDb = -2.0f,
                globalGainDb = 1.5f,
                bassBoostStrength = 350,
                virtualizerStrength = 200,
                soundCheckEnabled = true,
                customPresets = mapOf("Late Night" to listOf(-2f, 0f, 2f, 1f, -2f)),
            ),
            settings = GeetSettingsState(
                glassStyle = GlassStyle.BLUR,
                glassBlurRadius = 5.5f,
                glassVibrancy = 1.4f,
                glassSurfaceTintArgb = COLOR_UNSPECIFIED_ARG,
                appFontFamily = AppFontFamily.SERIF,
                displayDensity = DisplayDensity.SPACIOUS,
                defaultStartTab = DefaultStartTab.PLAYLISTS,
                lyricsAlignment = LyricsAlignment.START,
                animationSpeed = 1.25f,
                holidaySnowEnabled = true,
                autoFullscreenLyrics = false,
                hidePlayerVolumeBar = true,
                compactMiniPlayer = true,
                keepScreenOnPlayer = true,
                skipSilence = true,
                defaultPlaybackSpeed = 1.25f,
                seekIntervalSeconds = 15,
                confirmLoudVolume = true,
                loudVolumeThreshold = 85,
                finePlayerVolume = true,
                rememberShuffleRepeat = false,
                preventDuplicateQueue = true,
                autoSkipFailedTracks = false,
                stopMusicOnTaskClear = true,
                excludedFolderUris = setOf("content://com.android.externalstorage.documents/tree/primary%3ARecordings"),
                historyRetention = HistoryRetention.DAYS_90,
            ),
            playlists = listOf(
                BackupPlaylistEntry(
                    name = "Late Night Synth",
                    trackSourceUris = listOf("content://media/audio/101", "content://media/audio/102"),
                )
            ),
            favoriteTrackUris = listOf("content://media/audio/101"),
            pinnedTrackUris = listOf("content://media/audio/102"),
        )

        val json = BackupRestoreManager.serialize(original)
        val parsed = BackupRestoreManager.parseAndValidate(json).getOrThrow()

        assertEquals(original.schemaVersion, parsed.schemaVersion)
        assertEquals("DARK", parsed.themeMode)
        assertTrue(parsed.amoledTheme)
        assertEquals("indigo", parsed.colorPalette)
        assertEquals(GlassStyle.BLUR, parsed.settings.glassStyle)
        assertEquals(5.5f, parsed.settings.glassBlurRadius, 0.001f)
        assertEquals(AppFontFamily.SERIF, parsed.settings.appFontFamily)
        assertEquals(DefaultStartTab.PLAYLISTS, parsed.settings.defaultStartTab)
        assertEquals(LyricsAlignment.START, parsed.settings.lyricsAlignment)
        assertEquals(1.25f, parsed.settings.animationSpeed, 0.001f)
        assertTrue(parsed.settings.holidaySnowEnabled)
        assertFalse(parsed.settings.autoFullscreenLyrics)
        assertTrue(parsed.settings.hidePlayerVolumeBar)
        assertTrue(parsed.settings.skipSilence)
        assertTrue(parsed.settings.confirmLoudVolume)
        assertEquals(85, parsed.settings.loudVolumeThreshold)
        assertTrue(parsed.settings.finePlayerVolume)
        assertTrue(parsed.settings.stopMusicOnTaskClear)
        assertEquals(HistoryRetention.DAYS_90, parsed.settings.historyRetention)
        assertTrue(parsed.equalizer.eqEnabled)
        assertEquals("Custom", parsed.equalizer.eqPreset)
        assertEquals(10, parsed.equalizer.eqBandCount)
        assertEquals(10, parsed.equalizer.eqBands.size)
        assertEquals(-2.0f, parsed.equalizer.eqPreampDb, 0.001f)
        assertEquals(1.5f, parsed.equalizer.globalGainDb, 0.001f)
        assertEquals(350, parsed.equalizer.bassBoostStrength)
        assertEquals(200, parsed.equalizer.virtualizerStrength)
        assertTrue(parsed.equalizer.soundCheckEnabled)
        assertTrue(parsed.equalizer.customPresets.containsKey("Late Night"))
        assertEquals(1, parsed.playlists.size)
        assertEquals("Late Night Synth", parsed.playlists.first().name)
        assertEquals(2, parsed.playlists.first().trackSourceUris.size)

        // Reject invalid / foreign JSON payloads
        assertTrue(BackupRestoreManager.parseAndValidate("").isFailure)
        assertTrue(BackupRestoreManager.parseAndValidate("""{"app":"OTHER","schemaVersion":1}""").isFailure)
        assertTrue(BackupRestoreManager.parseAndValidate("""{"app":"GEET","schemaVersion":999}""").isFailure)
    }

    @Test
    fun excludedFolderMatcher_matchesSubPathsWithoutFalsePositives() {
        val excluded = setOf(
            "content://com.android.externalstorage.documents/tree/primary%3ARecordings",
            "content://com.android.externalstorage.documents/tree/primary%3AWhatsApp%2FMedia%2FWhatsApp%20Audio",
        )

        assertTrue(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3ARecordings%2Fvoice_memo.mp3",
                excluded,
            )
        )
        assertTrue(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3AWhatsApp%2FMedia%2FWhatsApp%20Audio%2Fptt.opus",
                excluded,
            )
        )
        assertFalse(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3AMusic%2FRecordings_Album%2Ftrack.flac",
                excluded,
            )
        )
        assertFalse(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3AMusic%2Fsong.mp3",
                excluded,
            )
        )
    }

    @Test
    fun appAppearance_defaultsToLiquidGlass_searchesAndRoundTripsInBackup() {
        assertEquals(
            com.example.data.settings.AppAppearance.REGULAR,
            GeetSettingsState().appAppearance,
        )
        assertEquals("Cupertino", com.example.data.settings.AppAppearance.REGULAR.label)
        assertTrue(SettingsSearchCatalog.search("material").any { it.route == SettingsRoute.APPEARANCE })
        assertTrue(SettingsSearchCatalog.search("cupertino").any { it.route == SettingsRoute.APPEARANCE })
        assertTrue(SettingsSearchCatalog.search("liquid glass").any { it.route == SettingsRoute.APPEARANCE })
        assertTrue(SettingsSearchCatalog.search("regular").any { it.route == SettingsRoute.APPEARANCE })

        val payload = GeetBackupPayload(
            settings = GeetSettingsState(appAppearance = com.example.data.settings.AppAppearance.MATERIAL),
        )
        val parsed = BackupRestoreManager.parseAndValidate(BackupRestoreManager.serialize(payload)).getOrThrow()
        assertEquals(com.example.data.settings.AppAppearance.MATERIAL, parsed.settings.appAppearance)

        // Legacy backups omitting appAppearance must safely default to REGULAR (Cupertino)
        val legacyJson = """{"app":"GEET","schemaVersion":1,"settings":{"appFontFamily":"SYSTEM"}}"""
        val legacyParsed = BackupRestoreManager.parseAndValidate(legacyJson).getOrThrow()
        assertEquals(com.example.data.settings.AppAppearance.REGULAR, legacyParsed.settings.appAppearance)

        // REGULAR, LIQUID_GLASS, MORNYE, and CUPERTINO all deserialize cleanly to AppAppearance.REGULAR
        listOf("REGULAR", "LIQUID_GLASS", "MORNYE", "CUPERTINO").forEach { token ->
            val rawJson = """{"app":"GEET","schemaVersion":1,"settings":{"appAppearance":"$token"}}"""
            val parsedToken = BackupRestoreManager.parseAndValidate(rawJson).getOrThrow()
            assertEquals("Token $token must map to REGULAR", com.example.data.settings.AppAppearance.REGULAR, parsedToken.settings.appAppearance)
        }
    }
}
