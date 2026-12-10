package app.studyfocus

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * The only screen. It opens with no permission prompts; the one Accessibility switch
 * is only needed for actual blocking and is explained in the setup card.
 */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1000)
        }
    }

    private var picked = 45
    private val chipMinutes = intArrayOf(25, 45, 60, 90, 0)
    private val chips = ArrayList<TextView>()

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
    private lateinit var swLearn: Switch
    private var splash: View? = null
    private var showSplash = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        showSplash = savedInstanceState == null
        styleBars()
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    @Suppress("DEPRECATION")
    private fun styleBars() {
        window.statusBarColor = Pal.PAPER
        window.navigationBarColor = Pal.PAPER
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    /* ---------- small builders ---------- */

    private fun lp(top: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(top)
        return p
    }

    private fun wrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun caps(text: String): TextView = label(text, 11f, Pal.BRASS, bold = true, spacing = 0.22f)

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = box(Pal.CARD, 18, Pal.BORDER, 1)
        c.setPadding(dp(18), dp(18), dp(18), dp(18))
        return c
    }

    private fun divider(): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        val a = View(this)
        a.setBackgroundColor(Pal.BORDER_DARK)
        val b = View(this)
        b.setBackgroundColor(Pal.BORDER_DARK)
        val mid = label("◆", 10f, Pal.BRASS)
        mid.setPadding(dp(10), 0, dp(10), 0)
        r.addView(a, LinearLayout.LayoutParams(0, dp(1), 1f))
        r.addView(mid, wrap())
        r.addView(b, LinearLayout.LayoutParams(0, dp(1), 1f))
        return r
    }

    private fun newSwitch(onChange: (Boolean) -> Unit): Switch {
        val s = Switch(this)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        s.thumbTintList = ColorStateList(states, intArrayOf(Pal.CARD, 0xFFA79B80.toInt()))
        s.trackTintList = ColorStateList(states, intArrayOf(Pal.SAGE, 0xFFDDD3BC.toInt()))
        s.setOnCheckedChangeListener { _, checked -> onChange(checked) }
        return s
    }

    private fun switchRow(title: String, sub: String, sw: Switch): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.addView(label(title, 17f, Pal.INK, serif = true, bold = true), lp())
        left.addView(label(sub, 13f, Pal.SOFT), lp(2))
        r.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val p = wrap()
        p.leftMargin = dp(12)
        r.addView(sw, p)
        return r
    }

    private fun setupRow(title: String, sub: String, action: TextView): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.addView(label(title, 16f, Pal.INK, serif = true, bold = true), lp())
        left.addView(label(sub, 13f, Pal.SOFT), lp(2))
        r.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val p = wrap()
        p.leftMargin = dp(12)
        r.addView(action, p)
        return r
    }

    private fun styleChip(t: TextView, selected: Boolean) {
        if (selected) {
            t.background = box(Pal.INK, 14)
            t.setTextColor(Pal.CARD)
        } else {
            t.background = box(Color.TRANSPARENT, 14, Pal.BORDER_DARK, 1)
            t.setTextColor(Pal.INK)
        }
    }

    /* ---------- the screen ---------- */

    private fun buildUi(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(30), dp(22), dp(44))

        // header
        col.addView(caps("STUDY FOCUS"), lp())
        col.addView(label("Quiet the noise.", 34f, Pal.INK, serif = true, bold = true), lp(6))
        col.addView(label("A calm place to begin your work.", 16f, Pal.SOFT, serif = true, italic = true), lp(4))
        col.addView(divider(), lp(18))

        // setup (only while the switch is still off)
        setupCard = card()
        setupCard.addView(caps("BEFORE YOU BEGIN"), lp())
        setupCard.addView(
            label(
                "One switch lets Study Focus notice when Reels or Shorts are on screen. " +
                    "It looks only inside Instagram and YouTube, and never stores or sends anything.",
                14f, Pal.SOFT, serif = true
            ), lp(6)
        )
        accPill = pill("Allow", true) { openAccessibility() }
        setupCard.addView(setupRow("Accessibility", "Switch on Study Focus there", accPill), lp(16))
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
            if (Perms.guardOn(this)) {
                Toast.makeText(this, "The guard is awake and watching.", Toast.LENGTH_SHORT).show()
            } else {
                openAccessibility()
            }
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
                render()
            }
            chips.add(t)
            val p = LinearLayout.LayoutParams(0, dp(52), 1f)
            p.setMargins(dp(3), 0, dp(3), 0)
            chipRow.addView(t, p)
        }
        startBox.addView(chipRow, lp(10))
        startBox.addView(label("∞  studies until you end it", 12f, Pal.SOFT, serif = true, italic = true), lp(8))

        custom = EditText(this)
        custom.hint = "or type your own minutes"
        custom.inputType = InputType.TYPE_CLASS_NUMBER
        custom.setHintTextColor(0xFFA39A87.toInt())
        custom.setTextColor(Pal.INK)
        custom.textSize = 16f
        custom.typeface = android.graphics.Typeface.SERIF
        custom.background = box(Pal.CARD, 14, Pal.BORDER_DARK, 1)
        custom.setPadding(dp(16), dp(13), dp(16), dp(13))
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
            render()
        }
        lockNote = label("", 14f, Pal.SOFT, serif = true, italic = true)
        lockNote.gravity = Gravity.CENTER
        endBox.addView(endBtn, lp())
        endBox.addView(lockNote, lp(8))
        col.addView(endBox, lp(22))

        // what to quiet
        val apps = card()
        apps.addView(caps("WHAT TO QUIET"), lp())
        swReels = newSwitch { prefs.blockReels = it }
        swShorts = newSwitch { prefs.blockShorts = it }
        apps.addView(switchRow("Instagram Reels", "Reels only. Posts, stories and messages stay open", swReels), lp(14))
        apps.addView(switchRow("YouTube Shorts", "Shorts only. Your study videos stay open", swShorts), lp(16))
        apps.addView(divider(), lp(18))
        apps.addView(
            label("Want a whole app quiet too, such as a game or another social app?", 13f, Pal.SOFT, serif = true, italic = true),
            lp(14)
        )
        moreBtn = pill("Quiet whole apps", false) { pickApps() }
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
                render()
            }
        }
        toBtn = pill("", false) {
            pickTime(prefs.scheduleEnd) {
                prefs.scheduleEnd = it
                render()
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

        // tuning help
        val learn = card()
        learn.addView(caps("TUNE THE DETECTION"), lp())
        learn.addView(
            label(
                "If Reels or Shorts are not caught, switch Learn mode on, open the Reels or Shorts screen " +
                    "for a few seconds, then copy what Study Focus saw and send it to Claude.",
                13f, Pal.SOFT
            ), lp(8)
        )
        swLearn = newSwitch { prefs.learnMode = it }
        learn.addView(switchRow("Learn mode", "Notes screen element names in Instagram and YouTube only", swLearn), lp(14))
        learn.addView(pill("Copy what it saw", false) { copyLearn() }, lp(14))
        learn.addView(pill("Clear notes", false, Pal.SOFT) {
            prefs.learnLog = ""
            Toast.makeText(this, "Cleared.", Toast.LENGTH_SHORT).show()
        }, lp(8))
        col.addView(learn, lp(14))

        val foot = label(
            "Study Focus looks only inside Instagram and YouTube, on this phone. Nothing leaves your device.",
            12f, Pal.SOFT, serif = true, italic = true
        )
        foot.gravity = Gravity.CENTER
        col.addView(foot, lp(22))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.addView(col)

        val root = FrameLayout(this)
        root.setBackgroundColor(Pal.PAPER)
        root.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (showSplash) {
            val s = buildSplash()
            splash = s
            root.addView(s, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            handler.postDelayed({ hideSplash() }, 1900L)
        }
        return root
    }

    /** Opening page: the logo, the name, and a small credit. */
    private fun buildSplash(): View {
        val s = FrameLayout(this)
        s.setBackgroundColor(Pal.PAPER)
        s.isClickable = true
        s.setOnClickListener { hideSplash() }

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL

        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        col.addView(logo, LinearLayout.LayoutParams(dp(132), dp(132)))

        val name = label("Study Focus", 36f, Pal.INK, serif = true, bold = true)
        name.gravity = Gravity.CENTER
        col.addView(name, lp(24))

        val tag = label("QUIET THE NOISE", 11f, Pal.BRASS, bold = true, spacing = 0.3f)
        tag.gravity = Gravity.CENTER
        col.addView(tag, lp(8))

        s.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val by = label("made by Harsh Agrawal", 12f, Pal.SOFT, serif = true, italic = true)
        by.gravity = Gravity.CENTER
        val bp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        bp.bottomMargin = dp(38)
        s.addView(by, bp)
        return s
    }

    private fun hideSplash() {
        val s = splash ?: return
        splash = null
        s.animate().alpha(0f).setDuration(450L).withEndAction {
            (s.parent as? ViewGroup)?.removeView(s)
        }.start()
    }

    /* ---------- actions ---------- */

    private fun begin() {
        if (!Perms.guardOn(this)) {
            Toast.makeText(
                this, "Switch on Accessibility at the top first, so blocking can work.", Toast.LENGTH_LONG
            ).show()
            return
        }
        val typed = custom.text.toString().trim().toIntOrNull()
        val mins = if (typed != null && typed > 0) minOf(typed, 720) else picked
        prefs.start(mins, swLock.isChecked)
        custom.setText("")
        render()
    }

    private fun safeStart(i: Intent) {
        try {
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "Couldn't open that settings page.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAccessibility() {
        safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openAppInfo() {
        safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    private fun copyLearn() {
        val text = prefs.learnLog
        if (text.isEmpty()) {
            Toast.makeText(
                this, "Nothing noted yet. Switch Learn mode on and open Reels or Shorts first.", Toast.LENGTH_LONG
            ).show()
            return
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Study Focus notes", text))
        Toast.makeText(this, "Copied. Paste it into your chat with Claude.", Toast.LENGTH_LONG).show()
    }

    private fun pickTime(minutes: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(this, { _, h, m -> onPicked(h * 60 + m) }, minutes / 60, minutes % 60, false).show()
    }

    private fun pickApps() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN)
        launcher.addCategory(Intent.CATEGORY_LAUNCHER)

        val apps = pm.queryIntentActivities(launcher, 0)
            .map { Pair(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

        if (apps.isEmpty()) {
            Toast.makeText(this, "No other apps found.", Toast.LENGTH_SHORT).show()
            return
        }

        val saved = prefs.extras
        val names = Array(apps.size) { apps[it].second }
        val checked = BooleanArray(apps.size) { saved.contains(apps[it].first) }

        AlertDialog.Builder(this, android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("Quiet whole apps")
            .setMultiChoiceItems(names, checked) { _, index, isChecked -> checked[index] = isChecked }
            .setPositiveButton("Save") { _, _ ->
                val listed = apps.map { it.first }.toSet()
                val next = HashSet<String>()
                for (p in saved) if (!listed.contains(p)) next.add(p)
                for (i in apps.indices) if (checked[i]) next.add(apps[i].first)
                prefs.extras = next
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /* ---------- state -> screen ---------- */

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

    private fun render() {
        val guard = Perms.guardOn(this)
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
        if (swLearn.isChecked != prefs.learnMode) swLearn.isChecked = prefs.learnMode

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
