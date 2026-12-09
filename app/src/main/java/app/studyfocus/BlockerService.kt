package app.studyfocus

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * Watches the Instagram and YouTube apps while study mode is on.
 *  - Instagram in front          -> press Home.
 *  - YouTube Shorts player shown -> press Back (leaves Shorts, normal YouTube keeps working).
 */
class BlockerService : AccessibilityService() {

    private val prefs by lazy { Prefs(this) }
    private var lastAction = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != YOUTUBE && pkg !in INSTAGRAM) return
        if (!prefs.active()) return

        // Ignore events from windows that aren't actually in front.
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        if (pkg in INSTAGRAM) {
            if (prefs.blockInstagram) kick("Instagram is blocked", GLOBAL_ACTION_HOME)
        } else if (prefs.blockShorts && showsShorts(root)) {
            kick("Shorts are blocked", GLOBAL_ACTION_BACK)
        }
    }

    override fun onInterrupt() {}

    private fun kick(what: String, action: Int) {
        val now = SystemClock.uptimeMillis()
        if (now - lastAction < 1200) return // avoid hammering the button
        lastAction = now
        performGlobalAction(action)
        val until = prefs.untilText()
        val msg = if (until.isEmpty()) what else "$what. Study mode $until"
        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

    /** Looks for the Shorts player by its view ids (bounded walk so it stays cheap). */
    private fun showsShorts(root: AccessibilityNodeInfo): Boolean = scan(root, intArrayOf(700))

    private fun scan(node: AccessibilityNodeInfo?, budget: IntArray): Boolean {
        if (node == null || budget[0] <= 0) return false
        budget[0]--
        val id = node.viewIdResourceName
        if (id != null && SHORTS_MARKERS.any { id.contains(it) }) return true
        for (i in 0 until node.childCount) {
            if (scan(node.getChild(i), budget)) return true
        }
        return false
    }

    companion object {
        private const val YOUTUBE = "com.google.android.youtube"
        private val INSTAGRAM = setOf("com.instagram.android", "com.instagram.lite")

        // View-id fragments used by the YouTube Shorts player. YouTube can rename these in an
        // update; if Shorts stop being blocked, this list is the one place to adjust.
        private val SHORTS_MARKERS = listOf("reel_player", "reel_recycler", "reel_watch", "shorts_player")
    }
}
