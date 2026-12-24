import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

# Remove fake screens
# LocalLibrarySettingsScreen
text = re.sub(r'@Composable\s*internal fun LocalLibrarySettingsScreen.*?^}', '', text, flags=re.MULTILINE | re.DOTALL)
# NotificationsSettingsScreen
text = re.sub(r'@Composable\s*internal fun NotificationsSettingsScreen.*?^}', '', text, flags=re.MULTILINE | re.DOTALL)
# AdvancedSettingsScreen
text = re.sub(r'@Composable\s*internal fun AdvancedSettingsScreen.*?^}', '', text, flags=re.MULTILINE | re.DOTALL)
# PlayerStyleScreen
text = re.sub(r'@Composable\s*internal fun PlayerStyleScreen.*?^}', '', text, flags=re.MULTILINE | re.DOTALL)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

