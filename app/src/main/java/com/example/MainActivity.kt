package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.*
import com.example.ui.theme.GeetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = getSharedPreferences("geet_prefs", android.content.Context.MODE_PRIVATE)
            var isDarkTheme by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
            val onToggleTheme = { 
                isDarkTheme = !isDarkTheme 
                prefs.edit().putBoolean("dark_theme", isDarkTheme).apply()
            }

            GeetTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val application = application as android.app.Application
                    val db = com.example.data.AppDatabase.getDatabase(applicationContext)
                    val repository = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
                    val trackViewModel: TrackViewModel = viewModel(
                        factory = TrackViewModelFactory(application, repository)
                    )
                    
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route ?: "home"
                    
                    val startDest = "home"
                    
                    val showBottomBar = currentRoute in setOf("home", "downloaded", "playlists")
                    val showMiniPlayer = currentRoute != "player" && currentRoute != "settings" && currentRoute != "welcome" && currentRoute != "artist_selection"

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                NavHost(navController = navController, startDestination = startDest) {
                                    composable("welcome") {
                                        OnboardingScreen(
                                            onNavigateNext = {
                                                navController.navigate("home") {
                                                    popUpTo("welcome") { inclusive = true }
                                                }
                                            }
                                        )
                                    }
                                    composable("settings") {
                                        SettingsScreen(
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = onToggleTheme,
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )
                                    }
                                    composable("home") {
                                        HomeScreen(
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = onToggleTheme,
                                            onNavigateToPlayer = { trackViewModel.showPlayerBottomSheet() },
                                            onNavigateToSettings = { navController.navigate("settings") },
                                            onNavigateToDownloaded = { 
                                                 navController.navigate("downloaded") {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onNavigateToPlaylists = { 
                                                 navController.navigate("playlists") {
                                                    launchSingleTop = true
                                                }
                                            },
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
                                    }
                                    composable("player") {
                                        PlayerScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )
                                    }
                                }
                            }
                            
                            val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
                            
                            if (currentTrack != null && showMiniPlayer) {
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
                                Surface(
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
                                }
                            } else if (currentRoute != "player" && currentRoute != "welcome" && currentRoute != "settings") {
                                Spacer(modifier = Modifier.height(72.dp).windowInsetsPadding(WindowInsets.navigationBars))
                            } else {
                                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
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
                    }
                }
            }
        }
    }
}
