import re

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "r") as f:
    text = f.read()

text = text.replace('val useDynamicColors by trackViewModel.useDynamicColors.collectAsStateWithLifecycle(initialValue = true)', 'val themePrefs = remember { com.example.ui.theme.ThemePreferences(context) }\n    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()')

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "w") as f:
    f.write(text)

