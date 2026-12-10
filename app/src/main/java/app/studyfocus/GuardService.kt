package app.studyfocus

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * While study mode is on:
 *  - Instagram showing Reels      -> presses Back (posts, stories and messages stay usable).
 *  - YouTube showing Shorts       -> presses Back (normal videos stay usable).
 *  - A whole app you picked       -> presses Home.
 * It only looks inside Instagram and YouTube, and only for a few screen element names.
 */
class GuardService : AccessibilityService() {

    private val prefs by lazy { Prefs(this) }

    private var lastAct = 0L
    private var strikeStart = 0L
    private var strikes = 0
    private var coolUntil = 0L
    private var lastLearn = 0L
    private var extrasCache: Set<String> = emptySet()
    private var extrasAt = -10_000L
    private val learned = LinkedHashMap<String, String>()

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return

        val isIg = pkg == Prefs.INSTAGRAM || pkg == Prefs.INSTAGRAM_LITE
        val isYt = pkg == Prefs.YOUTUBE
        val on = prefs.active()
        val resting = SystemClock.uptimeMillis() < coolUntil

        // A whole app the person picked.
        if (on && !resting && extras().contains(pkg)) {
            val until = prefs.untilText()
            act(GLOBAL_ACTION_HOME, if (until.isEmpty()) "Quiet for now" else "Quiet for now, study mode $until")
            return
        }

        if (!isIg && !isYt) return
        val wantBlock = on && !resting && ((isIg && prefs.blockReels) || (isYt && prefs.blockShorts))
        if (!wantBlock && !prefs.learnMode) return

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        val ids = HashSet<String>()
        val selected = ArrayList<String>()
        walk(root, ids, selected, intArrayOf(900))

        if (prefs.learnMode) learn(pkg, ids, selected)
        if (!wantBlock) return

        if (isYt && shortsShowing(ids, selected)) {
            act(GLOBAL_ACTION_BACK, "Shorts are paused while you study")
        } else if (isIg && reelsShowing(ids, selected)) {
            act(GLOBAL_ACTION_BACK, "Reels are paused while you study")
        }
    }

    override fun onInterrupt() {}

    /* ---------- deciding ---------- */

    // Instagram calls Reels "clips" inside. Stories are "reel_*", so those are never matched.
    private fun reelsShowing(ids: Set<String>, selected: List<String>): Boolean =
        ids.contains("clips_viewer_view_pager") ||
            selected.contains("clips_tab") ||
            selected.any { it.startsWith("reels") }

    private fun shortsShowing(ids: Set<String>, selected: List<String>): Boolean =
        SHORTS_IDS.any { ids.contains(it) } ||
            selected.any { it.startsWith("shorts") }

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

    private fun act(action: Int, message: String) {
        val now = SystemClock.uptimeMillis()
        if (now - lastAct < 1200L) return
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
            return
        }
        performGlobalAction(action)
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    private fun extras(): Set<String> {
        val t = SystemClock.uptimeMillis()
        if (t - extrasAt > 2000L) {
            extrasCache = prefs.extras
            extrasAt = t
        }
        return extrasCache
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
