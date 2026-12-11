package app.studyfocus

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** Everything the app remembers about the person. It all stays on this phone. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("study_focus", Context.MODE_PRIVATE)

    /* ---------- profile ---------- */

    var profileName: String
        get() = sp.getString("profileName", "") ?: ""
        set(v) { sp.edit().putString("profileName", v).apply() }

    private var pinHash: String
        get() = sp.getString("pinHash", "") ?: ""
        set(v) { sp.edit().putString("pinHash", v).apply() }

    private var pinSalt: String
        get() = sp.getString("pinSalt", "") ?: ""
        set(v) { sp.edit().putString("pinSalt", v).apply() }

    /** True once the person has read and accepted what the guard does. */
    var consent: Boolean
        get() = sp.getBoolean("consent", false)
        set(v) { sp.edit().putBoolean("consent", v).apply() }

    var splashOn: Boolean
        get() = sp.getBoolean("splashOn", true)
        set(v) { sp.edit().putBoolean("splashOn", v).apply() }

    /* ---------- online account (optional, 18 and over) ---------- */

    /** The person said they are 18 or older. Without this no account is ever created. */
    var adult: Boolean
        get() = sp.getBoolean("adult", false)
        set(v) { sp.edit().putBoolean("adult", v).apply() }

    /** Agreed that name, email and sign-in times are stored online. */
    var cloudConsent: Boolean
        get() = sp.getBoolean("cloudConsent", false)
        set(v) { sp.edit().putBoolean("cloudConsent", v).apply() }

    /** Optional, separate agreement to receive offers and ads. Off unless ticked. */
    var marketingOk: Boolean
        get() = sp.getBoolean("marketingOk", false)
        set(v) { sp.edit().putBoolean("marketingOk", v).apply() }

    /** Last plan seen online: "free" or "pro". Only a cache, the server decides. */
    var plan: String
        get() = sp.getString("plan", "free") ?: "free"
        set(v) { sp.edit().putString("plan", v).apply() }

    fun hasProfile(): Boolean = profileName.isNotEmpty()

    fun hasPin(): Boolean = pinHash.isNotEmpty()

    fun setPin(pin: String) {
        val salt = Auth.newSalt()
        sp.edit().putString("pinSalt", salt).putString("pinHash", Auth.hash(pin, salt)).apply()
    }

    fun clearPin() {
        sp.edit().remove("pinSalt").remove("pinHash").apply()
    }

    fun checkPin(pin: String): Boolean = pinHash.isNotEmpty() && Auth.hash(pin, pinSalt) == pinHash

    /** Erases the profile, settings and limits (usage history is erased by UsageStore). */
    fun wipe() {
        sp.edit().clear().apply()
    }

    /* ---------- study session ---------- */

    var running: Boolean
        get() = sp.getBoolean("running", false)
        set(v) { sp.edit().putBoolean("running", v).apply() }

    var startedAt: Long
        get() = sp.getLong("startedAt", 0L)
        set(v) { sp.edit().putLong("startedAt", v).apply() }

    /** Session end time in ms since epoch; 0 means "until I stop". */
    var endsAt: Long
        get() = sp.getLong("endsAt", 0L)
        set(v) { sp.edit().putLong("endsAt", v).apply() }

    var locked: Boolean
        get() = sp.getBoolean("locked", false)
        set(v) { sp.edit().putBoolean("locked", v).apply() }

    /** Instagram: leave the Reels screen (posts, stories and messages stay open). */
    var blockReels: Boolean
        get() = sp.getBoolean("blockReels", true)
        set(v) { sp.edit().putBoolean("blockReels", v).apply() }

    /** YouTube: leave the Shorts screen (normal videos stay open). */
    var blockShorts: Boolean
        get() = sp.getBoolean("blockShorts", true)
        set(v) { sp.edit().putBoolean("blockShorts", v).apply() }

    /** Whole apps picked by the user (package names), quiet during study. */
    var extras: Set<String>
        get() = HashSet<String>(sp.getStringSet("extras", emptySet<String>()) ?: emptySet<String>())
        set(v) { sp.edit().putStringSet("extras", HashSet<String>(v)).apply() }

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

    /** A locked session can't be ended or edited until its timer runs out. */
    fun lockedNow(): Boolean = sessionActive() && locked && endsAt > 0L

    fun start(minutes: Int, lock: Boolean) {
        val now = System.currentTimeMillis()
        sp.edit()
            .putBoolean("running", true)
            .putLong("startedAt", now)
            .putLong("endsAt", if (minutes > 0) now + minutes * 60_000L else 0L)
            .putBoolean("locked", lock && minutes > 0)
            .apply()
    }

    fun stop() {
        sp.edit().putBoolean("running", false).putLong("endsAt", 0L).putBoolean("locked", false).apply()
    }

    fun untilText(): String = when {
        sessionActive() -> if (endsAt > 0L) "until ${clock(endsAt)}" else "until you end it"
        inSchedule() -> "until ${fmt12(scheduleEnd)}"
        else -> ""
    }

    /* ---------- daily limits ---------- */

    /** Key is "reels", "shorts" or an app's package name; value is minutes per day. */
    fun limits(): Map<String, Int> {
        val m = HashMap<String, Int>()
        for (e in sp.getStringSet("limits", emptySet<String>()) ?: emptySet<String>()) {
            val i = e.lastIndexOf('=')
            if (i > 0) {
                val v = e.substring(i + 1).toIntOrNull()
                if (v != null && v > 0) m[e.substring(0, i)] = v
            }
        }
        return m
    }

    fun setLimit(key: String, minutes: Int) {
        val m = HashMap<String, Int>(limits())
        if (minutes > 0) m[key] = minutes else m.remove(key)
        val out = HashSet<String>()
        for ((k, v) in m) out.add("$k=$v")
        sp.edit().putStringSet("limits", out).apply()
    }

    /* ---------- tuning help ---------- */

    /** When on, the guard records screen element names in Instagram and YouTube so detection can be tuned. */
    var learnMode: Boolean
        get() = sp.getBoolean("learnMode", false)
        set(v) { sp.edit().putBoolean("learnMode", v).apply() }

    var learnLog: String
        get() = sp.getString("learnLog", "") ?: ""
        set(v) { sp.edit().putString("learnLog", v).apply() }

    companion object {
        const val INSTAGRAM = "com.instagram.android"
        const val INSTAGRAM_LITE = "com.instagram.lite"
        const val YOUTUBE = "com.google.android.youtube"
    }
}

/** PIN helpers: only a salted fingerprint of the PIN is ever stored. */
object Auth {
    fun newSalt(): String {
        val b = ByteArray(8)
        SecureRandom().nextBytes(b)
        return b.joinToString("") { String.format("%02x", it) }
    }

    fun hash(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val out = md.digest((salt + ":" + pin).toByteArray(Charsets.UTF_8))
        return out.joinToString("") { String.format("%02x", it) }
    }
}

fun fmt12(m: Int): String {
    val h24 = m / 60
    val mm = m % 60
    val h = if (h24 % 12 == 0) 12 else h24 % 12
    val suffix = if (h24 < 12) "am" else "pm"
    return String.format("%d:%02d %s", h, mm, suffix)
}

fun fmtLeft(ms: Long): String {
    val t = maxOf(0L, (ms + 500) / 1000)
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

fun clock(ts: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))
