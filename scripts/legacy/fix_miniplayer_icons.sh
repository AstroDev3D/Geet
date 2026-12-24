sed -i 's/Icon(/Icon(painter = painterResource(if (isPlaying) Hicon.Pause else Hicon.Play),/g' app/src/main/java/com/example/ui/components/MiniPlayer.kt
# Oh wait, if I do that, it'll replace both. Let's use more specific sed.
