# Study Focus (Android, version 5)

A quiet study timer and digital-wellbeing companion. While study mode is on it steps you out of
**Instagram Reels** and **YouTube Shorts** only. Posts, stories, messages and your study videos
stay open. You can also keep whole apps quiet, see where your time went, and set daily limits.

## What is in the app
- **Welcome / login**: a name and an optional 4 to 6 digit PIN, kept on the phone only, plus a note
  explaining what the guard does. With a PIN set the app asks for it on opening and after 5 minutes away.
- **Focus tab**: study sessions (with optional lock), what to quiet, daily routine.
- **Wellbeing tab**: today's time, most-used apps, the last 7 days, and **daily limits** for
  Instagram Reels, YouTube Shorts or any app. At the limit you are stepped out until tomorrow.
- **Settings tab**: profile and PIN, the guard, opening page on/off, copy or delete your data,
  Learn mode, about.

## Online accounts (optional, new in v5)
Adults can sign in with Google; everyone else uses the app on the phone only. There are two builds:
`StudyFocus.apk` for friends and `StudyFocus-Dev.apk` for you (Dev tab). An admin web page lists users and plans.
Set up with **FIREBASE_SETUP.md**. Without `app/google-services.json` the build works and accounts stay off.

## How it works
An Android accessibility service notices which app is open and the names of a few screen elements.
It presses Back on Reels and Shorts, and Home on whole apps you chose or that passed their limit.
If pressing keeps not helping it rests for 30 seconds rather than throw you around.
Time is counted only while the guard is awake, so numbers are close but approximate.

Study time and app usage stay on the phone. The only thing that can go online is an optional adult account
(name, email, plan, sign-in times).

## Build the APK (GitHub, no Android Studio)
1. Create a **new** GitHub repository and upload everything in this folder (keep `.github`).
   If you reuse the old repo, replace all files; the builds also delete files from older versions.
2. **Actions** tab, run **Build APK** (testing) or **Release build** (to share), download the artifact.
   You get `StudyFocus` (friends) and `StudyFocus-Dev` (you) builds.

To share with friends, read **SHARING_GUIDE.md**: signing key, version numbers, GitHub Releases link,
what to tell friends, the Play Store route and how user data is handled.

## Install
1. Open the APK and allow "install unknown apps" if asked. It installs over an older Study Focus
   signed with the same key. If Android refuses, uninstall the old one first.
2. **Play Protect says "App blocked to protect your device"?** Play Store > profile picture >
   Play Protect > gear icon > turn off *Scan apps with Play Protect*, install, turn it back on.
3. Open Study Focus, set your name, read the guard note, tap Begin.
4. On the Focus tab tap **Allow**. If the popup says "Access denied for this app", tap
   **Remove setting restrictions** and confirm, or Settings > Apps > Study Focus > three dots >
   **Allow restricted settings**. Then switch Study Focus on under Downloaded apps.

## If Reels or Shorts are not caught
Instagram and YouTube rename their internal screen elements in updates, and this was not tested on a
phone. Settings tab > Learn mode on, open the Reels or Shorts screen for a few seconds,
**Copy what it saw**, and send it to Claude.

## Notes
- Android lets you switch the accessibility service off, so "Lock the session" and the PIN are speed
  bumps, not walls.
- Not compiled or run on a device when this was written. If the build shows an error, send it to Claude.
