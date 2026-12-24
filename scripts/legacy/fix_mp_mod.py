import re

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

# 1. Remove `.height(56.dp)`
text = text.replace("            .height(56.dp)\n", "")

# 2. Replace the background and clip
target = """            .clip(RoundedCornerShape(percent = 50))
            .background(baseBgColor)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 12.dp, vertical = 8.dp)"""

replacement = """            .miniPlayerGlass(dynamicTintColor = dominantColorRaw, isReducedTransparency = false)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 12.dp, vertical = 8.dp)"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(text)

print("Done")
