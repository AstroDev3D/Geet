package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ViewAgenda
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.AppFontFamily
import com.example.data.settings.AppearancePreset
import com.example.data.settings.DefaultStartTab
import com.example.data.settings.DisplayDensity
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LyricsAlignment
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeViewModel
import com.example.ui.theme.findPaletteInfo

/**
 * Expanded Appearance & Personalisation screen preserving 100% of GEET's existing
 * appearance preferences (ThemeMode, AMOLED, ColorPalette, Cover Photo, Reduce Animations,
 * Reduce Blur, Album Art Colors) and adding BeatWave-inspired Theme Presets, Font Style,
 * Display Density, Default Start Tab, and Lyrics Alignment.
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

    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()
    val colorPalette by themeViewModel.colorPalette.collectAsStateWithLifecycle()
    val reduceAnimations by themePrefs.reduceAnimations.collectAsStateWithLifecycle()
    val reduceBlur by themePrefs.reduceBlur.collectAsStateWithLifecycle()
    val playerArtworkColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val coverPhotoPath by themePrefs.coverPhotoPath.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()

    SettingsSubScreenScaffold(
        title = "Appearance & Personalisation",
        onNavigateBack = onNavigateBack,
    ) {
        // 1. Theme & AMOLED
        Material3SettingsGroup(title = "Theme") {
            SegmentedPreference(
                title = "App Theme",
                subtitle = "Follow system appearance or force light / dark mode",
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
                subtitle = "Use true #000000 backgrounds in dark theme",
                icon = Icons.Outlined.DarkMode,
                checked = amoledTheme,
                onCheckedChange = { themeViewModel.setAmoledTheme(it) },
                testTag = "appearance_amoled_toggle",
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Color Palette",
                subtitle = "Dynamic wallpaper colors & custom accent schemes",
                icon = Icons.Outlined.Palette,
                trailingText = findPaletteInfo(colorPalette)?.name ?: "Dynamic",
                testTag = "appearance_color_palette_row",
                onClick = onOpenColorPalette,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Liquid Glass Studio",
                subtitle = "Customize blur radius, refraction lens, vibrancy, and puck glow",
                icon = Icons.Default.AutoAwesome,
                trailingText = if (reduceBlur) "Reduced" else settings.glassStyle.name.lowercase().replaceFirstChar { it.uppercase() },
                testTag = "appearance_liquid_glass_row",
                onClick = onOpenLiquidGlass,
            )
        }

        // 2. Curated Theme Presets
        Material3SettingsGroup(title = "Theme Presets") {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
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
                            onClick = { settingsRepository.applyAppearancePreset(preset, themePrefs) },
                        )
                    }
                }
            }
        }

        // 3. Typography & Header Artwork
        Material3SettingsGroup(title = "Typography & Branding") {
            SegmentedPreference(
                title = "Font Style",
                subtitle = settings.appFontFamily.subtitle,
                options = AppFontFamily.entries.map { it to it.label },
                selected = settings.appFontFamily,
                onSelect = { settingsRepository.setAppFontFamily(it) },
                testTagPrefix = "appearance_font",
            )
            // Live typography preview strip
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
                        text = "Applied across GEET's screens, library, and player.",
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
                    "Personal 16:9 home header banner active"
                } else {
                    "Pick a personal banner photo for the Home screen"
                },
                icon = Icons.Outlined.Image,
                trailingText = if (!coverPhotoPath.isNullOrBlank()) "Active" else "None",
                testTag = "appearance_cover_photo_row",
                onClick = onOpenCoverPhoto,
            )
        }

        // 4. Visual Motion, Colors & Layout
        Material3SettingsGroup(title = "Visual Effects & Layout") {
            SwitchPreference(
                title = "Dynamic Album Art Colors",
                subtitle = "Tint the full player and mini player from the current track's artwork",
                icon = Icons.Outlined.ColorLens,
                checked = playerArtworkColors,
                onCheckedChange = { themePrefs.setPlayerArtworkColors(it) },
                testTag = "appearance_artwork_colors_toggle",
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
                subtitle = "Tone down decorative motion and spring transitions",
                icon = Icons.Outlined.Animation,
                checked = reduceAnimations,
                onCheckedChange = { themePrefs.setReduceAnimations(it) },
                testTag = "appearance_reduce_animations_toggle",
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
                subtitle = "Which tab GEET opens first on launch",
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
                                listOf(accentColor, accentColor.copy(alpha = 0.45f))
                            )
                        )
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
