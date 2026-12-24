import re
path = "app/src/main/java/com/example/ui/HomeScreen.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("    isDarkTheme: Boolean,\n    onToggleTheme: () -> Unit,\n", "")

with open(path, "w") as f:
    f.write(content)
