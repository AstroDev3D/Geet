import re
with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

inline_bar_regex = r'if \(showBottomBar\) \{\s*Box\(\s*modifier = Modifier\s*\.align\(Alignment\.BottomCenter\)\s*\.padding\(horizontal = 16\.dp\)\s*\.padding\(bottom = navBottomMargin\)\s*\.fillMaxWidth\(\)\s*\.height\(navbarHeight\).*?Row\(.*?NavItem\(Icons\.AutoMirrored\.Filled\.QueueMusic, "Playlists", "playlists"\)\s*\}\s*\}\s*\}'

replacement = """if (showBottomBar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = navBottomMargin)
                                    .fillMaxWidth()
                                    .height(navbarHeight)
                                    .padding(horizontal = 6.dp)
                            ) {
                                com.example.ui.components.LiquidGlassBottomNav(
                                    items = listOf(
                                        com.example.ui.components.NavItemData(androidx.compose.material.icons.Icons.Default.Home, "Home", "home"),
                                        com.example.ui.components.NavItemData(androidx.compose.material.icons.Icons.Default.Folder, "Downloads", "downloaded"),
                                        com.example.ui.components.NavItemData(androidx.compose.material.icons.Icons.AutoMirrored.Filled.QueueMusic, "Playlists", "playlists")
                                    ),
                                    currentRoute = currentRoute,
                                    onNavigate = { route -> 
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }"""

text = re.sub(inline_bar_regex, replacement, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
