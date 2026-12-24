import re

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "r") as f:
    text = f.read()

if "import androidx.compose.ui.graphics.Color" not in text:
    text = text.replace("import androidx.compose.ui.platform.LocalContext", "import androidx.compose.ui.platform.LocalContext\nimport androidx.compose.ui.graphics.Color")

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "w") as f:
    f.write(text)

