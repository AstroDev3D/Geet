package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.DownloadedScreen
import com.example.ui.HomeScreen
import com.example.ui.LikedScreen
import com.example.ui.OnboardingScreen
import com.example.ui.PlayerScreen
import com.example.ui.PlaylistDetailScreen
import com.example.ui.PlaylistsScreen
import com.example.ui.RecentScreen
import com.example.ui.SettingsScreen
import com.example.ui.TrackViewModel
import com.example.ui.TrackViewModelFactory
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LocalGeetSettings
import com.example.ui.components.AppFloatingNavBar
import com.example.ui.components.GlassEffectConfig
import com.example.ui.components.GlassStyle
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.NavItemData
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberBackdropFreeze
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberNavTransitionFreeze
import com.example.ui.components.isGlassAllowed
import com.example.ui.components.rememberFloatingTabBarScrollConnection
import com.example.ui.player.BottomSheetPlayer
import com.example.ui.player.FloatingMiniPlayer
import com.example.ui.player.InstallPlayerMorphLayers
import com.example.ui.player.PlayerSheetState
import com.example.ui.player.rememberPlayerLayoutRegistry
import com.example.ui.player.rememberPlayerSheetState
import com.example.ui.theme.OfflineMusicTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.utils.Motion

/**
 * BeatWave-structured root layout shell for GEET:
 * - Isolates the scrollable screen tree inside BeatWave's double-graphicsLayer + [layerBackdrop]
 *   pipeline so floating glass chrome samples live content without idle redraw loops.
 * - Renders a progressive Apple Music / BeatWave bottom scrim for contrast behind the bar.
 * - Hosts [AppFloatingNavBar] (with docked [FloatingMiniPlayer]) stationary at the bottom while
 *   [BottomSheetPlayer] elevates above it (`zIndex(1f)`) and morphs smoothly out of the pill.
 */
@Composable
fun GeetBottomPlayerLayout(
    miniPlayerVisible: Boolean,
    bottomNavVisible: Boolean,
    systemBottomInset: Dp,
    captureBackdropEnabled: Boolean,
    appBackdrop: LayerBackdrop?,
    isBackdropFrozen: () -> Boolean,
    playerSheetState: PlayerSheetState,
    trackViewModel: TrackViewModel,
    navItems: List<NavItemData>,
    currentRoute: String?,
    onNavigateTab: (String) -> Unit,
    reduceBlur: Boolean,
    contentModifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val geetSettings = LocalGeetSettings.current
    val playerNavigationGap = 8.dp
    val navbarHeight = 68.dp
    val miniPlayerHeight = if (geetSettings.compactMiniPlayer) 56.dp else 64.dp
    val bottomMargin = 8.dp

    val bottomInsetHeight = when {
        bottomNavVisible && miniPlayerVisible ->
            systemBottomInset + bottomMargin + navbarHeight + playerNavigationGap + miniPlayerHeight + 14.dp
        bottomNavVisible ->
            systemBottomInset + bottomMargin + navbarHeight + 14.dp
        miniPlayerVisible ->
            systemBottomInset + bottomMargin + miniPlayerHeight + 14.dp
        else ->
            systemBottomInset
    }
    val bottomInset = PaddingValues(bottom = bottomInsetHeight)
    val baseBg = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Main screen content wrapped with BeatWave's OUTER + INNER graphicsLayer isolation
        val backdropModifier = if (captureBackdropEnabled && appBackdrop != null) {
            Modifier
                .fillMaxSize()
                // OUTER layer: isolates content from sibling redraws (mini player progress ticks)
                .graphicsLayer()
                .layerBackdrop(
                    backdrop = appBackdrop,
                    frozen = isBackdropFrozen,
                )
                // INNER layer: caches screen subtree as ONE RenderNode for fast backdrop record()
                .graphicsLayer()
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = backdropModifier.then(contentModifier)) {
            content(bottomInset)
        }

        // 2. BeatWave / Apple Music progressive bottom contrast scrim
        if (miniPlayerVisible || bottomNavVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height((bottomInsetHeight + 28.dp).coerceAtMost(220.dp))
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.35f to baseBg.copy(alpha = 0.16f),
                            0.60f to baseBg.copy(alpha = 0.42f),
                            0.85f to baseBg.copy(alpha = 0.72f),
                            1.00f to baseBg.copy(alpha = 0.94f),
                        )
                    )
            )
        }

        // 3. BeatWave AppFloatingNavBar + docked FloatingMiniPlayer accessory (held stationary during morph)
        AppFloatingNavBar(
            items = navItems,
            currentRoute = currentRoute,
            onNavigate = { route ->
                if (playerSheetState.isExpanded) {
                    playerSheetState.collapseSoft { trackViewModel.dismissPlayerBottomSheet() }
                }
                onNavigateTab(route)
            },
            showNavigationBar = bottomNavVisible,
            showPlayerAccessory = miniPlayerVisible,
            isReducedTransparency = reduceBlur,
            backdropFrozen = isBackdropFrozen,
            playerAccessory = {
                FloatingMiniPlayer(
                    trackViewModel = trackViewModel,
                    onExpandPlayer = {
                        trackViewModel.showPlayerBottomSheet()
                        playerSheetState.expandSoft()
                    },
                    sheetState = playerSheetState,
                    backdropFrozen = isBackdropFrozen,
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp)
                .padding(bottom = systemBottomInset + bottomMargin),
        )

        // 4. BeatWave morphing BottomSheetPlayer (elevates above bars as soon as progress > 0f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (playerSheetState.isPlayerAboveBars) 1f else 0f),
        ) {
            BottomSheetPlayer(
                sheetState = playerSheetState,
                trackViewModel = trackViewModel,
                onDismissed = { trackViewModel.dismissPlayerBottomSheet() },
            )
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePreferences = remember { ThemePreferences(applicationContext) }
            val settingsRepository = remember { GeetSettingsRepository.getInstance(applicationContext) }
            val geetSettings by settingsRepository.settings.collectAsStateWithLifecycle()

            val themeViewModel: ThemeViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return ThemeViewModel(themePreferences) as T
                }
            })
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()
            val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
            val reduceBlur by themePreferences.reduceBlur.collectAsStateWithLifecycle()

            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val glassConfig = remember(geetSettings, reduceBlur) {
                geetSettings.toGlassEffectConfig(reduceBlurOverride = reduceBlur)
            }
            val glassAllowed = isGlassAllowed()

            OfflineMusicTheme(
                darkTheme = isDarkTheme,
                colorPalette = colorPalette,
                amoledDark = amoledTheme,
                fontFamily = geetSettings.appFontFamily,
            ) {
                val baseBg = MaterialTheme.colorScheme.background
                val appBackdrop = rememberLayerBackdrop(
                    onDraw = remember(baseBg) {
                        {
                            drawRect(baseBg)
                            drawContent()
                        }
                    }
                )
                val backdropFreeze = rememberBackdropFreeze()
                val floatingNavScrollConnection = rememberFloatingTabBarScrollConnection()

                val captureBackdropEnabled = glassAllowed &&
                    glassConfig.anyComponentEnabled &&
                    glassConfig.style != GlassStyle.TRANSPARENT

                CompositionLocalProvider(
                    LocalGeetSettings provides geetSettings,
                    LocalGlassEffectConfig provides glassConfig,
                    LocalAppBackdrop provides if (captureBackdropEnabled) appBackdrop else null,
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        val app = application
                        val trackViewModel: TrackViewModel = viewModel(
                            factory = remember {
                                val db = com.example.data.AppDatabase.getDatabase(applicationContext)
                                val repository = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
                                TrackViewModelFactory(app, repository)
                            }
                        )

                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val startDest = remember { geetSettings.defaultStartTab.route }
                        val currentRoute = navBackStackEntry?.destination?.route ?: startDest

                        val navTransitionFreeze = rememberNavTransitionFreeze(currentRoute = currentRoute)

                        val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
                        val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()

                        val playerSheetState = rememberPlayerSheetState(initialExpanded = false)
                        val playerLayoutRegistry = rememberPlayerLayoutRegistry()

                        // Keep ViewModel sheet flag and continuous BeatWave morph state strictly synchronized
                        LaunchedEffect(showPlayerBottomSheet, currentTrack?.id) {
                            if (currentTrack == null) {
                                playerSheetState.snapCollapsed()
                                if (showPlayerBottomSheet) {
                                    trackViewModel.dismissPlayerBottomSheet()
                                }
                            } else if (showPlayerBottomSheet && !playerSheetState.isExpanded && !playerSheetState.isDragging) {
                                playerSheetState.expandSoft()
                            } else if (!showPlayerBottomSheet && !playerSheetState.isCollapsed && !playerSheetState.isDragging) {
                                playerSheetState.collapseSoft()
                            }
                        }

                        val primaryRoutes = remember {
                            setOf("home", "downloaded", "playlists", "liked", "recent")
                        }
                        val showBottomBar = currentRoute in primaryRoutes
                        val isMiniPlayerRoute = currentRoute != "player" &&
                            currentRoute != "settings" &&
                            currentRoute != "welcome" &&
                            currentRoute != "artist_selection"
                        val showMiniPlayer = currentTrack != null && isMiniPlayerRoute

                        val sysBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                        val backdropFrozenProvider = remember(backdropFreeze, navTransitionFreeze, playerSheetState) {
                            {
                                backdropFreeze.frozen() ||
                                    navTransitionFreeze.frozen() ||
                                    playerSheetState.isPlayerAboveBars
                            }
                        }

                        val navItems = remember {
                            listOf(
                                NavItemData(
                                    label = "Home",
                                    route = "home",
                                    selectedIconRes = com.example.ui.components.SolarIcons.HomeBold,
                                    unselectedIconRes = com.example.ui.components.SolarIcons.HomeLinear,
                                ),
                                NavItemData(
                                    label = "Library",
                                    route = "downloaded",
                                    selectedIconRes = com.example.ui.components.SolarIcons.LibraryBold,
                                    unselectedIconRes = com.example.ui.components.SolarIcons.LibraryLinear,
                                ),
                                NavItemData(
                                    label = "Playlists",
                                    route = "playlists",
                                    selectedIconRes = com.example.ui.components.SolarIcons.PlaylistBold,
                                    unselectedIconRes = com.example.ui.components.SolarIcons.PlaylistLinear,
                                ),
                                NavItemData(
                                    label = "Liked",
                                    route = "liked",
                                    selectedIconRes = com.example.ui.components.SolarIcons.HeartBold,
                                    unselectedIconRes = com.example.ui.components.SolarIcons.HeartLinear,
                                ),
                                NavItemData(
                                    label = "Recent",
                                    route = "recent",
                                    selectedIconRes = com.example.ui.components.SolarIcons.HistoryBold,
                                    unselectedIconRes = com.example.ui.components.SolarIcons.HistoryLinear,
                                ),
                            )
                        }

                        val navigateToPrimaryTab: (String) -> Unit = remember(navController, floatingNavScrollConnection) {
                            { route ->
                                floatingNavScrollConnection.reset()
                                if (navController.currentDestination?.route != route) {
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }

                        InstallPlayerMorphLayers(
                            sheetState = playerSheetState,
                            registry = playerLayoutRegistry,
                            coverUrl = currentTrack?.coverUrl,
                            trackTitle = currentTrack?.title,
                        ) {
                            GeetBottomPlayerLayout(
                                miniPlayerVisible = showMiniPlayer,
                                bottomNavVisible = showBottomBar,
                                systemBottomInset = sysBottom,
                                captureBackdropEnabled = captureBackdropEnabled,
                                appBackdrop = appBackdrop,
                                isBackdropFrozen = backdropFrozenProvider,
                                playerSheetState = playerSheetState,
                                trackViewModel = trackViewModel,
                                navItems = navItems,
                                currentRoute = currentRoute,
                                onNavigateTab = navigateToPrimaryTab,
                                reduceBlur = reduceBlur,
                                contentModifier = Modifier
                                    .nestedScroll(backdropFreeze.connection)
                                    .nestedScroll(floatingNavScrollConnection),
                            ) { bottomInset ->
                                NavHost(
                                    navController = navController,
                                    startDestination = startDest,
                                    enterTransition = {
                                        if (targetState.destination.route in primaryRoutes &&
                                            initialState.destination.route in primaryRoutes
                                        ) {
                                            fadeIn(Motion.appear())
                                        } else {
                                            slideInHorizontally(Motion.push()) { it }
                                        }
                                    },
                                    exitTransition = {
                                        if (targetState.destination.route in primaryRoutes &&
                                            initialState.destination.route in primaryRoutes
                                        ) {
                                            fadeOut(Motion.appear())
                                        } else {
                                            slideOutHorizontally(Motion.push()) {
                                                Motion.parallaxOffset(it)
                                            } + fadeOut(Motion.push(), targetAlpha = Motion.PushDimAlpha)
                                        }
                                    },
                                    popEnterTransition = {
                                        fadeIn(Motion.appear())
                                    },
                                    popExitTransition = {
                                        fadeOut(Motion.appear())
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    composable("welcome") {
                                        OnboardingScreen(
                                            onNavigateNext = {
                                                navController.navigate("home") {
                                                    popUpTo("welcome") { inclusive = true }
                                                }
                                            }
                                        )
                                    }
                                    composable("settings") {
                                        SettingsScreen(
                                            themeViewModel = themeViewModel,
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel,
                                        )
                                    }
                                    composable("home") {
                                        HomeScreen(
                                            onNavigateToSettings = { navController.navigate("settings") },
                                            onNavigateToDownloaded = { navigateToPrimaryTab("downloaded") },
                                            onNavigateToPlaylists = { navigateToPrimaryTab("playlists") },
                                            onNavigateToLiked = { navigateToPrimaryTab("liked") },
                                            onNavigateToRecent = { navigateToPrimaryTab("recent") },
                                            trackViewModel = trackViewModel,
                                            themeViewModel = themeViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                    composable("downloaded") {
                                        DownloadedScreen(
                                            onNavigateBack = { navigateToPrimaryTab("home") },
                                            onNavigateToSettings = { navController.navigate("settings") },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                    composable("playlists") {
                                        PlaylistsScreen(
                                            onNavigateBack = { navigateToPrimaryTab("home") },
                                            onNavigateToPlaylist = { id -> navController.navigate("playlist/$id") },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                    composable("playlist/{playlistId}") { backStackEntry ->
                                        val playlistId = backStackEntry.arguments?.getString("playlistId")?.toLongOrNull()
                                        if (playlistId != null) {
                                            PlaylistDetailScreen(
                                                playlistId = playlistId,
                                                onNavigateBack = { navController.popBackStack() },
                                                trackViewModel = trackViewModel,
                                                bottomInset = bottomInset,
                                            )
                                        }
                                    }
                                    composable("player") {
                                        PlayerScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel,
                                        )
                                    }
                                    composable("liked") {
                                        LikedScreen(
                                            onNavigateBack = { navigateToPrimaryTab("home") },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                    composable("recent") {
                                        RecentScreen(
                                            onNavigateBack = { navigateToPrimaryTab("home") },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
