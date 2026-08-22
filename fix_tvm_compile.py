import os

tvm_file = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(tvm_file, "r") as f:
    content = f.read()

# Add CoroutineExceptionHandler property
if "val diagnosticsExceptionHandler =" not in content and "val diagnosticsExceptionHandler by lazy" not in content:
    content = content.replace("class TrackViewModel(", "class TrackViewModel(\n    application: android.app.Application,\n    private val repository: com.example.data.TrackRepository\n) : androidx.lifecycle.AndroidViewModel(application) {\n\n    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(application)\n\n")

# Re-check the method body
old_body = """    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size, "Starting import...")
        val appContext = getApplication<android.app.Application>()
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0
            val errorsList = mutableListOf<String>()
            
            for (uri in uris) {
                if (!isActive) break // Safe cancellation
                try {
                    // Prevent duplicate imports based on original URI
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
                        continue
                    }"""

new_body = """    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(getApplication())

    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size, "Starting import...")
        val appContext = getApplication<android.app.Application>()
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0
            val errorsList = mutableListOf<String>()
            
            for ((index, uri) in uris.withIndex()) {
                if (!isActive) break // Safe cancellation
                var displayName = "Unknown Audio"
                try {
                    appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIdx != -1) displayName = cursor.getString(nameIdx) ?: "Unknown Audio"
                        }
                    }
                    com.example.util.AppDiagnostics.currentImportUri = uri.toString()
                    com.example.util.AppDiagnostics.currentImportStage = "Copying file ${index + 1} of ${uris.size} ($displayName)"
                    
                    // Prevent duplicate imports based on original URI
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
                        continue
                    }"""

content = content.replace(old_body, new_body)


# If `displayName` is still used in the catch block where it might be undefined:
# Wait, it is now defined at the top of the loop!

with open(tvm_file, "w") as f:
    f.write(content)
