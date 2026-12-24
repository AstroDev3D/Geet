sed -i '1,5d' app/src/main/java/com/example/ui/components/MiniPlayer.kt
sed -i '/package com.example.ui.components/a \import com.example.ui.components.Hicon\nimport androidx.compose.ui.res.painterResource\nimport com.example.R\nimport androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.unit.dp' app/src/main/java/com/example/ui/components/MiniPlayer.kt

sed -i 's/Icon(painter = painterResource(if (isPlaying) Hicon.Pause else Hicon.Play), modifier = Modifier.size(24.dp), tint = Color.Unspecified, Icons.Default.SkipNext, contentDescription = "Next")/Icon(painter = painterResource(Hicon.Next), contentDescription = "Next", modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)/g' app/src/main/java/com/example/ui/components/MiniPlayer.kt
sed -i 's/tint = Color.Unspecified,/tint = MaterialTheme.colorScheme.onSurface,/g' app/src/main/java/com/example/ui/components/MiniPlayer.kt
