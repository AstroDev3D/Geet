import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

replacement = """    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        
    val pinnedTracks: StateFlow<List<Track>> = repository.pinnedTracks
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())"""

text = text.replace("""    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())""", replacement)
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
