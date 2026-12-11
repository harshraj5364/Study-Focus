package app.studyfocus

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch

/**
 * The first page. A new person sets a name (and, if they like, a PIN) and reads what the guard does.
 * Someone with a PIN sees a simple unlock page instead. Nothing here leaves the phone.
 */
class LoginScreen(
    private val act: Activity,
    private val prefs: Prefs,
    private val onDone: () -> Unit,
    private val onWipe: () -> Unit
) {

    val view: View = if (prefs.hasProfile()) unlockPage() else welcomePage()

    private fun frame(content: LinearLayout): View = with(act) {
        content.gravity = Gravity.CENTER_HORIZONTAL
        content.setPadding(dp(26), dp(48), dp(26), dp(36))
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.isClickable = true // swallow touches so nothing underneath reacts
        scroll.addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        scroll
    }

    private fun logo(content: LinearLayout, sizeDp: Int) {
        val img = ImageView(act)
        img.setImageResource(R.drawable.logo)
        content.addView(img, LinearLayout.LayoutParams(act.dp(sizeDp), act.dp(sizeDp)))
    }

    /* ---------- first time ---------- */

    private fun welcomePage(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        logo(col, 84)
        val title = label("Welcome", 34f, Pal.INK, serif = true, bold = true)
        title.gravity = Gravity.CENTER
        col.addView(title, lp(18))
        val sub = label("Let us set up your study space.", 16f, Pal.SOFT, serif = true, italic = true)
        sub.gravity = Gravity.CENTER
        col.addView(sub, lp(6))

        val name = field("Your name")
        col.addView(name, lp(26))

        col.addView(
            label("Optional: a PIN keeps others out of your settings (4 to 6 digits).", 13f, Pal.SOFT, serif = true, italic = true),
            lp(18)
        )
        val pin1 = field("PIN (leave empty for none)", secret = true)
        val pin2 = field("Type the PIN again", secret = true)
        col.addView(pin1, lp(8))
        col.addView(pin2, lp(8))

        col.addView(divider(), lp(24))

        val consent = card()
        consent.addView(caps("WHAT THE GUARD DOES"), lp())
        consent.addView(
            label(
                "Study Focus uses Android's Accessibility service, and only for this:\n\n" +
                    "• to see which app is open, so it can count your time and step you out of apps you choose;\n" +
                    "• to see the names and labels of a few buttons and tabs inside Instagram and YouTube, so it can tell Reels and Shorts from the rest.\n\n" +
                    "It does not read what you type, your messages or your passwords. What it sees (which app, how long) is " +
                    "never collected or sent anywhere: it stays on this phone. You can switch it off any time in Android settings.",
                13f, Pal.SOFT
            ), lp(8)
        )
        val agree: Switch = newSwitch { }
        consent.addView(switchRow("I understand and agree", "Required to continue", agree), lp(16))
        col.addView(consent, lp(14))

        // Optional online account: adults only, and only if this build has Firebase set up.
        val online = Cloud.available(this)
        val adult: Switch = newSwitch { }
        val store: Switch = newSwitch { }
        val offers: Switch = newSwitch { }
        if (online) {
            val acct = card()
            acct.addView(caps("OPTIONAL ONLINE ACCOUNT"), lp())
            acct.addView(
                label(
                    "Sign in with Google to keep your account and help the app improve. Only your name, email, " +
                        "plan and sign-in times are stored online. Your study time and app usage never leave this phone. " +
                        "Under 18, or just prefer privacy? Skip this and use the app on this phone only.",
                    13f, Pal.SOFT
                ), lp(8)
            )
            acct.addView(switchRow("I am 18 or older", "Accounts are for adults only", adult), lp(16))
            acct.addView(switchRow("Store my name and email online", "Needed to sign in", store), lp(14))
            acct.addView(switchRow("Send me offers (optional)", "Off unless you switch it on", offers), lp(14))
            col.addView(acct, lp(14))
        }

        // Checks shared by both ways in. Returns an error text, or null when all is fine.
        fun problem(n: String, a: String, b: String): String? = when {
            n.isEmpty() && !online -> "Please tell us your name."
            a.isNotEmpty() && (a.length < 4 || a.length > 6) -> "A PIN needs 4 to 6 digits."
            a != b -> "The two PINs do not match."
            !agree.isChecked -> "Please read the guard note and switch on \"I understand and agree\"."
            else -> null
        }

        val go = pill(if (online) "Continue on this phone only" else "Begin", !online) {
            val n = name.text.toString().trim()
            val a = pin1.text.toString()
            val b = pin2.text.toString()
            val err = if (n.isEmpty()) "Please tell us your name." else problem(n, a, b)
            if (err != null) {
                toast(err)
            } else {
                prefs.profileName = n
                if (a.isNotEmpty()) prefs.setPin(a) else prefs.clearPin()
                prefs.consent = true
                prefs.adult = false
                prefs.cloudConsent = false
                prefs.marketingOk = false
                onDone()
            }
        }
        go.textSize = 17f

        if (online) {
            val google = pill("Sign in with Google", true) {
                val typed = name.text.toString().trim()
                val a = pin1.text.toString()
                val b = pin2.text.toString()
                val err = problem(typed, a, b)
                when {
                    err != null -> toast(err)
                    !adult.isChecked -> toast("Accounts are for people aged 18 or older. You can continue on this phone only.")
                    !store.isChecked -> toast("Please agree to store your name and email online, or continue on this phone only.")
                    else -> {
                        prefs.adult = true
                        prefs.cloudConsent = true
                        prefs.marketingOk = offers.isChecked
                        Cloud.signInWithGoogle(act, prefs) { ok, why ->
                            if (ok) {
                                prefs.profileName = if (typed.isNotEmpty()) typed else Cloud.displayName(act).ifEmpty { "Friend" }
                                if (a.isNotEmpty()) prefs.setPin(a) else prefs.clearPin()
                                prefs.consent = true
                                onDone()
                            } else {
                                prefs.adult = false
                                prefs.cloudConsent = false
                                prefs.marketingOk = false
                                toastLong(why)
                            }
                        }
                    }
                }
            }
            google.textSize = 17f
            col.addView(google, lp(22))
            col.addView(go, lp(10))
        } else {
            col.addView(go, lp(22))
        }

        val note = label(
            if (online) "Without an account, everything stays on this phone." else "Your name and PIN stay on this phone. There is no account to create.",
            12f, Pal.SOFT, serif = true, italic = true
        )
        note.gravity = Gravity.CENTER
        col.addView(note, lp(14))

        frame(col)
    }

    /* ---------- returning, with a PIN ---------- */

    private fun unlockPage(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        logo(col, 84)
        val hello = label("Hello, " + prefs.profileName, 30f, Pal.INK, serif = true, bold = true)
        hello.gravity = Gravity.CENTER
        col.addView(hello, lp(18))
        val sub = label("Enter your PIN to continue.", 16f, Pal.SOFT, serif = true, italic = true)
        sub.gravity = Gravity.CENTER
        col.addView(sub, lp(6))

        val pin: EditText = field("PIN", secret = true)
        pin.gravity = Gravity.CENTER
        pin.imeOptions = EditorInfo.IME_ACTION_DONE
        col.addView(pin, lp(26))

        val tryPin = {
            val now = System.currentTimeMillis()
            if (now < lockedUntil) {
                toast("Too many tries. Wait " + ((lockedUntil - now) / 1000 + 1) + " seconds.")
            } else if (prefs.checkPin(pin.text.toString())) {
                fails = 0
                onDone()
            } else {
                fails += 1
                pin.setText("")
                if (fails >= 5) {
                    fails = 0
                    lockedUntil = now + 30_000L
                    toast("Too many tries. Wait 30 seconds.")
                } else {
                    toast("That PIN is not right.")
                }
            }
        }
        pin.setOnEditorActionListener { _, _, _ ->
            tryPin()
            true
        }

        col.addView(pill("Unlock", true) { tryPin() }, lp(14))

        val forgot = label("Forgot your PIN? Start over", 14f, Pal.SOFT, serif = true, italic = true)
        forgot.gravity = Gravity.CENTER
        forgot.setPadding(0, dp(14), 0, dp(14))
        forgot.setOnClickListener {
            confirm(
                "Start over?",
                "The PIN cannot be recovered. Starting over erases your profile, settings, limits and usage history from this phone.",
                "Erase and start over"
            ) { onWipe() }
        }
        col.addView(forgot, lp(18))

        frame(col)
    }

    companion object {
        private var fails = 0
        private var lockedUntil = 0L
    }
}
