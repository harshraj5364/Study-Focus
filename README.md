# Study Focus (Android app)

Blocks the **Instagram app** and **YouTube Shorts** while study mode is on.
The rest of YouTube keeps working.

How it works: an Android accessibility service watches only the Instagram and YouTube apps.
When study mode is on, Instagram in front -> Home button; Shorts player on screen -> Back button.

## Build the APK (pick one)

**A. Android Studio (laptop/PC)**
1. Install Android Studio, choose *Open*, select this folder, wait for Gradle sync.
2. *Build > Build Bundle(s) / APK(s) > Build APK(s)*.
3. The file is `app/build/outputs/apk/debug/app-debug.apk`. Send it to your phone.

**B. GitHub Actions (no Android Studio)**
1. Create a GitHub repo, upload everything in this folder (keep the `.github` folder).
2. Open the *Actions* tab, run *Build APK*, download the `study-focus-apk` artifact, unzip it.

## Install and switch on

### If Play Protect says "App blocked to protect your device"
Google Play Protect blocks apps that declare the accessibility permission when they are opened from a
browser, messaging app or file manager (the Downloads screen counts). Study Focus needs accessibility to
see which app is open, so it trips this. Try these in order:

1. **Install over USB with adb (best bet).** Installing from a computer is not an "internet sideloading
   source".
   - Phone: Settings > About phone > tap *Build number* 7 times, then Settings > System > Developer
     options > turn on *USB debugging*.
   - Computer with Android platform-tools: connect the phone, allow the prompt, then run
     `adb install app-debug.apk`.
   - Android Studio users can simply press Run with the phone plugged in.
2. **Pause Play Protect while installing.** Play Store > profile picture > Play Protect > gear icon >
   turn off *Scan apps with Play Protect*, install the APK, then turn it back on.
3. Still blocked? Tell Claude the exact message. An Instagram-only version that avoids accessibility
   is possible, but it cannot detect YouTube Shorts.

### Then
1. Open the APK (or run adb as above) and allow "install unknown apps" if asked.
2. Open Study Focus, tap *Open accessibility settings*, find *Study Focus* and switch it on.
3. If the switch is greyed out (Android 13+): Settings > Apps > Study Focus > menu (3 dots) >
   *Allow restricted settings*, then try again.
4. Start a session in the app.

## Notes
- Shorts are found by YouTube's internal view ids. YouTube can rename them in an update; if Shorts
  stop being blocked, edit `SHORTS_MARKERS` in `BlockerService.kt`.
- Android doesn't let an app stop you switching its accessibility service off, so "Lock" only
  removes the in-app stop button and settings until the timer ends.
- Not compiled or run on a device when this was written. If the build shows an error, send it to Claude.
