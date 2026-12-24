sed -i '1i import kotlinx.coroutines.flow.SharingStarted\nimport kotlinx.coroutines.flow.stateIn\nimport kotlinx.coroutines.flow.flatMapLatest' app/src/main/java/com/example/ui/TrackViewModel.kt
