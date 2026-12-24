sed -i '1i import com.example.ui.components.Hicon\nimport androidx.compose.ui.res.painterResource\nimport com.example.R' app/src/main/java/com/example/ui/components/MiniPlayer.kt

sed -i 's/Icon(/Icon(painter = painterResource(if (isPlaying) Hicon.Pause else Hicon.Play),/g' app/src/main/java/com/example/ui/components/MiniPlayer.kt
# Actually, the sed above might hit both icons in miniplayer (play/pause and next).
