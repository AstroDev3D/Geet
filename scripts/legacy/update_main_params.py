import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("isDarkTheme = isDarkTheme,", "")
content = content.replace("onToggleTheme = onToggleTheme,", "")
content = content.replace("onToggleTheme = onToggleTheme", "")
content = content.replace("""                                        SettingsScreen(
                                            
                                            
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )""", """                                        SettingsScreen(
                                            themeViewModel = themeViewModel,
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )""")

with open(path, "w") as f:
    f.write(content)

