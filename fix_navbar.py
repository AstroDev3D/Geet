import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

nav_bar_block = """                                NavigationBar(
                                    modifier = Modifier.height(72.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                                    tonalElevation = 0.dp
                                ) {
                                    NavigationBarItem(
                                        selected = currentRoute == "home",
                                        onClick = {
                                            navController.navigate("home") {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                        label = { Text("Home") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute == "downloaded",
                                        onClick = {
                                            navController.navigate("downloaded") {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(Icons.Default.Folder, contentDescription = "Downloaded") },
                                        label = { Text("Downloaded") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute == "playlists",
                                        onClick = {
                                            navController.navigate("playlists") {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(Icons.Default.QueueMusic, contentDescription = "Playlists") },
                                        label = { Text("Playlists") }
                                    )
                                }"""

new_nav_bar_block = """                                Surface(
                                    modifier = Modifier.height(72.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                                    color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        @Composable
                                        fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, route: String) {
                                            val selected = currentRoute == route
                                            val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .weight(1f)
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
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(label, color = color, fontSize = 12.sp, fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal)
                                            }
                                        }
                                        NavItem(Icons.Default.Home, "Home", "home")
                                        NavItem(Icons.Default.Folder, "Downloaded", "downloaded")
                                        NavItem(Icons.Default.QueueMusic, "Playlists", "playlists")
                                    }
                                }"""

content = content.replace(nav_bar_block, new_nav_bar_block)
with open(path, "w") as f:
    f.write(content)
