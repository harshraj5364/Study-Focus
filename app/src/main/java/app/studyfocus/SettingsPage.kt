package app.studyfocus

import android.app.AlertDialog
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** The third tab: profile and PIN, the guard, your data, tuning help and credits. */
class SettingsPage(private val act: MainActivity, private val prefs: Prefs) {

    private val store = UsageStore(act)

    private lateinit var nameText: TextView
    private lateinit var pinText: TextView
    private lateinit var pinBtn: TextView
    private lateinit var removePinBtn: TextView
    private lateinit var lockBtn: TextView
    private lateinit var guardLine: TextView
    private lateinit var swSplash: Switch
    private lateinit var swLearn: Switch

    val view: View = build()

    private fun build(): View = with(act) {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(26), dp(22), dp(28))

        col.addView(caps("SETTINGS"), lp())
        col.addView(label("Make it yours.", 32f, Pal.INK, serif = true, bold = true), lp(6))
        col.addView(divider(), lp(18))

        // profile
        val profile = card()
        profile.addView(caps("YOUR PROFILE"), lp())
        nameText = label("", 22f, Pal.INK, serif = true, bold = true)
        profile.addView(nameText, lp(10))
        pinText = label("", 13f, Pal.SOFT)
        profile.addView(pinText, lp(2))
        profile.addView(pill("Change name", false) {
            askText("Your name", "Name", prefs.profileName) {
                prefs.profileName = it
                refresh()
            }
        }, lp(14))
        pinBtn = pill("", false) { onPinButton() }
        profile.addView(pinBtn, lp(8))
        removePinBtn = pill("Remove PIN", false, Pal.OXBLOOD) { onRemovePin() }
        profile.addView(removePinBtn, lp(8))
        lockBtn = pill("Lock now", false) { lockNow() }
        profile.addView(lockBtn, lp(8))
        col.addView(profile, lp())

        // guard
        val guard = card()
        guard.addView(caps("THE GUARD"), lp())
        guardLine = label("", 16f, Pal.INK, serif = true, bold = true)
        guard.addView(guardLine, lp(10))
        guard.addView(
            label(
                "The guard is Android's Accessibility switch for Study Focus. It reads only which app is open " +
                    "and the names of a few screen elements, to spot Reels and Shorts. It never reads messages, " +
                    "passwords or what you type.",
                13f, Pal.SOFT
            ), lp(6)
        )
        guard.addView(pill("Open Accessibility settings", false) { openAccessibility() }, lp(14))
        guard.addView(pill("Open app info", false) { openAppInfo() }, lp(8))
        guard.addView(
            label("If the guard falls asleep by itself on your phone, set battery use for Study Focus to unrestricted.", 12f, Pal.SOFT, serif = true, italic = true),
            lp(14)
        )
        guard.addView(pill("Battery settings", false) { openBattery() }, lp(8))
        col.addView(guard, lp(14))

        // opening page
        val look = card()
        look.addView(caps("APPEARANCE"), lp())
        swSplash = newSwitch { prefs.splashOn = it }
        look.addView(switchRow("Opening page", "Show the logo page when the app opens", swSplash), lp(14))
        col.addView(look, lp(14))

        // data
        val data = card()
        data.addView(caps("YOUR DATA"), lp())
        data.addView(
            label(
                "Everything lives on this phone only: your name, a scrambled fingerprint of your PIN (never the PIN itself), " +
                    "your settings and limits, and minutes spent per app for the last 35 days. " +
                    "There is no account, no server and no tracking. Uninstalling the app erases it all.",
                13f, Pal.SOFT
            ), lp(8)
        )
        data.addView(pill("Copy my data", false) { copyData() }, lp(14))
        data.addView(pill("Delete all my data", false, Pal.OXBLOOD) {
            confirm(
                "Delete everything?",
                "This erases your profile, PIN, limits, settings and usage history from this phone, then starts the app afresh.",
                "Delete"
            ) { wipeAll() }
        }, lp(8))
        col.addView(data, lp(14))

        // tuning
        val learn = card()
        learn.addView(caps("TUNE THE DETECTION"), lp())
        learn.addView(
            label(
                "If Reels or Shorts are not caught, switch Learn mode on, open the Reels or Shorts screen " +
                    "for a few seconds, then copy what Study Focus saw and send it to the person who made the app.",
                13f, Pal.SOFT
            ), lp(8)
        )
        swLearn = newSwitch { prefs.learnMode = it }
        learn.addView(switchRow("Learn mode", "Notes screen element names in Instagram and YouTube only", swLearn), lp(14))
        learn.addView(pill("Copy what it saw", false) { copyLearn() }, lp(14))
        learn.addView(pill("Clear notes", false, Pal.SOFT) {
            prefs.learnLog = ""
            toast("Cleared.")
        }, lp(8))
        col.addView(learn, lp(14))

        // about
        val about = card()
        about.addView(caps("ABOUT"), lp())
        about.addView(label("Study Focus", 20f, Pal.INK, serif = true, bold = true), lp(10))
        about.addView(label("Version " + versionName(), 13f, Pal.SOFT), lp(2))
        about.addView(label("made by Harsh Agrawal", 14f, Pal.SOFT, serif = true, italic = true), lp(8))
        col.addView(about, lp(14))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Pal.PAPER)
        scroll.isFillViewport = true
        scroll.addView(col)
        scroll
    }

    private fun versionName(): String {
        return try {
            act.packageManager.getPackageInfo(act.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    fun refresh() {
        nameText.text = prefs.profileName.ifEmpty { "Friend" }
        val pin = prefs.hasPin()
        pinText.text = if (pin) "Protected by a PIN" else "No PIN. Anyone holding your phone can open the app"
        pinBtn.text = if (pin) "Change PIN" else "Set a PIN"
        removePinBtn.visibility = if (pin) View.VISIBLE else View.GONE
        lockBtn.visibility = if (pin) View.VISIBLE else View.GONE

        val on = Perms.guardOn(act)
        guardLine.text = if (on) "●  Awake and watching" else "○  Asleep. Tap Open Accessibility settings"
        guardLine.setTextColor(if (on) Pal.SAGE else Pal.OXBLOOD)

        if (swSplash.isChecked != prefs.splashOn) swSplash.isChecked = prefs.splashOn
        if (swLearn.isChecked != prefs.learnMode) swLearn.isChecked = prefs.learnMode
    }

    /* ---------- PIN ---------- */

    private fun onPinButton() {
        if (prefs.hasPin()) {
            pinDialog("Change PIN", askCurrent = true, askNew = true) { newPin ->
                prefs.setPin(newPin)
                act.toast("PIN changed.")
                refresh()
            }
        } else {
            pinDialog("Set a PIN", askCurrent = false, askNew = true) { newPin ->
                prefs.setPin(newPin)
                act.toast("PIN set.")
                refresh()
            }
        }
    }

    private fun onRemovePin() {
        pinDialog("Remove PIN", askCurrent = true, askNew = false) {
            prefs.clearPin()
            act.toast("PIN removed.")
            refresh()
        }
    }

    /** Shows PIN boxes; stays open until what was typed is valid. */
    private fun pinDialog(title: String, askCurrent: Boolean, askNew: Boolean, onDone: (String) -> Unit) {
        val box = LinearLayout(act)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(act.dp(24), act.dp(8), act.dp(24), 0)
        val cur = act.field("Current PIN", secret = true)
        val n1 = act.field("New PIN, 4 to 6 digits", secret = true)
        val n2 = act.field("Type the new PIN again", secret = true)
        if (askCurrent) box.addView(cur, act.lp())
        if (askNew) {
            box.addView(n1, act.lp(10))
            box.addView(n2, act.lp(10))
        }
        val dialog = AlertDialog.Builder(act, android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(title)
            .setView(box)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val a = n1.text.toString()
            val b = n2.text.toString()
            when {
                askCurrent && !prefs.checkPin(cur.text.toString()) -> act.toast("That is not your current PIN.")
                askNew && (a.length < 4 || a.length > 6) -> act.toast("Use 4 to 6 digits.")
                askNew && a != b -> act.toast("The two PINs do not match.")
                else -> {
                    dialog.dismiss()
                    onDone(a)
                }
            }
        }
    }

    private fun lockNow() {
        act.lockNow()
    }

    private fun wipeAll() {
        act.wipeAll()
    }

    /* ---------- data and tuning ---------- */

    private fun copyData() {
        val sb = StringBuilder()
        sb.append("Study Focus data on this phone\n")
        sb.append("Name: ").append(prefs.profileName).append('\n')
        sb.append("PIN set: ").append(if (prefs.hasPin()) "yes" else "no").append('\n')
        val limits = prefs.limits()
        sb.append("Daily limits:").append(if (limits.isEmpty()) " none\n" else "\n")
        for ((k, v) in limits) sb.append("  ").append(appLabel(act.packageManager, k)).append(": ").append(v).append(" min\n")
        sb.append("Minutes per day (YYYYMMDD, app, minutes):\n")
        sb.append(store.exportText())
        act.copyToClipboard("Study Focus data", sb.toString())
        act.toastLong("Copied. Paste it anywhere to keep or share it.")
    }

    private fun copyLearn() {
        val text = prefs.learnLog
        if (text.isEmpty()) {
            act.toastLong("Nothing noted yet. Switch Learn mode on and open Reels or Shorts first.")
            return
        }
        act.copyToClipboard("Study Focus notes", text)
        act.toastLong("Copied. Paste it into your chat with Claude.")
    }
}
