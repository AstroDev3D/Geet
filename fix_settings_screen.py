import os

ss_file = "app/src/main/java/com/example/ui/SettingsScreen.kt"
with open(ss_file, "r") as f:
    content = f.read()

# Add Diagnostics to the General section
old_sections = """            SettingsSection(
                title = "General",
                items = listOf(
                    "About" to Icons.Default.Info
                ),
                onItemClick = { currentSubScreen = it }
            )"""

new_sections = """            SettingsSection(
                title = "General",
                items = buildList {
                    add("About" to Icons.Default.Info)
                    if (com.example.BuildConfig.DEBUG) {
                        add("Diagnostics" to Icons.Default.Build)
                    }
                },
                onItemClick = { currentSubScreen = it }
            )"""
content = content.replace(old_sections, new_sections)


# Add Diagnostics handling in SubSettingsScreen
old_sub = """                "Music folders", "Lyrics" -> {
                    Text("Feature unavailable in current runtime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {"""

new_sub = """                "Diagnostics" -> {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    var logs by remember { mutableStateOf(listOf<String>()) }
                    
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        logs = com.example.util.AppDiagnostics.getLogs(context)
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Global Exception Logs (Last 50)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        if (logs.isEmpty()) {
                            Text("No logs found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn {
                                items(logs) { log ->
                                    Text(log, fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                                    androidx.compose.material3.Divider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
                "Music folders", "Lyrics" -> {
                    Text("Feature unavailable in current runtime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {"""
                
content = content.replace(old_sub, new_sub)

with open(ss_file, "w") as f:
    f.write(content)
