import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

target = "var searchQuery by remember { mutableStateOf(\"\") }"
new_target = """var searchQuery by remember { mutableStateOf("") }
    var currentSubScreen by remember { mutableStateOf<String?>(null) }
    
    if (currentSubScreen != null) {
        SubSettingsScreen(
            title = currentSubScreen!!,
            onNavigateBack = { currentSubScreen = null }
        )
        return
    }"""
    
content = content.replace(target, new_target)

# Now define SubSettingsScreen at the end
sub_screen_code = """
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubSettingsScreen(title: String, onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp), contentAlignment = Alignment.Center) {
            when (title) {
                "Profile" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Local User", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("user@localhost", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(onClick = { }) {
                            Text("Edit Profile (Unavailable)")
                        }
                    }
                }
                "Privacy Settings" -> {
                    Column {
                        var crashReporting by remember { mutableStateOf(true) }
                        var analytics by remember { mutableStateOf(true) }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Crash Reporting", modifier = Modifier.weight(1f), fontSize = 16.sp)
                            Switch(checked = crashReporting, onCheckedChange = { crashReporting = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Analytics & Metadata", modifier = Modifier.weight(1f), fontSize = 16.sp)
                            Switch(checked = analytics, onCheckedChange = { analytics = it })
                        }
                        Text("These features are processed locally when offline.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
                    }
                }
                "Storage Management" -> {
                    Column {
                        Text("Music library size: ~15 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Text("Artwork cache: ~2 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Text("Lyrics cache: < 1 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { }, modifier = Modifier.fillMaxWidth()) {
                            Text("Clear Caches")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth()) {
                            Text("Rescan Library")
                        }
                    }
                }
                "About Geet" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Geet Music Player", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Version 1.0.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(32.dp))
                        Text("Open-source and offline-first.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
                "Equalizer" -> {
                    Text("Equalizer available in Full Player Screen.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                "Sleep timer" -> {
                    Text("Sleep timer available in Full Player Screen.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                "Music folders", "Lyrics" -> {
                    Text("Feature unavailable in current runtime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    Text("Settings for $title")
                }
            }
        }
    }
}
"""

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'a') as f:
    f.write(sub_screen_code)

# Add onClicks to the rows
def add_onclick(title):
    global content
    content = content.replace(f'SettingsRow(Icons.Default.Person, "{title}",', f'SettingsRow(Icons.Default.Person, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Security, "{title}",', f'SettingsRow(Icons.Default.Security, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Storage, "{title}",', f'SettingsRow(Icons.Default.Storage, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Info, "{title}",', f'SettingsRow(Icons.Default.Info, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Equalizer, "{title}",', f'SettingsRow(Icons.Default.Equalizer, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Timer, "{title}",', f'SettingsRow(Icons.Default.Timer, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.LibraryMusic, "{title}",', f'SettingsRow(Icons.Default.LibraryMusic, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Lyrics, "{title}",', f'SettingsRow(Icons.Default.Lyrics, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    
add_onclick("Profile")
add_onclick("Privacy Settings")
add_onclick("Storage Management")
add_onclick("About Geet")
add_onclick("Equalizer")
add_onclick("Sleep timer")
add_onclick("Music folders")
add_onclick("Lyrics")

# There's a slight bug in how I replaced the SettingsRow args. Let's fix that.
