package app.studyfocus

import android.app.Activity
import android.app.TimePickerDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1000)
        }
    }

    private lateinit var accBox: LinearLayout
    private lateinit var big: TextView
    private lateinit var small: TextView
    private lateinit var startBox: LinearLayout
    private lateinit var stopBox: LinearLayout
    private lateinit var stopBtn: Button
    private lateinit var lockNote: TextView
    private lateinit var lockCheck: CheckBox
    private lateinit var custom: EditText
    private lateinit var swInsta: Switch
    private lateinit var swShorts: Switch
    private lateinit var swSched: Switch
    private lateinit var fromBtn: Button
    private lateinit var toBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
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

    /* ---------- small view helpers ---------- */

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun LinearLayout.put(v: View, top: Int = 10) {
        addView(
            v,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(top) }
        )
    }

    private fun label(t: String, sp: Float = 16f, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            text = t
            textSize = sp
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun weighted() = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

    /* ---------- UI ---------- */

    private fun buildUi(): View {
        val accent = 0xFF8C9EFF.toInt()
        val muted = 0xFF9FA8DA.toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        col.put(label("Study Focus", 26f, Color.WHITE, true), 0)

        // Shown until the accessibility service is switched on.
        accBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        accBox.put(label("Blocking is OFF until you switch on the Study Focus accessibility service.", 15f, 0xFFFFB74D.toInt()), 0)
        accBox.put(button("Open accessibility settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        accBox.put(
            label(
                "Switch is greyed out? On Android 13+ go to Settings > Apps > Study Focus > menu (3 dots) > " +
                    "Allow restricted settings, then try again.",
                13f, muted
            ), 6
        )
        col.put(accBox, 16)

        big = label("", 34f, Color.WHITE, true).apply { gravity = Gravity.CENTER }
        small = label("", 14f, muted).apply { gravity = Gravity.CENTER }
        col.put(big, 22)
        col.put(small, 2)

        // Start a session
        startBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        startBox.put(label("Start a session", 14f, accent, true), 0)
        val chips = row()
        for (m in listOf(25, 45, 60, 90)) {
            chips.addView(button("$m min") { start(m) }, weighted())
        }
        startBox.put(chips)
        val customRow = row()
        custom = EditText(this).apply {
            hint = "Custom minutes"
            inputType = InputType.TYPE_CLASS_NUMBER
            setHintTextColor(0xFF8F96C0.toInt())
            setTextColor(Color.WHITE)
        }
        customRow.addView(custom, weighted())
        customRow.addView(button("Start") {
            val v = custom.text.toString().toIntOrNull() ?: 0
            if (v > 0) start(minOf(v, 720))
        })
        startBox.put(customRow)
        startBox.put(button("Study until I stop") { start(0) })
        lockCheck = CheckBox(this).apply {
            text = "Lock: no stopping or editing until the timer ends"
            setTextColor(Color.WHITE)
        }
        startBox.put(lockCheck)
        col.put(startBox, 18)

        // Stop a session
        stopBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stopBtn = button("Stop session") {
            prefs.stop()
            render()
        }
        lockNote = label("", 14f, muted)
        stopBox.put(stopBtn, 0)
        stopBox.put(lockNote)
        col.put(stopBox, 18)

        // What to block
        col.put(label("What to block", 14f, accent, true), 26)
        swInsta = Switch(this).apply {
            text = "Instagram app"
            setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, c -> prefs.blockInstagram = c }
        }
        swShorts = Switch(this).apply {
            text = "YouTube Shorts (rest of YouTube stays usable)"
            setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, c -> prefs.blockShorts = c }
        }
        col.put(swInsta, 12)
        col.put(swShorts, 12)

        // Daily schedule
        col.put(label("Daily schedule (optional)", 14f, accent, true), 26)
        swSched = Switch(this).apply {
            text = "Study mode on automatically every day"
            setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, c -> prefs.scheduleEnabled = c }
        }
        col.put(swSched, 12)
        fromBtn = button("") { pickTime(prefs.scheduleStart) { prefs.scheduleStart = it; render() } }
        toBtn = button("") { pickTime(prefs.scheduleEnd) { prefs.scheduleEnd = it; render() } }
        val times = row()
        times.addView(fromBtn, weighted())
        times.addView(toBtn, weighted())
        col.put(times)

        col.put(
            label(
                "Only works while the accessibility service is on. Switching it off in Android settings " +
                    "turns blocking off, so the Lock option is a speed bump, not a wall.",
                13f, muted
            ), 24
        )

        return ScrollView(this).apply {
            setBackgroundColor(0xFF0B0E1A.toInt())
            isFillViewport = true
            addView(col)
        }
    }

    private fun pickTime(minutes: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(this, { _, h, m -> onPicked(h * 60 + m) }, minutes / 60, minutes % 60, true).show()
    }

    private fun start(minutes: Int) {
        prefs.start(minutes, lockCheck.isChecked)
        render()
    }

    /* ---------- state -> screen ---------- */

    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val me = ComponentName(this, BlockerService::class.java)
        return enabled.split(':').any {
            it.equals(me.flattenToString(), ignoreCase = true) ||
                it.equals(me.flattenToShortString(), ignoreCase = true)
        }
    }

    private fun render() {
        accBox.visibility = if (serviceEnabled()) View.GONE else View.VISIBLE

        val session = prefs.sessionActive()
        val sched = prefs.inSchedule()
        val locked = prefs.lockedNow()

        when {
            session && prefs.endsAt > 0L -> {
                big.text = fmtLeft(prefs.endsAt - System.currentTimeMillis())
                small.text = "left in this session"
            }
            session -> {
                big.text = "Studying"
                small.text = "until you stop"
            }
            sched -> {
                big.text = "Scheduled study time"
                small.text = "until ${fmtMin(prefs.scheduleEnd)}"
            }
            else -> {
                big.text = "Not studying"
                small.text = "Start a session below"
            }
        }

        startBox.visibility = if (session) View.GONE else View.VISIBLE
        stopBox.visibility = if (session) View.VISIBLE else View.GONE
        stopBtn.visibility = if (locked) View.GONE else View.VISIBLE
        lockNote.visibility = if (locked) View.VISIBLE else View.GONE
        if (locked) lockNote.text = "Locked until ${clock(prefs.endsAt)}. Settings can't be changed until then."

        if (swInsta.isChecked != prefs.blockInstagram) swInsta.isChecked = prefs.blockInstagram
        if (swShorts.isChecked != prefs.blockShorts) swShorts.isChecked = prefs.blockShorts
        if (swSched.isChecked != prefs.scheduleEnabled) swSched.isChecked = prefs.scheduleEnabled
        fromBtn.text = "From ${fmtMin(prefs.scheduleStart)}"
        toBtn.text = "To ${fmtMin(prefs.scheduleEnd)}"

        for (v in listOf<View>(swInsta, swShorts, swSched, fromBtn, toBtn)) v.isEnabled = !locked
    }
}
