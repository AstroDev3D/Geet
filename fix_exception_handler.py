with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_launch = """    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {"""

new_launch = """    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        val appContext = getApplication<android.app.Application>()
        val handler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
            android.util.Log.e("GeetImport", "Unhandled import exception", throwable)
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + handler) {"""

content = content.replace(old_launch, new_launch)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
