package app.studyfocus

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast

private val DIALOG_THEME = android.R.style.Theme_Material_Light_Dialog_Alert

/** The name an app shows in the launcher, with friendly names for the special keys. */
fun appLabel(pm: PackageManager, key: String): String {
    when (key) {
        "reels" -> return "Instagram Reels"
        "shorts" -> return "YouTube Shorts"
    }
    try {
        return pm.getApplicationLabel(pm.getApplicationInfo(key, 0)).toString()
    } catch (e: Exception) {
        // not visible or not installed any more
    }
    return when (key) {
        Prefs.INSTAGRAM, Prefs.INSTAGRAM_LITE -> "Instagram"
        Prefs.YOUTUBE -> "YouTube"
        else -> key.substringAfterLast('.')
    }
}

fun Activity.toast(msg: String) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}

fun Activity.toastLong(msg: String) {
    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}

fun Activity.safeStart(i: Intent) {
    try {
        startActivity(i)
    } catch (e: Exception) {
        toast("Couldn't open that settings page.")
    }
}

fun Activity.openAccessibility() {
    safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

fun Activity.openAppInfo() {
    safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
}

fun Activity.openBattery() {
    safeStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}

fun Activity.copyToClipboard(label: String, text: String) {
    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** Apps with a launcher icon (other than this one), as package name and label, sorted by label. */
fun Activity.launcherApps(): List<Pair<String, String>> {
    val pm = packageManager
    val launcher = Intent(Intent.ACTION_MAIN)
    launcher.addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(launcher, 0)
        .map { Pair(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.first != packageName }
        .distinctBy { it.first }
        .sortedBy { it.second.lowercase() }
}

fun Activity.confirm(title: String, message: String, okLabel: String, onOk: () -> Unit) {
    AlertDialog.Builder(this, DIALOG_THEME)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton(okLabel) { _, _ -> onOk() }
        .setNegativeButton("Cancel", null)
        .show()
}

fun Activity.askText(title: String, hint: String, initial: String, onOk: (String) -> Unit) {
    val et = EditText(this)
    et.hint = hint
    et.setSingleLine(true)
    et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
    et.setText(initial)
    val holder = FrameLayout(this)
    holder.setPadding(dp(24), dp(8), dp(24), 0)
    holder.addView(et)
    AlertDialog.Builder(this, DIALOG_THEME)
        .setTitle(title)
        .setView(holder)
        .setPositiveButton("Save") { _, _ ->
            val v = et.text.toString().trim()
            if (v.isNotEmpty()) onOk(v)
        }
        .setNegativeButton("Cancel", null)
        .show()
}

fun Activity.askNumber(title: String, hint: String, initial: Int, onOk: (Int) -> Unit, onRemove: (() -> Unit)?) {
    val et = EditText(this)
    et.hint = hint
    et.inputType = InputType.TYPE_CLASS_NUMBER
    if (initial > 0) et.setText(initial.toString())
    val holder = FrameLayout(this)
    holder.setPadding(dp(24), dp(8), dp(24), 0)
    holder.addView(et)
    val b = AlertDialog.Builder(this, DIALOG_THEME)
        .setTitle(title)
        .setView(holder)
        .setPositiveButton("Save") { _, _ ->
            val v = et.text.toString().trim().toIntOrNull()
            if (v != null && v > 0) onOk(minOf(v, 1440))
        }
        .setNegativeButton("Cancel", null)
    if (onRemove != null) {
        b.setNeutralButton("Remove") { _, _ -> onRemove() }
    }
    b.show()
}

fun Activity.pickTime(minutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(this, { _, h, m -> onPicked(h * 60 + m) }, minutes / 60, minutes % 60, false).show()
}

/** Multi-choice list of apps to keep quiet during study. */
fun Activity.pickWholeApps(prefs: Prefs, onSaved: () -> Unit) {
    val apps = launcherApps()
    if (apps.isEmpty()) {
        toast("No other apps found.")
        return
    }
    val saved = prefs.extras
    val names = Array(apps.size) { apps[it].second }
    val checked = BooleanArray(apps.size) { saved.contains(apps[it].first) }

    AlertDialog.Builder(this, DIALOG_THEME)
        .setTitle("Quiet whole apps")
        .setMultiChoiceItems(names, checked) { _, index, isChecked -> checked[index] = isChecked }
        .setPositiveButton("Save") { _, _ ->
            val listed = apps.map { it.first }.toSet()
            val next = HashSet<String>()
            for (p in saved) if (!listed.contains(p)) next.add(p)
            for (i in apps.indices) if (checked[i]) next.add(apps[i].first)
            prefs.extras = next
            onSaved()
        }
        .setNegativeButton("Cancel", null)
        .show()
}

/** A simple pick-one list. */
fun Activity.chooseOne(title: String, names: List<String>, onPick: (Int) -> Unit) {
    AlertDialog.Builder(this, DIALOG_THEME)
        .setTitle(title)
        .setItems(names.toTypedArray()) { _, which -> onPick(which) }
        .setNegativeButton("Cancel", null)
        .show()
}
