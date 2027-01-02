package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.settings.GeetSettingsRepository
import com.example.ui.settings.BackupRestoreSettingsScreen
import com.example.ui.settings.ExpandedAboutSettingsScreen
import com.example.ui.settings.ExpandedAppearanceSettingsScreen
import com.example.ui.settings.ExpandedStorageCacheSettingsScreen
import com.example.ui.settings.GlassEffectSettingsScreen
import com.example.ui.settings.LocalLibrarySettingsScreen
import com.example.ui.settings.LyricsSettingsScreen
import com.example.ui.settings.Material3SettingsGroup
import com.example.ui.settings.PlaybackQueueSettingsScreen
import com.example.ui.settings.PlayerAudioSettingsScreen
import com.example.ui.settings.PreferenceEntry
import com.example.ui.settings.PrivacyDataSettingsScreen
import com.example.ui.settings.SettingsGroupDivider
import com.example.ui.settings.SettingsRoute
import com.example.ui.settings.SettingsSearchCatalog
import com.example.ui.theme.APP_PALETTES
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.findPaletteInfo
import com.example.ui.utils.Motion

// -----------------------------------------------------------------------------
// Shared Legacy Settings Primitives (preserved for ProfileSettingsScreen,
// HistorySettingsScreen, CoverPhotoSettingsScreen, and ColorPaletteScreen)
// -----------------------------------------------------------------------------

object SettingsRowDefaults {
    val destructiveTint: Color
        @Composable
        get() = MaterialTheme.colorScheme.error
}

@Composable
internal fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column {
        Text(
            text = if (isMaterial) title else title.uppercase(java.util.Locale.ROOT),
            style = if (isMaterial) {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                )
            },
            color = if (isMaterial) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = if (isMaterial) 12.dp else 6.dp, bottom = 8.dp),
        )
        content()
    }
}

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isMaterial) com.example.ui.theme.MaterialTokens.radiusCard else 16.dp))
            .then(
                if (isMaterial) Modifier
                else Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
            ),
        content = content,
    )
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    showChevron: Boolean = false,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onBackground else tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = titleColor, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .clickable { onToggle(!enabled) }
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onBackground else tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.width(12.dp))
        com.example.ui.components.GlassSwitch(
            checked = enabled,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
internal fun SettingsDivider() {
    if (com.example.ui.theme.isMaterialAppearance) {
        Spacer(modifier = Modifier.height(com.example.ui.theme.MaterialTokens.connectedRowGap))
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp)
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        )
    }
}

@Composable
internal fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onBackground else tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDetailScaffold(
    title: String,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {},
            navigationIcon = {
                if (isMaterial) {
                    androidx.compose.material3.FilledTonalIconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                } else {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "bc-page-title") {
                if (isMaterial) {
                    val context = LocalContext.current
                    val sRepo = remember(context) { GeetSettingsRepository.getInstance(context) }
                    val sState by sRepo.settings.collectAsStateWithLifecycle()
                    val tPrefs = remember(context) { ThemePreferences.getInstance(context) }
                    val tMode by tPrefs.themeMode.collectAsStateWithLifecycle()
                    val facts = com.example.ui.material.LocalSettingsPlaceFacts.current
                    val mappedRoute = remember(title) { com.example.ui.material.mapSettingsTitleToRoute(title) }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            com.example.ui.material.MaterialSettingsPlacePicture(
                                route = mappedRoute,
                                settings = sState,
                                themeMode = tMode,
                                eqEnabled = facts.eqEnabled,
                                eqGains = facts.eqGains,
                                coverEnabled = facts.coverEnabled,
                                trackCount = facts.trackCount,
                                sampleRateHz = facts.sampleRateHz,
                                versionName = facts.versionName,
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = title,
                        style = com.example.ui.theme.AppTheme.type.largeTitle,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                }
            }
            content()
            item(key = "bc-bottom-space") { Spacer(Modifier.height(28.dp)) }
        }
    }
}

// -----------------------------------------------------------------------------
// BeatWave-Structured Settings Host & Home Screen
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel? = null,
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { GeetSettingsRepository.getInstance(context) }
    val themePreferences = remember(context) { ThemePreferences.getInstance(context) }
    val profileViewModel: ProfileViewModel = viewModel()

    val backStack = remember { mutableStateListOf(SettingsRoute.HOME) }
    val currentRoute = backStack.lastOrNull() ?: SettingsRoute.HOME
    var isPopping by remember { mutableStateOf(false) }

    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val animSpeed = com.example.ui.utils.LocalAnimationSpeed.current
    val isMaterial = com.example.ui.theme.isMaterialAppearance

    // Live facts fed to every Material Settings Place tile, hero flight, and collapsible header
    val sState by settingsRepository.settings.collectAsStateWithLifecycle()
    val tMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val coverEnabled by themeViewModel.coverBannerEnabled.collectAsStateWithLifecycle()
    val emptyTracksFlow = remember { kotlinx.coroutines.flow.MutableStateFlow<List<com.example.data.Track>>(emptyList()) }
    val emptyEqFlow = remember { kotlinx.coroutines.flow.MutableStateFlow<EqualizerState?>(null) }
    val emptyCurrentFlow = remember { kotlinx.coroutines.flow.MutableStateFlow<com.example.data.Track?>(null) }
    val tracks by (trackViewModel?.tracks ?: emptyTracksFlow).collectAsStateWithLifecycle()
    val eqState by (trackViewModel?.equalizerState ?: emptyEqFlow).collectAsStateWithLifecycle()
    val currentTrack by (trackViewModel?.currentTrack ?: emptyCurrentFlow).collectAsStateWithLifecycle()
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: BuildConfig.VERSION_NAME
    }
    val eqGains = remember(eqState) {
        val eq = eqState
        if (eq != null) {
            listOf(eq.band60Hz, eq.band230Hz, eq.band910Hz, eq.band36kHz, eq.band14kHz)
        } else {
            listOf(0f, 0f, 0f, 0f, 0f)
        }
    }
    val placeFacts = remember(
        eqState?.isEnabled,
        eqGains,
        coverEnabled,
        tracks.size,
        currentTrack?.sampleRate,
        versionName,
        sState.lyricsTextScale,
        sState.lyricsOffsetMs,
        sState.playerShowLyricLine,
        sState.lyricsShowRomanization,
    ) {
        com.example.ui.material.SettingsPlaceFacts(
            eqEnabled = eqState?.isEnabled == true,
            eqGains = eqGains,
            coverEnabled = coverEnabled,
            trackCount = tracks.size,
            sampleRateHz = currentTrack?.sampleRate,
            versionName = versionName,
            lyricsScale = sState.lyricsTextScale,
            lyricsOffsetMs = sState.lyricsOffsetMs,
            lyricLineEnabled = sState.playerShowLyricLine,
            romanizationEnabled = sState.lyricsShowRomanization,
        )
    }

    // Unified SettingsPlaceStage state (keeps root mounted underneath; single Animatable openProgress 0 -> 1)
    val tileBounds = remember { androidx.compose.runtime.mutableStateMapOf<SettingsRoute, androidx.compose.ui.geometry.Rect>() }
    val openProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var stageRootOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var stageOriginRoute by remember { mutableStateOf<SettingsRoute?>(null) }
    var stageSourceRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var isStageFlying by remember { mutableStateOf(false) }
    var flightJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            flightJob?.cancel()
            flightJob = null
            isStageFlying = false
        }
    }

    fun navigateTo(route: SettingsRoute) {
        if (backStack.lastOrNull() == route) return
        val fromHome = backStack.lastOrNull() == SettingsRoute.HOME
        isPopping = false
        if (isMaterial && fromHome) {
            flightJob?.cancel()
            stageOriginRoute = route
            stageSourceRect = tileBounds[route]
            backStack.add(route)
            if (reduceMotion || stageSourceRect == null) {
                isStageFlying = false
                val job = scope.launch {
                    val self = coroutineContext[kotlinx.coroutines.Job]
                    try {
                        openProgress.snapTo(1f)
                    } finally {
                        if (flightJob === self) flightJob = null
                    }
                }
                flightJob = job
            } else {
                isStageFlying = true
                val speed = animSpeed.coerceIn(0.6f, 1.8f)
                flightJob = scope.launch {
                    val self = coroutineContext[kotlinx.coroutines.Job]
                    try {
                        openProgress.snapTo(0f)
                        openProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 150f * speed),
                        )
                    } finally {
                        if (flightJob === self) {
                            isStageFlying = false
                            flightJob = null
                        }
                    }
                }
            }
        } else {
            backStack.add(route)
        }
    }

    fun popRoute() {
        if (!shouldPopSettingsRoute(backStack.size)) {
            onNavigateBack()
            return
        }
        isPopping = true
        val returningHome = backStack.size == 2 && backStack.firstOrNull() == SettingsRoute.HOME
        if (isMaterial && returningHome) {
            val departing = backStack.last()
            flightJob?.cancel()
            stageOriginRoute = departing
            stageSourceRect = tileBounds[departing]
            if (reduceMotion || stageSourceRect == null) {
                isStageFlying = false
                backStack.removeAt(backStack.lastIndex)
                stageOriginRoute = null
                val job = scope.launch {
                    val self = coroutineContext[kotlinx.coroutines.Job]
                    try {
                        openProgress.snapTo(0f)
                    } finally {
                        if (flightJob === self) flightJob = null
                    }
                }
                flightJob = job
            } else {
                isStageFlying = true
                val speed = animSpeed.coerceIn(0.6f, 1.8f)
                flightJob = scope.launch {
                    val self = coroutineContext[kotlinx.coroutines.Job]
                    try {
                        if (openProgress.value <= 0.01f) openProgress.snapTo(1f)
                        openProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 1.0f, stiffness = 210f * speed),
                        )
                    } finally {
                        if (flightJob === self) {
                            if (backStack.size > 1 && backStack.lastOrNull() == departing) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                            stageOriginRoute = null
                            isStageFlying = false
                            flightJob = null
                        }
                    }
                }
            }
        } else {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    // Only intercept system Back when Settings has an internal sub-route; let NavHost handle root exit cleanly!
    BackHandler(enabled = shouldPopSettingsRoute(backStack.size)) {
        popRoute()
    }

    @Composable
    fun renderSubRoute(route: SettingsRoute) {
        when (route) {
            SettingsRoute.PROFILE -> ProfileSettingsScreen(
                profileViewModel = profileViewModel,
                onBack = { popRoute() },
            )
            SettingsRoute.APPEARANCE -> ExpandedAppearanceSettingsScreen(
                themeViewModel = themeViewModel,
                settingsRepository = settingsRepository,
                onNavigateBack = { popRoute() },
                onOpenColorPalette = { navigateTo(SettingsRoute.COLOR_PALETTE) },
                onOpenCoverPhoto = { navigateTo(SettingsRoute.COVER_PHOTO) },
                onOpenLiquidGlass = { navigateTo(SettingsRoute.LIQUID_GLASS) },
            )
            SettingsRoute.COLOR_PALETTE -> ColorPaletteScreen(
                themeViewModel = themeViewModel,
                onBack = { popRoute() },
            )
            SettingsRoute.COVER_PHOTO -> CoverPhotoSettingsScreen(
                themeViewModel = themeViewModel,
                onBack = { popRoute() },
            )
            SettingsRoute.LYRICS -> LyricsSettingsScreen(
                settingsRepository = settingsRepository,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.LIQUID_GLASS -> GlassEffectSettingsScreen(
                settingsRepository = settingsRepository,
                themePreferences = themePreferences,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.PLAYER_AUDIO -> PlayerAudioSettingsScreen(
                settingsRepository = settingsRepository,
                trackViewModel = trackViewModel,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.LOCAL_LIBRARY -> LocalLibrarySettingsScreen(
                settingsRepository = settingsRepository,
                trackViewModel = trackViewModel,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.PLAYBACK_QUEUE -> PlaybackQueueSettingsScreen(
                settingsRepository = settingsRepository,
                trackViewModel = trackViewModel,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.STORAGE_CACHE -> ExpandedStorageCacheSettingsScreen(
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.PRIVACY_DATA -> PrivacyDataSettingsScreen(
                settingsRepository = settingsRepository,
                onNavigateBack = { popRoute() },
                onOpenLocalHistory = { navigateTo(SettingsRoute.HISTORY) },
            )
            SettingsRoute.HISTORY -> LocalHistorySettingsScreen(
                onBack = { popRoute() },
            )
            SettingsRoute.BACKUP_RESTORE -> BackupRestoreSettingsScreen(
                settingsRepository = settingsRepository,
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.ABOUT -> ExpandedAboutSettingsScreen(
                onNavigateBack = { popRoute() },
            )
            SettingsRoute.HOME -> Unit
        }
    }

    com.example.ui.material.PlaceMotionHost {
        androidx.compose.runtime.CompositionLocalProvider(
            com.example.ui.material.LocalSettingsPlaceFacts provides placeFacts,
        ) {
            if (!isMaterial) {
                // Liquid Glass appearance path preserved exactly
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        Motion.pearPageTransform(forward = !isPopping, reduceMotion = reduceMotion, speed = animSpeed)
                    },
                    label = "geetSettingsNavigationRegular",
                ) { route ->
                    if (route == SettingsRoute.HOME) {
                        SettingsHomeScreen(
                            themeViewModel = themeViewModel,
                            profileViewModel = profileViewModel,
                            settingsRepository = settingsRepository,
                            themePreferences = themePreferences,
                            trackViewModel = trackViewModel,
                            onNavigateBack = onNavigateBack,
                            onNavigateTo = { navigateTo(it) },
                        )
                    } else {
                        renderSubRoute(route)
                    }
                }
            } else {
                // Material mode: Mornye unified SettingsPlaceStage (GrownPageRoute)
                val open = openProgress.value.coerceIn(0f, 1f)
                val showSubPage = currentRoute != SettingsRoute.HOME
                val flying = isStageFlying && stageOriginRoute != null && stageSourceRect != null && open < 0.999f
                val density = androidx.compose.ui.platform.LocalDensity.current
                val scheme = MaterialTheme.colorScheme

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            stageRootOrigin = coords.positionInRoot()
                        },
                ) {
                    // Base layer: MaterialSettingsPlacesRoot stays mounted underneath
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (showSubPage) {
                                    val s = 1f - 0.03f * open
                                    scaleX = s
                                    scaleY = s
                                    alpha = (1f - 0.85f * open).coerceIn(0f, 1f)
                                } else {
                                    scaleX = 1f
                                    scaleY = 1f
                                    alpha = 1f
                                }
                            },
                    ) {
                        com.example.ui.material.MaterialSettingsPlacesRoot(
                            themeViewModel = themeViewModel,
                            profileViewModel = profileViewModel,
                            settingsRepository = settingsRepository,
                            themePreferences = themePreferences,
                            trackViewModel = trackViewModel,
                            onNavigateBack = onNavigateBack,
                            onNavigateTo = { navigateTo(it) },
                            onRegisterTileBounds = { r, rect -> tileBounds[r] = rect },
                            hiddenRoute = if (flying) stageOriginRoute else null,
                        )
                    }

                    // Active sub-page layer (fades & lifts cleanly without double-sliding!)
                    if (showSubPage) {
                        val contentFade = ((open - 0.25f) / 0.60f).coerceIn(0f, 1f)
                        val slideY = with(density) { 24.dp.toPx() * (1f - open) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = if (flying) contentFade else 1f
                                    translationY = if (flying) slideY else 0f
                                },
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                com.example.ui.settings.LocalHideSubscreenHeroCard provides flying,
                            ) {
                                AnimatedContent(
                                    targetState = currentRoute,
                                    transitionSpec = {
                                        if (initialState == SettingsRoute.HOME || targetState == SettingsRoute.HOME) {
                                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                        } else {
                                            Motion.materialPageTransform(forward = !isPopping, reduceMotion = reduceMotion, speed = animSpeed)
                                        }
                                    },
                                    label = "geetMaterialSettingsNested",
                                ) { nestedRoute ->
                                    renderSubRoute(nestedRoute)
                                }
                            }
                        }
                    }

                    // Single shared flying tile -> header card
                    val flyingRoute = stageOriginRoute
                    val fromRectRoot = stageSourceRect
                    if (flying && flyingRoute != null && fromRectRoot != null) {
                        val config = androidx.compose.ui.platform.LocalConfiguration.current
                        val fromRect = fromRectRoot.translate(-stageRootOrigin)
                        val statusTopPx = with(density) {
                            androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(density).toFloat()
                        }
                        val targetRect = with(density) {
                            val margin = 16.dp.toPx()
                            val width = config.screenWidthDp.dp.toPx() - margin * 2f
                            val top = statusTopPx + 66.dp.toPx()
                            val height = 226.dp.toPx()
                            androidx.compose.ui.geometry.Rect(margin, top, margin + width, top + height)
                        }
                        val curLeft = fromRect.left + (targetRect.left - fromRect.left) * open
                        val curTop = fromRect.top + (targetRect.top - fromRect.top) * open
                        val curW = fromRect.width + (targetRect.width - fromRect.width) * open
                        val curH = fromRect.height + (targetRect.height - fromRect.height) * open
                        val curCorner = (28f + 2f * open).dp
                        val baseTileColor = if (flyingRoute == SettingsRoute.APPEARANCE) {
                            scheme.primaryContainer
                        } else {
                            com.example.ui.theme.materialGroupColor(scheme)
                        }
                        val curBg = androidx.compose.ui.graphics.lerp(baseTileColor, scheme.primaryContainer, open)
                        val shape = if (flyingRoute == SettingsRoute.APPEARANCE) {
                            com.example.ui.material.StageOutlineShape(
                                cornerDp = curCorner,
                                buttonRadiusDp = 29.dp,
                                notchRadiusDp = 37.dp,
                                notchFactor = (1f - open * 2.2f).coerceIn(0f, 1f),
                            )
                        } else {
                            RoundedCornerShape(curCorner)
                        }
                        val wDp = with(density) { curW.coerceAtLeast(1f).toDp() }
                        val hDp = with(density) { curH.coerceAtLeast(1f).toDp() }

                        Surface(
                            shape = shape,
                            color = curBg,
                            modifier = Modifier
                                .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                                .size(width = wDp, height = hDp),
                        ) {
                            com.example.ui.material.MaterialSettingsPlacePicture(
                                route = flyingRoute,
                                settings = sState,
                                themeMode = tMode,
                                eqEnabled = placeFacts.eqEnabled,
                                eqGains = placeFacts.eqGains,
                                coverEnabled = placeFacts.coverEnabled,
                                trackCount = placeFacts.trackCount,
                                sampleRateHz = placeFacts.sampleRateHz,
                                versionName = placeFacts.versionName,
                                openProgress = open,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure helper controlling whether Settings intercepts system Back internally or lets the
 * outer NavHost pop the Settings route.
 */
internal fun shouldPopSettingsRoute(backStackSize: Int): Boolean = backStackSize > 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsHomeScreen(
    themeViewModel: ThemeViewModel,
    profileViewModel: ProfileViewModel,
    settingsRepository: GeetSettingsRepository,
    themePreferences: ThemePreferences,
    trackViewModel: TrackViewModel?,
    onNavigateBack: () -> Unit,
    onNavigateTo: (SettingsRoute) -> Unit,
) {
    val context = LocalContext.current
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val activeProfile = remember(profiles, activeProfileId) {
        profiles.find { it.id == activeProfileId } ?: profileViewModel.activeProfile()
    }
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val emptyTracksFlow = remember { kotlinx.coroutines.flow.MutableStateFlow<List<com.example.data.Track>>(emptyList()) }
    val trackList by (trackViewModel?.tracks ?: emptyTracksFlow).collectAsStateWithLifecycle()
    val trackCount = trackList.size

    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery) { SettingsSearchCatalog.search(searchQuery) }

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: BuildConfig.VERSION_NAME
    }
    val versionCode = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        }.getOrDefault(BuildConfig.VERSION_CODE.toLong())
    }

    val themeSummary = buildString {
        append(
            when (themeMode) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Light"
                ThemeMode.DARK -> "Dark"
            }
        )
        append(" · ")
        append(findPaletteInfo(colorPalette)?.name ?: "Dynamic")
    }

    val isMatHome = com.example.ui.theme.isMaterialAppearance
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    if (isMatHome) {
                        androidx.compose.material3.FilledTonalIconButton(
                            onClick = onNavigateBack,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .testTag("settings_home_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("settings_home_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Large heading
                item(key = "settings_large_title") {
                    Text(
                        text = "Settings",
                        style = if (isMatHome) {
                            MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                        } else {
                            com.example.ui.theme.AppTheme.type.largeTitle
                        },
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }

                // 1. Clean capsule Search Field indexed via SettingsSearchCatalog
                item(key = "settings_search_bar") {
                    if (isMatHome) {
                        com.example.ui.material.MaterialSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search settings",
                            modifier = Modifier.testTag("settings_search_input"),
                        )
                    } else {
                        com.example.ui.components.PearSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search settings",
                            modifier = Modifier.testTag("settings_search_input"),
                        )
                    }
                }

                if (searchQuery.isNotBlank()) {
                    item(key = "settings_search_results") {
                        if (searchResults.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No matching settings",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try \"Liquid Glass\", \"Cover Photo\", \"Equalizer\", or \"Backup\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Material3SettingsGroup(title = "Search Results (${searchResults.size})") {
                                searchResults.forEachIndexed { idx, entry ->
                                    PreferenceEntry(
                                        title = entry.title,
                                        subtitle = "${entry.category} · ${entry.subtitle}",
                                        testTag = "settings_search_result_${entry.id}",
                                        onClick = {
                                            searchQuery = ""
                                            onNavigateTo(entry.route)
                                        },
                                    )
                                    if (idx < searchResults.lastIndex) {
                                        SettingsGroupDivider()
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 2. Top Profile Card (BitChord Account group style)
                    item(key = "settings_profile_card") {
                        Material3SettingsGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_category_profile")
                                    .clickable { onNavigateTo(SettingsRoute.PROFILE) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProfileAvatar(profile = activeProfile, size = 44)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeProfile?.name ?: "Local Listener",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Offline profile · Local preferences",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Profile settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // 3. Appearance, Cover Photo & Liquid Glass
                    item(key = "settings_group_visuals") {
                        Material3SettingsGroup(title = "Appearance & Visuals") {
                            PreferenceEntry(
                                title = "Appearance",
                                subtitle = if (settings.appAppearance == com.example.data.settings.AppAppearance.MATERIAL) {
                                    "Material 3 Expressive, colors, app icon & motion"
                                } else {
                                    "Cupertino style, accent, app icon & motion"
                                },
                                icon = Icons.Outlined.Palette,
                                testTag = "settings_category_appearance",
                                onClick = { onNavigateTo(SettingsRoute.APPEARANCE) },
                                trailingContent = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (settings.appAppearance == com.example.data.settings.AppAppearance.MATERIAL) {
                                            com.example.ui.components.BetaBadge(label = "Material")
                                        } else if (settings.mornyeStyleEnabled) {
                                            com.example.ui.components.BetaBadge(label = "Cupertino")
                                        } else {
                                            Text(
                                                text = themeSummary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Home Cover Photo",
                                subtitle = "Custom banner, edge blur, feather fade & height",
                                icon = Icons.Rounded.Wallpaper,
                                testTag = "settings_category_cover_photo",
                                onClick = { onNavigateTo(SettingsRoute.COVER_PHOTO) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Lyrics",
                                subtitle = "Text size, alignment, timing & online sources",
                                icon = Icons.Outlined.GraphicEq,
                                trailingText = if (settings.lyricsAutoFetchOnline) "Online" else "Local",
                                testTag = "settings_category_lyrics",
                                onClick = { onNavigateTo(SettingsRoute.LYRICS) },
                            )
                        }
                    }

                    // 4. Playback, Audio & Library
                    item(key = "settings_group_audio_library") {
                        Material3SettingsGroup(title = "Playback & Library") {
                            PreferenceEntry(
                                title = "Player & Audio",
                                subtitle = "Equalizer, skip silence, crossfade, speed & volume",
                                icon = Icons.Outlined.GraphicEq,
                                trailingText = if (settings.skipSilence) "Skip Silence" else "${settings.defaultPlaybackSpeed}x",
                                testTag = "settings_category_player_audio",
                                onClick = { onNavigateTo(SettingsRoute.PLAYER_AUDIO) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Local Music",
                                subtitle = "Import local audio, rescan & excluded folders",
                                icon = Icons.Outlined.FolderCopy,
                                trailingText = "$trackCount",
                                testTag = "settings_category_local_library",
                                onClick = { onNavigateTo(SettingsRoute.LOCAL_LIBRARY) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Queue & Playback",
                                subtitle = "Persistent queue, shuffle/repeat memory & duplicates",
                                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                                testTag = "settings_category_playback_queue",
                                onClick = { onNavigateTo(SettingsRoute.PLAYBACK_QUEUE) },
                            )
                        }
                    }

                    // 5. Storage, Privacy, Backup & About
                    item(key = "settings_group_data_system") {
                        Material3SettingsGroup(title = "Storage & System") {
                            PreferenceEntry(
                                title = "Storage & Cache",
                                subtitle = "Artwork & lyrics cache limit and cleanup",
                                icon = Icons.Outlined.Storage,
                                testTag = "settings_category_storage_cache",
                                onClick = { onNavigateTo(SettingsRoute.STORAGE_CACHE) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Privacy & Data",
                                subtitle = "Listening history, retention & offline guarantee",
                                icon = Icons.Outlined.Shield,
                                testTag = "settings_category_privacy_data",
                                onClick = { onNavigateTo(SettingsRoute.PRIVACY_DATA) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Backup & Restore",
                                subtitle = "Export or restore settings & playlists as JSON",
                                icon = Icons.Outlined.Backup,
                                testTag = "settings_category_backup_restore",
                                onClick = { onNavigateTo(SettingsRoute.BACKUP_RESTORE) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "About Geet",
                                subtitle = "Version $versionName",
                                icon = Icons.Outlined.Info,
                                trailingText = "v$versionName",
                                testTag = "settings_category_about",
                                onClick = { onNavigateTo(SettingsRoute.ABOUT) },
                            )
                        }
                    }

                    item(key = "settings_bottom_spacer") {
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Preserved Color Palette Screen
// -----------------------------------------------------------------------------

@Composable
internal fun ColorPaletteScreen(themeViewModel: ThemeViewModel, onBack: () -> Unit) {
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()

    SettingsDetailScaffold(title = "Color palette", onBack = onBack) {
        item {
            SettingsSection(title = "Dynamic") {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Dynamic (from wallpaper)",
                        subtitle = "Extracts colors from your wallpaper",
                        tint = if (colorPalette == ThemePreferences.DEFAULT_COLOR_PALETTE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = { themeViewModel.setColorPalette(ThemePreferences.DEFAULT_COLOR_PALETTE) },
                    )
                }
            }
        }

        val groupedPalettes = APP_PALETTES.groupBy { it.category }
        groupedPalettes.forEach { (category, palettes) ->
            item {
                SettingsSection(title = category) {
                    SettingsCard {
                        palettes.forEachIndexed { index, palette ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { themeViewModel.setColorPalette(palette.id) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (colorPalette == palette.id) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = com.example.ui.theme.contrastOn(palette.primary),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = palette.name,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (index < palettes.size - 1) {
                                SettingsDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
