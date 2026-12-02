package io.appfactory.ohmbench.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.ohmbench.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object PlayFirebaseEnv {
    fun isRobolectricHost(): Boolean = Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.HARDWARE.contains("robolectric", ignoreCase = true) ||
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim().ifEmpty { "ohm-bench-2mfmn" }

    fun configuredFirestoreDbId(): String = BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { "ohm-bench" }

    fun ensureFirebaseInitialized(context: Context): Boolean = when {
        isRobolectricHost() -> false
        FirebaseApp.getApps(context).isNotEmpty() -> true
        else ->
            try {
                FirebaseApp.initializeApp(context) != null
            } catch (_: IllegalStateException) {
                false
            }
    }

    fun isFirebaseAuthReady(context: Context): Boolean =
        configuredTenantId().isNotEmpty() && ensureFirebaseInitialized(context)

    fun resolveWebClientId(context: Context): String {
        val explicit = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        return if (explicit.isNotEmpty()) {
            explicit
        } else {
            listOf(
                context.packageName,
                BuildConfig.APPLICATION_ID,
                BuildConfig.APPLICATION_ID.removeSuffix(".debug"),
            ).distinct().firstNotNullOfOrNull { pkg ->
                val resId = context.resources.getIdentifier("default_web_client_id", "string", pkg)
                if (resId != 0) context.getString(resId).trim().ifEmpty { null } else null
            }.orEmpty()
        }
    }

    tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }

    suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task
            .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
            .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            .addOnCanceledListener { if (cont.isActive) cont.cancel() }
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account was found on this device. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No OhmBench account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in again before deleting your account."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or continue offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Unable to reach cloud backup right now. Your local bench data stays safe on this device."
        is IllegalArgumentException -> error.message ?: "Please check the fields and try again."
        else -> "Something went wrong while connecting. Your local bench data stays safe."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in option is currently unavailable."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete authentication. Please check your connection and try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud backup is temporarily unreachable. Check your connection and try again."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Your session could not be verified for cloud sync. Please sign in again."
        else -> "Unable to sync with cloud backup right now. Your local bench data stays safe."
    }
}
