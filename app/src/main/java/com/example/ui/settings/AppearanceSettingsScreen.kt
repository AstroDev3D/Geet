package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.settings.AppFontFamily
import com.example.data.settings.AppearancePreset
import com.example.data.settings.DefaultStartTab
import com.example.data.settings.DisplayDensity
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LyricsAlignment
import com.example.data.settings.MornyeAccent
import com.example.ui.components.BetaBadge
import com.example.ui.components.MornyePreviewTabBar
import com.example.ui.components.MornyeSlider
import com.example.ui.components.SolarIcons
import com.example.ui.components.bounceClick
import com.example.ui.components.mornyeGlassRim
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.findPaletteInfo
import com.example.ui.utils.MornyeMotion
import com.example.util.AppIconSwitcher
import kotlin.math.roundToInt

/**
 * Mornye (Beta)-styled Appearance & Personalisation screen preserving 100% of Geet's existing
 * appearance preferences while replicating Mornye's live preview card, accent swatch picker,
 * glass clarity slider, full liquid glass / outlines toggles, animation speed slider, and
 * switchable custom app icon picker.
 */
@Composable
fun ExpandedAppearanceSettingsScreen(
    themeViewModel: ThemeViewModel,
    settingsRepository: GeetSettingsRepository,
    onNavigateBack: () -> Unit,
    onOpenColorPalette: () -> Unit,
    onOpenCoverPhoto: () -> Unit,
    onOpenLiquidGlass: () -> Unit,
) {
    val context = LocalContext.current
    val themePrefs = remember { ThemePreferences(context) }
    val appIconSwitcher = remember { AppIconSwitcher(context.applicationContext) }

    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
    val reduceAnimations by themePrefs.reduceAnimations.collectAsStateWithLifecycle()
    val reduceBlur by themePrefs.reduceBlur.collectAsStateWithLifecycle()
    val playerArtworkColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val coverPhotoPath by themePrefs.coverPhotoPath.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    SettingsSubScreenScaffold(
        title = "Appearance",
        onNavigateBack = onNavigateBack,
    ) {
        val isMaterialSelected = settings.appAppearance == com.example.data.settings.AppAppearance.MATERIAL
        val isMatUi = com.example.ui.theme.isMaterialAppearance
        val activeTab = LocalSettingsActiveTab.current
        val showThemeTab = !isMatUi || activeTab == 0
        val showMotionTab = !isMatUi || activeTab == 1

        if (showThemeTab) {
        // 0. Live Appearance Preview Card (Regular liquid-glass vs Mornye Material 3 Expressive)
        if (isMaterialSelected) {
            MaterialExpressivePreviewCard(appName = stringResource(id = R.string.app_name))
        } else {
            MornyeThemePreviewCard(appName = stringResource(id = R.string.app_name))
        }

        // 1. Primary Appearance Mode Selector (Liquid Glass | Material)
        Material3SettingsGroup(
            title = "Appearance",
            footer = if (isMaterialSelected) {
                "Material applies Mornye's Material 3 Expressive design system across every screen, bar, player, dialog, and menu."
            } else {
                "Liquid Glass preserves Geet's smoked liquid-glass design. Switch to Material anytime for Mornye's Material 3 Expressive redesign."
            },
        ) {
            val isMatTile = com.example.ui.theme.isMaterialAppearance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isMatTile) {
                            Modifier
                                .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                                .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                        } else Modifier
                    )
                    .padding(horizontal = if (isMatTile) 20.dp else 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.example.data.settings.AppAppearance.entries.forEach { mode ->
                        val active = settings.appAppearance == mode
                        Surface(
                            onClick = { settingsRepository.setAppAppearance(mode) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (active) 2.dp else 0.75.dp,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("appearance_mode_${mode.name.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (mode == com.example.data.settings.AppAppearance.REGULAR) "Smoked Glass" else "M3 Expressive",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Theme",
                subtitle = "Follow system appearance or lock light / dark mode",
                options = listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                ),
                selected = themeMode,
                onSelect = { themeViewModel.setThemeMode(it) },
                testTagPrefix = "appearance_theme",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "AMOLED Pure Black",
                subtitle = "Use true #000000 backgrounds in dark mode",
                icon = Icons.Outlined.DarkMode,
                checked = amoledTheme,
                onCheckedChange = { themeViewModel.setAmoledTheme(it) },
                testTag = "appearance_amoled_toggle",
            )
            if (!isMaterialSelected) {
                SettingsGroupDivider()
                PreferenceEntry(
                    title = "Mornye Style",
                    subtitle = "Native liquid-glass interface & motion language",
                    icon = Icons.Outlined.Layers,
                    showChevron = false,
                    testTag = "appearance_mornye_style_toggle",
                    onClick = { settingsRepository.setMornyeStyleEnabled(!settings.mornyeStyleEnabled) },
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BetaBadge(label = "Beta")
                            com.example.ui.components.GlassSwitch(
                                checked = settings.mornyeStyleEnabled,
                                onCheckedChange = { settingsRepository.setMornyeStyleEnabled(it) },
                            )
                        }
                    },
                )
            }
        }

        // 2. Accent & Wallpaper Dynamic Color Picker (works in both Regular and Material!)
        Material3SettingsGroup(
            title = if (isMaterialSelected) "Colors" else "Accent Color",
            footer = if (isMaterialSelected) {
                "Pick a seed color below or tap Wallpaper & Custom Palettes to use Android Material You wallpaper colors."
            } else {
                null
            },
        ) {
            if (isMaterialSelected) {
                SwitchPreference(
                    title = "Dynamic Wallpaper Colors",
                    subtitle = "Adapt Material 3 tonal palette from your device wallpaper (Android 12+)",
                    icon = Icons.Outlined.ColorLens,
                    checked = !settings.mornyeUseCustomAccent && colorPalette == ThemePreferences.DEFAULT_COLOR_PALETTE,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            settingsRepository.setMornyeUseCustomAccent(false)
                            themeViewModel.setColorPalette(ThemePreferences.DEFAULT_COLOR_PALETTE)
                        } else {
                            settingsRepository.setMornyeUseCustomAccent(true)
                        }
                    },
                    testTag = "appearance_material_dynamic_toggle",
                )
                SettingsGroupDivider()
            }
            MornyeAccentPickerRow(
                selected = settings.mornyeAccent,
                isDark = isDark,
                onSelect = { accent ->
                    settingsRepository.setMornyeAccent(accent)
                    if (settings.matchIconToAccent && appIconSwitcher.supported) {
                        settingsRepository.setAppIconVariant(accent.iconId)
                        appIconSwitcher.choose(accent.iconId)
                        appIconSwitcher.reconcile(leavingApp = false)
                    }
                },
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Wallpaper & Custom Palettes",
                subtitle = "Dynamic Material You and curated color themes",
                icon = Icons.Outlined.Palette,
                trailingText = if (settings.mornyeUseCustomAccent) {
                    settings.mornyeAccent.label
                } else {
                    findPaletteInfo(colorPalette)?.name ?: "Dynamic"
                },
                testTag = "appearance_color_palette_row",
                onClick = {
                    settingsRepository.setMornyeUseCustomAccent(false)
                    onOpenColorPalette()
                },
            )
        }

        // 3. Liquid Glass Controls (shown when Regular mode is active; preserved via note in Material)
        if (!isMaterialSelected) {
            Material3SettingsGroup(title = "Liquid Glass") {
                MornyeGlassClarityRow(
                    clarity = settings.mornyeGlassClarity,
                    fullLiquidGlass = settings.mornyeFullLiquidGlass,
                    showOutlines = settings.mornyeGlassOutlines,
                    reduceBlur = reduceBlur,
                    onClarityChange = { settingsRepository.setMornyeGlassClarity(it) },
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Full Liquid Glass",
                    subtitle = "Continuous optical lens refraction on floating bars and circles (uses more GPU)",
                    icon = Icons.Default.AutoAwesome,
                    checked = settings.mornyeFullLiquidGlass,
                    enabled = !reduceBlur,
                    onCheckedChange = { settingsRepository.setMornyeFullLiquidGlass(it) },
                    testTag = "appearance_full_liquid_glass_toggle",
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Glass Outlines",
                    subtitle = "Draw dual-stroke specular edge rims around glass surfaces",
                    icon = Icons.Outlined.Tune,
                    checked = settings.mornyeGlassOutlines,
                    onCheckedChange = { settingsRepository.setMornyeGlassOutlines(it) },
                    testTag = "appearance_glass_outlines_toggle",
                )
                SettingsGroupDivider()
                PreferenceEntry(
                    title = "Liquid Glass Studio",
                    subtitle = "Fine-tune shader blur radius, refraction depth, and puck glow",
                    icon = Icons.Default.AutoAwesome,
                    trailingText = if (reduceBlur) "Reduced" else settings.glassStyle.name.lowercase().replaceFirstChar { it.uppercase() },
                    testTag = "appearance_liquid_glass_row",
                    onClick = onOpenLiquidGlass,
                )
            }
        } else {
            Material3SettingsGroup(
                title = "Liquid Glass & Seasonal",
                footer = "Tune Liquid Glass shader settings saved for Cupertino appearance. Holiday snow falls gently behind Material pages and settles on the mini-player rim.",
            ) {
                PreferenceEntry(
                    title = "Liquid Glass",
                    subtitle = "Style, blur, refraction, tint & contrast (for Cupertino mode)",
                    icon = Icons.Default.AutoAwesome,
                    trailingText = if (reduceBlur) "Reduced" else settings.glassStyle.name.lowercase().replaceFirstChar { it.uppercase() },
                    testTag = "appearance_liquid_glass_row",
                    onClick = onOpenLiquidGlass,
                )
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Holiday Snow",
                    subtitle = "Falling flakes behind pages and brushable snow ledge on the mini-player",
                    icon = Icons.Default.AutoAwesome,
                    checked = settings.holidaySnowEnabled,
                    onCheckedChange = { settingsRepository.setHolidaySnowEnabled(it) },
                    testTag = "appearance_holiday_snow_toggle",
                )
            }
        }

        // 4. Switchable Custom App Icons (Mornye pattern using Geet's own emblem)
        AppIconSettingSection(
            selectedIconId = settings.appIconVariant,
            matchAccent = settings.matchIconToAccent,
            currentAccent = settings.mornyeAccent,
            settingsRepository = settingsRepository,
        )

        // 5. Curated Theme Presets
        Material3SettingsGroup(title = "Theme Presets") {
            val isMatPreset = com.example.ui.theme.isMaterialAppearance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isMatPreset) {
                            Modifier
                                .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                                .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                        } else Modifier
                    )
                    .padding(vertical = 14.dp),
            ) {
                Text(
                    text = "One-tap visual themes (only updates theme, palette, and glass)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppearancePreset.entries.forEach { preset ->
                        val isActive = themeMode == preset.themeMode &&
                            amoledTheme == preset.amoledBlack &&
                            colorPalette == preset.colorPaletteId &&
                            settings.glassStyle == preset.glassStyle
                        PresetPreviewCard(
                            preset = preset,
                            isActive = isActive,
                            onClick = {
                                settingsRepository.setMornyeUseCustomAccent(false)
                                settingsRepository.applyAppearancePreset(preset, themePrefs)
                            },
                        )
                    }
                }
            }
        }
        } // end showThemeTab

        if (showMotionTab) {
        // 6. Motion & Animation Speed
        Material3SettingsGroup(title = "Motion") {
            MornyeAnimationSpeedRow(
                speed = settings.animationSpeed,
                enabled = !reduceAnimations,
                onSpeedChange = { settingsRepository.setAnimationSpeed(it) },
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Reduce Dynamic Blur",
                subtitle = "Use crisp translucent surfaces instead of real-time backdrop blur",
                icon = Icons.Outlined.BlurOff,
                checked = reduceBlur,
                onCheckedChange = { themePrefs.setReduceBlur(it) },
                testTag = "appearance_reduce_blur_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Reduce Animations",
                subtitle = "Replace spring transitions with quick 150ms crossfades",
                icon = Icons.Outlined.Animation,
                checked = reduceAnimations,
                onCheckedChange = { themePrefs.setReduceAnimations(it) },
                testTag = "appearance_reduce_animations_toggle",
            )
        }

        // 7. Typography & Header Artwork
        Material3SettingsGroup(title = "Typography & Cover") {
            SegmentedPreference(
                title = "Font Style",
                subtitle = settings.appFontFamily.subtitle,
                options = AppFontFamily.entries.map { it to it.label },
                selected = settings.appFontFamily,
                onSelect = { settingsRepository.setAppFontFamily(it) },
                testTagPrefix = "appearance_font",
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "Now Playing · Midnight Resonance",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = resolveComposeFontFamily(settings.appFontFamily),
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Applied across Geet's screens, library, and player.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = resolveComposeFontFamily(settings.appFontFamily),
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Custom Cover Photo",
                subtitle = if (!coverPhotoPath.isNullOrBlank()) {
                    "Personal home header banner active"
                } else {
                    "Pick a personal banner photo for the Home screen"
                },
                icon = Icons.Outlined.Image,
                trailingText = if (!coverPhotoPath.isNullOrBlank()) "Active" else "None",
                testTag = "appearance_cover_photo_row",
                onClick = onOpenCoverPhoto,
            )
        }

        // 8. Colors & Layout
        Material3SettingsGroup(title = "Layout & Playback Visuals") {
            SwitchPreference(
                title = "Dynamic Album Art Colors",
                subtitle = "Tint the full player and mini player from the current track's artwork",
                icon = Icons.Outlined.ColorLens,
                checked = playerArtworkColors,
                onCheckedChange = { themePrefs.setPlayerArtworkColors(it) },
                testTag = "appearance_artwork_colors_toggle",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Display Density",
                subtitle = "Controls spacing inside settings and adaptive rows",
                options = DisplayDensity.entries.map { it to it.label },
                selected = settings.displayDensity,
                onSelect = { settingsRepository.setDisplayDensity(it) },
                testTagPrefix = "appearance_density",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Default Start Tab",
                subtitle = "Which tab Geet opens first on launch",
                options = DefaultStartTab.entries.map { it to it.label },
                selected = settings.defaultStartTab,
                onSelect = { settingsRepository.setDefaultStartTab(it) },
                testTagPrefix = "appearance_start_tab",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Lyrics Text Alignment",
                subtitle = "Horizontal alignment for synced & plain lyrics in the player",
                options = LyricsAlignment.entries.map { it to it.label },
                selected = settings.lyricsAlignment,
                onSelect = { settingsRepository.setLyricsAlignment(it) },
                testTagPrefix = "appearance_lyrics_align",
            )
        }
        } // end showMotionTab
    }
}

/**
 * Replicates Mornye's `_ThemePreviewCard` showing live grouped surface, large title,
 * accent row, and miniature floating navigation bar.
 */
@Composable
private fun MornyeThemePreviewCard(appName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp),
    ) {
        Text(
            text = "Library",
            style = AppTheme.type.largeTitle.copy(letterSpacing = (-0.7).sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        MornyePreviewTabBar(
            items = listOf(
                SolarIcons.HomeBold to "Home",
                SolarIcons.LibraryBold to "Library",
                SolarIcons.PlaylistBold to "Playlists",
            ),
            selectedIndex = 1,
        )
    }
}

/**
 * Recreates Mornye's Material 3 Expressive `_ThemePreviewCard`:
 * `surfaceContainerHighest` `28dp` rounded card with decorative `primaryContainer` /
 * `tertiaryContainer` circles and a floating `surface` `20dp` inner player card.
 */
@Composable
private fun MaterialExpressivePreviewCard(appName: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(scheme.surfaceContainerHighest)
            .padding(20.dp),
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .align(Alignment.TopEnd)
                .clip(CircleShape)
                .background(scheme.primaryContainer.copy(alpha = 0.72f)),
        )
        Box(
            modifier = Modifier
                .size(84.dp)
                .align(Alignment.BottomStart)
                .clip(CircleShape)
                .background(scheme.tertiaryContainer.copy(alpha = 0.65f)),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Material 3 Expressive",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.secondaryContainer),
                )
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 38.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.secondaryContainer),
                )
            }
        }
    }
}

/**
 * Replicates Mornye's `_MornyeAccentPicker` (7 calibrated circular swatches in one crisp row).
 */
@Composable
private fun MornyeAccentPickerRow(
    selected: MornyeAccent,
    isDark: Boolean,
    onSelect: (MornyeAccent) -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = 14.dp),
    ) {
        val count = MornyeAccent.entries.size
        val size = ((maxWidth - 6.dp * (count - 1)) / count).coerceIn(32.dp, 46.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MornyeAccent.entries.forEach { accent ->
                val color = accent.colorFor(isDark)
                val isSelected = accent == selected
                val fg = if (color.luminance() > 0.55f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .size(size)
                        .testTag("mornye_accent_${accent.id}")
                        .semantics { this.selected = isSelected }
                        .clip(CircleShape)
                        .then(
                            if (isMaterial) Modifier.clickable { onSelect(accent) }
                            else Modifier.bounceClick(pressedScale = 0.88f) { onSelect(accent) }
                        )
                        .background(color)
                        .border(
                            width = if (isSelected) 2.dp else 0.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.16f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = accent.label,
                            tint = fg,
                            modifier = Modifier.size(if (size < 36.dp) 14.dp else 20.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Replicates Mornye's `_MornyeGlassClaritySlider` with live gradient sample card & glass bar.
 */
@Composable
private fun MornyeGlassClarityRow(
    clarity: Float,
    fullLiquidGlass: Boolean,
    showOutlines: Boolean,
    reduceBlur: Boolean,
    onClarityChange: (Float) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pct = (clarity.coerceIn(0f, 1f) * 100f).roundToInt()
    val sampleOpacity = if (isDark) (0.76f - clarity * 0.44f).coerceIn(0.28f, 0.84f) else (0.88f - clarity * 0.40f).coerceIn(0.42f, 0.92f)
    val baseGlass = if (isDark) Color(0xFF1C1C20) else Color(0xFFFBFBFD)
    val gradColors = listOf(
        MaterialTheme.colorScheme.primary,
        Color(0xFF277F94),
        Color(0xFFC69756),
    ).map { c -> if (isDark) c else androidx.compose.ui.graphics.lerp(Color.White, c, 0.4f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Glass Clarity",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (reduceBlur) "Dynamic blur is turned off in Motion settings." else "Balance tinted legibility with clear liquid transparency.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(gradColors))
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(baseGlass.copy(alpha = if (reduceBlur) 0.88f else sampleOpacity))
                    .mornyeGlassRim(isDark = isDark, cornerRadius = 22.dp, enabled = showOutlines)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = if (isDark) Color.White else Color.Black,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (fullLiquidGlass) "Liquid Glass" else "Frosted Blur",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) Color.White else Color.Black,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = if (isDark) Color.White else Color.Black,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        MornyeSlider(
            value = clarity,
            onValueChange = onClarityChange,
            valueRange = 0f..1f,
            steps = 19,
            enabled = !reduceBlur,
            contentDescriptionLabel = "Glass clarity $pct percent",
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Tinted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Clear", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!reduceBlur && clarity >= 0.9f) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "High clarity renders more live backdrop detail behind glass surfaces.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Replicates Mornye's `_AnimationSpeedRow` (`0.5x` .. `2.0x` in 6 discrete steps).
 */
@Composable
private fun MornyeAnimationSpeedRow(
    speed: Float,
    enabled: Boolean,
    onSpeedChange: (Float) -> Unit,
) {
    val pct = (speed * 100f).roundToInt()
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.connectedRowInnerRadius))
                        .background(com.example.ui.theme.materialGroupColor(MaterialTheme.colorScheme))
                } else Modifier
            )
            .padding(horizontal = if (isMaterial) 20.dp else 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Animation Speed",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Global pace for springs, pills, and page transitions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isMaterial) {
            com.example.ui.material.MaterialStandardSlider(
                value = speed.coerceIn(MornyeMotion.MinAnimationSpeed, MornyeMotion.MaxAnimationSpeed),
                onValueChange = onSpeedChange,
                valueRange = MornyeMotion.MinAnimationSpeed..MornyeMotion.MaxAnimationSpeed,
                steps = 5,
                enabled = enabled,
                contentDescriptionLabel = "Animation speed $pct percent",
                modifier = Modifier.padding(start = 36.dp),
            )
        } else {
            MornyeSlider(
                value = speed.coerceIn(MornyeMotion.MinAnimationSpeed, MornyeMotion.MaxAnimationSpeed),
                onValueChange = onSpeedChange,
                valueRange = MornyeMotion.MinAnimationSpeed..MornyeMotion.MaxAnimationSpeed,
                steps = 5,
                enabled = enabled,
                contentDescriptionLabel = "Animation speed $pct percent",
                modifier = Modifier.padding(start = 36.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Slower", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Faster", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PresetPreviewCard(
    preset: AppearancePreset,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = Color(preset.backgroundPreviewHex)
    val accentColor = Color(preset.accentPreviewHex)
    val isLightBg = bgColor.red * 0.299f + bgColor.green * 0.587f + bgColor.blue * 0.114f > 0.6f
    val fgColor = if (isLightBg) Color(0xFF141418) else Color.White

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier
            .width(156.dp)
            .testTag("preset_card_${preset.name}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor, accentColor.copy(alpha = 0.45f)),
                            ),
                        ),
                )
                if (isActive) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Active preset",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun resolveComposeFontFamily(family: AppFontFamily): FontFamily = when (family) {
    AppFontFamily.SYSTEM -> FontFamily.Default
    AppFontFamily.SANS_SERIF -> FontFamily.SansSerif
    AppFontFamily.SERIF -> FontFamily.Serif
    AppFontFamily.MONOSPACE -> FontFamily.Monospace
    AppFontFamily.CURSIVE_ACCENT -> FontFamily.SansSerif
}
