import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

# Fix app name in import
content = content.replace("com.example.ui.theme.LuxTuneTheme", "com.example.ui.theme.LuxTuneTheme") # Keep for now, rename later if needed

# Let's add SharedPreferences for onboarding
content = content.replace("override fun onCreate(savedInstanceState: Bundle?) {", 
"""override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean("is_first_launch", true)
        if (isFirstLaunch) {
            prefs.edit().putBoolean("is_first_launch", false).apply()
        }
""")

content = content.replace("val navController = rememberNavController()", """val navController = rememberNavController()
                    val startDest = if (isFirstLaunch) "welcome" else "home\"""")
content = content.replace('startDestination = "welcome"', 'startDestination = startDest')

# Add settings route
content = content.replace("""                            composable("home") {""", """                            composable("settings") {
                                com.example.ui.SettingsScreen(
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                                    onNavigateBack = { navController.popBackStack() },
                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("home") {""")

content = content.replace("""onNavigateToPlayer = { navController.navigate("player") }""", """onNavigateToPlayer = { navController.navigate("player") },
                                    onNavigateToSettings = { navController.navigate("settings") }""")

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
