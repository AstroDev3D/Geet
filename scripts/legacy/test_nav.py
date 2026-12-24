import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

# Let's add launchSingleTop to navigation from HomeScreen in MainActivity
# Actually, the navigation happens inside MainActivity where the lambda is passed.
new_nav_downloaded = """onNavigateToDownloaded = { 
                                        navController.navigate("downloaded") {
                                            launchSingleTop = true
                                        }
                                    }"""

new_nav_playlists = """onNavigateToPlaylists = { 
                                        navController.navigate("playlists") {
                                            launchSingleTop = true
                                        }
                                    }"""

content = re.sub(r'onNavigateToDownloaded = \{ navController\.navigate\("downloaded"\) \}', new_nav_downloaded, content)
content = re.sub(r'onNavigateToPlaylists = \{ navController\.navigate\("playlists"\) \}', new_nav_playlists, content)

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
