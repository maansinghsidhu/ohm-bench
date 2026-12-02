package io.appfactory.ohmbench.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS offline account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context? = null) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
            isLiveFirebaseConfigured = false,
            providerLabel = "100% Offline FOSS",
        )

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> =
        offlineResult()

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        offlineResult()

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = offlineResult()

    override suspend fun sendPasswordReset(email: String): Result<Unit> = offlineResult()

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> = offlineResult()

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = offlineResult()

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult =
        DeleteAccountResult.Success

    private fun <T> offlineResult(): Result<T> = Result.failure(
        IllegalStateException("Cloud accounts are disabled in the 100% offline FOSS edition."),
    )
}
