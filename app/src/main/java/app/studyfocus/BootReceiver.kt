package app.studyfocus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Starts the watcher again after the phone restarts, so daily schedules keep working. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!Perms.ready(context)) return
        try {
            context.startForegroundService(Intent(context, WatchService::class.java))
        } catch (e: Exception) {
            // Some phones refuse background starts; opening the app starts it instead.
        }
    }
}
