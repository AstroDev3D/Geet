import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

# Fix layout logic
old_layout_block = """                            if (currentTrack != null && showMiniPlayer) {
                                MiniPlayer(
                                    trackViewModel = trackViewModel,
                                    onNavigateToPlayer = { trackViewModel.showPlayerBottomSheet() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            
                            if (showBottomBar) {
                                NavigationBar(
                                    modifier = Modifier.height(72.dp).fillMaxWidth(),
                                    tonalElevation = 0.dp
                                ) {"""

new_layout_block = """                            if (currentTrack != null && showMiniPlayer) {
                                MiniPlayer(
                                    trackViewModel = trackViewModel,
                                    onNavigateToPlayer = { trackViewModel.showPlayerBottomSheet() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                )
                                Spacer(modifier = Modifier.height(30.dp))
                            }
                            
                            if (showBottomBar) {
                                NavigationBar(
                                    modifier = Modifier.height(72.dp).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                                    tonalElevation = 0.dp
                                ) {"""

content = content.replace(old_layout_block, new_layout_block)

# Fix bottom spacer logic
old_spacer_block = """                                }
                            } else if (currentRoute != "player" && currentRoute != "welcome") {
                                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }"""

new_spacer_block = """                                }
                            } else if (currentRoute != "player" && currentRoute != "welcome" && currentRoute != "settings") {
                                Spacer(modifier = Modifier.height(72.dp).windowInsetsPadding(WindowInsets.navigationBars))
                            } else {
                                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }"""
content = content.replace(old_spacer_block, new_spacer_block)

with open(path, "w") as f:
    f.write(content)
