import re

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

text = text.replace(".com.example.ui.components.miniPlayerGlass(dynamicTintColor = dominantColorRaw, isReducedTransparency = false)", ".miniPlayerGlass(dynamicTintColor = dominantColorRaw, isReducedTransparency = false)")
if "import com.example.ui.components.miniPlayerGlass" not in text:
    text = text.replace("import com.example.ui.components.Hicon", "import com.example.ui.components.Hicon\nimport com.example.ui.components.miniPlayerGlass")

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(text)
