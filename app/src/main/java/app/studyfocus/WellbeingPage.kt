package app.studyfocus

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The second tab: where the time went today, the last week, and daily limits. */
class WellbeingPage(private val act: Activity, private val prefs: Prefs) {

    private val store = UsageStore(act)
    private lateinit var dyn: LinearLayout

    val view: View = build()

    private fun build(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(26), dp(22), dp(28))

        col.addView(caps("DIGITAL WELLBEING"), lp())
        col.addView(label("Your time, plainly.", 32f, Pal.INK, serif = true, bold = true), lp(6))
        col.addView(
            label("Counted on this phone, only while the guard is awake.", 16f, Pal.SOFT, serif = true, italic = true),
            lp(4)
        )
        col.addView(divider(), lp(18))

        dyn = LinearLayout(this)
        dyn.orientation = LinearLayout.VERTICAL
        col.addView(dyn, lp(16))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.addView(col)
        scroll
    }

    private fun statBox(title: String, value: String): LinearLayout {
        val b = LinearLayout(act)
        b.orientation = LinearLayout.VERTICAL
        b.background = act.box(Pal.PAPER, 14, Pal.BORDER, 1)
        b.setPadding(act.dp(14), act.dp(12), act.dp(14), act.dp(12))
        b.addView(act.label(value, 24f, Pal.INK, serif = true, bold = true), act.lp())
        b.addView(act.label(title, 12f, Pal.SOFT), act.lp(2))
        return b
    }

    fun refresh() {
        with(act) {
            dyn.removeAllViews()
            val today = store.day()
            val pm = packageManager

            if (!Perms.guardOn(act)) {
                val warn = card()
                warn.addView(caps("THE GUARD IS ASLEEP"), lp())
                warn.addView(
                    label(
                        "Time is counted and limits are kept only while Study Focus is switched on in Accessibility.",
                        13f, Pal.SOFT
                    ), lp(6)
                )
                warn.addView(pill("Switch it on", false) { openAccessibility() }, lp(12))
                dyn.addView(warn, lp())
            }

            // today
            val totals = store.totals(today)
            val reels = totals["reels"] ?: 0L
            val shorts = totals["shorts"] ?: 0L
            val todayCard = card()
            todayCard.addView(caps("TODAY"), lp())
            todayCard.addView(label(fmtDur(store.appTotal(today)), 40f, Pal.INK, serif = true), lp(8))
            todayCard.addView(label("in apps you opened", 13f, Pal.SOFT, serif = true, italic = true), lp(2))
            val stats = LinearLayout(this)
            stats.orientation = LinearLayout.HORIZONTAL
            val pl = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            pl.rightMargin = dp(6)
            val pr = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            pr.leftMargin = dp(6)
            stats.addView(statBox("on Instagram Reels", fmtDur(reels)), pl)
            stats.addView(statBox("on YouTube Shorts", fmtDur(shorts)), pr)
            todayCard.addView(stats, lp(16))
            dyn.addView(todayCard, lp(if (dyn.childCount > 0) 14 else 0))

            // most used today
            val apps = ArrayList<Pair<String, Long>>()
            for ((k, v) in totals) if (k.contains('.') && v >= 1000L) apps.add(Pair(k, v))
            apps.sortByDescending { it.second }
            val top = apps.take(6)
            val most = card()
            most.addView(caps("MOST USED TODAY"), lp())
            if (top.isEmpty()) {
                most.addView(
                    label("Nothing yet. Open an app and come back.", 14f, Pal.SOFT, serif = true, italic = true),
                    lp(10)
                )
            } else {
                val biggest = maxOf(1L, top[0].second)
                for (a in top) {
                    val row = LinearLayout(this)
                    row.orientation = LinearLayout.VERTICAL
                    val head = LinearLayout(this)
                    head.orientation = LinearLayout.HORIZONTAL
                    head.addView(
                        label(appLabel(pm, a.first), 16f, Pal.INK, serif = true),
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    )
                    head.addView(label(fmtDur(a.second), 14f, Pal.SOFT), wrapLp())
                    row.addView(head, lp())
                    val m = MeterView(this)
                    m.fraction = a.second.toFloat() / biggest.toFloat()
                    row.addView(m, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).also { it.topMargin = dp(6) })
                    most.addView(row, lp(14))
                }
            }
            dyn.addView(most, lp(14))

            // last 7 days
            val vals = LongArray(7)
            val names = Array(7) { "" }
            val fmt = SimpleDateFormat("EEE", Locale.getDefault())
            for (i in 0 until 7) {
                val off = 6 - i
                vals[i] = store.appTotal(store.day(off))
                val c = Calendar.getInstance()
                c.add(Calendar.DAY_OF_YEAR, -off)
                names[i] = fmt.format(c.time)
            }
            val week = card()
            week.addView(caps("LAST 7 DAYS"), lp())
            val bars = BarsView(this)
            bars.set(vals, names)
            week.addView(bars, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)).also { it.topMargin = dp(12) })
            dyn.addView(week, lp(14))

            // limits
            val lim = card()
            lim.addView(caps("DAILY LIMITS"), lp())
            lim.addView(
                label(
                    "When a limit is reached, Study Focus steps you out of that app or screen until tomorrow. " +
                        "Limits apply every day, not only while studying.",
                    13f, Pal.SOFT
                ), lp(8)
            )
            val limits = prefs.limits()
            val keys = limits.keys.sortedWith(compareBy<String>({ it != "reels" && it != "shorts" }, { appLabel(pm, it).lowercase() }))
            for (k in keys) {
                val minutes = limits[k] ?: continue
                val used = store.get(today, k)
                val cap = minutes * 60_000L
                val row = LinearLayout(this)
                row.orientation = LinearLayout.VERTICAL
                row.isClickable = true
                val head = LinearLayout(this)
                head.orientation = LinearLayout.HORIZONTAL
                head.addView(
                    label(appLabel(pm, k), 16f, Pal.INK, serif = true, bold = true),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                val over = used >= cap
                head.addView(
                    label(
                        if (over) "limit reached" else fmtDur(used) + " of " + fmtDur(cap),
                        13f, if (over) Pal.OXBLOOD else Pal.SOFT
                    ),
                    wrapLp()
                )
                row.addView(head, lp())
                val m = MeterView(this)
                m.fraction = used.toFloat() / cap.toFloat()
                m.hot = over
                row.addView(m, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).also { it.topMargin = dp(6) })
                row.setOnClickListener { editLimit(k, minutes) }
                lim.addView(row, lp(16))
            }
            if (keys.isEmpty()) {
                lim.addView(
                    label("No limits yet. Reels and Shorts are the usual place to begin.", 14f, Pal.SOFT, serif = true, italic = true),
                    lp(12)
                )
            } else {
                lim.addView(label("Tap a limit to change it.", 12f, Pal.SOFT, serif = true, italic = true), lp(14))
            }
            lim.addView(pill("Add a limit", true) { addLimit() }, lp(16))
            dyn.addView(lim, lp(14))
        }
    }

    private fun editLimit(key: String, minutes: Int) {
        act.askNumber(
            "Daily limit: " + appLabel(act.packageManager, key), "minutes per day", minutes,
            { prefs.setLimit(key, it); refresh() },
            { prefs.setLimit(key, 0); refresh() }
        )
    }

    private fun addLimit() {
        val choices = ArrayList<Pair<String, String>>()
        choices.add(Pair("reels", "Instagram Reels"))
        choices.add(Pair("shorts", "YouTube Shorts"))
        choices.addAll(act.launcherApps())
        act.chooseOne("Limit what?", choices.map { it.second }) { i ->
            val key = choices[i].first
            val current = prefs.limits()[key] ?: 30
            act.askNumber(
                "Daily limit: " + choices[i].second, "minutes per day", current,
                { prefs.setLimit(key, it); refresh() },
                null
            )
        }
    }
}
