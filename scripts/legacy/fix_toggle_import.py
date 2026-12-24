import re

with open("app/src/main/java/com/example/ui/components/LiquidGlassToggle.kt", "r") as f:
    text = f.read()

text = "import androidx.compose.ui.graphics.graphicsLayer\n" + text

with open("app/src/main/java/com/example/ui/components/LiquidGlassToggle.kt", "w") as f:
    f.write(text)

