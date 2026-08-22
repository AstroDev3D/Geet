import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

old_theme_block = """            var isDarkTheme by remember { mutableStateOf(true) }
            val onToggleTheme = { isDarkTheme = !isDarkTheme }"""

new_theme_block = """            val prefs = getSharedPreferences("geet_prefs", android.content.Context.MODE_PRIVATE)
            var isDarkTheme by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
            val onToggleTheme = { 
                isDarkTheme = !isDarkTheme 
                prefs.edit().putBoolean("dark_theme", isDarkTheme).apply()
            }"""

content = content.replace(old_theme_block, new_theme_block)

with open(path, "w") as f:
    f.write(content)
