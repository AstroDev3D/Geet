package com.example

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.example.ui.components.GlassStyle
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.NavItemData
import com.example.ui.components.PearBottomChrome
import com.example.ui.components.SolarIcons
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberBackdropFreeze
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberNavTransitionFreeze
import com.example.ui.components.isGlassAllowed
import com.example.ui.components.rememberFloatingTabBarScrollConnection
import com.example.ui.launch.GeetLaunchOverlay
import com.example.ui.player.BottomSheetPlayer
import com.example.ui.glass.glassSource
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.player.FloatingMiniPlayer
import com.example.ui.player.InstallPlayerMorphLayers
import com.example.ui.player.LocalPearMenuController
import com.example.ui.player.PlayerContextMenuLayer
import com.example.ui.player.rememberPlayerLayoutRegistry
import com.example.ui.player.rememberPlayerMenuController
import com.example.ui.player.rememberPlayerSheetState
import com.example.ui.theme.AppTheme
import com.example.ui.theme.OfflineMusicTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import com.example.util.AppIconSwitcher
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val ROUTE_TABS = "tabs"

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        AppIconSwitcher.repairOnStart(this)
    }

    override fun onStop() {
        super.onStop()
        AppIconSwitcher.applyAfterLeaving(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePreferences = remember { ThemePreferences.getInstance(applicationContext) }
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

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            var systemReduceMotion by remember {
                mutableStateOf(
                    runCatching {
                        Settings.Global.getFloat(
                            applicationContext.contentResolver,
                            Settings.Global.ANIMATOR_DURATION_SCALE,
                            1f,
                        ) == 0f
                    }.getOrDefault(false),
                )
            }
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        systemReduceMotion = runCatching {
                            Settings.Global.getFloat(
                                applicationContext.contentResolver,
                                Settings.Global.ANIMATOR_DURATION_SCALE,
                                1f,
                            ) == 0f
                        }.getOrDefault(false)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val reduceMotion = reduceAnimationsPref || systemReduceMotion
            val animSpeed = if (reduceMotion) 1f else geetSettings.animationSpeed

            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val isMaterialMode = geetSettings.appAppearance == com.example.data.settings.AppAppearance.MATERIAL
            val glassConfig = remember(geetSettings, reduceBlur, isMaterialMode) {
                geetSettings.toGlassEffectConfig(reduceBlurOverride = reduceBlur || isMaterialMode)
            }
            val glassAllowed = isGlassAllowed()
            val mornyeAccentColor = if (geetSettings.mornyeStyleEnabled && geetSettings.mornyeUseCustomAccent) {
                geetSettings.mornyeAccent.colorFor(isDarkTheme)
            } else {
                null
            }
            val materialUseDynamic = colorPalette == ThemePreferences.DEFAULT_COLOR_PALETTE && !geetSettings.mornyeUseCustomAccent
            val materialSeedColor = if (geetSettings.mornyeUseCustomAccent) {
                geetSettings.mornyeAccent.colorFor(isDarkTheme)
            } else {
                com.example.ui.theme.findPaletteInfo(colorPalette)?.primary
            }

            OfflineMusicTheme(
                darkTheme = isDarkTheme,
                colorPalette = colorPalette,
                amoledDark = amoledTheme,
                fontFamily = geetSettings.appFontFamily,
                appAppearance = geetSettings.appAppearance,
                mornyeStyleEnabled = geetSettings.mornyeStyleEnabled,
                mornyeAccentOverride = mornyeAccentColor,
                materialUseDynamic = materialUseDynamic,
                materialSeedColor = materialSeedColor,
            ) {
                if (!settingsLoaded) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    return@OfflineMusicTheme
                }

                val baseBg = MaterialTheme.colorScheme.background
                val currentBaseBg by rememberUpdatedState(baseBg)
                val appBackdrop = rememberLayerBackdrop(
                    onDraw = remember {
                        {
                            drawRect(currentBaseBg)
                            drawContent()
                        }
                    }
                )
                val backdropFreeze = rememberBackdropFreeze(settleWindowMs = 0L)
                val floatingNavScrollConnection = rememberFloatingTabBarScrollConnection()
                val rootMenuController = rememberPlayerMenuController()
                val rootMenuBackdrop = rememberGlassBackdrop()
                val appDark = AppTheme.colors.isDark
                var librarySearchRequestId by remember { mutableIntStateOf(0) }
                var libraryResetRequestId by remember { mutableIntStateOf(0) }
                var libraryGroupNavRequest by remember { mutableStateOf<com.example.ui.LibraryGroupNavRequest?>(null) }
                var libraryGroupNavSeq by remember { mutableIntStateOf(0) }
                var subRouteOriginTab by remember { mutableIntStateOf(0) }
                val scope = rememberCoroutineScope()

                val captureBackdropEnabled = if (isMaterialMode) {
                    glassAllowed && !reduceBlur
                } else {
                    glassAllowed &&
                        glassConfig.anyComponentEnabled &&
                        glassConfig.style != GlassStyle.TRANSPARENT
                }

                CompositionLocalProvider(
                    LocalGeetSettings provides geetSettings,
                    LocalGlassEffectConfig provides glassConfig,
                    LocalAppBackdrop provides if (captureBackdropEnabled) appBackdrop else null,
                    LocalReduceMotion provides reduceMotion,
                    LocalAnimationSpeed provides animSpeed,
                    LocalPearMenuController provides rootMenuController,
                ) {
                    val rootContent: @Composable () -> Unit = {
                    Box(Modifier.fillMaxSize()) {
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
                            androidx.compose.runtime.DisposableEffect(lifecycleOwner, trackViewModel) {
                                trackViewModel.setAppForeground(
                                    lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED),
                                )
                                val fgObserver = androidx.lifecycle.LifecycleEventObserver { _, event ->
                                    when (event) {
                                        Lifecycle.Event.ON_START -> trackViewModel.setAppForeground(true)
                                        Lifecycle.Event.ON_STOP -> trackViewModel.setAppForeground(false)
                                        else -> Unit
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(fgObserver)
                                onDispose {
                                    lifecycleOwner.lifecycle.removeObserver(fgObserver)
                                    trackViewModel.setAppForeground(false)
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

                            val initialTabIndex = remember {
                                when (geetSettings.defaultStartTab.route) {
                                    "downloaded" -> 1
                                    "playlists" -> 2
                                    else -> 0
                                }
                            }
                            val pagerState = rememberPagerState(initialPage = initialTabIndex) { navItems.size }

                            val navController = rememberNavController()
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TABS
                            val isOnSubRoute = currentRoute != ROUTE_TABS
                            val navTransitionFreeze = rememberNavTransitionFreeze(currentRoute = currentRoute)

                            val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
                            val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()

                            val playerSheetState = rememberPlayerSheetState(initialExpanded = false)
                            val playerLayoutRegistry = rememberPlayerLayoutRegistry()

                            LaunchedEffect(pagerState) {
                                snapshotFlow { pagerState.currentPage }.collect {
                                    floatingNavScrollConnection.reset()
                                }
                            }
                            LaunchedEffect(currentRoute) {
                                floatingNavScrollConnection.reset()
                                if (currentRoute == ROUTE_TABS) {
                                    subRouteOriginTab = pagerState.currentPage
                                }
                            }
                            LaunchedEffect(currentTrack) {
                                if (currentTrack == null) floatingNavScrollConnection.reset()
                            }

                            LaunchedEffect(showPlayerBottomSheet, currentTrack?.id) {
                                if (currentTrack == null) {
                                    playerSheetState.snapCollapsed()
                                    if (showPlayerBottomSheet) trackViewModel.dismissPlayerBottomSheet()
                                } else if (showPlayerBottomSheet && !playerSheetState.isExpanded && !playerSheetState.isDragging) {
                                    playerSheetState.expandSoft()
                                } else if (!showPlayerBottomSheet && !playerSheetState.isCollapsed && !playerSheetState.isDragging) {
                                    playerSheetState.collapseSoft()
                                }
                            }

                            val hiddenBarRoutes = remember { setOf("player", "settings", "welcome") }
                            val showBottomBar = currentRoute !in hiddenBarRoutes
                            val showMiniPlayer = currentTrack != null && currentRoute !in hiddenBarRoutes

                            val sysBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val bottomMargin = if (isMaterialMode) 8.dp else 6.dp
                            val miniH = if (isMaterialMode) 60.dp else 58.dp
                            val bottomInsetHeight = when {
                                showBottomBar && showMiniPlayer -> sysBottom + bottomMargin + 64.dp + 8.dp + miniH + 20.dp
                                showBottomBar -> sysBottom + bottomMargin + 64.dp + 20.dp
                                showMiniPlayer -> sysBottom + bottomMargin + miniH + 20.dp
                                else -> sysBottom
                            }
                            val bottomInset = PaddingValues(bottom = bottomInsetHeight)

                            val backdropFrozenProvider = remember(backdropFreeze, navTransitionFreeze, playerSheetState) {
                                {
                                    backdropFreeze.frozen() ||
                                        navTransitionFreeze.frozen() ||
                                        playerSheetState.isPlayerAboveBars
                                }
                            }

                            val selectTabInternal: (Int, Boolean) -> Unit = { index, resetLibrary ->
                                val safeIndex = index.coerceIn(0, navItems.lastIndex)
                                val liveRoute = navController.currentDestination?.route ?: ROUTE_TABS
                                val leavingSubRoute = liveRoute != ROUTE_TABS
                                if (playerSheetState.isExpanded) {
                                    playerSheetState.collapseSoft { trackViewModel.dismissPlayerBottomSheet() }
                                }
                                if (safeIndex == 1 && resetLibrary) {
                                    libraryResetRequestId++
                                }
                                floatingNavScrollConnection.reset()
                                subRouteOriginTab = safeIndex
                                if (leavingSubRoute) {
                                    scope.launch {
                                        pagerState.scrollToPage(safeIndex)
                                    }
                                    navController.popBackStack(ROUTE_TABS, inclusive = false)
                                } else {
                                    scope.launch {
                                        if (reduceMotion) pagerState.scrollToPage(safeIndex)
                                        else pagerState.animateScrollToPage(
                                            safeIndex,
                                            animationSpec = if (isMaterialMode) Motion.materialTabSpring(animSpeed) else Motion.pearTabSpring(animSpeed),
                                        )
                                    }
                                }
                            }
                            val selectTab: (Int) -> Unit = { selectTabInternal(it, true) }

                            val previewTab: (Int) -> Unit = { index ->
                                val liveRoute = navController.currentDestination?.route ?: ROUTE_TABS
                                if (liveRoute == ROUTE_TABS) {
                                    val safeIndex = index.coerceIn(0, navItems.lastIndex)
                                    scope.launch {
                                        if (reduceMotion) pagerState.scrollToPage(safeIndex)
                                        else pagerState.animateScrollToPage(
                                            safeIndex,
                                            animationSpec = if (isMaterialMode) Motion.materialTabSpring(animSpeed) else Motion.pearTabSpring(animSpeed),
                                        )
                                    }
                                }
                            }

                            val safePopBackStack: () -> Unit = {
                                val entry = navController.currentBackStackEntry
                                if (entry?.destination?.route != ROUTE_TABS &&
                                    entry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
                                ) {
                                    navController.popBackStack()
                                }
                            }

                            BackHandler(enabled = currentRoute == ROUTE_TABS && pagerState.currentPage != 0 && !playerSheetState.isExpanded) {
                                selectTab(0)
                            }

                            com.example.ui.material.SnowfallHost(
                                enabled = isMaterialMode && geetSettings.holidaySnowEnabled,
                            ) {
                            InstallPlayerMorphLayers(
                                sheetState = playerSheetState,
                                registry = playerLayoutRegistry,
                                coverUrl = currentTrack?.coverUrl,
                                trackTitle = currentTrack?.title,
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val mp = playerSheetState.progress
                                                val s = if (isMaterialMode && mp > 0.001f) {
                                                    com.example.ui.player.PlayerMorphMath.backgroundRecedeScale(mp)
                                                } else {
                                                    1f
                                                }
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .glassSource(
                                                backdrop = rootMenuBackdrop,
                                                background = baseBg,
                                                enabled = { rootMenuController.isOverlayVisible },
                                            ),
                                    ) {
                                        // 1. Content + live continuous backdrop capture (disabled on hidden-bar routes like Settings/Player)
                                        val backdropModifier = if (captureBackdropEnabled && (showBottomBar || showMiniPlayer)) {
                                            Modifier
                                                .fillMaxSize()
                                                .layerBackdrop(backdrop = appBackdrop, frozen = backdropFrozenProvider)
                                        } else {
                                            Modifier.fillMaxSize()
                                        }

                                        Box(
                                            backdropModifier
                                                .nestedScroll(backdropFreeze.connection)
                                                .nestedScroll(floatingNavScrollConnection),
                                        ) {
                                            NavHost(
                                                navController = navController,
                                                startDestination = ROUTE_TABS,
                                                enterTransition = {
                                                    if (isMaterialMode) Motion.materialPageEnter(forward = true, reduceMotion = reduceMotion, speed = animSpeed)
                                                    else Motion.pearPageEnter(forward = true, reduceMotion = reduceMotion, speed = animSpeed)
                                                },
                                                exitTransition = {
                                                    if (isMaterialMode) Motion.materialPageExit(forward = true, reduceMotion = reduceMotion, speed = animSpeed)
                                                    else Motion.pearPageExit(forward = true, reduceMotion = reduceMotion, speed = animSpeed)
                                                },
                                                popEnterTransition = {
                                                    if (isMaterialMode) Motion.materialPageEnter(forward = false, reduceMotion = reduceMotion, speed = animSpeed)
                                                    else Motion.pearPageEnter(forward = false, reduceMotion = reduceMotion, speed = animSpeed)
                                                },
                                                popExitTransition = {
                                                    if (isMaterialMode) Motion.materialPageExit(forward = false, reduceMotion = reduceMotion, speed = animSpeed)
                                                    else Motion.pearPageExit(forward = false, reduceMotion = reduceMotion, speed = animSpeed)
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                            // Primary tabs synced to active appearance motion (Regular: Mornye card morph; Material: 0.92 zoom-fade)
                                            composable(ROUTE_TABS) {
                                                HorizontalPager(
                                                    state = pagerState,
                                                    userScrollEnabled = false,
                                                    beyondViewportPageCount = navItems.size,
                                                    key = { it },
                                                    modifier = Modifier.fillMaxSize(),
                                                ) { page ->
                                                    Box(
                                                        Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer {
                                                                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                                                val d = abs(offset).coerceAtMost(1f)
                                                                if (isMaterialMode) {
                                                                    val s = 1f - 0.08f * d
                                                                    scaleX = s
                                                                    scaleY = s
                                                                    alpha = 1f - 0.65f * d
                                                                    clip = false
                                                                } else {
                                                                    val inFlight = (d * 2f).coerceAtMost(1f) * (1f - (d - 0.5f).coerceAtLeast(0f))
                                                                    val s = 1f - 0.08f * (d * 2f).coerceAtMost(1f)
                                                                    scaleX = s
                                                                    scaleY = s
                                                                    alpha = 1f - 0.42f * d
                                                                    if (d > 0.001f) {
                                                                        shape = RoundedCornerShape((32f * inFlight.coerceAtLeast(0.6f)).dp)
                                                                        clip = true
                                                                    } else {
                                                                        clip = false
                                                                    }
                                                                }
                                                            }
                                                            .background(baseBg),
                                                    ) {
                                                        when (page) {
                                                            0 -> HomeScreen(
                                                                onNavigateToSettings = { navController.navigate("settings") { launchSingleTop = true } },
                                                                onNavigateToDownloaded = { selectTab(1) },
                                                                onNavigateToPlaylists = { selectTab(2) },
                                                                onNavigateToLiked = {
                                                                    subRouteOriginTab = 0
                                                                    navController.navigate("liked") { launchSingleTop = true }
                                                                },
                                                                onNavigateToRecent = {
                                                                    subRouteOriginTab = 0
                                                                    navController.navigate("recent") { launchSingleTop = true }
                                                                },
                                                                onNavigateToPlaylist = { id ->
                                                                    subRouteOriginTab = 0
                                                                    navController.navigate("playlist/$id") { launchSingleTop = true }
                                                                },
                                                                trackViewModel = trackViewModel,
                                                                themeViewModel = themeViewModel,
                                                                bottomInset = bottomInset,
                                                            )
                                                            1 -> DownloadedScreen(
                                                                onNavigateBack = { selectTab(0) },
                                                                onNavigateToSettings = { navController.navigate("settings") { launchSingleTop = true } },
                                                                trackViewModel = trackViewModel,
                                                                bottomInset = bottomInset,
                                                                searchTriggerId = librarySearchRequestId,
                                                                resetTriggerId = libraryResetRequestId,
                                                                groupNavRequest = libraryGroupNavRequest,
                                                                onGroupNavConsumed = { libraryGroupNavRequest = null },
                                                            )
                                                            else -> PlaylistsScreen(
                                                                onNavigateBack = { selectTab(0) },
                                                                onNavigateToPlaylist = { id ->
                                                                    subRouteOriginTab = 2
                                                                    navController.navigate("playlist/$id") { launchSingleTop = true }
                                                                },
                                                                trackViewModel = trackViewModel,
                                                                bottomInset = bottomInset,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            composable("welcome") {
                                                OnboardingScreen(
                                                    onNavigateNext = {
                                                        navController.navigate(ROUTE_TABS) {
                                                            popUpTo("welcome") { inclusive = true }
                                                        }
                                                    }
                                                )
                                            }
                                            composable("settings") {
                                                SettingsScreen(
                                                    themeViewModel = themeViewModel,
                                                    onNavigateBack = safePopBackStack,
                                                    trackViewModel = trackViewModel,
                                                )
                                            }
                                            composable("playlist/{playlistId}") { backStackEntry ->
                                                val playlistId = backStackEntry.arguments?.getString("playlistId")?.toLongOrNull()
                                                if (playlistId != null) {
                                                    PlaylistDetailScreen(
                                                        playlistId = playlistId,
                                                        onNavigateBack = safePopBackStack,
                                                        trackViewModel = trackViewModel,
                                                        bottomInset = bottomInset,
                                                    )
                                                }
                                            }
                                            composable("player") {
                                                PlayerScreen(
                                                    onNavigateBack = safePopBackStack,
                                                    trackViewModel = trackViewModel,
                                                )
                                            }
                                            composable("liked") {
                                                LikedScreen(
                                                    onNavigateBack = safePopBackStack,
                                                    trackViewModel = trackViewModel,
                                                    bottomInset = bottomInset,
                                                )
                                            }
                                            composable("recent") {
                                                RecentScreen(
                                                    onNavigateBack = safePopBackStack,
                                                    trackViewModel = trackViewModel,
                                                    bottomInset = bottomInset,
                                                )
                                            }
                                        }
                                    }

                                    // 2. Scroll-edge dissolves
                                    Box(
                                        Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .background(Brush.verticalGradient(listOf(baseBg, baseBg.copy(alpha = 0.85f), Color.Transparent))),
                                    )
                                    if (showMiniPlayer || showBottomBar) {
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(sysBottom + 88.dp)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, baseBg.copy(alpha = 0.14f), baseBg.copy(alpha = 0.30f))
                                                    )
                                                ),
                                        )
                                    }

                                    // 3. Bottom chrome: Regular (Mornye smoked-glass) vs Material 3 Expressive floating bar
                                    if (isMaterialMode) {
                                        com.example.ui.components.ExpressiveNavigationBar(
                                            items = navItems,
                                            pagerState = pagerState,
                                            showNavigationBar = showBottomBar,
                                            showPlayerAccessory = showMiniPlayer,
                                            isMinimized = floatingNavScrollConnection.isScrollingDown && !isOnSubRoute,
                                            isReducedTransparency = reduceBlur,
                                            isOnSubRoute = isOnSubRoute,
                                            highlightTabIndex = if (isOnSubRoute) subRouteOriginTab else null,
                                            onSelect = selectTab,
                                            onExpandBar = { floatingNavScrollConnection.reset() },
                                            onSearchClick = {
                                                librarySearchRequestId++
                                                selectTab(1)
                                            },
                                            backdropFrozen = backdropFrozenProvider,
                                            playerAccessory = { compact ->
                                                FloatingMiniPlayer(
                                                    trackViewModel = trackViewModel,
                                                    onExpandPlayer = {
                                                        trackViewModel.showPlayerBottomSheet()
                                                        playerSheetState.expandSoft()
                                                    },
                                                    sheetState = playerSheetState,
                                                    compact = compact,
                                                    backdropFrozen = backdropFrozenProvider,
                                                )
                                            },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = com.example.ui.theme.MaterialTokens.navSideMargin)
                                                .padding(bottom = sysBottom + bottomMargin),
                                        )
                                    } else {
                                        PearBottomChrome(
                                            items = navItems,
                                            pagerState = pagerState,
                                            showNavigationBar = showBottomBar,
                                            showPlayerAccessory = showMiniPlayer,
                                            isMinimized = floatingNavScrollConnection.isScrollingDown && !isOnSubRoute,
                                            isReducedTransparency = reduceBlur,
                                            isOnSubRoute = isOnSubRoute,
                                            highlightTabIndex = if (isOnSubRoute) subRouteOriginTab else null,
                                            onSelect = selectTab,
                                            onPreview = previewTab,
                                            onExpandBar = { floatingNavScrollConnection.reset() },
                                            onSearchClick = {
                                                librarySearchRequestId++
                                                selectTab(1)
                                            },
                                            backdropFrozen = backdropFrozenProvider,
                                            playerAccessory = { compact ->
                                                FloatingMiniPlayer(
                                                    trackViewModel = trackViewModel,
                                                    onExpandPlayer = {
                                                        trackViewModel.showPlayerBottomSheet()
                                                        playerSheetState.expandSoft()
                                                    },
                                                    sheetState = playerSheetState,
                                                    compact = compact,
                                                    backdropFrozen = backdropFrozenProvider,
                                                )
                                            },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 14.dp)
                                                .padding(bottom = sysBottom + bottomMargin),
                                        )
                                    }
                                    }

                                    // 3b. App-wide Pear Music Liquid Glass three-dot context menu overlay
                                    PlayerContextMenuLayer(
                                        controller = rootMenuController,
                                        backdrop = rootMenuBackdrop,
                                        fallbackArtworkUrl = currentTrack?.coverUrl,
                                        dark = appDark,
                                        modifier = Modifier.zIndex(2f),
                                    )

                                    // 4. Full Now Playing Sheet (elevates above bars as soon as morph starts)
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .zIndex(if (playerSheetState.isPlayerAboveBars) 3f else 0f),
                                    ) {
                                        BottomSheetPlayer(
                                            sheetState = playerSheetState,
                                            trackViewModel = trackViewModel,
                                            onDismissed = { trackViewModel.dismissPlayerBottomSheet() },
                                            onGoToAlbum = { albumName ->
                                                libraryGroupNavSeq++
                                                libraryGroupNavRequest = com.example.ui.LibraryGroupNavRequest(
                                                    id = libraryGroupNavSeq,
                                                    isArtist = false,
                                                    name = albumName,
                                                )
                                                selectTabInternal(1, false)
                                            },
                                            onGoToArtist = { artistName ->
                                                libraryGroupNavSeq++
                                                libraryGroupNavRequest = com.example.ui.LibraryGroupNavRequest(
                                                    id = libraryGroupNavSeq,
                                                    isArtist = true,
                                                    name = artistName,
                                                )
                                                selectTabInternal(1, false)
                                            },
                                        )
                                    }
                                }
                            }
                            }
                        }

                        var launchFinished by remember { mutableStateOf(false) }
                        if (!launchFinished) {
                            GeetLaunchOverlay(
                                ready = settingsLoaded,
                                onFinished = { launchFinished = true },
                            )
                        }
                    }
                    }
                    com.example.ui.material.ThemeRevealHost(
                        enabled = isMaterialMode,
                        content = rootContent,
                    )
                }
            }
        }
    }
}
