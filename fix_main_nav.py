import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

content = content.replace("import com.example.ui.HomeScreen", "import com.example.ui.HomeScreen\nimport com.example.ui.DownloadedScreen\nimport com.example.ui.PlaylistsScreen\nimport com.example.ui.PlaylistDetailScreen")

old_home = """                            composable("home") {
                                HomeScreen(
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = onToggleTheme,
                                    onNavigateToPlayer = { navController.navigate("player") },
                                    onNavigateToSettings = { navController.navigate("settings") },
                                    trackViewModel = trackViewModel
                                )
                            }"""

new_home = """                            composable("home") {
                                HomeScreen(
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = onToggleTheme,
                                    onNavigateToPlayer = { trackViewModel.showPlayerBottomSheet() },
                                    onNavigateToSettings = { navController.navigate("settings") },
                                    onNavigateToDownloaded = { navController.navigate("downloaded") },
                                    onNavigateToPlaylists = { navController.navigate("playlists") },
                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("downloaded") {
                                DownloadedScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("playlists") {
                                PlaylistsScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToPlaylist = { id -> navController.navigate("playlist/$id") },
                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("playlist/{playlistId}") { backStackEntry ->
                                val playlistId = backStackEntry.arguments?.getString("playlistId")?.toLongOrNull()
                                if (playlistId != null) {
                                    PlaylistDetailScreen(
                                        playlistId = playlistId,
                                        onNavigateBack = { navController.popBackStack() },
                                        trackViewModel = trackViewModel
                                    )
                                }
                            }"""

content = content.replace(old_home, new_home)

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)

