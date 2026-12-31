package com.example

import com.example.data.OnlineLyricsRepository
import com.example.data.settings.BackupEqualizerDto
import com.example.data.settings.BackupRestoreManager
import com.example.data.settings.GeetBackupPayload
import com.example.data.settings.GeetSettingsState
import com.example.ui.TrackViewModel
import com.example.ui.material.mapSettingsTitleToRoute
import com.example.ui.material.placeTabsForRoute
import com.example.ui.parseLrc
import com.example.ui.settings.SettingsRoute
import com.example.ui.settings.SettingsSearchCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Unit tests covering:
 * - Zarz-LRC (`syllable`, `line`, `unsynced`), LRCLIB (`/api/get` & `/api/search`), and LyricsPlus parsers
 * - Apple Music JWT extraction and catalog track matching
 * - Atomic queue targeting & stale-ID guard preventing wrong track title/artwork overwrites
 * - `SettingsRoute.LYRICS` tabs, `Liquid Glass` relocation under `Appearance`, and backup round-trip
 */
@RunWith(RobolectricTestRunner::class)
class LyricsAndSyncUnitTest {

    @Test
    fun zarzLrc_syllablePayload_parsesToEnhancedLrcAndWorksWithParseLrc() {
        val json = """
            {
              "type": "syllable",
              "content": [
                {
                  "timestamp": 12340,
                  "endtime": 15200,
                  "text": [
                    {"text": "Paper", "part": false, "timestamp": 12340},
                    {"text": "boats", "part": false, "timestamp": 12900}
                  ]
                },
                {
                  "timestamp": 16000,
                  "endtime": 19500,
                  "text": [
                    {"text": "Carry", "part": false, "timestamp": 16000},
                    {"text": "home", "part": false, "timestamp": 16750}
                  ]
                }
              ]
            }
        """.trimIndent()

        val lrc = OnlineLyricsRepository.parseZarzLrcPayload(json)
        assertNotNull(lrc)
        assertTrue(lrc!!.contains("[00:12.34]<00:12.34>Paper <00:12.90>boats"))
        assertTrue(lrc.contains("[00:16.00]<00:16.00>Carry <00:16.75>home"))

        val parsed = parseLrc(lrc)
        assertEquals(2, parsed.size)
        assertEquals(12340L, parsed[0].startTimeMs)
        assertEquals("Paper boats", parsed[0].text)
        assertEquals(2, parsed[0].words.size)
        assertEquals(12900L, parsed[0].words[1].startTimeMs)
    }

    @Test
    fun zarzLrc_linePayload_parsesToStandardLrc() {
        val json = """
            {
              "type": "line",
              "content": [
                {"timestamp": 4500, "text": [{"text": "Midnight rain on glass"}]},
                {"timestamp": 9120, "text": [{"text": "Lights drift past"}]}
              ]
            }
        """.trimIndent()

        val lrc = OnlineLyricsRepository.parseZarzLrcPayload(json)
        assertEquals("[00:04.50]Midnight rain on glass\n[00:09.12]Lights drift past", lrc)
    }

    @Test
    fun zarzLrc_unsyncedAndInvalidPayloads_handledCleanly() {
        val unsynced = """
            {
              "type": "unsynced",
              "plain": "First plain line\nSecond plain line"
            }
        """.trimIndent()
        assertEquals("First plain line\nSecond plain line", OnlineLyricsRepository.parseZarzLrcPayload(unsynced))
        assertNull(OnlineLyricsRepository.parseZarzLrcPayload("<html>502 Bad Gateway</html>"))
        assertNull(OnlineLyricsRepository.parseZarzLrcPayload("""{"type":"unknown"}"""))
    }

    @Test
    fun lrcLib_singleResponse_prefersSyncedAndSkipsInstrumental() {
        val syncedJson = """
            {
              "instrumental": false,
              "syncedLyrics": "[00:10.00]Synced line one\n[00:14.00]Synced line two",
              "plainLyrics": "Synced line one\nSynced line two"
            }
        """.trimIndent()

        val preferSynced = OnlineLyricsRepository.parseLrcLibResponse(syncedJson, preferSynced = true)
        assertNotNull(preferSynced)
        assertTrue(preferSynced!!.isSynced)
        assertEquals("LRCLIB", preferSynced.sourceLabel)

        val preferPlain = OnlineLyricsRepository.parseLrcLibResponse(syncedJson, preferSynced = false)
        assertNotNull(preferPlain)
        assertFalse(preferPlain!!.isSynced)

        val instrumentalJson = """{"instrumental": true, "plainLyrics": "Music"}"""
        assertNull(OnlineLyricsRepository.parseLrcLibResponse(instrumentalJson))
    }

    @Test
    fun lrcLib_searchResponse_picksBestSyncedMatchByTitleArtistDuration() {
        val searchJson = """
            [
              {
                "trackName": "Starlight (Remix)",
                "artistName": "Other Artist",
                "duration": 290,
                "instrumental": false,
                "syncedLyrics": "[00:01.00]Wrong song"
              },
              {
                "trackName": "Starlight",
                "artistName": "Aurora",
                "duration": 201,
                "instrumental": false,
                "syncedLyrics": "[00:05.00]Right synced song"
              }
            ]
        """.trimIndent()

        val match = OnlineLyricsRepository.parseLrcLibSearch(
            rawJson = searchJson,
            targetTitle = "Starlight",
            targetArtist = "Aurora",
            targetDurationSec = 200.0,
            preferSynced = true,
        )
        assertNotNull(match)
        assertTrue(match!!.rawText.contains("Right synced song"))
        assertTrue(match.isSynced)
    }

    @Test
    fun lyricsPlus_andAppleTokenHelpers_parseValidResponses() {
        val kpoeJson = """
            {
              "type": "line",
              "lyrics": [
                {"time": 3250, "text": "Hello from KPOE"},
                {"time": 7500, "text": "Second line"}
              ]
            }
        """.trimIndent()
        val parsed = OnlineLyricsRepository.parseLyricsPlusResponse(kpoeJson)
        assertNotNull(parsed)
        assertEquals("LyricsPlus", parsed!!.sourceLabel)
        assertEquals("[00:03.25]Hello from KPOE\n[00:07.50]Second line", parsed.rawText)

        val html = """<script type="module" src="/assets/index~abc123.js"></script>"""
        assertEquals("/assets/index~abc123.js", OnlineLyricsRepository.extractAppleIndexPath(html))
        val fakeJwt = "eyJhbGciOiJFUzI1NiJ9.eyJpc3MiOiJ0ZXN0In0.sig_123-abc"
        val js = """const token="$fakeJwt";"""
        assertEquals(fakeJwt, OnlineLyricsRepository.extractAppleTokenFromJs(js))

        val appleSearchJson = """
            {
              "results": {"songs": {"data": [{"id": "111"}, {"id": "222"}]}},
              "resources": {
                "songs": {
                  "111": {"attributes": {"name": "Night Drive (Live)", "artistName": "Someone", "durationInMillis": 300000}},
                  "222": {"attributes": {"name": "Night Drive", "artistName": "Synthwave", "durationInMillis": 210000}}
                }
              }
            }
        """.trimIndent()
        assertEquals(
            "222",
            OnlineLyricsRepository.selectBestAppleSongId(appleSearchJson, "Night Drive", "Synthwave", 210.0),
        )
    }

    @Test
    fun trackSyncGuards_preventStaleOverwriteAndComputeAtomicTargetIndex() {
        assertTrue(TrackViewModel.shouldApplyResolvedTrack(activeMediaId = "42", resolvedTrackId = 42))
        assertFalse(TrackViewModel.shouldApplyResolvedTrack(activeMediaId = "42", resolvedTrackId = 7))
        assertFalse(TrackViewModel.shouldApplyResolvedTrack(activeMediaId = null, resolvedTrackId = 42))
        assertFalse(TrackViewModel.shouldApplyResolvedTrack(activeMediaId = "invalid", resolvedTrackId = 0))

        assertEquals(2, TrackViewModel.computeAtomicQueueTargetIndex(listOf(10, 20, 30, 40), targetTrackId = 30))
        assertEquals(0, TrackViewModel.computeAtomicQueueTargetIndex(emptyList(), targetTrackId = 99))
        assertEquals(1, TrackViewModel.computeAtomicQueueTargetIndex(listOf(10, 20, 30), targetTrackId = 99, fallbackIndex = 1))
        assertEquals(2, TrackViewModel.computeAtomicQueueTargetIndex(listOf(10, 20, 30), targetTrackId = 99, fallbackIndex = 10))
    }

    @Test
    fun settingsNavigation_lyricsTabAndLiquidGlassUnderAppearance() {
        assertEquals(listOf("Reading", "Language", "Sources"), placeTabsForRoute(SettingsRoute.LYRICS))
        assertEquals(SettingsRoute.LYRICS, mapSettingsTitleToRoute("Lyrics"))

        val glassHits = SettingsSearchCatalog.search("Liquid Glass")
        assertTrue(glassHits.any { it.route == SettingsRoute.LIQUID_GLASS && it.category == "Appearance" })

        val lyricsHits = SettingsSearchCatalog.search("Zarz")
        assertTrue(lyricsHits.any { it.route == SettingsRoute.LYRICS })

        val customSettings = GeetSettingsState(
            lyricsTextScale = 1.25f,
            lyricsKeepScreenOn = true,
            lyricsOffsetMs = -1500,
            playerShowLyricLine = false,
            lyricsShowRomanization = false,
            lyricsPreferSynced = false,
            lyricsAutoFetchOnline = true,
            lyricsEnableZarzLrc = true,
            lyricsEnableLrcLib = false,
            lyricsEnableLyricsPlus = true,
        )
        val payload = GeetBackupPayload(
            exportedAtMs = 1_700_000_000_000L,
            appVersionName = "2.8.0",
            themeMode = "DARK",
            amoledTheme = true,
            colorPalette = "default",
            reduceAnimations = false,
            reduceBlur = false,
            playerArtworkColors = true,
            crossfadeEnabled = false,
            crossfadeDurationMs = 4000,
            autoLoadQueue = true,
            saveMusicHistory = true,
            equalizer = BackupEqualizerDto(),
            settings = customSettings,
            playlists = emptyList(),
            favoriteTrackUris = emptyList(),
            pinnedTrackUris = emptyList(),
        )
        val json = BackupRestoreManager.serialize(payload)
        val restored = BackupRestoreManager.parseAndValidate(json).getOrThrow().settings
        assertEquals(1.25f, restored.lyricsTextScale, 0.001f)
        assertTrue(restored.lyricsKeepScreenOn)
        assertEquals(-1500, restored.lyricsOffsetMs)
        assertFalse(restored.playerShowLyricLine)
        assertFalse(restored.lyricsShowRomanization)
        assertFalse(restored.lyricsPreferSynced)
        assertTrue(restored.lyricsAutoFetchOnline)
        assertTrue(restored.lyricsEnableZarzLrc)
        assertFalse(restored.lyricsEnableLrcLib)
        assertTrue(restored.lyricsEnableLyricsPlus)
    }
}
