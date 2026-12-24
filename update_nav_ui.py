import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

replacement = """                        val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
                        if (currentTrack != null && showMiniPlayer) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        bottom = if (showBottomBar) navBottomMargin + navbarHeight + fivePx else sysBottom + 12.dp
                                    )
                            ) {
                                MiniPlayer(
                                    trackViewModel = trackViewModel,
                                    onNavigateToPlayer = { trackViewModel.showPlayerBottomSheet() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(miniPlayerHeight)
                                )
                            }
                        }

                        if (showBottomBar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = navBottomMargin)
                                    .fillMaxWidth()
                                    .height(navbarHeight)
                                    .com.example.ui.components.bottomNavGlass(isReducedTransparency = false)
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
                                    NavItem(Icons.Default.QueueMusic, "Playlists", "playlists")
                                }
                            }
                        }"""

# Using regex to match from `val currentTrack` to the end of `if (showBottomBar) { ... }`
text = re.sub(r'                        val currentTrack by trackViewModel\.currentTrack\.collectAsStateWithLifecycle\(\).*?NavItem\(Icons\.Default\.QueueMusic, "Playlists", "playlists"\)\n                                \}\n                            \}\n                        \}', replacement, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
