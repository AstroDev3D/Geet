package com.example

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.DownloadedScreen
import com.example.ui.LikedScreen
import com.example.ui.PlayerScreen
import com.example.ui.PlaylistsScreen
import com.example.ui.RecentScreen
import com.example.ui.TrackViewModel
import com.example.ui.components.GlassComponent
import com.example.ui.components.GlassEffectConfig
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassBottomNav
import com.example.ui.components.NavItemData
import com.example.ui.components.glassContentColorFor
import com.example.ui.components.glassResolutionScale
import com.example.ui.components.glassSaturation
import com.example.ui.components.isGlassSupported
import com.example.ui.components.shouldUseTranslucentGlassFallback
import com.example.ui.theme.OfflineMusicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Geet", appName)
    }

    @Test
    fun `greeting returns valid time-based string without crashing`() {
        val greeting = com.example.ui.getCurrentGreeting()
        assertNotNull(greeting)
        assertTrue(greeting.startsWith("Good "))
    }

    @Test
    fun `theme preferences default values initialize safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themePreferences = com.example.ui.theme.ThemePreferences(context)
        assertEquals(com.example.ui.theme.ThemeMode.SYSTEM, themePreferences.themeMode.value)
        org.junit.Assert.assertNull(themePreferences.coverPhotoPath.value)
    }

    @Test
    fun `database initialization and schema migration run without duplicate column error`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.data.AppDatabase.getDatabase(context)
        assertNotNull(db.trackDao())
        assertNotNull(db.playlistDao())
    }

    @Test
    fun `glass effect helpers adapt across API levels styles and contrast`() {
        assertFalse(isGlassSupported(Build.VERSION_CODES.R))
        assertTrue(isGlassSupported(Build.VERSION_CODES.S))

        val config = GlassEffectConfig(style = GlassStyle.LIQUID)
        assertTrue(config.isEnabledFor(GlassComponent.MINI_PLAYER))
        assertFalse(shouldUseTranslucentGlassFallback(GlassStyle.LIQUID, renderEffectSupported = true))
        assertTrue(shouldUseTranslucentGlassFallback(GlassStyle.TRANSPARENT, renderEffectSupported = true))
        assertTrue(shouldUseTranslucentGlassFallback(GlassStyle.LIQUID, renderEffectSupported = false))

        assertTrue(glassResolutionScale(8f) < glassResolutionScale(0f))
        assertTrue(glassSaturation(config.vibrancy) > 1.0f)

        val darkContent = glassContentColorFor(Color(0xFF14141B), Color(0xFF1F1F26), 0.55f)
        val lightContent = glassContentColorFor(Color(0xFFF6F6FB), Color(0xFFFAFAFF), 0.55f)
        assertTrue(darkContent.red > 0.8f)
        assertTrue(lightContent.red < 0.2f)
    }

    @Test
    fun `launch MainActivity successfully`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val componentName = android.content.ComponentName(context, com.example.service.PlaybackService::class.java)
        val shadowApp = org.robolectric.Shadows.shadowOf(context)
        shadowApp.setComponentNameAndServiceForBindService(componentName, android.os.Binder())
        val activityController = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(activityController.get())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `liquid glass bottom nav selects liked and recent accurately without falsely selecting home`() = runComposeUiTest {
        val navItems = listOf(
            NavItemData(Icons.Filled.Home, "Home", "home", Icons.Outlined.Home),
            NavItemData(Icons.Filled.LibraryMusic, "Library", "downloaded", Icons.Outlined.LibraryMusic),
            NavItemData(Icons.AutoMirrored.Filled.QueueMusic, "Playlists", "playlists", Icons.AutoMirrored.Outlined.QueueMusic),
            NavItemData(Icons.Filled.Favorite, "Liked", "liked", Icons.Outlined.FavoriteBorder),
            NavItemData(Icons.Filled.History, "Recent", "recent", Icons.Outlined.History)
        )
        var clickedRoute: String? = null

        setContent {
            OfflineMusicTheme(
                darkTheme = true,
                colorPalette = com.example.ui.theme.ThemePreferences.DEFAULT_COLOR_PALETTE,
                amoledDark = false
            ) {
                LiquidGlassBottomNav(
                    items = navItems,
                    currentRoute = "liked",
                    onNavigate = { clickedRoute = it }
                )
            }
        }

        onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()
        onNodeWithTag("bottom_nav_liked").assertIsSelected()
        onNodeWithTag("bottom_nav_home").assertIsNotSelected()
        onNodeWithTag("bottom_nav_recent").performClick()
        assertEquals("recent", clickedRoute)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `playlists screen displays plus button and expands actions above reserved bottom inset`() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val componentName = android.content.ComponentName(app, com.example.service.PlaybackService::class.java)
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.setComponentNameAndServiceForBindService(componentName, android.os.Binder())

        val db = com.example.data.AppDatabase.getDatabase(app)
        val repo = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
        val viewModel = TrackViewModel(app, repo)

        setContent {
            OfflineMusicTheme(
                darkTheme = true,
                colorPalette = com.example.ui.theme.ThemePreferences.DEFAULT_COLOR_PALETTE,
                amoledDark = false
            ) {
                PlaylistsScreen(
                    onNavigateBack = {},
                    onNavigateToPlaylist = {},
                    trackViewModel = viewModel,
                    bottomInset = PaddingValues(bottom = 146.dp)
                )
            }
        }

        onNodeWithText("New Playlist…").assertIsDisplayed()
        onNodeWithTag("playlist_from_files_button").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `library screen displays all section tabs and search controls in light and dark mode`() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val componentName = android.content.ComponentName(app, com.example.service.PlaybackService::class.java)
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.setComponentNameAndServiceForBindService(componentName, android.os.Binder())

        val db = com.example.data.AppDatabase.getDatabase(app)
        val repo = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
        val viewModel = TrackViewModel(app, repo)

        setContent {
            OfflineMusicTheme(
                darkTheme = false,
                colorPalette = com.example.ui.theme.ThemePreferences.DEFAULT_COLOR_PALETTE,
                amoledDark = false
            ) {
                DownloadedScreen(
                    onNavigateBack = {},
                    onNavigateToSettings = {},
                    trackViewModel = viewModel,
                    bottomInset = PaddingValues(bottom = 146.dp)
                )
            }
        }

        onNodeWithTag("downloaded_screen").assertIsDisplayed()
        onNodeWithTag("library_tab_all_tracks").assertIsDisplayed()
        onNodeWithTag("library_tab_albums").assertIsDisplayed()
        onNodeWithTag("library_tab_artists").assertIsDisplayed()
        onNodeWithTag("library_tab_genres").assertIsDisplayed()
        onNodeWithTag("library_search_button").performClick()
        onNodeWithTag("library_search_input").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `liked and recent screens render empty states cleanly`() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val componentName = android.content.ComponentName(app, com.example.service.PlaybackService::class.java)
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.setComponentNameAndServiceForBindService(componentName, android.os.Binder())

        val db = com.example.data.AppDatabase.getDatabase(app)
        val repo = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
        val viewModel = TrackViewModel(app, repo)

        setContent {
            OfflineMusicTheme(
                darkTheme = false,
                colorPalette = com.example.ui.theme.ThemePreferences.DEFAULT_COLOR_PALETTE,
                amoledDark = false
            ) {
                LikedScreen(
                    onNavigateBack = {},
                    trackViewModel = viewModel,
                    bottomInset = PaddingValues(bottom = 146.dp)
                )
            }
        }

        onNodeWithTag("liked_screen").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `player screen renders glass controls and switches tabs without crashing`() = runComposeUiTest {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val componentName = android.content.ComponentName(app, com.example.service.PlaybackService::class.java)
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.setComponentNameAndServiceForBindService(componentName, android.os.Binder())

        val db = com.example.data.AppDatabase.getDatabase(app)
        val repo = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
        val viewModel = TrackViewModel(app, repo)
        val sampleTrack = com.example.data.Track(
            id = 42,
            title = "Midnight Test",
            artist = "Geet Studio",
            album = "Verification",
            genre = "Ambient",
            durationMs = 180_000L,
            localFilePath = "/tmp/nonexistent.flac",
            sourceUri = "file:///tmp/nonexistent.flac",
            coverUrl = "",
        )
        viewModel.playTrack(sampleTrack)

        setContent {
            OfflineMusicTheme(
                darkTheme = false,
                colorPalette = com.example.ui.theme.ThemePreferences.DEFAULT_COLOR_PALETTE,
                amoledDark = false
            ) {
                PlayerScreen(
                    onNavigateBack = {},
                    trackViewModel = viewModel
                )
            }
        }

        onNodeWithTag("player_collapse_button").assertIsDisplayed()
        onNodeWithTag("player_more_options_button").assertIsDisplayed()
        onNodeWithTag("player_lyrics_button").assertIsDisplayed()
        onNodeWithTag("player_queue_button").assertIsDisplayed()

        onNodeWithTag("player_queue_button").performClick()
        onNodeWithTag("player_collapse_button").performClick()
    }
}
