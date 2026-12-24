import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# BitChord global sorting.
# Let's add a SortOrder enum and StateFlow to TrackViewModel if it doesn't have it.
if "enum class SortOrder" not in text:
    enum_class = """
enum class SortOrder {
    TITLE_ASC, TITLE_DESC, ARTIST_ASC, ARTIST_DESC, DATE_ADDED_ASC, DATE_ADDED_DESC
}
"""
    text = text.replace("import kotlinx.coroutines.flow.asStateFlow", "import kotlinx.coroutines.flow.asStateFlow\n" + enum_class)
    
    state_flows = """
    private val _sortOrder = MutableStateFlow(SortOrder.DATE_ADDED_DESC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }
    
    val tracks = repository.getAllTracks().combine(_sortOrder) { list, order ->
        when (order) {
            SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
            SortOrder.TITLE_DESC -> list.sortedByDescending { it.title.lowercase() }
            SortOrder.ARTIST_ASC -> list.sortedBy { it.artist.lowercase() }
            SortOrder.ARTIST_DESC -> list.sortedByDescending { it.artist.lowercase() }
            SortOrder.DATE_ADDED_ASC -> list.sortedBy { it.id }
            SortOrder.DATE_ADDED_DESC -> list.sortedByDescending { it.id }
        }
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())
"""
    
    text = re.sub(r'val tracks: Flow<List<Track>> = repository\.getAllTracks\(\)', state_flows, text)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
