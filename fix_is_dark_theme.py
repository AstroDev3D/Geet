import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

target = "var isDarkTheme by remember { mutableStateOf(false) }"
new_target = """
            val prefs = getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
            var isDarkTheme by remember { mutableStateOf(prefs.getString("theme", "system") == "dark") }
            val onToggleTheme: () -> Unit = {
                val newTheme = if (isDarkTheme) "light" else "dark"
                prefs.edit().putString("theme", newTheme).apply()
                isDarkTheme = !isDarkTheme
            }
"""
content = content.replace(target, new_target)
content = content.replace("onToggleTheme = { isDarkTheme = !isDarkTheme }", "onToggleTheme = onToggleTheme")

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
