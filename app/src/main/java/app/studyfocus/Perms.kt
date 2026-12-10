package app.studyfocus

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

object Perms {

    /** True when the Study Focus accessibility service is switched on in Android settings. */
    fun guardOn(c: Context): Boolean {
        val enabled = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val me = ComponentName(c, GuardService::class.java)
        return enabled.split(':').any {
            it.equals(me.flattenToString(), ignoreCase = true) ||
                it.equals(me.flattenToShortString(), ignoreCase = true)
        }
    }
}
