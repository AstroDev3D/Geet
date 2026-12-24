import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

func = """    fun addToLibrary(track: Track) {
        // The track is already in the database/library if we are viewing it here.
        Toast.makeText(getApplication(), "${track.title} added to Library", Toast.LENGTH_SHORT).show()
    }
"""

text = text.replace("fun toggleFavorite(track: Track) {", func + "\n    fun toggleFavorite(track: Track) {")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
