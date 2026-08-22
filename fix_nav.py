import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

scaffold_imports = """import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.QueueMusic
import androidx.navigation.NavGraph.Companion.findStartDestination
"""

if "import androidx.compose.material3.Scaffold" not in content:
    content = content.replace("import androidx.compose.material3.Surface", scaffold_imports + "import androidx.compose.material3.Surface")

scaffold_impl = """                    Scaffold(
                        bottomBar = {
                            if (currentRoute in listOf("home", "downloaded", "playlists")) {
                                NavigationBar {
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
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {"""

# Replace `Box(modifier = Modifier.fillMaxSize()) {` with the new Scaffold
content = content.replace("Box(modifier = Modifier.fillMaxSize()) {", scaffold_impl)
content = content.replace("                        }\n                    }\n                }\n            }\n        }\n    }\n}", "                        }\n                    }\n                    }\n                }\n            }\n        }\n    }\n}")

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
