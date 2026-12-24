import re

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

text = text.replace('import androidx.compose.ui.graphics.Color', 'import androidx.compose.ui.graphics.Color\nimport com.example.ui.theme.ThemePreferences\nimport androidx.compose.ui.platform.LocalContext\nimport androidx.lifecycle.compose.collectAsStateWithLifecycle')

if 'val themePrefs = remember { ThemePreferences(context) }' not in text:
    target = 'val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()'
    replacement = target + '\n    val context = LocalContext.current\n    val themePrefs = remember { ThemePreferences(context) }\n    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()'
    text = text.replace(target, replacement)

text = text.replace('val dominantColor = rememberDominantColor(', 'val dominantColorRaw = rememberDominantColor(')
text = text.replace('val animatedColor by androidx.compose.animation.animateColorAsState(', 'val dominantColor = if (useDynamicColors) dominantColorRaw else MaterialTheme.colorScheme.surfaceVariant\n    val animatedColor by androidx.compose.animation.animateColorAsState(')

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(text)

