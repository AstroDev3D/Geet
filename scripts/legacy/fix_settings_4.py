import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

# Merge Album Art Colors to Appearance
appearance_amoled = r'SettingsToggleRow\(\s*icon = Icons.Rounded.Contrast,\s*title = "AMOLED Black",\s*subtitle = if \(amoledTheme\) "Pure black backgrounds in dark theme" else "Standard dark backgrounds",\s*enabled = amoledTheme,\s*onToggle = \{ themeViewModel.setAmoledTheme\(it\) \}\s*\)'
new_amoled_and_album = r'''SettingsToggleRow(
                        icon = Icons.Rounded.Contrast,
                        title = "AMOLED Black",
                        subtitle = if (amoledTheme) "Pure black backgrounds in dark theme" else "Standard dark backgrounds",
                        enabled = amoledTheme,
                        onToggle = { themeViewModel.setAmoledTheme(it) }
                    )
                    SettingsDivider()
                    
                    val playerArtworkColors by themeViewModel.playerArtworkColors.collectAsStateWithLifecycle()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Palette,
                        title = "Album Art Colors",
                        subtitle = "Color the expanded player's buttons from the current cover",
                        enabled = playerArtworkColors,
                        onToggle = { themeViewModel.setPlayerArtworkColors(it) }
                    )'''
text = re.sub(appearance_amoled, new_amoled_and_album, text)

# Remove Player Hub Row
player_hub_row = r'SettingsDivider\(\)\s*SettingsHubRow\(icon = Icons.Rounded.Style, title = "Player", value = "Player styles and UI", onClick = \{ currentSubScreen = "Player" \}\)'
text = re.sub(player_hub_row, '', text)

# Remove PlayerSettingsScreen
text = re.sub(r'@Composable\s*internal fun PlayerSettingsScreen.*?^}', '', text, flags=re.MULTILINE | re.DOTALL)

# Also fix the Hub routing
text = text.replace('"Player" -> PlayerSettingsScreen(themeViewModel, onBack = { currentSubScreen = "Hub" }, onNavigateToStyle = {})', '')

# Update Playback Hub row and PlaybackSettingsScreen to remove autoLoadQueue
text = re.sub(r'val autoLoadQueue.*?$', '', text, flags=re.MULTILINE)
autoload_queue_ui = r'SettingsDivider\(\)\s*SettingsToggleRow\(\s*icon = Icons.AutoMirrored.Rounded.QueueMusic,\s*title = "Auto-load queue",\s*subtitle = "Add songs when queue ends",\s*enabled = autoLoadQueue,\s*onToggle = \{ playbackPrefs.setAutoLoadQueue\(it\) \}\s*\)'
text = re.sub(autoload_queue_ui, '', text)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

