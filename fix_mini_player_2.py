import re

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

# Replace the first `val context = LocalContext.current` to avoid duplicate
text = text.replace('val context = LocalContext.current', '')

# Ensure we use the second context correctly
text = text.replace('val themePrefs = remember { ThemePreferences(context) }', 
                    'val context = androidx.compose.ui.platform.LocalContext.current\n    val themePrefs = remember { ThemePreferences(context) }')

# Now wait, we might have multiple `val context = ...` again. Let's just remove ALL val context = ... and insert exactly ONE at the top.
text = re.sub(r'val context\s*=\s*.*?LocalContext\.current\s*\n', '', text)
text = text.replace('val themePrefs = remember', 'val context = androidx.compose.ui.platform.LocalContext.current\n    val themePrefs = remember')

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(text)

