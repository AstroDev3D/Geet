package com.example

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LocalGeetSettings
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
import com.example.ui.components.AppFloatingNavBar
import com.example.ui.components.GlassStyle
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.NavItemData
import com.example.ui.components.SolarIcons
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
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion

/**
 * iOS 26 / Apple Music-aligned root layout shell for GEET:
 * - Double-graphicsLayer + continuous [layerBackdrop] pipeline (zero scroll freeze) so floating
 *   Liquid Glass chrome refracts scrolling album art in real time.
 * - Gentle progressive bottom edge fade (max 0.44f alpha) that protects contrast without
 *   suffocating backdrop refraction.
 * - Split floating tab capsule + detached circular Search island, minimizing inline alongside
 *   [FloatingMiniPlayer] on downward scroll (`tabBarMinimizeBehavior`).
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
    onSearchClick: (() -> Unit)?,
    isNavMinimized: Boolean,
    onExpandNav: () -> Unit,
    reduceBlur: Boolean,
    contentModifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val geetSettings = LocalGeetSettings.current
    val playerNavigationGap = 10.dp
    val navbarHeight = 66.dp
    val miniPlayerHeight = if (geetSettings.compactMiniPlayer) 56.dp else 60.dp
    val bottomMargin = 6.dp

    val bottomInsetHeight = when {
        bottomNavVisible && miniPlayerVisible ->
            systemBottomInset + bottomMargin + navbarHeight + playerNavigationGap + miniPlayerHeight + 20.dp
        bottomNavVisible ->
            systemBottomInset + bottomMargin + navbarHeight + 20.dp
        miniPlayerVisible ->
            systemBottomInset + bottomMargin + miniPlayerHeight + 20.dp
        else ->
            systemBottomInset
    }
    val bottomInset = PaddingValues(bottom = bottomInsetHeight)
    val baseBg = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Main screen content inside double-graphicsLayer + continuous live backdrop capture
        val backdropModifier = if (captureBackdropEnabled && appBackdrop != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer()
                .layerBackdrop(
                    backdrop = appBackdrop,
                    frozen = isBackdropFrozen,
                )
                .graphicsLayer()
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = backdropModifier.then(contentModifier)) {
            content(bottomInset)
        }

        // 2. Pear Music scroll-edge effects: content dissolves cleanly under status bar and floating chrome
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(baseBg, baseBg.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
        if (miniPlayerVisible || bottomNavVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(systemBottomInset + 110.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, baseBg.copy(alpha = 0.35f), baseBg.copy(alpha = 0.60f))
                        )
                    )
            )
        }

        // 3. Split Liquid Glass tab bar + detached Search island + inline scroll minimization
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
            isMinimized = isNavMinimized,
            onExpandBar = onExpandNav,
            onSearchClick = onSearchClick,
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
                .padding(horizontal = 18.dp)
                .padding(bottom = systemBottomInset + bottomMargin),
        )

        // 4. Morphing BottomSheetPlayer (elevates above bars as soon as progress > 0f)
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
            val settingsLoaded by settingsRepository.isLoaded.collectAsStateWithLifecycle()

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
            val reduceAnimationsPref by themePreferences.reduceAnimations.collectAsStateWithLifecycle()

            val systemReduceMotion = remember {
                runCatching {
                    Settings.Global.getFloat(
                        applicationContext.contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f,
                    ) == 0f
                }.getOrDefault(false)
            }
            val reduceMotion = reduceAnimationsPref || systemReduceMotion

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
                // Prevent cold-start defaultStartTab DataStore race by holding background briefly
                if (!settingsLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )
                    return@OfflineMusicTheme
                }

                val baseBg = MaterialTheme.colorScheme.background
                val appBackdrop = rememberLayerBackdrop(
                    onDraw = remember(baseBg) {
                        {
                            drawRect(baseBg)
                            drawContent()
                        }
                    }
                )
                val backdropFreeze = rememberBackdropFreeze(settleWindowMs = 0L)
                val floatingNavScrollConnection = rememberFloatingTabBarScrollConnection()
                var librarySearchRequestId by remember { mutableStateOf(0) }

                val captureBackdropEnabled = glassAllowed &&
                    glassConfig.anyComponentEnabled &&
                    glassConfig.style != GlassStyle.TRANSPARENT

                CompositionLocalProvider(
                    LocalGeetSettings provides geetSettings,
                    LocalGlassEffectConfig provides glassConfig,
                    LocalAppBackdrop provides if (captureBackdropEnabled) appBackdrop else null,
                    LocalReduceMotion provides reduceMotion,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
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

                        // Primary capsule tabs consolidated to 3 core destinations (iOS 26 IA)
                        val primaryRoutes = remember {
                            setOf("home", "downloaded", "playlists")
                        }
                        // Keep tab bar visible on drill-downs (playlist/{playlistId}, liked, recent) per HIG
                        val hiddenBarRoutes = remember {
                            setOf("player", "settings", "welcome")
                        }
                        val showBottomBar = currentRoute !in hiddenBarRoutes
                        val isMiniPlayerRoute = currentRoute !in hiddenBarRoutes
                        val showMiniPlayer = currentTrack != null && isMiniPlayerRoute

                        // Map drill-down routes to their logical parent tab inside the capsule
                        val highlightedTabRoute = when {
                            currentRoute == "downloaded" || currentRoute == "liked" || currentRoute == "recent" -> "downloaded"
                            currentRoute.startsWith("playlist/") || currentRoute == "playlists" -> "playlists"
                            else -> currentRoute
                        }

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
                                    selectedIconRes = SolarIcons.HomeBold,
                                    unselectedIconRes = SolarIcons.HomeBold,
                                ),
                                NavItemData(
                                    label = "Library",
                                    route = "downloaded",
                                    selectedIconRes = SolarIcons.LibraryBold,
                                    unselectedIconRes = SolarIcons.LibraryBold,
                                ),
                                NavItemData(
                                    label = "Playlists",
                                    route = "playlists",
                                    selectedIconRes = SolarIcons.PlaylistBold,
                                    unselectedIconRes = SolarIcons.PlaylistBold,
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
                                currentRoute = highlightedTabRoute,
                                onNavigateTab = navigateToPrimaryTab,
                                onSearchClick = {
                                    librarySearchRequestId++
                                    navigateToPrimaryTab("downloaded")
                                },
                                isNavMinimized = floatingNavScrollConnection.isScrollingDown,
                                onExpandNav = { floatingNavScrollConnection.reset() },
                                reduceBlur = reduceBlur,
                                contentModifier = Modifier
                                    .nestedScroll(backdropFreeze.connection)
                                    .nestedScroll(floatingNavScrollConnection),
                            ) { bottomInset ->
                                NavHost(
                                    navController = navController,
                                    startDestination = startDest,
                                    enterTransition = {
                                        when {
                                            reduceMotion -> fadeIn(tween(Motion.ReducedMotionFadeMs))
                                            targetState.destination.route in primaryRoutes &&
                                                initialState.destination.route in primaryRoutes -> fadeIn(Motion.appear())
                                            else -> slideInHorizontally(Motion.push()) { it }
                                        }
                                    },
                                    exitTransition = {
                                        when {
                                            reduceMotion -> fadeOut(tween(Motion.ReducedMotionFadeMs))
                                            targetState.destination.route in primaryRoutes &&
                                                initialState.destination.route in primaryRoutes -> fadeOut(Motion.appear())
                                            else -> slideOutHorizontally(Motion.push()) {
                                                Motion.parallaxOffset(it)
                                            } + fadeOut(Motion.push(), targetAlpha = Motion.PushDimAlpha)
                                        }
                                    },
                                    popEnterTransition = {
                                        when {
                                            reduceMotion -> fadeIn(tween(Motion.ReducedMotionFadeMs))
                                            targetState.destination.route in primaryRoutes &&
                                                initialState.destination.route in primaryRoutes -> fadeIn(Motion.appear())
                                            else -> slideInHorizontally(Motion.push()) {
                                                Motion.parallaxOffset(it)
                                            } + fadeIn(Motion.push(), initialAlpha = Motion.PushDimAlpha)
                                        }
                                    },
                                    popExitTransition = {
                                        when {
                                            reduceMotion -> fadeOut(tween(Motion.ReducedMotionFadeMs))
                                            targetState.destination.route in primaryRoutes &&
                                                initialState.destination.route in primaryRoutes -> fadeOut(Motion.appear())
                                            else -> slideOutHorizontally(Motion.push()) { it }
                                        }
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
                                            onNavigateToLiked = { navController.navigate("liked") },
                                            onNavigateToRecent = { navController.navigate("recent") },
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
                                            searchTriggerId = librarySearchRequestId,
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
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                    composable("recent") {
                                        RecentScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel,
                                            bottomInset = bottomInset,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    var launchFinished by remember { mutableStateOf(false) }
                    if (!launchFinished) {
                        com.example.ui.launch.GeetLaunchOverlay(
                            ready = settingsLoaded,
                            onFinished = { launchFinished = true },
                        )
                    }
                    }
                }
            }
        }
    }
}
