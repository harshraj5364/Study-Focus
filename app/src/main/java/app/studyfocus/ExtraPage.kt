package app.studyfocus

import android.view.View

/** An optional extra tab. Only the developer build has one (see src/dev). */
interface ExtraPage {
    val title: String
    val view: View
    fun refresh()
}
