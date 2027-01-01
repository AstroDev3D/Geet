package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.Track
import com.example.ui.material.StageOutlineShape
import com.example.ui.material.buildStageOutlinePath
import com.example.ui.material.computeLyricsDockClearanceDp
import com.example.ui.material.selectStableHeroTracks
import com.example.ui.material.selectStableQuickPlayTracks
import com.example.ui.material.stableDailyTextHash
import com.example.ui.shouldPopSettingsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Unit tests verifying v2.9.0 / v2.9.1 fixes:
 * - Quick Play & Hero slot stability (playing a track never teleports or reshuffles tiles)
 * - `buildStageOutlinePath` / `StageOutlineShape` concave notch path geometry (LTR & RTL, notch 0..1)
 * - `shouldPopSettingsRoute` back-stack interception guard
 * - `computeLyricsDockClearanceDp` dynamic expanded lyrics clearance
 */
@RunWith(RobolectricTestRunner::class)
class HomeAndSettingsMotionUnitTest {

    private fun fakeTrack(id: Int, album: String = "Album $id", artist: String = "Artist $id", pinned: Boolean = false): Track =
        Track(
            id = id,
            title = "Track $id",
            artist = artist,
            album = album,
            localFilePath = "/music/track_$id.flac",
            coverUrl = "",
            durationMs = 180_000L,
            isPinned = pinned,
        )

    @Test
    fun quickPlaySelection_preservesFixedSlotsWhenPlayingSongChanges() {
        val library = (1..12).map { fakeTrack(it) }
        val initialRecent = listOf(library[1], library[4])
        val day = "2027-01-01"

        val firstPick = selectStableQuickPlayTracks(
            libraryTracks = library,
            playedSnapshot = initialRecent,
            dayKey = day,
            previousIds = emptyList(),
            limit = 6,
        )
        assertEquals(6, firstPick.size)
        val frozenIds = firstPick.map { it.id }

        // Simulate user tapping the 5th song so it jumps to index 0 of recentTracks
        val updatedRecent = listOf(firstPick[4], firstPick[5]) + initialRecent
        val secondPick = selectStableQuickPlayTracks(
            libraryTracks = library,
            playedSnapshot = updatedRecent,
            dayKey = day,
            previousIds = frozenIds,
            limit = 6,
        )
        assertEquals(
            "Playing a song must NOT reorder or teleport Quick Play tiles",
            frozenIds,
            secondPick.map { it.id },
        )

        val heroPick = selectStableHeroTracks(
            libraryTracks = library,
            playedSnapshot = updatedRecent,
            dayKey = day,
            previousIds = frozenIds,
            limit = 6,
        )
        assertEquals(frozenIds, heroPick.map { it.id })
    }

    @Test
    fun quickPlaySelection_keepsSurvivingSlotsWhenTrackDeleted() {
        val library = (1..10).map { fakeTrack(it) }
        val day = "2027-01-01"
        val initial = selectStableQuickPlayTracks(library, emptyList(), day, limit = 6)
        val removedId = initial[2].id
        val survivingLibrary = library.filterNot { it.id == removedId }
        val expectedSurviving = initial.map { it.id }.filterNot { it == removedId }

        val updated = selectStableQuickPlayTracks(
            libraryTracks = survivingLibrary,
            playedSnapshot = emptyList(),
            dayKey = day,
            previousIds = initial.map { it.id },
            limit = 6,
        )
        assertEquals(6, updated.size)
        assertEquals(
            "Surviving tracks must stay in their original relative slots",
            expectedSurviving,
            updated.take(5).map { it.id },
        )
        assertFalse(updated.any { it.id == removedId })
    }

    @Test
    fun quickPlaySelection_prefersDistinctAlbumsFirstAndDeterministicHash() {
        val library = listOf(
            fakeTrack(1, album = "Same", artist = "A"),
            fakeTrack(2, album = "Same", artist = "A"),
            fakeTrack(3, album = "Same", artist = "A"),
            fakeTrack(4, album = "Alpha", artist = "B"),
            fakeTrack(5, album = "Beta", artist = "C"),
            fakeTrack(6, album = "Gamma", artist = "D"),
        )
        assertEquals(stableDailyTextHash("2027-01-01|4"), stableDailyTextHash("2027-01-01|4"))
        val picked = selectStableQuickPlayTracks(library, emptyList(), "2027-01-01", limit = 4)
        assertEquals(4, picked.size)
        assertTrue(picked.any { it.id == 4 })
        assertTrue(picked.any { it.id == 5 })
        assertTrue(picked.any { it.id == 6 })
    }

    @Test
    fun stageOutlinePath_validBoundsAcrossNotchFactorsLtrAndRtl() {
        val rect = Rect(0f, 0f, 360f, 178f)
        val factors = listOf(0f, 0.15f, 0.4f, 0.7f, 1f)
        for (rtl in listOf(false, true)) {
            for (f in factors) {
                val notchR = 37f * f
                val inset = 29f * f
                val path = buildStageOutlinePath(
                    rect = rect,
                    cornerPx = 28f,
                    notchCenter = Offset(rect.right - inset, rect.bottom - inset),
                    notchRadiusPx = notchR,
                    rtl = rtl,
                )
                assertFalse("Path must not be empty for rtl=$rtl factor=$f", path.isEmpty)
                val b = path.getBounds()
                assertTrue("Bounds width must be positive", b.width > 100f)
                assertTrue("Bounds height must be positive", b.height > 100f)
                assertTrue("left=${b.left}", b.left >= -2f)
                assertTrue("top=${b.top}", b.top >= -2f)
                assertTrue("right=${b.right}", b.right <= rect.width + 2f)
                assertTrue("bottom=${b.bottom}", b.bottom <= rect.height + 2f)
            }
        }

        val shape = StageOutlineShape(cornerDp = 28.dp, buttonRadiusDp = 29.dp, notchRadiusDp = 37.dp, notchFactor = 1f)
        val outline = shape.createOutline(Size(360f, 178f), LayoutDirection.Ltr, Density(1f))
        assertTrue(outline is Outline.Generic)
        assertFalse((outline as Outline.Generic).path.isEmpty)

        val empty = buildStageOutlinePath(Rect.Zero, 28f, Offset.Zero, 37f)
        assertTrue(empty.isEmpty)
    }

    @Test
    fun shouldPopSettingsRoute_onlyInterceptsInternalSubRoutes() {
        assertFalse("Empty stack must delegate to NavHost", shouldPopSettingsRoute(0))
        assertFalse("Settings root (size 1) must NOT intercept system Back", shouldPopSettingsRoute(1))
        assertTrue("First sub-route (size 2) must pop internally", shouldPopSettingsRoute(2))
        assertTrue("Nested sub-route (size 3) must pop internally", shouldPopSettingsRoute(3))
    }

    @Test
    fun lyricsDockClearance_preventsOverlapWithTitleAndControls() {
        assertEquals(12f, computeLyricsDockClearanceDp(controlsHidden = true, measuredDockHeightDp = 352f), 0.01f)
        assertEquals(368f, computeLyricsDockClearanceDp(controlsHidden = false, measuredDockHeightDp = 0f), 0.01f)
        assertEquals(360f, computeLyricsDockClearanceDp(controlsHidden = false, measuredDockHeightDp = 352f), 0.01f)
    }
}
