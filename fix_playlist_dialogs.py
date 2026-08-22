import re

path = "app/src/main/java/com/example/ui/PlaylistDialogs.kt"
with open(path, "r") as f:
    content = f.read()

# Add imports for image picker
imports = """import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
"""
content = content.replace("import com.example.data.Track", "import com.example.data.Track\n" + imports)

# Edit CreatePlaylistDialog
create_old = """fun CreatePlaylistDialog(
    onDismissRequest: () -> Unit,
    onCreatePlaylist: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }"""

create_new = """fun CreatePlaylistDialog(
    onDismissRequest: () -> Unit,
    onCreatePlaylist: (String, String?) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            // Persist permissions
            try {
                LocalView.current.context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {}
            selectedArtworkUri = it
        }
    }"""
content = content.replace(create_old, create_new)

create_form_old = """        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Playlist Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },"""

create_form_new = """        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        }
                    )
                } else {
                    OutlinedButton(onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }) {
                        Text("Add Cover Art")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },"""
content = content.replace(create_form_old, create_form_new)

content = content.replace("onCreatePlaylist(text.trim())", "onCreatePlaylist(text.trim(), selectedArtworkUri?.toString())")

# Update AddToPlaylistDialog call
content = content.replace("trackViewModel.createPlaylist(name)", "trackViewModel.createPlaylist(name, it)")
content = content.replace("onCreatePlaylist = { name ->", "onCreatePlaylist = { name, it ->")


# RenamePlaylistDialog -> EditPlaylistDialog
rename_old = """fun RenamePlaylistDialog(
    initialName: String,
    onDismissRequest: () -> Unit,
    onRename: (String) -> Unit
) {"""

rename_new = """fun EditPlaylistDialog(
    initialName: String,
    initialArtwork: String?,
    onDismissRequest: () -> Unit,
    onSave: (String, String?) -> Unit
) {"""
content = content.replace(rename_old, rename_new)

rename_body_old = """    var text by remember { mutableStateOf(initialName) }
    val view = LocalView.current

    AlertDialog("""

rename_body_new = """    var text by remember { mutableStateOf(initialName) }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(initialArtwork?.let { Uri.parse(it) }) }
    val view = LocalView.current
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                view.context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {}
            selectedArtworkUri = it
        }
    }

    AlertDialog("""
content = content.replace(rename_body_old, rename_body_new)

rename_title_old = """        title = {
            Text("Rename Playlist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("New Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },"""

rename_title_new = """        title = {
            Text("Edit Playlist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { selectedArtworkUri = null }) {
                        Text("Remove Art")
                    }
                } else {
                    OutlinedButton(onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }) {
                        Text("Change Cover Art")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },"""
content = content.replace(rename_title_old, rename_title_new)

content = content.replace("onRename(text.trim())", "onSave(text.trim(), selectedArtworkUri?.toString())")

# Update PlaylistDetailDialog calls
content = content.replace("RenamePlaylistDialog(", "EditPlaylistDialog(")
content = content.replace("onRename = { newName ->", "onSave = { newName, newArtwork ->")
content = content.replace("trackViewModel.renamePlaylist(playlist.id, newName)", "trackViewModel.renamePlaylist(playlist.id, newName)\n                if (newArtwork != playlist.customArtworkUri) {\n                    if (newArtwork != null) {\n                        trackViewModel.updatePlaylistArtwork(playlist.id, newArtwork)\n                    } else {\n                        // Need a way to clear artwork, passing empty or handling null\n                        trackViewModel.updatePlaylistArtwork(playlist.id, \"\")\n                    }\n                }")
content = content.replace("initialName = playlist.name,", "initialName = playlist.name,\n            initialArtwork = playlist.customArtworkUri,")


with open(path, "w") as f:
    f.write(content)
