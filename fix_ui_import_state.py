import os

hs_file = "app/src/main/java/com/example/ui/HomeScreen.kt"
with open(hs_file, "r") as f:
    content = f.read()

# Add the dialog before the Scaffold
dialog_code = """
    if (importState !is com.example.ui.ImportState.Idle) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { 
                if (importState is com.example.ui.ImportState.Completed || importState is com.example.ui.ImportState.Failed) {
                    trackViewModel?.dismissImportState()
                }
            },
            title = { androidx.compose.material3.Text(if (importState is com.example.ui.ImportState.Importing) "Importing..." else "Import Status") },
            text = {
                androidx.compose.foundation.layout.Column {
                    when (val state = importState) {
                        is com.example.ui.ImportState.Importing -> {
                            androidx.compose.material3.Text("Processing: ${state.currentFile}")
                            androidx.compose.material3.Text("Progress: ${state.completed} / ${state.total}")
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { if (state.total > 0) state.completed.toFloat() / state.total else 0f },
                                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                            if (state.errors.isNotEmpty()) {
                                androidx.compose.material3.Text("Errors (${state.errors.size})", color = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = androidx.compose.ui.Modifier.padding(top = 8.dp))
                                androidx.compose.foundation.lazy.LazyColumn(modifier = androidx.compose.ui.Modifier.height(100.dp)) {
                                    items(state.errors.size) { i ->
                                        androidx.compose.material3.Text(state.errors[i], color = androidx.compose.material3.MaterialTheme.colorScheme.error, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        is com.example.ui.ImportState.Completed -> {
                            androidx.compose.material3.Text("Imported: ${state.imported}")
                            androidx.compose.material3.Text("Skipped: ${state.skipped}")
                            androidx.compose.material3.Text("Failed: ${state.failed}")
                            if (state.errors.isNotEmpty()) {
                                androidx.compose.material3.Text("Errors:", color = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = androidx.compose.ui.Modifier.padding(top = 8.dp))
                                androidx.compose.foundation.lazy.LazyColumn(modifier = androidx.compose.ui.Modifier.height(100.dp)) {
                                    items(state.errors.size) { i ->
                                        androidx.compose.material3.Text(state.errors[i], color = androidx.compose.material3.MaterialTheme.colorScheme.error, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        is com.example.ui.ImportState.Failed -> {
                            androidx.compose.material3.Text("Fatal Error: ${state.message}", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                if (importState is com.example.ui.ImportState.Completed || importState is com.example.ui.ImportState.Failed) {
                    androidx.compose.material3.TextButton(onClick = { trackViewModel?.dismissImportState() }) {
                        androidx.compose.material3.Text("Close")
                    }
                }
            }
        )
    }

    Scaffold("""

content = content.replace("    Scaffold(", dialog_code)

with open(hs_file, "w") as f:
    f.write(content)
