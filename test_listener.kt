import androidx.media3.common.Player

val listener = object : Player.Listener {
    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
    }
}
