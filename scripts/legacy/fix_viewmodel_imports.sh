sed -i '/import kotlinx.coroutines.flow.SharingStarted/d' app/src/main/java/com/example/ui/TrackViewModel.kt
sed -i '/import kotlinx.coroutines.flow.stateIn/d' app/src/main/java/com/example/ui/TrackViewModel.kt
sed -i '/import kotlinx.coroutines.flow.flatMapLatest/d' app/src/main/java/com/example/ui/TrackViewModel.kt
sed -i '/package com.example.ui/a \import kotlinx.coroutines.flow.SharingStarted\nimport kotlinx.coroutines.flow.stateIn\nimport kotlinx.coroutines.flow.flatMapLatest' app/src/main/java/com/example/ui/TrackViewModel.kt
