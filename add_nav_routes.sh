cat << 'END' > /tmp/routes.kt
                                    composable("liked") {
                                        LikedScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )
                                    }
                                    composable("recent") {
                                        RecentScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            trackViewModel = trackViewModel
                                        )
                                    }
END
sed -i '/composable("playlists") {/r /tmp/routes.kt' app/src/main/java/com/example/MainActivity.kt
