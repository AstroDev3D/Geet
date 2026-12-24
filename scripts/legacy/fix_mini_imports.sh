sed -i '/import androidx.compose.ui.graphics.Color/d' app/src/main/java/com/example/ui/components/MiniPlayer.kt
sed -i '/package com.example.ui.components/a \import androidx.compose.ui.graphics.Color' app/src/main/java/com/example/ui/components/MiniPlayer.kt
