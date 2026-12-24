import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

replacement = """    val favoriteTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.pinnedTracks
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())"""

text = text.replace("""    val favoriteTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())""", replacement)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
