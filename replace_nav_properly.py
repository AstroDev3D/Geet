import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

pattern = re.compile(r'if \(showBottomBar\) \{\s*Box\(\s*modifier = Modifier\s*\.align\(Alignment\.BottomCenter\).*?NavItem\(Icons\.Default\.Home.*?\}\s*\}\s*\}', re.DOTALL)

replacement = """if (showBottomBar) {
                            com.example.ui.components.LiquidGlassBottomNav(
                                items = listOf(
                                    com.example.ui.components.NavItemData(Icons.Default.Home, "Home", "home"),
                                    com.example.ui.components.NavItemData(Icons.Default.Folder, "Downloads", "downloaded"),
                                    com.example.ui.components.NavItemData(Icons.AutoMirrored.Filled.QueueMusic, "Playlists", "playlists")
                                ),
                                currentRoute = currentRoute,
                                onNavigate = { route ->
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = navBottomMargin)
                            )
                        }"""

new_text = pattern.sub(replacement, text)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(new_text)

print("Replaced:", new_text != text)
