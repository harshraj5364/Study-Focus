# Study Focus (Android, version 2)

A quiet study timer that covers distracting apps with a calm screen while study mode is on.
Instagram and YouTube are ready to go, and you can pick any other app too.

**No accessibility permission.** Version 1 used it, and that is what Play Protect blocked at
install ("App blocked to protect your device") and what Android refused to switch on
("App was denied access"). Version 2 does not use it, and the app opens with no permission prompts.

## How it works
- A small foreground service (with its quiet notification) checks which app is in front, using
  Android's **Usage access**.
- If study mode is on and that app is on your list, it shows a full-screen calm card using
  **Display over other apps**. "Return home" (or the Back button) always lets you out.
- It also takes audio focus, so most players pause their sound while the card is up.

You switch on the two special accesses once, from the setup card at the top of the app.
Nothing is read, stored or sent anywhere.

## What changed from version 1
- YouTube is blocked as a whole app. Android cannot tell Shorts from other videos without the
  accessibility permission. Turn the YouTube switch off if you study from YouTube.
- Classic ivory, ink and brass look, with a watch-face timer.
- Choose any other apps to quiet.
- Builds are now signed with a fixed key, so new versions install over old ones.

## Build the APK (GitHub, no Android Studio)
1. Best: create a **new** GitHub repository and upload everything in this folder
   (keep the `.github` folder). If you reuse the old repo, replace all files; the build also
   deletes the two files that no longer exist.
2. Open the *Actions* tab, run *Build APK*, download the `study-focus-apk` artifact, unzip it.

## Install
1. **Uninstall the old Study Focus first** (Settings > Apps > Study Focus > Uninstall).
   The old build was signed with a different key, so Android will refuse to update it.
2. Open `app-debug.apk` and allow "install unknown apps" if asked.
3. Open Study Focus. In the setup card:
   - **Usage access**: tap Allow, choose Study Focus, switch it on.
   - **Display over other apps**: tap Allow, switch it on.
4. Pick a length and tap *Begin session*.

If Play Protect still blocks the install, send me the exact message. It should not, because the
accessibility permission is gone, but it has not been tested on a phone.

## Notes
- Phones that stop background apps (many Oppo, OnePlus, Xiaomi, Vivo models) may need
  Settings > Apps > Study Focus > Battery > *Unrestricted* (and Auto-start on). There is a button
  for it in the app.
- Android lets you switch the two accesses off or force-stop the app, so "Lock the session" only
  removes the in-app buttons until the timer ends. It is a speed bump, not a wall.
- Not compiled or run on a device when this was written. If the build shows an error,
  send it to Claude.
