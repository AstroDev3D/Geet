cat << 'END' > /tmp/recent_logic_vm.kt
    val playbackPreferences = com.example.data.PlaybackPreferences(application)
    val recentSortMode = playbackPreferences.recentSortMode
    
    fun toggleRecentSort() {
        val current = recentSortMode.value
        val next = when (current) {
            "DATE_DESC" -> "NAME_ASC"
            "NAME_ASC" -> "NAME_DESC"
            else -> "DATE_DESC"
        }
        playbackPreferences.setRecentSortMode(next)
    }

    val recentTracks: StateFlow<List<Track>> = recentSortMode.flatMapLatest { sortMode ->
        when (sortMode) {
            "NAME_ASC" -> repository.getRecentTracksByNameAsc()
            "NAME_DESC" -> repository.getRecentTracksByNameDesc()
            else -> repository.getRecentTracksByDateDesc()
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val likedTracks: StateFlow<List<Track>> = repository.likedTracks.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
END
sed -i '/val isPlaying: StateFlow<Boolean> = _isPlaying/r /tmp/recent_logic_vm.kt' app/src/main/java/com/example/ui/TrackViewModel.kt
