package app.studyfocus

/** The developer build adds a Dev tab. */
fun extraPage(act: MainActivity, prefs: Prefs): ExtraPage? = DevPage(act, prefs)
