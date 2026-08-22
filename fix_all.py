import re

# 1. Add channelCount to Track.kt
path_track = "app/src/main/java/com/example/data/Track.kt"
with open(path_track, "r") as f:
    content = f.read()

content = content.replace("val bitDepth: Int? = null\n)", "val bitDepth: Int? = null,\n    val channelCount: Int? = null\n)")
with open(path_track, "w") as f:
    f.write(content)

# 2. Add import to HomeScreen.kt
path_home = "app/src/main/java/com/example/ui/HomeScreen.kt"
with open(path_home, "r") as f:
    content = f.read()

if "import androidx.compose.foundation.background" not in content:
    content = content.replace("import androidx.compose.foundation.clickable", "import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.background")
with open(path_home, "w") as f:
    f.write(content)

# 3. Remove windowInsets from ModalBottomSheet
path_sheets = "app/src/main/java/com/example/ui/PlayerSheets.kt"
with open(path_sheets, "r") as f:
    content = f.read()

content = content.replace(",\n        windowInsets = WindowInsets(0, 0, 0, 0)", "")
content = content.replace("windowInsets = WindowInsets(0, 0, 0, 0)", "")

with open(path_sheets, "w") as f:
    f.write(content)

