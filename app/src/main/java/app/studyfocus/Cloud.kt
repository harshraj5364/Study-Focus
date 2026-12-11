package app.studyfocus

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import java.util.concurrent.Executor

/**
 * The optional online account. Everything here is skipped unless Firebase was set up
 * (app/google-services.json present) AND the person is 18 or older AND agreed.
 * Only name, email, plan and sign-in times go online. Usage minutes never do.
 */
object Cloud {

    private val main = Handler(Looper.getMainLooper())
    private val onMain = Executor { r -> main.post(r) }

    /** True when the build includes a Firebase project. */
    fun available(c: Context): Boolean = try {
        FirebaseApp.getApps(c).isNotEmpty()
    } catch (e: Exception) {
        false
    }

    private fun auth(c: Context): FirebaseAuth? = if (available(c)) FirebaseAuth.getInstance() else null

    fun signedIn(c: Context): Boolean = auth(c)?.currentUser != null

    fun email(c: Context): String = auth(c)?.currentUser?.email ?: ""

    fun displayName(c: Context): String = auth(c)?.currentUser?.displayName ?: ""

    /**
     * Google sign-in. [onDone] gets (true, "") on success or (false, reason).
     * Only call this after the person confirmed they are 18+ and agreed to storage.
     */
    fun signInWithGoogle(act: Activity, prefs: Prefs, onDone: (Boolean, String) -> Unit) {
        val a = auth(act)
        if (a == null) {
            onDone(false, "Online accounts are not set up in this build.")
            return
        }
        val id = act.resources.getIdentifier("default_web_client_id", "string", act.packageName)
        if (id == 0) {
            onDone(false, "Google sign-in is not set up in this build.")
            return
        }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(act.getString(id))
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val manager = CredentialManager.create(act)
        manager.getCredentialAsync(
            act, request, null, onMain,
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    val cred = result.credential
                    if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val google = try {
                            GoogleIdTokenCredential.createFrom(cred.data)
                        } catch (e: Exception) {
                            onDone(false, "Could not read the Google sign-in.")
                            return
                        }
                        val firebaseCred = GoogleAuthProvider.getCredential(google.idToken, null)
                        a.signInWithCredential(firebaseCred).addOnCompleteListener { t ->
                            if (t.isSuccessful) {
                                saveRecord(act, prefs, onDone)
                            } else {
                                onDone(false, "Sign-in failed. Check your internet and try again.")
                            }
                        }
                    } else {
                        onDone(false, "That sign-in type is not supported.")
                    }
                }

                override fun onError(e: GetCredentialException) {
                    onDone(false, "Sign-in was cancelled or failed.")
                }
            }
        )
    }

    /** Creates the person's record on first sign-in, or refreshes it, and remembers their plan. */
    private fun saveRecord(act: Activity, prefs: Prefs, onDone: (Boolean, String) -> Unit) {
        val user = auth(act)?.currentUser
        if (user == null) {
            onDone(false, "Sign-in failed.")
            return
        }
        val ref = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        ref.get().addOnCompleteListener { t ->
            if (!t.isSuccessful) {
                onDone(false, "Signed in, but the account record could not be read.")
                return@addOnCompleteListener
            }
            val doc = t.result
            if (doc != null && doc.exists()) {
                prefs.plan = doc.getString("plan") ?: "free"
                val upd = HashMap<String, Any>()
                upd["lastSeen"] = FieldValue.serverTimestamp()
                upd["appVersion"] = versionOf(act)
                ref.update(upd).addOnCompleteListener { onDone(true, "") }
            } else {
                val data = HashMap<String, Any>()
                data["name"] = (user.displayName ?: prefs.profileName)
                data["email"] = (user.email ?: "")
                data["plan"] = "free"
                data["adultConfirmed"] = true
                data["marketingOk"] = prefs.marketingOk
                data["consentVersion"] = 1
                data["createdAt"] = FieldValue.serverTimestamp()
                data["lastSeen"] = FieldValue.serverTimestamp()
                data["appVersion"] = versionOf(act)
                ref.set(data).addOnCompleteListener { w ->
                    if (w.isSuccessful) {
                        prefs.plan = "free"
                        onDone(true, "")
                    } else {
                        onDone(false, "Signed in, but the account record could not be saved.")
                    }
                }
            }
        }
    }

    /** Quietly refreshes "last seen" and the cached plan when the app opens. */
    fun touch(act: Activity, prefs: Prefs) {
        if (!prefs.adult || !prefs.cloudConsent) return
        val user = auth(act)?.currentUser ?: return
        val ref = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        ref.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                prefs.plan = doc.getString("plan") ?: "free"
                val upd = HashMap<String, Any>()
                upd["lastSeen"] = FieldValue.serverTimestamp()
                upd["appVersion"] = versionOf(act)
                ref.update(upd)
            }
        }
    }

    /** Lets the person change whether they receive offers. */
    fun setMarketing(act: Activity, prefs: Prefs, on: Boolean) {
        prefs.marketingOk = on
        val user = auth(act)?.currentUser ?: return
        val upd = HashMap<String, Any>()
        upd["marketingOk"] = on
        FirebaseFirestore.getInstance().collection("users").document(user.uid).update(upd)
    }

    fun signOut(c: Context) {
        try {
            auth(c)?.signOut()
        } catch (e: Exception) {
            // nothing to sign out of
        }
    }

    /** Deletes the online record and the sign-in itself. */
    fun deleteAccount(act: Activity, onDone: (Boolean, String) -> Unit) {
        val user = auth(act)?.currentUser
        if (user == null) {
            onDone(true, "")
            return
        }
        FirebaseFirestore.getInstance().collection("users").document(user.uid).delete()
            .addOnCompleteListener { d ->
                if (!d.isSuccessful) {
                    onDone(false, "Could not delete the online record. Check your internet.")
                    return@addOnCompleteListener
                }
                user.delete().addOnCompleteListener { u ->
                    if (u.isSuccessful) {
                        onDone(true, "")
                    } else {
                        // Android asks for a fresh sign-in before deleting an old login.
                        signOut(act)
                        onDone(false, "Your record is deleted. To finish, sign in again and press Delete once more.")
                    }
                }
            }
    }

    private fun versionOf(c: Context): String = try {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}
