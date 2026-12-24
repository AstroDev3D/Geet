import re

with open("app/src/main/java/com/example/ui/components/LiquidGlassToggle.kt", "r") as f:
    text = f.read()

# Make sure it actually works correctly and builds
print(text.find("liquidGlassBackground"))

