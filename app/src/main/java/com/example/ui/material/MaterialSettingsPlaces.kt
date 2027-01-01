package com.example.ui.material

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.PlaybackPreferences
import com.example.data.Playlist
import com.example.data.Track
import com.example.data.settings.GeetSettingsRepository
import com.example.ui.EqualizerState
import com.example.ui.ProfileAvatar
import com.example.ui.ProfileViewModel
import com.example.ui.TrackViewModel
import com.example.ui.settings.SettingsCatalogEntry
import com.example.ui.settings.SettingsRoute
import com.example.ui.settings.SettingsSearchCatalog
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.findPaletteInfo
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.materialPressGive
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Pure Mornye v5.6.1 `SettingsPlacesRoot` (`screens/settings/places`):
 * - Top profile card (`MaterialSettingsProfileCard`) with live avatar & track/playlist summary.
 * - Interactive search bar with **live inline switches** directly inside search results.
 * - Visual Bento / Mosaic `PlaceGrid` (8dp gap, 22dp corners, wide leader tiles over 2-column pairs)
 *   registering exact root bounds for `SettingsPlaceHeroHost` flying transitions.
 * - Appearance tile carries a `SoftShape.COOKIE12` Sun/Moon button overlapping the right edge
 *   that fires Mornye's 9-wave rotating radial `ThemeRevealHost` transition!
 */
@Composable
fun MaterialSettingsPlacesRoot(
    themeViewModel: ThemeViewModel,
    profileViewModel: ProfileViewModel,
    settingsRepository: GeetSettingsRepository,
    themePreferences: ThemePreferences,
    trackViewModel: TrackViewModel?,
    onNavigateBack: () -> Unit,
    onNavigateTo: (SettingsRoute) -> Unit,
    onRegisterTileBounds: (SettingsRoute, Rect) -> Unit = { _, _ -> },
    hiddenRoute: SettingsRoute? = null,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val themeReveal = LocalThemeRevealController.current
    val placeMotion = LocalPlaceMotion.current
    val playbackPrefs = remember(context) { PlaybackPreferences.getInstance(context) }

    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val activeProfile = remember(profiles, activeProfileId) {
        profiles.find { it.id == activeProfileId } ?: profileViewModel.activeProfile()
    }
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
    val coverEnabled by themeViewModel.coverBannerEnabled.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val autoLoadQueue by playbackPrefs.autoLoadQueue.collectAsStateWithLifecycle()
    val emptyTracks = remember { MutableStateFlow<List<Track>>(emptyList()) }
    val emptyPlaylists = remember { MutableStateFlow<List<Playlist>>(emptyList()) }
    val emptyCurrentTrack = remember { MutableStateFlow<Track?>(null) }
    val emptyEqState = remember { MutableStateFlow<EqualizerState?>(null) }
    val tracks by (trackViewModel?.tracks ?: emptyTracks).collectAsStateWithLifecycle()
    val playlists by (trackViewModel?.playlists ?: emptyPlaylists).collectAsStateWithLifecycle()
    val currentTrack by (trackViewModel?.currentTrack ?: emptyCurrentTrack).collectAsStateWithLifecycle()
    val eqState by (trackViewModel?.equalizerState ?: emptyEqState).collectAsStateWithLifecycle()

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: BuildConfig.VERSION_NAME
    }
    val isDarkNow = scheme.surface.luminance() < 0.5f

    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery) { SettingsSearchCatalog.search(searchQuery) }
    var sunMoonCenter by remember { mutableStateOf<Offset?>(null) }

    val eqGains = remember(eqState) {
        if (eqState != null && eqState!!.activeBands.isNotEmpty()) {
            eqState!!.activeBands
        } else {
            listOf(0f, 0f, 0f, 0f, 0f)
        }
    }
    val sampleRateHz = currentTrack?.sampleRate

    val appearanceSummary = buildString {
        append("Material · ")
        append(
            when (themeMode) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Light"
                ThemeMode.DARK -> "Dark"
            },
        )
        if (!settings.mornyeUseCustomAccent) {
            append(" · ")
            append(findPaletteInfo(colorPalette)?.name ?: "Dynamic")
        }
    }

    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledTonalIconButton(
                onClick = onNavigateBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                ),
                modifier = Modifier.testTag("settings_home_back"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 36.dp + navBottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Live search field
                item(key = "places-search") {
                    MaterialSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search settings",
                        modifier = Modifier.testTag("settings_search_input"),
                    )
                }

                if (searchQuery.isNotBlank()) {
                    item(key = "places-search-results") {
                        if (searchResults.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = materialGroupColor(scheme),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = "No matching settings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = scheme.onSurface,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Try \"AMOLED\", \"Equalizer\", \"Liquid Glass\", or \"Backup\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            MaterialConnectedGroup(title = "Results (${searchResults.size})") {
                                searchResults.forEachIndexed { idx, entry ->
                                    LiveSearchResultRow(
                                        entry = entry,
                                        index = idx,
                                        count = searchResults.size,
                                        settings = settings,
                                        amoledTheme = amoledTheme,
                                        autoLoadQueue = autoLoadQueue,
                                        settingsRepository = settingsRepository,
                                        themeViewModel = themeViewModel,
                                        playbackPrefs = playbackPrefs,
                                        onNavigate = {
                                            searchQuery = ""
                                            onNavigateTo(entry.route)
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 2. SettingsProfileCard
                    item(key = "places-profile") {
                        val profileInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Surface(
                            onClick = { onNavigateTo(SettingsRoute.PROFILE) },
                            interactionSource = profileInteraction,
                            shape = RoundedCornerShape(24.dp),
                            color = materialGroupColor(scheme),
                            modifier = Modifier
                                .fillMaxWidth()
                                .materialPressGive(profileInteraction, pressedScale = 0.975f)
                                .testTag("settings_category_profile"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ProfileAvatar(profile = activeProfile, size = 48)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeProfile?.name ?: "Local Listener",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${tracks.size} songs · ${playlists.size} playlists · Offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // 3. Bento PlaceGrid (8dp gap, 28dp corners, wide leaders over 2-col pairs)
                    item(key = "places-grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Wide Leader: Appearance in primaryContainer carved with concave bottom-right notch around 58dp Sun/Moon toggle
                            val hideAppearance = hiddenRoute == SettingsRoute.APPEARANCE
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (hideAppearance) Modifier.graphicsLayer { alpha = 0f }
                                        else Modifier
                                    ),
                            ) {
                                val appearanceTextEnd = (maxWidth * 0.44f).coerceIn(112.dp, 166.dp)
                                PlaceTileCard(
                                    title = "Appearance",
                                    fact = appearanceSummary,
                                    height = 178.dp,
                                    route = SettingsRoute.APPEARANCE,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    containerColor = scheme.primaryContainer,
                                    titleColor = scheme.onPrimaryContainer,
                                    factColor = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    shape = StageOutlineShape(
                                        cornerDp = 28.dp,
                                        buttonRadiusDp = 29.dp,
                                        notchRadiusDp = 37.dp,
                                        notchFactor = 1f,
                                    ),
                                    textEndPadding = appearanceTextEnd,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_category_appearance"),
                                    onClick = {
                                        placeMotion?.wake()
                                        onNavigateTo(SettingsRoute.APPEARANCE)
                                    },
                                )
                                val btnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        placeMotion?.wake()
                                        val targetMode = if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK
                                        if (themeReveal != null) {
                                            themeReveal.reveal(sunMoonCenter) {
                                                themeViewModel.setThemeMode(targetMode)
                                            }
                                        } else {
                                            themeViewModel.setThemeMode(targetMode)
                                        }
                                    },
                                    interactionSource = btnInteraction,
                                    shape = CircleShape,
                                    color = scheme.primary,
                                    contentColor = scheme.onPrimary,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(58.dp)
                                        .materialPressGive(btnInteraction, pressedScale = 0.90f)
                                        .onGloballyPositioned { coords ->
                                            val p = coords.positionInRoot()
                                            sunMoonCenter = Offset(p.x + coords.size.width * 0.5f, p.y + coords.size.height * 0.5f)
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        MaterialGlyphSwap(targetState = isDarkNow) { dark ->
                                            Icon(
                                                imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = "Toggle light / dark theme",
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Pair: Home Cover Photo + Lyrics
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlaceTileCard(
                                    title = "Cover photo",
                                    fact = if (coverEnabled) "Banner active" else "Disabled",
                                    height = 148.dp,
                                    route = SettingsRoute.COVER_PHOTO,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.COVER_PHOTO,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_cover_photo"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.COVER_PHOTO) },
                                )
                                val activeSources = listOf(
                                    settings.lyricsEnableZarzLrc,
                                    settings.lyricsEnableLrcLib,
                                    settings.lyricsEnableLyricsPlus,
                                ).count { it }
                                PlaceTileCard(
                                    title = "Lyrics",
                                    fact = if (settings.lyricsAutoFetchOnline && activeSources > 0) {
                                        "$activeSources online ${if (activeSources == 1) "source" else "sources"}"
                                    } else {
                                        "Local lyrics only"
                                    },
                                    height = 148.dp,
                                    route = SettingsRoute.LYRICS,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.LYRICS,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_lyrics"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.LYRICS) },
                                )
                            }

                            // Wide Leader: Queue & Playback
                            PlaceTileCard(
                                title = "Queue & playback",
                                fact = if (settings.rememberShuffleRepeat) "Remembers shuffle & repeat" else "Fresh session queue",
                                height = 132.dp,
                                route = SettingsRoute.PLAYBACK_QUEUE,
                                settings = settings,
                                themeMode = themeMode,
                                eqEnabled = eqState?.isEnabled == true,
                                eqGains = eqGains,
                                coverEnabled = coverEnabled,
                                trackCount = tracks.size,
                                sampleRateHz = sampleRateHz,
                                versionName = versionName,
                                onRegisterBounds = onRegisterTileBounds,
                                hidden = hiddenRoute == SettingsRoute.PLAYBACK_QUEUE,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_category_playback_queue"),
                                onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.PLAYBACK_QUEUE) },
                            )

                            // Pair: Player & Audio (dual-layer pulsing bars!) + Local Library
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlaceTileCard(
                                    title = "Player & audio",
                                    fact = run {
                                        val eq = eqState
                                        when {
                                            eq?.isEnabled == true -> "EQ: ${eq.preset}"
                                            settings.skipSilence -> "Skip silence"
                                            else -> "${settings.defaultPlaybackSpeed}x speed"
                                        }
                                    },
                                    height = 152.dp,
                                    route = SettingsRoute.PLAYER_AUDIO,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.PLAYER_AUDIO,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_player_audio"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.PLAYER_AUDIO) },
                                )
                                PlaceTileCard(
                                    title = "Local library",
                                    fact = "${tracks.size} songs",
                                    height = 152.dp,
                                    route = SettingsRoute.LOCAL_LIBRARY,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.LOCAL_LIBRARY,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_local_library"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.LOCAL_LIBRARY) },
                                )
                            }

                            // Pair: Storage & Cache + Privacy & Data
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlaceTileCard(
                                    title = "Storage & cache",
                                    fact = "Artwork & lyrics cache",
                                    height = 144.dp,
                                    route = SettingsRoute.STORAGE_CACHE,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.STORAGE_CACHE,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_storage_cache"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.STORAGE_CACHE) },
                                )
                                PlaceTileCard(
                                    title = "Privacy & data",
                                    fact = "Offline-first · History",
                                    height = 144.dp,
                                    route = SettingsRoute.PRIVACY_DATA,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.PRIVACY_DATA,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_privacy_data"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.PRIVACY_DATA) },
                                )
                            }

                            // Pair: Backup & Restore + About Geet
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlaceTileCard(
                                    title = "Backup & restore",
                                    fact = "JSON export / import",
                                    height = 144.dp,
                                    route = SettingsRoute.BACKUP_RESTORE,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.BACKUP_RESTORE,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_backup_restore"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.BACKUP_RESTORE) },
                                )
                                PlaceTileCard(
                                    title = "About Geet",
                                    fact = "v$versionName",
                                    height = 144.dp,
                                    route = SettingsRoute.ABOUT,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    sampleRateHz = sampleRateHz,
                                    versionName = versionName,
                                    onRegisterBounds = onRegisterTileBounds,
                                    hidden = hiddenRoute == SettingsRoute.ABOUT,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_about"),
                                    onClick = { placeMotion?.wake(); onNavigateTo(SettingsRoute.ABOUT) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceTileCard(
    title: String,
    fact: String,
    height: Dp,
    route: SettingsRoute,
    settings: com.example.data.settings.GeetSettingsState,
    themeMode: ThemeMode,
    eqEnabled: Boolean,
    eqGains: List<Float>,
    coverEnabled: Boolean,
    trackCount: Int,
    sampleRateHz: Int?,
    versionName: String,
    onRegisterBounds: (SettingsRoute, Rect) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    titleColor: Color? = null,
    factColor: Color? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    textEndPadding: Dp = 16.dp,
    hidden: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = containerColor ?: materialGroupColor(scheme),
        modifier = modifier
            .height(height)
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .materialPressGive(interaction, pressedScale = 0.97f)
            .onGloballyPositioned { coords ->
                onRegisterBounds(route, coords.boundsInRoot())
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MaterialSettingsPlacePicture(
                route = route,
                settings = settings,
                themeMode = themeMode,
                eqEnabled = eqEnabled,
                eqGains = eqGains,
                coverEnabled = coverEnabled,
                trackCount = trackCount,
                sampleRateHz = sampleRateHz,
                versionName = versionName,
                openProgress = 0f,
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = textEndPadding, bottom = 14.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = titleColor ?: scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = fact,
                    style = MaterialTheme.typography.bodySmall,
                    color = factColor ?: scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Search result row supporting **live inline switches** directly in search results
 * (exact Mornye `settings_place_search.dart` behavior) for core toggles!
 */
@Composable
private fun LiveSearchResultRow(
    entry: SettingsCatalogEntry,
    index: Int,
    count: Int,
    settings: com.example.data.settings.GeetSettingsState,
    amoledTheme: Boolean,
    autoLoadQueue: Boolean,
    settingsRepository: GeetSettingsRepository,
    themeViewModel: ThemeViewModel,
    playbackPrefs: PlaybackPreferences,
    onNavigate: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val inlineSwitch: Pair<Boolean, (Boolean) -> Unit>? = when (entry.id) {
        "appearance_amoled" -> amoledTheme to { themeViewModel.setAmoledTheme(it) }
        "appearance_holiday_snow" -> settings.holidaySnowEnabled to { settingsRepository.setHolidaySnowEnabled(it) }
        "player_auto_fullscreen_lyrics" -> settings.autoFullscreenLyrics to { settingsRepository.setAutoFullscreenLyrics(it) }
        "lyrics_keep_screen_on" -> settings.lyricsKeepScreenOn to { settingsRepository.setLyricsKeepScreenOn(it) }
        "lyrics_inline_line" -> settings.playerShowLyricLine to { settingsRepository.setPlayerShowLyricLine(it) }
        "lyrics_romanization" -> settings.lyricsShowRomanization to { settingsRepository.setLyricsShowRomanization(it) }
        "player_skip_silence" -> settings.skipSilence to { settingsRepository.setSkipSilence(it) }
        "player_confirm_loud_volume" -> settings.confirmLoudVolume to { settingsRepository.setConfirmLoudVolume(it) }
        "player_fine_volume" -> settings.finePlayerVolume to { settingsRepository.setFinePlayerVolume(it) }
        "player_volume_bar" -> settings.hidePlayerVolumeBar to { settingsRepository.setHidePlayerVolumeBar(it) }
        "player_keep_screen_on" -> settings.keepScreenOnPlayer to { settingsRepository.setKeepScreenOnPlayer(it) }
        "queue_persistent" -> autoLoadQueue to { playbackPrefs.setAutoLoadQueue(it) }
        "queue_duplicates" -> settings.preventDuplicateQueue to { settingsRepository.setPreventDuplicateQueue(it) }
        "queue_stop_on_clear" -> settings.stopMusicOnTaskClear to { settingsRepository.setStopMusicOnTaskClear(it) }
        else -> null
    }

    MaterialListActionRow(
        title = entry.title,
        subtitle = "${entry.category} · ${entry.subtitle}",
        index = index,
        count = count,
        showChevron = inlineSwitch == null,
        trailing = inlineSwitch?.let { (checked, onToggle) ->
            {
                Switch(
                    checked = checked,
                    onCheckedChange = onToggle,
                    thumbContent = if (checked) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = scheme.onPrimary,
                        checkedTrackColor = scheme.primary,
                    ),
                )
            }
        },
        testTag = "settings_search_result_${entry.id}",
        onClick = {
            if (inlineSwitch != null) inlineSwitch.second(!inlineSwitch.first) else onNavigate()
        },
    )
}
