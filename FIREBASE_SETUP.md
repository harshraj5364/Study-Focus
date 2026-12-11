# Online accounts, user list and admin page (Firebase)

All of this can be done from your phone's browser. It is optional: **without it the app builds and works
exactly as before, on the phone only.** Do it once, in this order.

## What you get
- Friends can sign in with **Google** (phone number + OTP is the next step, see section 6).
- Each adult who signs in becomes one record: **name, email, plan (free/pro), whether they agreed to offers,
  join date, last seen, app version.** Nothing about study time or which apps they use is uploaded.
- **Under 18, or anyone who prefers privacy:** they choose "Continue on this phone only" and nothing goes online.
- Two builds: **StudyFocus.apk** (friends) and **StudyFocus-Dev.apk** (you; installs next to the friends' app, adds a Dev tab).
- An **admin web page** where you see all users, change plans, export a CSV, and copy the emails of people who agreed to offers.
- A `plan` field on every user, ready for subscriptions: `free` users are the ones you could later show ads to.

## 1. Create the Firebase project
1. Open https://console.firebase.google.com and sign in with your Google account.
2. **Add project**, name it, you can switch off Google Analytics. Stay on the free **Spark** plan.

## 2. Register the two Android apps
In Project settings, **Your apps**, **Add app**, Android. Do it twice:

| App | Package name |
|---|---|
| Friends' app | `app.studyfocus` |
| Developer app | `app.studyfocus.dev` |

For **both**, add this fingerprint (SHA-1) of the shared test key:

`A8:75:C7:DE:28:04:A5:C3:7D:F7:47:B8:37:87:99:76:53:64:93:58`

When you later sign releases with your own key, run the **Release build** workflow once: its log prints
"Show signing fingerprints". Add that SHA-1 and SHA-256 to both apps too. (If you use Google Play, also add Play's
app-signing fingerprint from Play Console, Setup, App signing.) Without the right fingerprint, Google sign-in fails.

Then **download `google-services.json`** (after both apps are added, so it contains both) and upload it to your
GitHub repository at `app/google-services.json`. It is not a secret; the database rules protect the data.
The build switches accounts on automatically when this file exists.

## 3. Turn on Google sign-in
Build, Authentication, Get started, Sign-in method, **Google**, Enable, choose a support email, Save.
Then download `google-services.json` again (it now contains the web client) and upload it over the old one.

## 4. Create the database and its rules
1. Build, **Firestore Database**, Create database. Location: `asia-south1` (Mumbai). Start in **production mode**.
2. Open the **Rules** tab, paste everything from `firebase/firestore.rules`, **Publish**.
   These rules mean: people can read and edit only their own record (never their plan), admins can read all and change
   only plan/note, and nobody can make themselves an admin.

## 5. Make yourself an admin
1. Install **StudyFocus-Dev.apk**, open it, go to Settings, **Sign in with Google**.
2. Open the **Dev** tab. It says "Admin: no" and shows **your user id**. Copy it.
3. In Firestore, **Start collection** `admins`, Document ID = your user id, add any field (for example `note` = `owner`), Save.
4. Back in the Dev tab press **Check again**: "Admin: yes", and the counts appear.
   (Anyone can install the dev app, but it only shows data to listed admins. The power is on the server, not in the APK.)

## 6. The admin web page
1. Firebase, Project settings, Your apps, **Add app, Web**. Copy the `firebaseConfig` values.
2. In your repository open `docs/admin/index.html`, paste the values over the `PASTE_...` lines at the top of the script, commit.
3. Repository Settings, **Pages**, Deploy from branch `main`, folder `/docs`. (Free GitHub Pages needs a public repository.
   Your signing key is never in the repository, so that is safe.)
4. Firebase, Authentication, Settings, **Authorized domains**, add `yourname.github.io`.
5. Open `https://yourname.github.io/yourrepo/admin/` and sign in with your admin Google account. In the Dev tab, tap
   **Set address** and save it so one tap opens it.

## 7. Phone number and OTP (next step)
Firebase can sign people in with an SMS code and sends the code itself; you never see or send OTPs by hand.
Things to know before we add it:
- Sending real SMS needs the pay-as-you-go **Blaze** plan and costs money per SMS, more in some countries.
  Check the current price list on https://firebase.google.com/pricing. Test numbers are free.
- It needs the SHA-256 fingerprint in Firebase and app-verification (Play Integrity or reCAPTCHA) set up.
- Phone numbers are more sensitive than email. Collect them only if you need them.
Tell me when you are ready, and I will add the phone sign-in screen and a `phone` field to the user record.

## 8. Ads and subscriptions later
- Every record has `plan`. Show ads only to `free` adults who agreed to offers; never to anyone under 18.
- **Do not use what the accessibility guard sees (which app, how long) for ads or profiling.** Google Play makes you
  declare what you do with accessibility data and can remove apps that misuse it. This app uploads none of it.
- Selling a subscription inside a Play Store app must use **Google Play Billing**, which needs the Play Store release.
  Friends who install the APK from GitHub cannot pay through Play. Until then, you can set `pro` by hand on the admin page
  (for example after a UPI payment).
- Real ads (AdMob) need a Play-style release and consent handling; I have not added any ad code.

## 9. What the law expects (not legal advice)
- This version asks for **"I am 18 or older"** and only then creates an account. That is a self-declaration. India's data
  rules treat under-18s as children and ban tracking or targeted ads for them, so the kid-safe route is: no account, no
  upload. If many of your users are school students, keep it that way and offer paid features only to adults.
- Publish a privacy policy page (a template is in `docs/privacy.html`, served at `.../privacy.html` on your Pages site).
  Fill in your email.
- Offers need their own consent (the "Send me offers" switch, off by default) and an easy way out.
- Before you take money or run ads, ask a lawyer who knows India's DPDP Act.
