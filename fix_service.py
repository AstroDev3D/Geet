with open("app/src/main/java/com/example/service/PlaybackService.kt", "r") as f:
    content = f.read()

old_code = """        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()"""

new_code = """        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.e("GeetPlayback", "Service-side ExoPlayer error: ${error.message}", error)
            }
        })"""

content = content.replace(old_code, new_code)

with open("app/src/main/java/com/example/service/PlaybackService.kt", "w") as f:
    f.write(content)
