package app.studyfocus

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * The guard. It does three quiet jobs:
 *  1. Counts the time spent in each app (and on Reels / Shorts) for the Wellbeing page.
 *  2. During study mode it steps you out of Reels, Shorts and any whole apps you picked.
 *  3. Any time, it enforces the daily limits you set.
 * It looks only inside Instagram and YouTube, and only at a few screen element names.
 */
class GuardService : AccessibilityService() {

    private val prefs by lazy { Prefs(this) }
    private val store by lazy { UsageStore(this) }
    private val handler = Handler(Looper.getMainLooper())

    private var curPkg: String? = null
    private var curMode = 0 // 0 normal, 1 Reels, 2 Shorts
    private var homePkg: String? = null
    private val launchable = HashMap<String, Boolean>()

    private var lastAct = 0L
    private var strikeStart = 0L
    private var strikes = 0
    private var coolUntil = 0L
    private var lastScan = 0L
    private var lastTick = 0L
    private var beats = 0
    private var lastLearn = 0L
    private var extrasCache: Set<String> = emptySet()
    private var extrasAt = -10_000L
    private var limitsCache: Map<String, Int> = emptyMap()
    private var limitsAt = -10_000L
    private val learned = LinkedHashMap<String, String>()

    private val loop = object : Runnable {
        override fun run() {
            try {
                tick()
            } catch (e: Exception) {
                // never let one bad second stop the guard
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        homePkg = findHome()
        store.prune(35)
        lastTick = SystemClock.elapsedRealtime()
        handler.removeCallbacks(loop)
        handler.postDelayed(loop, 1000L)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handler.removeCallbacks(loop)
        store.flush()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(loop)
        store.flush()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    /* ---------- events ---------- */

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val type = event.eventType

        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (pkg == packageName || pkg == homePkg) {
                curPkg = null
                curMode = 0
            } else if (trackable(pkg)) {
                curPkg = pkg
                curMode = 0
                lastScan = 0L
            }
            // anything else (keyboard, notification shade) leaves the current app as it was
        }

        if (pkg != curPkg) return
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return

        val isIg = pkg == Prefs.INSTAGRAM || pkg == Prefs.INSTAGRAM_LITE
        val isYt = pkg == Prefs.YOUTUBE
        if (isIg || isYt) scanIfDue(pkg, isIg, isYt)
        check()
    }

    /** Once a second: count the time, and re-check limits. */
    private fun tick() {
        val now = SystemClock.elapsedRealtime()
        val dt = minOf(now - lastTick, 2000L)
        lastTick = now

        val pkg = curPkg
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pkg != null && pm.isInteractive) {
            store.add(pkg, dt)
            if (curMode == 1) store.add("reels", dt)
            if (curMode == 2) store.add("shorts", dt)
            check()
        }
        beats++
        if (beats % 5 == 0) store.flush()
    }

    /* ---------- deciding ---------- */

    private fun check() {
        val pkg = curPkg ?: return
        if (SystemClock.uptimeMillis() < coolUntil) return

        val on = prefs.active()
        val until = prefs.untilText()
        val suffix = if (until.isEmpty()) "" else ", study mode $until"

        if (on && extras().contains(pkg)) {
            goHome("Quiet for now$suffix")
            return
        }
        if (curMode == 1) {
            if (on && prefs.blockReels) {
                goBack("Reels are paused while you study")
                return
            }
            if (over("reels")) {
                goBack("Today's Reels limit is used up")
                return
            }
        }
        if (curMode == 2) {
            if (on && prefs.blockShorts) {
                goBack("Shorts are paused while you study")
                return
            }
            if (over("shorts")) {
                goBack("Today's Shorts limit is used up")
                return
            }
        }
        if (over(pkg)) {
            goHome("Today's limit for ${appLabel(packageManager, pkg)} is used up")
        }
    }

    private fun over(key: String): Boolean {
        val minutes = limits()[key] ?: return false
        return store.get(store.day(), key) >= minutes * 60_000L
    }

    // Instagram calls Reels "clips" inside. Stories are "reel_*", so those are never matched.
    // Confirmed on a real phone: the full-screen Reels viewer has "clips_viewer_view_pager"; the Home feed does not
    // (it only has the small "clips_tab" button). The selected-tab name is not used, because a profile's "Reels"
    // grid tab would also match it.
    private fun reelsShowing(ids: Set<String>, @Suppress("UNUSED_PARAMETER") selected: List<String>): Boolean =
        ids.contains("clips_viewer_view_pager")

    private fun shortsShowing(ids: Set<String>, selected: List<String>): Boolean =
        SHORTS_IDS.any { ids.contains(it) } ||
            selected.any { it.startsWith("shorts") }

    private fun scanIfDue(pkg: String, isIg: Boolean, isYt: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (now - lastScan < 600L) return
        lastScan = now

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        val ids = HashSet<String>()
        val selected = ArrayList<String>()
        walk(root, ids, selected, intArrayOf(900))
        if (prefs.learnMode) learn(pkg, ids, selected)

        curMode = if (isYt && shortsShowing(ids, selected)) {
            2
        } else if (isIg && reelsShowing(ids, selected)) {
            1
        } else {
            0
        }
    }

    /** Walks the screen (bounded), noting element names and the names of selected elements such as tabs. */
    private fun walk(node: AccessibilityNodeInfo?, ids: MutableSet<String>, selected: MutableList<String>, budget: IntArray) {
        if (node == null || budget[0] <= 0) return
        budget[0]--
        val id = node.viewIdResourceName?.substringAfter(":id/")
        if (id != null) ids.add(id)
        if (node.isSelected) {
            val d = node.contentDescription?.toString()?.trim()?.lowercase()
            if (d != null && d.isNotEmpty() && d.length <= 24) {
                selected.add(d)
            } else if (id != null) {
                selected.add(id)
            }
        }
        for (i in 0 until node.childCount) {
            walk(node.getChild(i), ids, selected, budget)
        }
    }

    /* ---------- acting ---------- */

    private fun goBack(message: String) {
        if (act(GLOBAL_ACTION_BACK, message)) curMode = 0
    }

    private fun goHome(message: String) {
        if (act(GLOBAL_ACTION_HOME, message)) {
            curPkg = null
            curMode = 0
        }
    }

    private fun act(action: Int, message: String): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastAct < 1200L) return false
        lastAct = now

        // Safety: if pressing the button keeps not helping, rest instead of throwing the person around.
        if (now - strikeStart > 15_000L) {
            strikeStart = now
            strikes = 0
        }
        strikes++
        if (strikes > 6) {
            strikes = 0
            coolUntil = now + 30_000L
            Toast.makeText(
                applicationContext,
                "Study Focus couldn't leave this screen, so it is resting for 30 seconds.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        performGlobalAction(action)
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        return true
    }

    /* ---------- small helpers ---------- */

    private fun extras(): Set<String> {
        val t = SystemClock.uptimeMillis()
        if (t - extrasAt > 2000L) {
            extrasCache = prefs.extras
            extrasAt = t
        }
        return extrasCache
    }

    private fun limits(): Map<String, Int> {
        val t = SystemClock.uptimeMillis()
        if (t - limitsAt > 3000L) {
            limitsCache = prefs.limits()
            limitsAt = t
        }
        return limitsCache
    }

    private fun findHome(): String? {
        val i = Intent(Intent.ACTION_MAIN)
        i.addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }

    /** True for apps a person opens on purpose (not keyboards, the notification shade, or ourselves). */
    private fun trackable(pkg: String): Boolean {
        val known = launchable[pkg]
        if (known != null) return known
        val ok = pkg != packageName && pkg != homePkg && packageManager.getLaunchIntentForPackage(pkg) != null
        launchable[pkg] = ok
        return ok
    }

    /* ---------- learn mode ---------- */

    private fun learn(pkg: String, ids: Set<String>, selected: List<String>) {
        val now = SystemClock.uptimeMillis()
        if (now - lastLearn < 1500L) return
        lastLearn = now
        val key = pkg.substringAfterLast('.') + " | selected: " + selected.sorted().joinToString(", ")
        val value = ids.sorted().take(120).joinToString(", ")
        if (learned[key] == value) return
        learned[key] = value
        while (learned.size > 14) {
            val oldest = learned.keys.iterator().next()
            learned.remove(oldest)
        }
        prefs.learnLog = learned.entries.joinToString("\n\n") { it.key + "\n" + it.value }
    }

    companion object {
        // View-id names of the YouTube Shorts player. YouTube can rename these in an update;
        // learn mode in the app shows what to put here.
        private val SHORTS_IDS = listOf(
            "reel_player_page_container",
            "reel_recycler",
            "reel_watch_player",
            "shorts_player"
        )
    }
}
