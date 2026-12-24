with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

insert_point = content.rfind("}\n\nclass TrackViewModelFactory")

new_func = """
    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()
        crossfadeJob?.cancel()
        sleepTimerJob?.cancel()
        
        mediaController?.release()
        mediaController = null
        
        mediaControllerFuture?.let { 
            androidx.media3.session.MediaController.releaseFuture(it) 
        }
    }
"""

new_content = content[:insert_point] + new_func + content[insert_point:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(new_content)
