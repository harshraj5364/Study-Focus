package app.studyfocus

import android.content.Context
import java.util.Calendar

/**
 * Time spent per app per day, kept on this phone for 35 days.
 * Keys are an app's package name, or "reels" / "shorts" for time spent on those screens
 * (Reels and Shorts time is also part of the app's own total).
 */
class UsageStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("usage", Context.MODE_PRIVATE)
    private val pending = HashMap<String, Long>()

    /** Day as yyyyMMdd, [offset] days ago (0 = today). */
    fun day(offset: Int = 0): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -offset)
        return String.format(
            "%04d%02d%02d",
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun add(key: String, ms: Long) {
        if (ms <= 0L) return
        val k = day() + "|" + key
        pending[k] = (pending[k] ?: 0L) + ms
    }

    fun get(day: String, key: String): Long {
        val k = day + "|" + key
        return sp.getLong(k, 0L) + (pending[k] ?: 0L)
    }

    fun flush() {
        if (pending.isEmpty()) return
        val e = sp.edit()
        for ((k, v) in pending) e.putLong(k, sp.getLong(k, 0L) + v)
        e.apply()
        pending.clear()
    }

    /** All saved items for one day. */
    fun totals(day: String): Map<String, Long> {
        val out = HashMap<String, Long>()
        val prefix = day + "|"
        for ((k, v) in sp.all) {
            if (k.startsWith(prefix) && v is Long) out[k.substring(prefix.length)] = v
        }
        return out
    }

    /** Sum of all apps for a day (screens like Reels are already inside their app's total). */
    fun appTotal(day: String): Long {
        var sum = 0L
        for ((k, v) in totals(day)) {
            if (k.contains('.')) sum += v
        }
        return sum
    }

    fun prune(keepDays: Int) {
        val cutoff = day(keepDays)
        val e = sp.edit()
        var any = false
        for (k in sp.all.keys) {
            if (k.substringBefore('|') < cutoff) {
                e.remove(k)
                any = true
            }
        }
        if (any) e.apply()
    }

    fun clearAll() {
        pending.clear()
        sp.edit().clear().apply()
    }

    fun exportText(): String {
        val keys = ArrayList<String>(sp.all.keys)
        keys.sort()
        val sb = StringBuilder()
        for (k in keys) {
            sb.append(k.replace("|", "  ")).append("  ").append(sp.getLong(k, 0L) / 60000L).append(" min\n")
        }
        return sb.toString()
    }
}

/** 95 minutes -> "1h 35m". */
fun fmtDur(ms: Long): String {
    val m = ms / 60000L
    return when {
        m >= 60L -> "${m / 60}h ${m % 60}m"
        m >= 1L -> "${m}m"
        ms >= 1000L -> "<1m"
        else -> "0m"
    }
}
