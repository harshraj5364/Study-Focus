# Study Focus (Android, version 3)

A quiet study timer. While study mode is on it steps you out of **Instagram Reels** and
**YouTube Shorts** only. Posts, stories, messages and your study videos stay open.
You can also pick whole apps (games, other social apps) to keep quiet.

## How it works
An Android accessibility service watches Instagram and YouTube. When study mode is on and a
Reels or Shorts screen appears, it presses Back for you and shows a short message.
Whole apps you picked get the Home button instead. If pressing the button keeps not helping,
it rests for 30 seconds rather than throw you around.

It looks only inside Instagram and YouTube and never stores or sends anything.

## Build the APK (GitHub, no Android Studio)
1. Create a **new** GitHub repository and upload everything in this folder (keep `.github`).
   If you reuse the old repo, replace all files; the build also deletes files from older versions.
2. Open the *Actions* tab, run *Build APK*, download the `study-focus-apk` artifact, unzip it.

## Install
1. Open `app-debug.apk` and allow "install unknown apps" if asked. It installs over the old
   Study Focus (same signing key). If Android refuses, uninstall the old one first.
2. **If Play Protect says "App blocked to protect your device"**: this version asks for the
   Accessibility permission, which Play Protect blocks for apps opened from Downloads.
   Play Store > profile picture > Play Protect > gear icon > turn off *Scan apps with Play Protect*,
   install the APK, then turn it back on. (Not tested on every phone.)
3. Open Study Focus and tap **Allow** in the setup card. It opens Accessibility settings.
4. **If the popup says "Access denied for this app"**: tap **Remove setting restrictions**
   and confirm with your PIN or fingerprint. If there is no such button, go to
   Settings > Apps > Study Focus > three dots > **Allow restricted settings**.
   (The app has an *Open app info* button.)
5. Back in Accessibility settings, find **Study Focus** under Downloaded apps and switch it on.
6. Pick a length and tap *Begin session*.

## If Reels or Shorts are not caught
Instagram and YouTube rename their internal screen elements in updates, and I could not test
on a phone. In the app, switch **Learn mode** on, open the Reels or Shorts screen for a few
seconds, tap **Copy what it saw**, and send it to Claude. Only element names are noted.

## Notes
- Android lets you switch the accessibility service off, so "Lock the session" only removes
  the in-app buttons until the timer ends. It is a speed bump, not a wall.
- Not compiled or run on a device when this was written. If the build shows an error,
  send it to Claude.
