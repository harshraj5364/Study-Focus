package app.studyfocus

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The host: three tabs (Focus, Wellbeing, Settings), a splash page, and a login page.
 * It opens with no permission prompts; the one Accessibility switch is only needed for blocking.
 */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var store: UsageStore
    private lateinit var focus: FocusPage
    private lateinit var wellbeing: WellbeingPage
    private lateinit var settings: SettingsPage
    private var extra: ExtraPage? = null
    private lateinit var root: FrameLayout

    private val tabViews = ArrayList<View>()
    private val tabLabels = ArrayList<TextView>()
    private val tabBars = ArrayList<View>()
    private var tab = 0

    private var splash: View? = null
    private var login: View? = null
    private var leftAt = 0L
    private var beats = 0

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            beats += 1
            tick()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        store = UsageStore(this)
        store.prune(35)
        Cloud.touch(this, prefs)
        tab = savedInstanceState?.getInt("tab", 0) ?: 0
        styleBars()
        setContentView(buildUi())

        if (needsLogin()) showLogin()
        if (savedInstanceState == null && prefs.splashOn) showSplash()
        selectTab(tab)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    override fun onStart() {
        super.onStart()
        // Coming back after a while with a PIN set: ask for it again.
        if (leftAt > 0L && prefs.hasPin() && unlocked && System.currentTimeMillis() - leftAt > 5 * 60_000L) {
            lockNow()
        }
        leftAt = 0L
    }

    override fun onStop() {
        super.onStop()
        leftAt = System.currentTimeMillis()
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
        window.navigationBarColor = Pal.CARD
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    private fun needsLogin(): Boolean = !prefs.hasProfile() || (prefs.hasPin() && !unlocked)

    /* ---------- layout ---------- */

    private fun buildUi(): View {
        focus = FocusPage(this, prefs)
        wellbeing = WellbeingPage(this, prefs)
        settings = SettingsPage(this, prefs)
        extra = extraPage(this, prefs)

        val content = FrameLayout(this)
        content.setBackgroundColor(Pal.PAPER)
        val pages = ArrayList<View>()
        pages.add(focus.view)
        pages.add(wellbeing.view)
        pages.add(settings.view)
        extra?.let { pages.add(it.view) }
        for (v in pages) {
            tabViews.add(v)
            content.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.setBackgroundColor(Pal.CARD)
        val names = ArrayList<String>()
        names.add("Focus")
        names.add("Wellbeing")
        names.add("Settings")
        extra?.let { names.add(it.title) }
        for (i in names.indices) {
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.gravity = Gravity.CENTER_HORIZONTAL
            item.isClickable = true
            item.setOnClickListener { selectTab(i) }

            val bar = View(this)
            bar.setBackgroundColor(Pal.BRASS)
            item.addView(bar, LinearLayout.LayoutParams(dp(28), dp(3)))

            val t = label(names[i], 15f, Pal.SOFT, serif = true, bold = true)
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(12), 0, dp(14))
            item.addView(t, lp())

            tabBars.add(bar)
            tabLabels.add(t)
            nav.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

        val hair = View(this)
        hair.setBackgroundColor(Pal.BORDER)

        val main = LinearLayout(this)
        main.orientation = LinearLayout.VERTICAL
        main.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        main.addView(hair, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        main.addView(nav, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root = FrameLayout(this)
        root.setBackgroundColor(Pal.PAPER)
        root.addView(main, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        return root
    }

    private fun selectTab(i: Int) {
        tab = i
        for (k in tabViews.indices) {
            tabViews[k].visibility = if (k == i) View.VISIBLE else View.GONE
            tabLabels[k].setTextColor(if (k == i) Pal.INK else Pal.SOFT)
            tabBars[k].visibility = if (k == i) View.VISIBLE else View.INVISIBLE
        }
        refreshCurrent()
    }

    private fun refreshCurrent() {
        when (tab) {
            0 -> focus.refresh()
            1 -> wellbeing.refresh()
            2 -> settings.refresh()
            else -> extra?.refresh()
        }
    }

    private fun tick() {
        when (tab) {
            0 -> focus.refresh()
            1 -> if (beats % 5 == 0) wellbeing.refresh()
            2 -> settings.refresh()
            else -> extra?.refresh()
        }
    }

    /* ---------- login ---------- */

    private fun showLogin() {
        hideLogin()
        val v = LoginScreen(this, prefs, {
            unlocked = true
            hideKeyboard()
            hideLogin()
            refreshCurrent()
        }, {
            wipeAll()
        }).view
        login = v
        root.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        splash?.bringToFront()
    }

    private fun hideLogin() {
        val v = login ?: return
        login = null
        root.removeView(v)
    }

    private fun hideKeyboard() {
        val v = currentFocus ?: return
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(v.windowToken, 0)
    }

    /** Called from Settings: ask for the PIN again right now. */
    fun lockNow() {
        unlocked = false
        showLogin()
    }

    /** Called from Settings (and "Forgot PIN"): erase everything on this phone and start afresh. */
    fun wipeAll() {
        Cloud.signOut(this)
        prefs.wipe()
        store.clearAll()
        unlocked = false
        selectTab(0)
        showLogin()
    }

    /* ---------- splash ---------- */

    /** Opening page: the logo, the name, and a small credit. */
    private fun showSplash() {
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

        splash = s
        root.addView(s, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        handler.postDelayed({ hideSplash() }, 1900L)
    }

    private fun hideSplash() {
        val s = splash ?: return
        splash = null
        s.animate().alpha(0f).setDuration(450L).withEndAction {
            (s.parent as? ViewGroup)?.removeView(s)
        }.start()
    }

    companion object {
        /** True once the PIN (or first-time setup) was passed in this run of the app. */
        var unlocked = false
    }
}
