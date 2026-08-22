import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("    val tracks: StateFlow<List<Track>> = _searchQuery", "    @kotlinx.coroutines.ExperimentalCoroutinesApi\n    val tracks: StateFlow<List<Track>> = _searchQuery")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)

