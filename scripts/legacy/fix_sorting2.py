import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# Ah, tracks is defined as `val tracks: StateFlow<List<Track>> = _searchQuery.flatMapLatest { ... }`
# I should inject sorting right there in the pipeline!

sorting_pipeline = """    private val _sortOrder = MutableStateFlow(SortOrder.DATE_ADDED_DESC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    val tracks: StateFlow<List<Track>> = kotlinx.coroutines.flow.combine(_searchQuery, _sortOrder) { query, order ->
        Pair(query, order)
    }.flatMapLatest { (query, order) ->
        val baseFlow = if (query.isBlank()) repository.allTracks else repository.searchTracks(query)
        baseFlow.map { list ->
            when (order) {
                SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
                SortOrder.TITLE_DESC -> list.sortedByDescending { it.title.lowercase() }
                SortOrder.ARTIST_ASC -> list.sortedBy { it.artist.lowercase() }
                SortOrder.ARTIST_DESC -> list.sortedByDescending { it.artist.lowercase() }
                SortOrder.DATE_ADDED_ASC -> list.sortedBy { it.id }
                SortOrder.DATE_ADDED_DESC -> list.sortedByDescending { it.id }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )"""

text = re.sub(r'    val tracks: StateFlow<List<Track>> = _searchQuery.*?initialValue = emptyList\(\)\s*\)', sorting_pipeline, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

