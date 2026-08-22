import os

tvm_file = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(tvm_file, "r") as f:
    content = f.read()

header = """class TrackViewModel(
    application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.AndroidViewModel(application) {"""

new_header = """class TrackViewModel(
    application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.AndroidViewModel(application) {

    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(application)"""

content = content.replace(header, new_header)

with open(tvm_file, "w") as f:
    f.write(content)
