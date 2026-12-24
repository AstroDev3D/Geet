import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# Let's ensure the fallback Bg is dark so that the player doesn't look bad when dynamic color is off
content = content.replace("val fallbackBgColor = Color(0xFF5A3E2B)", "val fallbackBgColor = Color(0xFF261910) // Darker fallback")

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
