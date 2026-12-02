package io.appfactory.ohmbench

import android.app.Activity
import io.appfactory.ohmbench.platform.FirebaseUserSnapshot
import io.appfactory.ohmbench.platform.PlayAuthGateway
import io.appfactory.ohmbench.platform.PlayFirestoreGateway

internal class FakePlayAuthGateway(
    var firebaseReady: Boolean = true,
    var googleSignInReady: Boolean = true,
    var user: FirebaseUserSnapshot? = null,
    var reloadResult: FirebaseUserSnapshot? = null,
    var useReloadResult: Boolean = false,
    var googleSignInError: Throwable? = null,
    var emailAuthError: Throwable? = null,
    var passwordResetError: Throwable? = null,
    var deleteError: Throwable? = null,
    var onDeleteUser: () -> Unit = {},
) : PlayAuthGateway {
    var lastGoogleActivity: Activity? = null
    var lastEmailAuthCall: EmailAuthCall? = null
    var lastPasswordResetEmail: String? = null
    var deleteCurrentUserCalled: Boolean = false
    var signOutCalled: Boolean = false

    override fun isFirebaseReady(): Boolean = firebaseReady

    override fun isGoogleSignInReady(): Boolean = firebaseReady && googleSignInReady

    override fun currentUser(): FirebaseUserSnapshot? = user

    override suspend fun reloadCurrentUser(): FirebaseUserSnapshot? =
        if (useReloadResult) reloadResult else user

    override suspend fun signInWithGoogle(activity: Activity): FirebaseUserSnapshot {
        lastGoogleActivity = activity
        googleSignInError?.let { throw it }
        val signedIn = user ?: error("No fake user configured for Google Sign-In")
        user = signedIn
        return signedIn
    }

    override suspend fun authenticateWithEmail(
        displayName: String,
        email: String,
        password: String,
        createAccount: Boolean,
    ): FirebaseUserSnapshot {
        lastEmailAuthCall = EmailAuthCall(displayName, email, password, createAccount)
        emailAuthError?.let { throw it }
        val signedIn = user ?: error("No fake user configured for Email Auth")
        user = signedIn
        return signedIn
    }

    override suspend fun sendPasswordReset(email: String) {
        lastPasswordResetEmail = email
        passwordResetError?.let { throw it }
    }

    override suspend fun reauthenticate(activity: Activity?, password: String?) = Unit

    override suspend fun deleteCurrentUser() {
        deleteError?.let { throw it }
        deleteCurrentUserCalled = true
        onDeleteUser()
        user = null
    }

    override suspend fun signOut() {
        signOutCalled = true
        user = null
    }

    data class EmailAuthCall(
        val displayName: String,
        val email: String,
        val password: String,
        val createAccount: Boolean,
    )
}

internal class FakePlayFirestoreGateway(
    var ready: Boolean = true,
    var remoteBackupJson: String? = null,
    var remotePrefs: Map<String, Any>? = null,
) : PlayFirestoreGateway {
    val writtenBackups = mutableListOf<Triple<String, String, Map<String, Any>>>()
    val writtenPrefs = mutableListOf<Triple<String, String, Map<String, Any>>>()
    val deletedRequests = mutableListOf<Pair<String, List<String>>>()

    override fun isReady(): Boolean = ready

    override suspend fun fetchBackupPayload(uid: String, docId: String): String? = remoteBackupJson

    override suspend fun fetchPreferences(uid: String, docId: String): Map<String, Any>? = remotePrefs

    override suspend fun writeBackupPayload(uid: String, docId: String, payload: Map<String, Any>) {
        writtenBackups += Triple(uid, docId, payload)
    }

    override suspend fun writePreferences(uid: String, docId: String, prefs: Map<String, Any>) {
        writtenPrefs += Triple(uid, docId, prefs)
    }

    override suspend fun deleteUserDocuments(uid: String, subcollections: List<String>) {
        deletedRequests += uid to subcollections
    }
}
