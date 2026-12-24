import sys

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

target = """                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = navBottomMargin)
                                    .fillMaxWidth()
                                    .height(navbarHeight)
                                    .bottomNavGlass(isReducedTransparency = false)
                                    .padding(horizontal = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    @Composable
                                    fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, route: String) {
                                        val selected = currentRoute == route
                                        val color = if (selected) Color.White else Color.White.copy(alpha = 0.7f)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(percent = 50))
                                                .clickable {
                                                    navController.navigate(route) {
                                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(label, color = color, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    NavItem(Icons.Default.Home, "Home", "home")
                                    NavItem(Icons.Default.Folder, "Downloads", "downloaded")
                                    NavItem(Icons.AutoMirrored.Filled.QueueMusic, "Playlists", "playlists")
                                }
                            }"""

replacement = """                            com.example.ui.components.LiquidGlassBottomNav(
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
                            )"""

text = text.replace(target, replacement)

# If old QueueMusic is still there
target_old = target.replace("Icons.AutoMirrored.Filled.QueueMusic", "Icons.Default.QueueMusic")
text = text.replace(target_old, replacement)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)

