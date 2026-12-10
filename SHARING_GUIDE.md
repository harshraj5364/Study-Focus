# Sharing Study Focus with friends

This guide covers three things: building a version to share, getting it onto friends'
phones, and what to do about their data.

---

## 1. Which kind of build do I share?

| | **Debug APK** (what you have used so far) | **Release APK** (use this for friends) | **Release AAB** (Play Store only) |
|---|---|---|---|
| Built by | `Build APK` workflow | `Release build` workflow | `Release build` workflow |
| Signed with | a shared, public key | **your own private key** | your own private key |
| Good for | testing on your own phone | sending to friends | uploading to Google Play |

Use the **release APK** for friends. A debug build is meant for developers.

### Why your own signing key matters
Android only installs an update over an app if both builds are signed with the **same key**.
If you share a build signed with one key and later switch keys, every friend has to uninstall
and reinstall (and loses their settings). So **create your key once, before the first release you
share, and never lose it.**

---

## 2. One-time setup: create your signing key

You only have a phone, so do this inside GitHub, in the browser:

1. Open your repository on github.com, press the `.` key (or change `github.com` to
   `github.dev` in the address) to open the web editor, and open the terminal panel if
   offered. If you cannot get a terminal, ask Claude to give you a one-off workflow that
   generates the key for you (it needs no computer).
2. Or, on any computer you can borrow, with Java installed, run:
   ```
   keytool -genkeypair -v -keystore studyfocus-release.jks -alias studyfocus \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
   It asks for a password and some details. Remember the password and the alias (`studyfocus`).
3. Turn the file into text so GitHub can store it:
   ```
   base64 -w 0 studyfocus-release.jks
   ```
4. In your repository go to **Settings, Secrets and variables, Actions, New repository secret**
   and add four secrets:
   - `KEYSTORE_BASE64`  the long text from step 3
   - `KEYSTORE_PASSWORD`  the password you chose
   - `KEY_ALIAS`  `studyfocus`
   - `KEY_PASSWORD`  the key password (the same as the keystore password if you were not asked for two)
5. **Back up the `.jks` file and both passwords** somewhere safe that is not the repository
   (a password manager, your email to yourself). If you lose them you can never update the app
   for the people who already installed it. Never upload the `.jks` file to GitHub.

---

## 3. Building a version to share

Each time you want to send out a new version:

1. In `app/build.gradle.kts` raise **both** numbers:
   - `versionCode` goes up by 1 each release (5, 6, 7, ...). Android uses it to know a build is newer.
   - `versionName` is the label people see, for example `"4.1"`.
2. Make a release, in either of two ways:
   - **Easiest:** Actions tab, choose **Release build**, press **Run workflow**. When it finishes,
     download the `study-focus-release` artifact. It holds `StudyFocus.apk` and `StudyFocus.aab`.
   - **Public link:** on github.com, Releases, **Draft a new release**, type a new tag such as
     `v4.1`, and publish. The workflow runs and attaches `StudyFocus.apk` to that release page.
     The release page address is the link you send to friends.
3. Check the build was signed with your key: the workflow log says **"Signing with your release key."**
   If it says "using the shared debug key", the secrets are missing or misnamed.

---

## 4. What friends do to install

Send them the release link and these steps:

1. Open the link on the phone and download `StudyFocus.apk`. Open it. Allow
   "Install unknown apps" for the browser or Files app if asked.
2. **If Play Protect says "App blocked to protect your device":** Play Store, profile picture,
   Play Protect, gear icon, turn off *Scan apps with Play Protect*, install, then turn it back on.
   (This happens because the app uses Accessibility and was not installed from the Play Store.)
3. Open Study Focus, set a name (and an optional PIN), read the guard note, tap **Begin**.
4. On the Focus tab tap **Allow**, find Study Focus under Downloaded apps in Accessibility and switch it on.
   **If it says "Access denied" or "restricted":** tap *Remove setting restrictions* and confirm with
   PIN or fingerprint; or Settings, Apps, Study Focus, three dots, *Allow restricted settings*.
5. Updates: they download the newer APK the same way and install over the old one. Their data stays.

Honest limits of sideloading: friends must do the Play Protect and restricted-settings steps, and
Instagram or YouTube can change their screens and break detection until you update the app.
The Play Store route (below) removes the install friction but is a bigger job.

---

## 5. The Play Store route (optional, later)

Verified in Google's policy pages when this was written, so check them again before you start:

- **Developer account:** a one-time registration fee applies (about 25 US dollars at the time of writing;
  confirm the current amount and what India accepts on the Play Console sign-up page).
- **Closed testing first:** personal accounts created after 13 November 2023 must run a closed test
  with at least **12 testers opted in for 14 days in a row** before they can publish to production.
  Friends can be your testers.
- **Accessibility declaration:** Google only lets apps that are not accessibility tools use the
  Accessibility API under strict conditions: a **prominent in-app disclosure with affirmative consent**
  (the welcome page already has one), a declaration in Play Console, and a **short demo video**
  of the feature working. Reviewers can refuse apps whose use they judge unnecessary, so be
  ready to explain why the service is needed (it is the only way to tell Reels and Shorts apart
  from the rest of Instagram and YouTube).
- **Also required:** a privacy policy at a public web address, the Data safety form, a content rating,
  store listing text and screenshots, and uploading the `.aab` (not the APK).
- Google Play App Signing: Play re-signs the app with its own key; your key becomes an "upload key".

Policy pages:
- https://support.google.com/googleplay/android-developer/answer/10964491
- https://support.google.com/googleplay/android-developer/answer/14151465

---

## 6. Managing users' data

**The short version: there is nothing for you to manage, because nothing reaches you.**

Study Focus has no accounts on a server and no analytics. The "login" is a profile on the phone
itself: a name and an optional PIN. This is deliberate. It means you do not hold anyone's personal data,
you cannot leak it, and you have no duty to store, secure, export or delete it for anyone.

What is stored, only on each friend's own phone:

| Data | Where | How |
|---|---|---|
| Name | app storage | plain text |
| PIN | app storage | only a salted SHA-256 fingerprint, never the PIN |
| Settings, schedule, limits | app storage | plain |
| Minutes per app per day | app storage | kept for 35 days, then deleted automatically |

The accessibility service sees which app is open and the labels of a few buttons and tabs in
Instagram and YouTube. It does not read messages, text typed or passwords, and sends nothing anywhere.

**Controls each friend has** (Settings tab, "Your data"):
- **Copy my data** exports everything above as text.
- **Delete all my data** erases it all and restarts the app.
- Uninstalling the app erases it too (backups are switched off in the manifest).

**The PIN is a door latch, not a safe.** It keeps casual snoopers out of the settings. Anyone
can still switch the guard off in Android settings or uninstall the app. There is no PIN reset
by design: "Forgot PIN" erases the profile, because you have no server to recover it from.

### If you later want real online accounts
Cloud sign-in (for example Firebase Authentication), syncing between phones or a leaderboard
all need a backend you run. Then you become responsible for the data, and you should:

1. Publish a **privacy policy** that says what you collect, why, where it is stored, how long you keep it,
   and how to ask for deletion. Keep it short and honest.
2. Collect only what the feature needs, and ask consent for each purpose.
3. Provide **in-app account and data deletion** (Google Play also requires this for apps with accounts).
4. Secure it: use a managed service, never store passwords yourself, restrict who can read the database.
5. **Children:** many of your friends may be under 18. India's Digital Personal Data Protection Act
   treats under-18s as children, and the 2025 Rules require **verifiable parental consent** before
   processing a child's data, with limits on tracking and targeted ads. Keeping data on the phone
   avoids this; a cloud backend does not. Get proper advice before launching to minors.

Reference: https://www.livelaw.in/amp/top-stories/digital-personal-data-protection-rules-2025-notified-309928

### A short privacy policy you can adapt
> **Study Focus privacy policy.** Study Focus runs entirely on your phone. It does not collect, send
> or share your personal data, and has no accounts, ads or analytics. It uses Android's Accessibility
> service only to detect which app is open and the labels of a few buttons and tabs in Instagram and
> YouTube, to count your time and to step you out of Reels, Shorts and apps you choose. It does not read
> messages, passwords or what you type. Your name, optional PIN fingerprint, settings and daily
> usage minutes are stored on your device, and usage minutes are deleted after 35 days. You can delete
> everything in Settings, or by uninstalling the app. Contact: *your email address*.

---

## 7. Troubleshooting the build

- **Build fails after uploading new files:** web uploads never delete old files. Use a fresh repository,
  or delete leftover files by hand (both workflows remove the known old ones).
- **"Signing with the shared debug key" in the release log:** check the four secret names exactly.
- **Friends cannot update:** the new build was signed with a different key, or `versionCode` was not raised.
- **Reels or Shorts are not caught:** Settings tab, Learn mode on, open Reels or Shorts for a few seconds,
  Copy what it saw, and send it to Claude to tune.
