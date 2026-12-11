package app.studyfocus

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

/**
 * The developer tab: is the online side working, how many people have joined, and a shortcut to the
 * admin web page where users are managed. Admin rights are checked by the server, not by this app.
 */
class DevPage(private val act: Activity, private val prefs: Prefs) : ExtraPage {

    override val title: String = "Dev"

    private val sp = act.getSharedPreferences("dev_tools", Context.MODE_PRIVATE)
    private var lastFetch = 0L
    private var isAdmin: Boolean? = null
    private var total = -1L
    private var free = -1L
    private var pro = -1L
    private var offers = -1L
    private var note = ""

    private lateinit var status: TextView
    private lateinit var counts: TextView
    private lateinit var addressText: TextView

    override val view: View = build()

    private fun build(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(26), dp(22), dp(28))

        col.addView(caps("DEVELOPER BUILD"), lp())
        col.addView(label("Behind the curtain.", 32f, Pal.INK, serif = true, bold = true), lp(6))
        col.addView(
            label("Only in the developer app. Friends' app has no such tab.", 15f, Pal.SOFT, serif = true, italic = true),
            lp(4)
        )
        col.addView(divider(), lp(18))

        val st = card()
        st.addView(caps("ONLINE STATUS"), lp())
        status = label("", 14f, Pal.INK)
        st.addView(status, lp(10))
        st.addView(pill("Check again", false) { fetch(true) }, lp(14))
        col.addView(st, lp(16))

        val ct = card()
        ct.addView(caps("PEOPLE"), lp())
        counts = label("", 15f, Pal.INK, serif = true)
        ct.addView(counts, lp(10))
        ct.addView(
            label("Shown only when this account is listed as an admin in your database.", 12f, Pal.SOFT, serif = true, italic = true),
            lp(8)
        )
        col.addView(ct, lp(14))

        val ad = card()
        ad.addView(caps("ADMIN DASHBOARD"), lp())
        ad.addView(
            label("Users, plans and exports are managed on your admin web page. Save its address once.", 13f, Pal.SOFT),
            lp(8)
        )
        addressText = label("", 13f, Pal.INK)
        ad.addView(addressText, lp(8))
        ad.addView(pill("Set address", false) {
            askText("Admin page address", "https://yourname.github.io/yourrepo/admin/", sp.getString("adminUrl", "") ?: "") {
                sp.edit().putString("adminUrl", it).apply()
                refresh()
            }
        }, lp(12))
        ad.addView(pill("Open dashboard", true) {
            val url = sp.getString("adminUrl", "") ?: ""
            if (url.startsWith("http")) safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url))) else toast("Set the address first.")
        }, lp(8))
        col.addView(ad, lp(14))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.addView(col)
        scroll
    }

    override fun refresh() {
        val online = Cloud.available(act)
        val signed = online && Cloud.signedIn(act)
        status.text = when {
            !online -> "Firebase is not set up in this build.\nAdd google-services.json (see FIREBASE_SETUP.md)."
            !signed -> "Firebase is set up.\nNot signed in. Use Settings, Sign in with Google."
            isAdmin == null -> "Signed in as " + Cloud.email(act) + "\nChecking admin rights..."
            isAdmin == true -> "Signed in as " + Cloud.email(act) + "\nAdmin: yes"
            else -> "Signed in as " + Cloud.email(act) + "\nAdmin: no. Add your user id to the admins list.\n" + note
        }
        counts.text = if (isAdmin == true && total >= 0L) {
            "Total  $total\nFree  $free\nPro  $pro\nAgreed to offers  $offers"
        } else {
            "Not available yet."
        }
        val url = sp.getString("adminUrl", "") ?: ""
        addressText.text = if (url.isEmpty()) "No address saved." else url

        if (signed && SystemClock.uptimeMillis() - lastFetch > 30_000L) fetch(false)
    }

    private fun fetch(force: Boolean) {
        if (!Cloud.available(act) || !Cloud.signedIn(act)) return
        val now = SystemClock.uptimeMillis()
        if (!force && now - lastFetch < 30_000L) return
        lastFetch = now
        val db = FirebaseFirestore.getInstance()
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return
        db.collection("admins").document(uid).get().addOnCompleteListener { t ->
            val ok = t.isSuccessful && t.result?.exists() == true
            isAdmin = ok
            note = "Your user id: $uid"
            if (ok) {
                val users = db.collection("users")
                count(users) { total = it }
                count(users.whereEqualTo("plan", "free")) { free = it }
                count(users.whereEqualTo("plan", "pro")) { pro = it }
                count(users.whereEqualTo("marketingOk", true)) { offers = it }
            }
            refresh()
        }
    }

    private fun count(q: Query, set: (Long) -> Unit) {
        q.count().get(AggregateSource.SERVER).addOnSuccessListener { set(it.count) }
    }
}
