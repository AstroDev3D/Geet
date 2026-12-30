package com.example.ui.material

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import com.example.data.settings.GeetSettingsRepository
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

/**
 * Pure Mornye v5.6.1 `SettingsPlacesRoot` (`screens/settings/places`):
 * - Top profile card (`MaterialSettingsProfileCard`) with live avatar & track/playlist summary.
 * - Interactive search bar with **live inline switches & sliders** directly inside search results.
 * - Visual Bento / Mosaic `PlaceGrid` (8dp gap, 22dp corners, wide leader tiles over 2-column pairs):
 *   1. Appearance (wide leader) — live miniature theme preview + Sun/Moon quick toggle firing
 *      Mornye's 9-wave radial [ThemeRevealHost] transition from exact button coordinates!
 *   2. Cover Photo + Liquid Glass (pair)
 *   3. Playback & Queue (wide leader)
 *   4. Player & Audio + Local Library (pair)
 *   5. Storage & Cache + Privacy & Data (pair)
 *   6. Backup & Restore + About Geet (pair)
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
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val themeReveal = LocalThemeRevealController.current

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
    val tracks = trackViewModel?.tracks?.collectAsStateWithLifecycle()?.value.orEmpty()
    val playlists = trackViewModel?.playlists?.collectAsStateWithLifecycle()?.value.orEmpty()
    val eqState = trackViewModel?.equalizerState?.collectAsStateWithLifecycle()?.value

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
        if (eqState != null) {
            listOf(eqState.band60Hz, eqState.band230Hz, eqState.band910Hz, eqState.band36kHz, eqState.band14kHz)
        } else {
            listOf(0f, 0f, 0f, 0f, 0f)
        }
    }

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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 36.dp),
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
                                        settingsRepository = settingsRepository,
                                        themeViewModel = themeViewModel,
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
                        Surface(
                            onClick = { onNavigateTo(SettingsRoute.PROFILE) },
                            shape = RoundedCornerShape(22.dp),
                            color = materialGroupColor(scheme),
                            modifier = Modifier
                                .fillMaxWidth()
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

                    // 3. Bento PlaceGrid (8dp gap, 22dp corners, wide leaders over 2-col pairs)
                    item(key = "places-grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Wide Leader: Appearance w/ interactive Sun/Moon radial ThemeReveal toggle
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_category_appearance"),
                                onClick = { onNavigateTo(SettingsRoute.APPEARANCE) },
                                topOverlay = {
                                    FilledTonalIconButton(
                                        onClick = {
                                            val targetMode = if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK
                                            if (themeReveal != null) {
                                                themeReveal.reveal(sunMoonCenter) {
                                                    themeViewModel.setThemeMode(targetMode)
                                                }
                                            } else {
                                                themeViewModel.setThemeMode(targetMode)
                                            }
                                        },
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = scheme.surfaceContainerHighest.copy(alpha = 0.92f),
                                            contentColor = scheme.primary,
                                        ),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .onGloballyPositioned { coords ->
                                                val p = coords.positionInRoot()
                                                sunMoonCenter = Offset(p.x + coords.size.width * 0.5f, p.y + coords.size.height * 0.5f)
                                            },
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkNow) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = "Toggle light / dark theme",
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )

                            // Pair: Home Cover Photo + Liquid Glass Studio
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_cover_photo"),
                                    onClick = { onNavigateTo(SettingsRoute.COVER_PHOTO) },
                                )
                                PlaceTileCard(
                                    title = "Liquid Glass",
                                    fact = "Saved for Liquid Glass",
                                    height = 148.dp,
                                    route = SettingsRoute.LIQUID_GLASS,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_liquid_glass"),
                                    onClick = { onNavigateTo(SettingsRoute.LIQUID_GLASS) },
                                )
                            }

                            // Wide Leader: Queue & Playback
                            PlaceTileCard(
                                title = "Queue & playback",
                                fact = if (settings.rememberShuffleRepeat) "Remembers shuffle & repeat" else "Fresh session queue",
                                height = 126.dp,
                                route = SettingsRoute.PLAYBACK_QUEUE,
                                settings = settings,
                                themeMode = themeMode,
                                eqEnabled = eqState?.isEnabled == true,
                                eqGains = eqGains,
                                coverEnabled = coverEnabled,
                                trackCount = tracks.size,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_category_playback_queue"),
                                onClick = { onNavigateTo(SettingsRoute.PLAYBACK_QUEUE) },
                            )

                            // Pair: Player & Audio (with live EQ curve!) + Local Library
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlaceTileCard(
                                    title = "Player & audio",
                                    fact = if (eqState?.isEnabled == true) "EQ: ${eqState.preset}" else if (settings.skipSilence) "Skip silence" else "${settings.defaultPlaybackSpeed}x speed",
                                    height = 152.dp,
                                    route = SettingsRoute.PLAYER_AUDIO,
                                    settings = settings,
                                    themeMode = themeMode,
                                    eqEnabled = eqState?.isEnabled == true,
                                    eqGains = eqGains,
                                    coverEnabled = coverEnabled,
                                    trackCount = tracks.size,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_player_audio"),
                                    onClick = { onNavigateTo(SettingsRoute.PLAYER_AUDIO) },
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_local_library"),
                                    onClick = { onNavigateTo(SettingsRoute.LOCAL_LIBRARY) },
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_storage_cache"),
                                    onClick = { onNavigateTo(SettingsRoute.STORAGE_CACHE) },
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_privacy_data"),
                                    onClick = { onNavigateTo(SettingsRoute.PRIVACY_DATA) },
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_backup_restore"),
                                    onClick = { onNavigateTo(SettingsRoute.BACKUP_RESTORE) },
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_category_about"),
                                    onClick = { onNavigateTo(SettingsRoute.ABOUT) },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topOverlay: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = materialGroupColor(scheme),
        modifier = modifier.height(height),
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
            )
            if (topOverlay != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    topOverlay()
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = fact,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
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
    settingsRepository: GeetSettingsRepository,
    themeViewModel: ThemeViewModel,
    onNavigate: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val inlineSwitch: Pair<Boolean, (Boolean) -> Unit>? = when (entry.id) {
        "appearance_amoled" -> amoledTheme to { themeViewModel.setAmoledTheme(it) }
        "player_skip_silence" -> settings.skipSilence to { settingsRepository.setSkipSilence(it) }
        "player_hide_volume" -> settings.hidePlayerVolumeBar to { settingsRepository.setHidePlayerVolumeBar(it) }
        "player_keep_screen_on" -> settings.keepScreenOnPlayer to { settingsRepository.setKeepScreenOnPlayer(it) }
        "queue_remember_modes" -> settings.rememberShuffleRepeat to { settingsRepository.setRememberShuffleRepeat(it) }
        "queue_prevent_duplicates" -> settings.preventDuplicateQueue to { settingsRepository.setPreventDuplicateQueue(it) }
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
