import re
with open("app/src/main/java/com/example/ui/components/LiquidGlassBottomNav.kt", "r") as f:
    text = f.read()

# Replace the Nav Bar Background box with liquidGlassBackground
box_regex = r'// Nav Bar Background\s*Box\(\s*modifier = Modifier\s*\.fillMaxSize\(\)\s*\.drawBehind \{.*?\s*\}\s*\)\s*// Glass Indicator'

replacement = """// Nav Bar Background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackground(isDark = isDark, shape = navShape)
        )
        // Glass Indicator"""

text = re.sub(box_regex, replacement, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/components/LiquidGlassBottomNav.kt", "w") as f:
    f.write(text)
