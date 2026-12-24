import re

with open("app/src/main/java/com/example/ui/components/LiquidGlassModifiers.kt", "r") as f:
    text = f.read()

text = "import androidx.compose.ui.unit.dp\n" + text

with open("app/src/main/java/com/example/ui/components/LiquidGlassModifiers.kt", "w") as f:
    f.write(text)

