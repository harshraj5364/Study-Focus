package app.studyfocus

import android.content.Context
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** Study-mode settings, shared by the screen and the blocking service (same process). */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("study_focus", Context.MODE_PRIVATE)

    var running: Boolean
        get() = sp.getBoolean("running", false)
        set(v) { sp.edit().putBoolean("running", v).apply() }

    /** Session end time in ms since epoch; 0 means "until I stop". */
    var endsAt: Long
        get() = sp.getLong("endsAt", 0L)
        set(v) { sp.edit().putLong("endsAt", v).apply() }

    var locked: Boolean
        get() = sp.getBoolean("locked", false)
        set(v) { sp.edit().putBoolean("locked", v).apply() }

    var blockInstagram: Boolean
        get() = sp.getBoolean("blockInstagram", true)
        set(v) { sp.edit().putBoolean("blockInstagram", v).apply() }

    var blockShorts: Boolean
        get() = sp.getBoolean("blockShorts", true)
        set(v) { sp.edit().putBoolean("blockShorts", v).apply() }

    var scheduleEnabled: Boolean
        get() = sp.getBoolean("scheduleEnabled", false)
        set(v) { sp.edit().putBoolean("scheduleEnabled", v).apply() }

    /** Minutes after midnight. */
    var scheduleStart: Int
        get() = sp.getInt("scheduleStart", 18 * 60)
        set(v) { sp.edit().putInt("scheduleStart", v).apply() }

    var scheduleEnd: Int
        get() = sp.getInt("scheduleEnd", 22 * 60)
        set(v) { sp.edit().putInt("scheduleEnd", v).apply() }

    fun sessionActive(): Boolean = running && (endsAt == 0L || System.currentTimeMillis() < endsAt)

    fun inSchedule(): Boolean {
        if (!scheduleEnabled) return false
        val c = Calendar.getInstance()
        val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        val a = scheduleStart
        val b = scheduleEnd
        if (a == b) return false
        return if (a < b) m in a until b else (m >= a || m < b) // second case = overnight window
    }

    fun active(): Boolean = sessionActive() || inSchedule()

    /** A locked session can't be stopped or edited until its timer runs out. */
    fun lockedNow(): Boolean = sessionActive() && locked && endsAt > 0L

    fun start(minutes: Int, lock: Boolean) {
        sp.edit()
            .putBoolean("running", true)
            .putLong("endsAt", if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L)
            .putBoolean("locked", lock && minutes > 0)
            .apply()
    }

    fun stop() {
        sp.edit().putBoolean("running", false).putLong("endsAt", 0L).putBoolean("locked", false).apply()
    }

    fun untilText(): String = when {
        sessionActive() -> if (endsAt > 0L) "until ${clock(endsAt)}" else "until you stop it"
        inSchedule() -> "until ${fmtMin(scheduleEnd)}"
        else -> ""
    }
}

fun fmtMin(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

fun fmtLeft(ms: Long): String {
    val t = maxOf(0L, (ms + 500) / 1000)
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

fun clock(ts: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))
