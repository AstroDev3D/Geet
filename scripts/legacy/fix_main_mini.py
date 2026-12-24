import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# I want to remove the clip from MainActivity because MiniPlayer handles it.
text = text.replace("                                        .padding(horizontal = 12.dp)\n                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))", "                                        .padding(horizontal = 12.dp)")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
