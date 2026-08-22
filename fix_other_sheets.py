import re

path = "app/src/main/java/com/example/ui/PlayerSheets.kt"
with open(path, "r") as f:
    content = f.read()

# Replace all ModalBottomSheets
content = content.replace("containerColor = Color(0xFF1E1E1E)\n    ) {", "containerColor = Color(0xFF1E1E1E),\n        windowInsets = WindowInsets(0, 0, 0, 0)\n    ) {")

with open(path, "w") as f:
    f.write(content)
