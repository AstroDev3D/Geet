package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HistoryManager
import com.example.data.PlayHistoryEntry
import kotlinx.coroutines.launch

@Composable
internal fun LocalHistorySettingsScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val historyManager = remember(context) { HistoryManager(context) }
    val coroutineScope = rememberCoroutineScope()
    
    var history by remember { mutableStateOf<List<PlayHistoryEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        history = historyManager.loadHistory()
        isLoading = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsDetailScaffold(title = "Local History", onBack = onBack) {
            item {
                SettingsSection(title = "Manage") {
                    SettingsCard {
                        SettingsRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "Clear all history",
                            subtitle = "Remove all listening records",
                            tint = SettingsRowDefaults.destructiveTint,
                            onClick = {
                                coroutineScope.launch {
                                    val prev = history
                                    historyManager.clearHistory()
                                    history = emptyList()
                                    val result = snackbarHostState.showSnackbar("History cleared", actionLabel = "Undo", duration = SnackbarDuration.Short)
                                    if (result == SnackbarResult.ActionPerformed) {
                                        historyManager.writeHistory(prev)
                                        history = prev
                                    }
                                }
                            }
                        )
                    }
                }
            }
            
            item {
                Text("Recent Plays", modifier = Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium)
            }
            
            if (isLoading) {
                item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
            } else if (history.isEmpty()) {
                item { Text("No history found.", modifier = Modifier.padding(16.dp)) }
            } else {
                // Very simplified view for the history tab inside Settings
                val recent = history.take(20)
                item {
                    SettingsCard {
                        recent.forEachIndexed { index, entry ->
                            SettingsRow(
                                icon = Icons.Rounded.MusicNote,
                                title = entry.title,
                                subtitle = entry.artist,
                                onClick = {}
                            )
                            if (index < recent.size - 1) {
                                SettingsDivider()
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        )
    }
}
