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
1. Open the APK on your phone and allow "install unknown apps" for your browser/file manager.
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
