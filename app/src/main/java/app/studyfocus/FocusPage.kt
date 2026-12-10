package app.studyfocus

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.util.Calendar

/** The first tab: start a study session, choose what to quiet, set a daily routine. */
class FocusPage(private val act: Activity, private val prefs: Prefs) {

    private var picked = 45
    private val chipMinutes = intArrayOf(25, 45, 60, 90, 0)
    private val chips = ArrayList<TextView>()

    private lateinit var greeting: TextView
    private lateinit var setupCard: LinearLayout
    private lateinit var accPill: TextView
    private lateinit var ring: RingView
    private lateinit var timeText: TextView
    private lateinit var capText: TextView
    private lateinit var guardText: TextView
    private lateinit var startBox: LinearLayout
    private lateinit var endBox: LinearLayout
    private lateinit var endBtn: TextView
    private lateinit var lockNote: TextView
    private lateinit var custom: EditText
    private lateinit var swLock: Switch
    private lateinit var swReels: Switch
    private lateinit var swShorts: Switch
    private lateinit var moreBtn: TextView
    private lateinit var swSched: Switch
    private lateinit var fromBtn: TextView
    private lateinit var toBtn: TextView

    val view: View = build()

    private fun styleChip(t: TextView, selected: Boolean) {
        with(act) {
            if (selected) {
                t.background = box(Pal.INK, 14)
                t.setTextColor(Pal.CARD)
            } else {
                t.background = box(Color.TRANSPARENT, 14, Pal.BORDER_DARK, 1)
                t.setTextColor(Pal.INK)
            }
        }
    }

    private fun build(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(26), dp(22), dp(28))

        // header
        col.addView(caps("STUDY FOCUS"), lp())
        greeting = label("Quiet the noise.", 32f, Pal.INK, serif = true, bold = true)
        col.addView(greeting, lp(6))
        col.addView(label("A calm place to begin your work.", 16f, Pal.SOFT, serif = true, italic = true), lp(4))
        col.addView(divider(), lp(18))

        // setup (only while the switch is still off)
        setupCard = card()
        setupCard.addView(caps("BEFORE YOU BEGIN"), lp())
        setupCard.addView(
            label(
                "One switch lets Study Focus notice when Reels or Shorts are on screen and measure your time. " +
                    "It reads only the app name and screen element names, and never stores or sends anything.",
                14f, Pal.SOFT, serif = true
            ), lp(6)
        )
        accPill = pill("Allow", true) { openAccessibility() }
        setupCard.addView(controlRow("Accessibility", "Switch on Study Focus there", accPill, 16f), lp(16))
        setupCard.addView(divider(), lp(18))
        setupCard.addView(
            label("Says \"access denied\" or \"restricted\"?", 15f, Pal.INK, serif = true, bold = true), lp(16)
        )
        setupCard.addView(
            label(
                "Android holds back this switch for apps installed from outside the Play Store. " +
                    "On that popup tap \"Remove setting restrictions\" and confirm with your PIN or fingerprint. " +
                    "No such button? Tap Open app info, then the ⋮ menu, then \"Allow restricted settings\". " +
                    "After that, tap Allow above, find Study Focus under Downloaded apps and switch it on.",
                13f, Pal.SOFT
            ), lp(6)
        )
        setupCard.addView(pill("Open app info", false) { openAppInfo() }, lp(14))
        col.addView(setupCard, lp(20))

        // the ring
        val ringWrap = FrameLayout(this)
        ring = RingView(this)
        ringWrap.addView(ring, FrameLayout.LayoutParams(dp(270), dp(270), Gravity.CENTER))
        val center = LinearLayout(this)
        center.orientation = LinearLayout.VERTICAL
        center.gravity = Gravity.CENTER
        timeText = label("Ready", 44f, Pal.INK, serif = true)
        timeText.gravity = Gravity.CENTER
        capText = label("", 11f, Pal.BRASS, bold = true, spacing = 0.2f)
        capText.gravity = Gravity.CENTER
        center.addView(timeText, lp())
        center.addView(capText, lp(4))
        ringWrap.addView(center, FrameLayout.LayoutParams(dp(150), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        col.addView(ringWrap, lp(22))

        guardText = label("", 13f, Pal.SOFT, serif = true, italic = true)
        guardText.gravity = Gravity.CENTER
        guardText.setPadding(0, dp(8), 0, dp(8))
        guardText.setOnClickListener {
            if (Perms.guardOn(act)) toast("The guard is awake and watching.") else openAccessibility()
        }
        col.addView(guardText, lp(4))

        // start a session
        startBox = LinearLayout(this)
        startBox.orientation = LinearLayout.VERTICAL
        startBox.addView(caps("LENGTH, IN MINUTES"), lp())
        val chipRow = LinearLayout(this)
        chipRow.orientation = LinearLayout.HORIZONTAL
        for (m in chipMinutes) {
            val t = label(if (m == 0) "∞" else m.toString(), 19f, Pal.INK, serif = true, bold = true)
            t.gravity = Gravity.CENTER
            t.isClickable = true
            t.setOnClickListener {
                picked = m
                custom.setText("")
                refresh()
            }
            chips.add(t)
            val p = LinearLayout.LayoutParams(0, dp(52), 1f)
            p.setMargins(dp(3), 0, dp(3), 0)
            chipRow.addView(t, p)
        }
        startBox.addView(chipRow, lp(10))
        startBox.addView(label("∞  studies until you end it", 12f, Pal.SOFT, serif = true, italic = true), lp(8))

        custom = field("or type your own minutes", number = true)
        startBox.addView(custom, lp(14))

        swLock = newSwitch { }
        startBox.addView(switchRow("Lock the session", "No ending early until the timer runs out", swLock), lp(18))

        val beginBtn = pill("Begin session", true) { begin() }
        beginBtn.textSize = 17f
        startBox.addView(beginBtn, lp(20))
        col.addView(startBox, lp(22))

        // end a session
        endBox = LinearLayout(this)
        endBox.orientation = LinearLayout.VERTICAL
        endBtn = pill("End session", false, Pal.OXBLOOD) {
            prefs.stop()
            refresh()
        }
        lockNote = label("", 14f, Pal.SOFT, serif = true, italic = true)
        lockNote.gravity = Gravity.CENTER
        endBox.addView(endBtn, lp())
        endBox.addView(lockNote, lp(8))
        col.addView(endBox, lp(22))

        // what to quiet
        val apps = card()
        apps.addView(caps("WHAT TO QUIET WHILE STUDYING"), lp())
        swReels = newSwitch { prefs.blockReels = it }
        swShorts = newSwitch { prefs.blockShorts = it }
        apps.addView(switchRow("Instagram Reels", "Reels only. Posts, stories and messages stay open", swReels), lp(14))
        apps.addView(switchRow("YouTube Shorts", "Shorts only. Your study videos stay open", swShorts), lp(16))
        apps.addView(divider(), lp(18))
        apps.addView(
            label("Want a whole app quiet too, such as a game or another social app?", 13f, Pal.SOFT, serif = true, italic = true),
            lp(14)
        )
        moreBtn = pill("Quiet whole apps", false) { pickWholeApps(prefs) { refresh() } }
        apps.addView(moreBtn, lp(12))
        col.addView(apps, lp(26))

        // schedule
        val sched = card()
        sched.addView(caps("DAILY ROUTINE"), lp())
        swSched = newSwitch { prefs.scheduleEnabled = it }
        sched.addView(switchRow("Study at set hours", "Turns itself on every day", swSched), lp(14))
        fromBtn = pill("", false) {
            pickTime(prefs.scheduleStart) {
                prefs.scheduleStart = it
                refresh()
            }
        }
        toBtn = pill("", false) {
            pickTime(prefs.scheduleEnd) {
                prefs.scheduleEnd = it
                refresh()
            }
        }
        val times = LinearLayout(this)
        times.orientation = LinearLayout.HORIZONTAL
        val pl = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        pl.rightMargin = dp(6)
        val pr = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        pr.leftMargin = dp(6)
        times.addView(fromBtn, pl)
        times.addView(toBtn, pr)
        sched.addView(times, lp(16))
        col.addView(sched, lp(14))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.addView(col)
        scroll
    }

    private fun begin() {
        if (!Perms.guardOn(act)) {
            act.toastLong("Switch on Accessibility at the top first, so blocking can work.")
            return
        }
        val typed = custom.text.toString().trim().toIntOrNull()
        val mins = if (typed != null && typed > 0) minOf(typed, 720) else picked
        prefs.start(mins, swLock.isChecked)
        custom.setText("")
        refresh()
    }

    private fun setDone(pill: TextView, done: Boolean) {
        pill.text = if (done) "On ✓" else "Allow"
        pill.isClickable = !done
        pill.alpha = if (done) 0.55f else 1f
    }

    private fun setTime(text: String) {
        timeText.text = text
        timeText.textSize = when {
            text.length <= 5 -> 44f
            text.length <= 7 -> 36f
            else -> 27f
        }
    }

    private fun greetingText(): String {
        val name = prefs.profileName
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val part = when {
            h < 5 -> "Good night"
            h < 12 -> "Good morning"
            h < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        return if (name.isEmpty()) "Quiet the noise." else "$part, $name."
    }

    fun refresh() {
        greeting.text = greetingText()
        val guard = Perms.guardOn(act)
        setupCard.visibility = if (guard) View.GONE else View.VISIBLE
        setDone(accPill, guard)
        if (guard) {
            guardText.text = "●  The guard is awake"
            guardText.setTextColor(Pal.SAGE)
        } else {
            guardText.text = "○  The guard is asleep. Tap to switch it on"
            guardText.setTextColor(Pal.OXBLOOD)
        }

        val session = prefs.sessionActive()
        val sched = prefs.inSchedule()
        val locked = prefs.lockedNow()
        val now = System.currentTimeMillis()

        if (session && prefs.endsAt > 0L) {
            val total = maxOf(1L, prefs.endsAt - prefs.startedAt)
            val left = maxOf(0L, prefs.endsAt - now)
            ring.progress = left.toFloat() / total.toFloat()
            setTime(fmtLeft(prefs.endsAt - now))
            capText.text = "REMAINING"
        } else if (session) {
            ring.progress = 1f
            setTime("Studying")
            capText.text = "UNTIL YOU END IT"
        } else if (sched) {
            ring.progress = 1f
            setTime("Scheduled")
            capText.text = "UNTIL " + fmt12(prefs.scheduleEnd).uppercase()
        } else {
            ring.progress = 0f
            setTime("Ready")
            capText.text = "BEGIN WHEN YOU ARE"
        }

        startBox.visibility = if (session) View.GONE else View.VISIBLE
        endBox.visibility = if (session) View.VISIBLE else View.GONE
        endBtn.visibility = if (locked) View.GONE else View.VISIBLE
        lockNote.visibility = if (locked) View.VISIBLE else View.GONE
        if (locked) lockNote.text = "Locked until ${clock(prefs.endsAt)}. Settings rest until then."

        val typing = custom.text.toString().isNotEmpty()
        for (i in chips.indices) styleChip(chips[i], !typing && picked == chipMinutes[i])

        if (swReels.isChecked != prefs.blockReels) swReels.isChecked = prefs.blockReels
        if (swShorts.isChecked != prefs.blockShorts) swShorts.isChecked = prefs.blockShorts
        if (swSched.isChecked != prefs.scheduleEnabled) swSched.isChecked = prefs.scheduleEnabled

        val n = prefs.extras.size
        moreBtn.text = if (n == 0) "Quiet whole apps" else "Quiet whole apps  ·  $n chosen"
        fromBtn.text = "From  " + fmt12(prefs.scheduleStart)
        toBtn.text = "To  " + fmt12(prefs.scheduleEnd)

        val editable = listOf<View>(swReels, swShorts, moreBtn, swSched, fromBtn, toBtn)
        for (v in editable) {
            v.isEnabled = !locked
            v.alpha = if (locked) 0.45f else 1f
        }
    }
}
