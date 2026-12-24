import re

with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "r") as f:
    text = f.read()

target = """    onAddToPlaylist: (Track) -> Unit,
    onRemoveFromQueue: (() -> Unit)? = null
) {"""

replacement = """    onAddToPlaylist: (Track) -> Unit,
    onRemoveFromQueue: (() -> Unit)? = null,
    isLocked: Boolean? = null,
    onToggleLock: (() -> Unit)? = null
) {"""
text = text.replace(target, replacement)

target_menu = """            // Remove from queue
            if (onRemoveFromQueue != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onRemoveFromQueue(); onDismiss() }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Remove from Queue", color = Color.White)
                }
            }"""

replacement_menu = """            // Remove from queue
            if (onRemoveFromQueue != null) {
                val removeEnabled = isLocked != true
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable(enabled = removeEnabled) { onRemoveFromQueue(); onDismiss() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = if (removeEnabled) Color.White else Color.Gray)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Remove from Queue", color = if (removeEnabled) Color.White else Color.Gray)
                }
            }"""
text = text.replace(target_menu, replacement_menu)

target_details = """            // 7. Details
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onDetails(track); onDismiss() }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Details", color = Color.White)
            }
        }"""

replacement_details = """            // 7. Details
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onDetails(track); onDismiss() }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(16.dp))
                Text("Details", color = Color.White)
            }
            
            // 8. Lock / Unlock
            if (onToggleLock != null && isLocked != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleLock(); onDismiss() }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isLocked) androidx.compose.material.icons.filled.LockOpen else androidx.compose.material.icons.filled.Lock, 
                        contentDescription = null, 
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(if (isLocked) "Unlock queue position" else "Lock queue position", color = Color.White)
                }
            }
        }"""
text = text.replace(target_details, replacement_details)

text = "import androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen\n" + text

with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "w") as f:
    f.write(text)
