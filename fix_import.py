with open("app/src/main/java/com/example/ui/components/LiquidGlass.kt", "r") as f:
    text = f.read()

text = text.replace("import androidx.compose.ui.graphics.layer.rememberGraphicsLayer", "import androidx.compose.ui.graphics.rememberGraphicsLayer")

with open("app/src/main/java/com/example/ui/components/LiquidGlass.kt", "w") as f:
    f.write(text)
