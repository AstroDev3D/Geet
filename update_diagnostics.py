import os

app_file = "app/src/main/java/com/example/MyApplication.kt"
with open(app_file, "r") as f:
    content = f.read()

content = content.replace("super.onCreate()", "super.onCreate()\n        com.example.util.AppDiagnostics.setupGlobalExceptionHandlers()")
with open(app_file, "w") as f:
    f.write(content)

tvm_file = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(tvm_file, "r") as f:
    content = f.read()

# Update addTracksFromUris
old_add = """    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size)
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {"""

new_add = """    val diagnosticsExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("GeetDiagnostics", "Coroutine Exception!")
        android.util.Log.e("GeetDiagnostics", " - Current Track: ${com.example.util.AppDiagnostics.currentTrackName}")
        android.util.Log.e("GeetDiagnostics", " - Import Stage: ${com.example.util.AppDiagnostics.currentImportStage}")
        android.util.Log.e("GeetDiagnostics", " - Last URI: ${com.example.util.AppDiagnostics.currentImportUri}")
        android.util.Log.e("GeetDiagnostics", " - Exception: ${throwable.javaClass.simpleName} - ${throwable.message}")
    }

    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size)
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {"""

content = content.replace(old_add, new_add)

# Find the loop over uris to update AppDiagnostics
import re

old_loop = """            for ((index, uri) in uris.withIndex()) {
                try {
                    _importState.value = ImportState.Importing(index, uris.size)"""

new_loop = """            for ((index, uri) in uris.withIndex()) {
                try {
                    com.example.util.AppDiagnostics.currentImportUri = uri.toString()
                    com.example.util.AppDiagnostics.currentImportStage = "Copying file ${index + 1} of ${uris.size}"
                    _importState.value = ImportState.Importing(index, uris.size)"""

content = content.replace(old_loop, new_loop)

old_play = """    fun playTrack(track: Track) {
        _currentTrack.value = track
        _progress.value = 0f
        _playbackSpeed.value = 1f
        playMedia(track)
    }"""

new_play = """    fun playTrack(track: Track) {
        com.example.util.AppDiagnostics.currentTrackName = track.title
        _currentTrack.value = track
        _progress.value = 0f
        _playbackSpeed.value = 1f
        playMedia(track)
    }"""

content = content.replace(old_play, new_play)

with open(tvm_file, "w") as f:
    f.write(content)
