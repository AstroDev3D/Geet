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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.vector.ImageVector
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
    Column {
        Text(
            text = title.uppercase(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
        )
        content()
    }
}

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    showChevron: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "rowScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon = icon, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = titleColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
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
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "toggleScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = null) { onToggle(!enabled) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon = icon, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        com.example.ui.components.GlassSwitch(
            checked = enabled,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
private fun SettingsRowIcon(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
    }
}

@Composable
internal fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    )
}

@Composable
internal fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hubScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon = icon, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(44.dp),
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content,
        )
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
    val themePreferences = remember(context) { ThemePreferences(context) }
    val profileViewModel: ProfileViewModel = viewModel()

    val backStack = remember { mutableStateListOf(SettingsRoute.HOME) }
    val currentRoute = backStack.lastOrNull() ?: SettingsRoute.HOME

    fun navigateTo(route: SettingsRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true) {
        popRoute()
    }

    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs)) togetherWith
                    fadeOut(androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs))
            } else if (targetState == SettingsRoute.HOME) {
                (fadeIn(Motion.appear()) + slideInHorizontally(Motion.push()) { -it / 4 }) togetherWith
                    (fadeOut(Motion.appear()) + slideOutHorizontally(Motion.push()) { it / 3 })
            } else {
                (fadeIn(Motion.appear()) + slideInHorizontally(Motion.push()) { it / 3 }) togetherWith
                    (fadeOut(Motion.appear()) + slideOutHorizontally(Motion.push()) { -it / 4 })
            }
        },
        label = "geetSettingsNavigation",
    ) { route ->
        when (route) {
            SettingsRoute.HOME -> SettingsHomeScreen(
                themeViewModel = themeViewModel,
                profileViewModel = profileViewModel,
                settingsRepository = settingsRepository,
                themePreferences = themePreferences,
                trackViewModel = trackViewModel,
                onNavigateBack = onNavigateBack,
                onNavigateTo = { navigateTo(it) },
            )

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
        }
    }
}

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
    val reduceBlur by themePreferences.reduceBlur.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val trackCount = trackViewModel?.tracks?.collectAsStateWithLifecycle()?.value?.size ?: 0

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

    val glassSummary = when {
        !settings.glassGlobalEnabled -> "Off"
        reduceBlur -> "Reduced Blur"
        else -> settings.glassStyle.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_home_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Live Search Bar indexed via SettingsSearchCatalog
                item(key = "settings_search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search settings (glass, AMOLED, EQ, backup...)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search settings",
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("settings_search_clear"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input"),
                    )
                }

                if (searchQuery.isNotBlank()) {
                    item(key = "settings_search_results") {
                        if (searchResults.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = "No matching settings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Try searching for \"Liquid Glass\", \"AMOLED\", \"Equalizer\", \"Excluded folders\", or \"Backup\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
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
                    // 2. Profile Hero Card
                    item(key = "settings_profile_card") {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_category_profile")
                                .clip(RoundedCornerShape(26.dp))
                                .clickable { onNavigateTo(SettingsRoute.PROFILE) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProfileAvatar(profile = activeProfile, size = 56)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeProfile?.name ?: "Local Listener",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Offline profile · Name, avatar & local preferences",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Profile settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // 3. Appearance & Liquid Glass
                    item(key = "settings_group_visuals") {
                        Material3SettingsGroup(title = "Appearance & Visuals") {
                            PreferenceEntry(
                                title = "Appearance & Personalisation",
                                subtitle = "Theme, AMOLED black, presets, fonts, cover photo & layout",
                                icon = Icons.Outlined.Palette,
                                trailingText = themeSummary,
                                testTag = "settings_category_appearance",
                                onClick = { onNavigateTo(SettingsRoute.APPEARANCE) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Liquid Glass",
                                subtitle = "Live preview, glass style, blur, lens refraction, tint & puck",
                                icon = Icons.Default.AutoAwesome,
                                trailingText = glassSummary,
                                testTag = "settings_category_liquid_glass",
                                onClick = { onNavigateTo(SettingsRoute.LIQUID_GLASS) },
                            )
                        }
                    }

                    // 4. Player, Audio, Local Library & Queue
                    item(key = "settings_group_audio_library") {
                        Material3SettingsGroup(title = "Audio, Library & Playback") {
                            PreferenceEntry(
                                title = "Player & Audio",
                                subtitle = "Equalizer, skip silence, crossfade, speed, volume bar & wake lock",
                                icon = Icons.Outlined.GraphicEq,
                                trailingText = if (settings.skipSilence) "Skip Silence" else "${settings.defaultPlaybackSpeed}x",
                                testTag = "settings_category_player_audio",
                                onClick = { onNavigateTo(SettingsRoute.PLAYER_AUDIO) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Local Music Library",
                                subtitle = "Import local audio, rescan metadata & excluded SAF folders",
                                icon = Icons.Outlined.FolderCopy,
                                trailingText = "$trackCount tracks",
                                testTag = "settings_category_local_library",
                                onClick = { onNavigateTo(SettingsRoute.LOCAL_LIBRARY) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Playback & Queue",
                                subtitle = "Persistent queue, shuffle/repeat memory, duplicates & task clear",
                                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                                testTag = "settings_category_playback_queue",
                                onClick = { onNavigateTo(SettingsRoute.PLAYBACK_QUEUE) },
                            )
                        }
                    }

                    // 5. Storage, Privacy, Backup & About
                    item(key = "settings_group_data_system") {
                        Material3SettingsGroup(title = "Storage, Privacy & System") {
                            PreferenceEntry(
                                title = "Storage & Cache",
                                subtitle = "Artwork & lyrics cache limit, breakdown & safe cleanup",
                                icon = Icons.Outlined.Storage,
                                testTag = "settings_category_storage_cache",
                                onClick = { onNavigateTo(SettingsRoute.STORAGE_CACHE) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Privacy & Data",
                                subtitle = "Listening history toggle, retention window & offline guarantee",
                                icon = Icons.Outlined.Shield,
                                testTag = "settings_category_privacy_data",
                                onClick = { onNavigateTo(SettingsRoute.PRIVACY_DATA) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "Backup & Restore",
                                subtitle = "Export or restore settings, glass studio & playlists as JSON",
                                icon = Icons.Outlined.Backup,
                                testTag = "settings_category_backup_restore",
                                onClick = { onNavigateTo(SettingsRoute.BACKUP_RESTORE) },
                            )
                            SettingsGroupDivider()
                            PreferenceEntry(
                                title = "About GEET",
                                subtitle = "Version $versionName (Build $versionCode) · Licenses & credits",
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
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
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
