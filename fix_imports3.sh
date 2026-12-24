# For LikedScreen
sed -i '/import androidx.compose.runtime.getValue/d' app/src/main/java/com/example/ui/LikedScreen.kt
sed -i '/import androidx.compose.runtime.setValue/d' app/src/main/java/com/example/ui/LikedScreen.kt
sed -i '/import androidx.compose.material.icons.automirrored.filled.PlaylistPlay/d' app/src/main/java/com/example/ui/LikedScreen.kt
sed -i '/import androidx.compose.material.icons.automirrored.filled.QueueMusic/d' app/src/main/java/com/example/ui/LikedScreen.kt
sed -i '/package com.example.ui/a \import androidx.compose.runtime.getValue\nimport androidx.compose.runtime.setValue\nimport androidx.compose.material.icons.automirrored.filled.PlaylistPlay\nimport androidx.compose.material.icons.automirrored.filled.QueueMusic' app/src/main/java/com/example/ui/LikedScreen.kt

# For RecentScreen
sed -i '/import androidx.compose.runtime.getValue/d' app/src/main/java/com/example/ui/RecentScreen.kt
sed -i '/import androidx.compose.runtime.setValue/d' app/src/main/java/com/example/ui/RecentScreen.kt
sed -i '/import androidx.compose.material.icons.automirrored.filled.PlaylistPlay/d' app/src/main/java/com/example/ui/RecentScreen.kt
sed -i '/import androidx.compose.material.icons.automirrored.filled.QueueMusic/d' app/src/main/java/com/example/ui/RecentScreen.kt
sed -i '/package com.example.ui/a \import androidx.compose.runtime.getValue\nimport androidx.compose.runtime.setValue\nimport androidx.compose.material.icons.automirrored.filled.PlaylistPlay\nimport androidx.compose.material.icons.automirrored.filled.QueueMusic' app/src/main/java/com/example/ui/RecentScreen.kt
