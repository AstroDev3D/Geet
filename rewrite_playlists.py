import re

with open('app/src/main/java/com/example/ui/PlaylistsScreen.kt', 'r') as f:
    text = f.read()

import_m3u_idx = text.find('trackViewModel.importM3uPlaylists')
if import_m3u_idx != -1:
    print("Found importM3uPlaylists, will replace the whole fab block.")
    
    # We will find "floatingActionButton = {" and replace everything until "containerColor = MaterialTheme.colorScheme.background"
    
    start = text.find('        floatingActionButton = {')
    end = text.find('        containerColor = MaterialTheme.colorScheme.background')
    
    new_fab = """        floatingActionButton = {
            var isExpanded by remember { mutableStateOf(false) }
            val rotation by animateFloatAsState(targetValue = if (isExpanded) 135f else 0f, label = "fabRotate")
            
            val context = LocalContext.current
            var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
            
            val createPlaylistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                if (uris.isNotEmpty()) {
                    selectedUris = uris
                    showCreateDialog = true
                }
                isExpanded = false
            }
            
            val importSongsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                if (uris.isNotEmpty()) {
                    trackViewModel.importAudioUris(uris)
                }
                isExpanded = false
            }
            
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(bottom = bottomInset.calculateBottomPadding() + 16.dp)
            ) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                importSongsPicker.launch(arrayOf("audio/*"))
                            },
                            icon = { Icon(painterResource(Hicon.Download), contentDescription = null) },
                            text = { Text("Import Songs") },
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        ExtendedFloatingActionButton(
                            onClick = {
                                createPlaylistPicker.launch(arrayOf("audio/*"))
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text("Create Playlist") },
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                }
                FloatingActionButton(
                    onClick = { isExpanded = !isExpanded },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (isExpanded) "Close Playlist Actions" else "Add Playlist",
                        modifier = Modifier.rotate(rotation)
                    )
                }
            }
        },
"""
    if start != -1 and end != -1:
        text = text[:start] + new_fab + text[end:]
        
    dialog_start = text.find('        if (showCreateDialog) {')
    dialog_end = text.find('    Scaffold(')
    
    new_dialog = """        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false; newPlaylistName = ""; selectedUris = emptyList() },
                title = { Text("Create Playlist") },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Playlist Name") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            if (selectedUris.isNotEmpty()) {
                                trackViewModel.createPlaylistWithTracks(newPlaylistName.trim(), selectedUris)
                            } else {
                                trackViewModel.createPlaylist(newPlaylistName.trim())
                            }
                        }
                        showCreateDialog = false
                        newPlaylistName = ""
                        selectedUris = emptyList()
                    }) {
                        Text("Create")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false; newPlaylistName = ""; selectedUris = emptyList() }) {
                        Text("Cancel")
                    }
                }
            )
        }
"""
    if dialog_start != -1 and dialog_end != -1:
        text = text[:dialog_start] + new_dialog + text[dialog_end:]
        
with open('app/src/main/java/com/example/ui/PlaylistsScreen.kt', 'w') as f:
    f.write(text)

