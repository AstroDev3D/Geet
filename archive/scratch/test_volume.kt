import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

val receiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.media.VOLUME_CHANGED_ACTION") {
            // handle volume change
        }
    }
}
