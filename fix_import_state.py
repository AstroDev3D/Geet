import os

tvm_file = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(tvm_file, "r") as f:
    content = f.read()

# Update ImportState definition
old_import_state = """sealed interface ImportState {
    data object Idle : ImportState
    data class Importing(val completed: Int, val total: Int) : ImportState
    data class Completed(val imported: Int, val skipped: Int, val failed: Int) : ImportState
    data class Failed(val message: String) : ImportState
}"""

new_import_state = """sealed interface ImportState {
    data object Idle : ImportState
    data class Importing(val completed: Int, val total: Int, val currentFile: String, val errors: List<String> = emptyList()) : ImportState
    data class Completed(val imported: Int, val skipped: Int, val failed: Int, val errors: List<String> = emptyList()) : ImportState
    data class Failed(val message: String) : ImportState
}"""

content = content.replace(old_import_state, new_import_state)

old_diag = """    val diagnosticsExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("GeetDiagnostics", "Coroutine Exception!")
        android.util.Log.e("GeetDiagnostics", " - Current Track: ${com.example.util.AppDiagnostics.currentTrackName}")
        android.util.Log.e("GeetDiagnostics", " - Import Stage: ${com.example.util.AppDiagnostics.currentImportStage}")
        android.util.Log.e("GeetDiagnostics", " - Last URI: ${com.example.util.AppDiagnostics.currentImportUri}")
        android.util.Log.e("GeetDiagnostics", " - Exception: ${throwable.javaClass.simpleName} - ${throwable.message}")
    }"""
new_diag = """    private val diagnosticsExceptionHandler by lazy {
        com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(getApplication())
    }"""
content = content.replace(old_diag, new_diag)

old_init = """        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size)
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0"""

new_init = """        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size, "Starting import...")
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0
            val errorsList = mutableListOf<String>()"""
            
if old_init in content:
    content = content.replace(old_init, new_init)
else:
    # Just in case the previous replacement failed
    old_init2 = """        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size)
        val appContext = getApplication<android.app.Application>()
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var imported = 0
            var skipped = 0
            var failed = 0"""
            
    new_init2 = """        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size, "Starting import...")
        val appContext = getApplication<android.app.Application>()
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0
            val errorsList = mutableListOf<String>()"""
    content = content.replace(old_init2, new_init2)


old_loop_start = """            for ((index, uri) in uris.withIndex()) {
                try {
                    com.example.util.AppDiagnostics.currentImportUri = uri.toString()
                    com.example.util.AppDiagnostics.currentImportStage = "Copying file ${index + 1} of ${uris.size}"
                    _importState.value = ImportState.Importing(index, uris.size)"""
new_loop_start = """            for ((index, uri) in uris.withIndex()) {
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
                    _importState.value = ImportState.Importing(index, uris.size, displayName, errorsList.toList())"""

if old_loop_start in content:
    content = content.replace(old_loop_start, new_loop_start)
else:
    # the un-modified one
    old_loop_start2 = """            for ((index, uri) in uris.withIndex()) {
                try {
                    // Prevent duplicate imports based on original URI"""
    new_loop_start2 = """            for ((index, uri) in uris.withIndex()) {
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
                    _importState.value = ImportState.Importing(index, uris.size, displayName, errorsList.toList())
                    
                    // Prevent duplicate imports based on original URI"""
    content = content.replace(old_loop_start2, new_loop_start2)

# Update the skipped state update
old_skip = """                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size)
                        continue
                    }"""
new_skip = """                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
                        continue
                    }"""
content = content.replace(old_skip, new_skip)

old_catch = """                } catch (e: Throwable) {
                    android.util.Log.e("GeetImport", "Import failed for $uri", e)
                    failed++
                }
                _importState.value = ImportState.Importing(imported + skipped + failed, uris.size)
            }
            
            _importState.value = ImportState.Completed(imported, skipped, failed)"""

new_catch = """                } catch (e: Throwable) {
                    android.util.Log.e("GeetImport", "Import failed for $uri", e)
                    failed++
                    errorsList.add("$displayName: ${e.message ?: e.javaClass.simpleName}")
                }
                _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
            }
            
            _importState.value = ImportState.Completed(imported, skipped, failed, errorsList.toList())"""

content = content.replace(old_catch, new_catch)

with open(tvm_file, "w") as f:
    f.write(content)
