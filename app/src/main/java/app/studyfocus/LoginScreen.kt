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
                    "It does not read what you type, your messages or your passwords. Nothing is collected or sent anywhere: " +
                    "all of it stays on this phone. You can switch it off any time in Android settings.",
                13f, Pal.SOFT
            ), lp(8)
        )
        val agree: Switch = newSwitch { }
        consent.addView(switchRow("I understand and agree", "Required to continue", agree), lp(16))
        col.addView(consent, lp(14))

        val go = pill("Begin", true) {
            val n = name.text.toString().trim()
            val a = pin1.text.toString()
            val b = pin2.text.toString()
            when {
                n.isEmpty() -> toast("Please tell us your name.")
                a.isNotEmpty() && (a.length < 4 || a.length > 6) -> toast("A PIN needs 4 to 6 digits.")
                a != b -> toast("The two PINs do not match.")
                !agree.isChecked -> toast("Please read the guard note and switch on \"I understand and agree\".")
                else -> {
                    prefs.profileName = n
                    if (a.isNotEmpty()) prefs.setPin(a) else prefs.clearPin()
                    prefs.consent = true
                    onDone()
                }
            }
        }
        go.textSize = 17f
        col.addView(go, lp(22))

        val note = label("Your name and PIN stay on this phone. There is no account to create.", 12f, Pal.SOFT, serif = true, italic = true)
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
