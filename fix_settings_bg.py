import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

# Add missing import for background
if "import androidx.compose.foundation.background" not in content:
    content = content.replace("import androidx.compose.foundation.clickable", "import androidx.compose.foundation.background\nimport androidx.compose.foundation.clickable")

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'w') as f:
    f.write(content)
