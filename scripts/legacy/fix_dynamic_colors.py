import re

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

# Add ThemeViewModel to PlayerScreen parameters if not present, but it might be easier to use LocalContext
# Actually, I can just use ThemePreferences
text = text.replace('import androidx.compose.ui.graphics.Color', 'import androidx.compose.ui.graphics.Color\nimport com.example.ui.theme.ThemePreferences\nimport androidx.compose.ui.platform.LocalContext')
if 'val themePrefs = remember { ThemePreferences(context) }' not in text:
    target = 'val context = androidx.compose.ui.platform.LocalContext.current'
    replacement = target + '\n    val themePrefs = remember { ThemePreferences(context) }\n    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()'
    text = text.replace(target, replacement)
    
text = text.replace('val dominantColorRaw = rememberDominantColor(context = context, imageUrl = currentTrack?.coverUrl, defaultColor = fallbackBgColor)',
                    'val dominantColorRaw = rememberDominantColor(context = context, imageUrl = currentTrack?.coverUrl, defaultColor = fallbackBgColor)\n    val dominantColorRawFiltered = if (useDynamicColors) dominantColorRaw else fallbackBgColor')

text = text.replace('ColorUtils.colorToHSL(dominantColorRaw.toArgb(), domHsl)', 'ColorUtils.colorToHSL(dominantColorRawFiltered.toArgb(), domHsl)')

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)

