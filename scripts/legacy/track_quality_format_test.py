import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# Make sure audio quality looks good
if "AUDIO QUALITIES UNAVAILABLE" in content:
    content = content.replace("AUDIO QUALITIES UNAVAILABLE", "")

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
