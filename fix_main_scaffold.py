import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

# Remove the old Scaffold
scaffold_start = content.find("Scaffold(")
if scaffold_start != -1:
    content_before = content[:scaffold_start]
    
    # We find the NavHost part
    navhost_start = content.find("NavHost(navController = navController, startDestination = startDest) {")
    
    # The end of NavHost
    player_composable = 'composable("player") {'
    player_composable_idx = content.find(player_composable, navhost_start)
    navhost_end = content.find("                        }", player_composable_idx) + 26
    
    navhost_content = content[navhost_start:navhost_end]
    
    # After NavHost, there's AnimatedVisibility
    # Wait, the animated visibility is the Player Screen bottom sheet. We can leave it inside a Box so it overlays everything, OR just use full screen navigation.
    # The instructions say: "Full-Screen Player — No Bottom Navigation. When the Full-Screen Music Player opens... The player gets the entire available screen. No Main Bottom Navigation."
    # We already have a "player" route in NavHost, BUT it also has AnimatedVisibility for PlayerScreen which is a bottom sheet.
    # So if they use bottom sheet (AnimatedVisibility), it overlaps the whole screen including bottom nav. But wait, if it overlaps, then it's fine?
    # Let's just use the Column for the root layout, and wrap it all in a Box so AnimatedVisibility can sit on top.
    
    new_layout = """                    val showBottomBar = currentRoute in setOf("home", "downloaded", "playlists")
                    val showMiniPlayer = currentRoute != "player" && currentRoute != "settings" && currentRoute != "welcome"
                    
                    Box(modifier = Modifier.fillMaxSize()) {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                """ + navhost_content + """
                            }
                            
                            val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
                            
                            if (currentTrack != null && showMiniPlayer) {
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
                                }
                            } else if (currentRoute != "player" && currentRoute != "welcome") {
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.androidx.compose.foundation.layout.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.androidx.compose.foundation.layout.navigationBars))
                            }
                        }
                        
                        val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()
                        
                        AnimatedVisibility(
                            visible = showPlayerBottomSheet && trackViewModel.currentTrack.value != null,
                            enter = slideInVertically(initialOffsetY = { it }),
                            exit = slideOutVertically(targetOffsetY = { it }),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            BackHandler { trackViewModel.dismissPlayerBottomSheet() }
                            PlayerScreen(
                                onNavigateBack = { trackViewModel.dismissPlayerBottomSheet() },
                                trackViewModel = trackViewModel
                            )
                        }
                    }"""

    # We need to replace from Scaffold( to the end of Box
    # Let's just find "Scaffold(" and replace everything up to the matching brace.
    brace_count = 0
    end_idx = -1
    for i in range(scaffold_start, len(content)):
        if content[i] == '{': brace_count += 1
        elif content[i] == '}':
            brace_count -= 1
            if brace_count == 0:
                # But wait, there are multiple layers because we have Scaffold() { Box() { ... } }
                pass

    # A safer way: since we know the structure:
    # Scaffold( ... ) { paddingValues -> Box( ... ) { NavHost(...) ... AnimatedVisibility(...) } } }
    # So we replace from scaffold_start to the end of the Surface block.
    surface_end = content.rfind('}', 0, content.rfind('}')) - 4
    # Let's just use regex to replace everything from "Scaffold(" to the end of the AnimatedVisibility block.
    end_pattern = "                            )\n                        }\n                    }\n                    }\n"
    
    with open('app/src/main/java/com/example/MainActivity.kt', 'w') as out:
        import sys
        sys.stdout = out
        
        lines = content.split('\n')
        in_scaffold = False
        scaffold_braces = 0
        done = False
        
        for line in lines:
            if "Scaffold(" in line and not done:
                in_scaffold = True
                print(new_layout)
            
            if in_scaffold:
                scaffold_braces += line.count('{')
                scaffold_braces -= line.count('}')
                if scaffold_braces < 0:
                    # we closed the Surface block, which means we went too far, let's not do it this way.
                    pass
