package io.appfactory.ohmbench

import android.app.Activity
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import io.appfactory.ohmbench.data.export.BackupBomItemDto
import io.appfactory.ohmbench.data.export.BackupCalculationDto
import io.appfactory.ohmbench.data.export.BackupCodec
import io.appfactory.ohmbench.data.export.OhmBenchBackupSnapshot
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.local.db.OhmBenchDatabase
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.platform.AccountState
import io.appfactory.ohmbench.platform.AuthProvider
import io.appfactory.ohmbench.platform.CloudSyncStatus
import io.appfactory.ohmbench.platform.DeleteAccountResult
import io.appfactory.ohmbench.platform.FirebaseUserSnapshot
import io.appfactory.ohmbench.platform.PlatformAccountAuthRepository
import io.appfactory.ohmbench.platform.PlatformCloudSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class PlayAuthAndSyncTest {
    private lateinit var context: Context
    private lateinit var db: OhmBenchDatabase
    private lateinit var tempDir: File
    private val scopes = mutableListOf<CoroutineScope>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("ohmbench_play_test").toFile()
        db =
            Room
                .inMemoryDatabaseBuilder(context, OhmBenchDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
        scopes.clear()
        runCatching { db.close() }
        tempDir.deleteRecursively()
    }

    @Test
    fun googleSignIn_succeedsAndMapsFriendlyErrors() = runBlocking {
        val activity = Robolectric.buildActivity(Activity::class.java).get()
        val gateway =
            FakePlayAuthGateway(
                user = sampleUser(lastSignInMs = NOW_MS, provider = AuthProvider.GOOGLE_FIREBASE),
            )
        val repo = createAuthRepo(gateway)

        val canceledGateway = FakePlayAuthGateway(googleSignInError = GetCredentialCancellationException("Canceled"))
        val canceledRepo = createAuthRepo(canceledGateway)
        val canceledResult = canceledRepo.signInWithGoogle(activity)
        assertTrue(canceledResult.isFailure)
        assertEquals("Google Sign-In was canceled.", canceledResult.exceptionOrNull()?.message)

        val noCredGateway = FakePlayAuthGateway(googleSignInError = NoCredentialException("Missing"))
        val noCredRepo = createAuthRepo(noCredGateway)
        val noCredResult = noCredRepo.signInWithGoogle(activity)
        assertTrue(noCredResult.isFailure)
        assertTrue(noCredResult.exceptionOrNull()?.message.orEmpty().contains("No Google account"))

        val success = repo.signInWithGoogle(activity)
        assertTrue(success.isSuccess)
        assertEquals(activity, gateway.lastGoogleActivity)
        assertEquals(AuthProvider.GOOGLE_FIREBASE, success.getOrThrow().provider)
        assertEquals(success.getOrThrow(), repo.accountState.value)
    }

    @Test
    fun emailSignIn_validatesInputsAndMapsFriendlyErrors() = runBlocking {
        val gateway = FakePlayAuthGateway()
        val repo = createAuthRepo(gateway)

        val badEmail = repo.signInWithEmail("invalid-email", "secret123")
        assertEquals("Please enter a valid email address.", badEmail.exceptionOrNull()?.message)
        assertNull(gateway.lastEmailAuthCall)

        val blankPass = repo.signInWithEmail("maker@ohmbench.app", "   ")
        assertEquals("Please enter your password.", blankPass.exceptionOrNull()?.message)
        assertNull(gateway.lastEmailAuthCall)

        gateway.emailAuthError = FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "Bad credentials")
        val wrongCreds = repo.signInWithEmail(" maker@ohmbench.app ", "wrongpass")
        assertEquals(
            "That email or password didn't match. Please double-check and try again.",
            wrongCreds.exceptionOrNull()?.message,
        )
        assertEquals("maker@ohmbench.app", gateway.lastEmailAuthCall?.email)
        assertFalse(gateway.lastEmailAuthCall?.createAccount ?: true)

        gateway.emailAuthError = null
        gateway.user = sampleUser(lastSignInMs = NOW_MS)
        val ok = repo.signInWithEmail(" maker@ohmbench.app ", "secret123")
        assertTrue(ok.isSuccess)
        assertTrue(repo.accountState.value is AccountState.SignedIn)
    }

    @Test
    fun createAccount_validatesInputsAndMapsFriendlyErrors() = runBlocking {
        val gateway = FakePlayAuthGateway()
        val repo = createAuthRepo(gateway)

        val badEmail = repo.createAccountWithEmail("Ada", "bad", "secret123")
        assertEquals("Please enter a valid email address.", badEmail.exceptionOrNull()?.message)

        val shortPass = repo.createAccountWithEmail("Ada", "ada@ohmbench.app", "12345")
        assertEquals("Password must be at least 6 characters.", shortPass.exceptionOrNull()?.message)
        assertNull(gateway.lastEmailAuthCall)

        gateway.emailAuthError = FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "Exists")
        val collision = repo.createAccountWithEmail("Ada", "ada@ohmbench.app", "secret123")
        assertEquals(
            "An account with this email already exists. Try signing in instead.",
            collision.exceptionOrNull()?.message,
        )

        gateway.emailAuthError = FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "Weak", "Too simple")
        val weak = repo.createAccountWithEmail("Ada", "ada@ohmbench.app", "secret123")
        assertEquals(
            "Choose a stronger password with at least 6 characters.",
            weak.exceptionOrNull()?.message,
        )

        gateway.emailAuthError = null
        gateway.user = sampleUser(lastSignInMs = NOW_MS)
        val created = repo.createAccountWithEmail("  Ada Lovelace  ", " ada@ohmbench.app ", "secret123")
        assertTrue(created.isSuccess)
        assertEquals("Ada Lovelace", gateway.lastEmailAuthCall?.displayName)
        assertTrue(gateway.lastEmailAuthCall?.createAccount ?: false)
    }

    @Test
    fun passwordReset_validatesEmailAndMapsFriendlyErrors() = runBlocking {
        val gateway = FakePlayAuthGateway()
        val repo = createAuthRepo(gateway)

        val invalid = repo.sendPasswordReset("not-an-email")
        assertEquals("Please enter a valid email address.", invalid.exceptionOrNull()?.message)
        assertNull(gateway.lastPasswordResetEmail)

        gateway.passwordResetError = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "No user")
        val missingUser = repo.sendPasswordReset("nobody@ohmbench.app")
        assertEquals(
            "No OhmBench account was found for that email address.",
            missingUser.exceptionOrNull()?.message,
        )

        gateway.passwordResetError = FirebaseNetworkException("Offline")
        val offline = repo.sendPasswordReset("maker@ohmbench.app")
        assertEquals(
            "You appear to be offline. Connect to the internet or continue offline.",
            offline.exceptionOrNull()?.message,
        )

        gateway.passwordResetError = null
        val ok = repo.sendPasswordReset(" maker@ohmbench.app ")
        assertTrue(ok.isSuccess)
        assertEquals("maker@ohmbench.app", gateway.lastPasswordResetEmail)
    }

    @Test
    fun signOut_clearsAccountStateToSignedOut() = runBlocking {
        val gateway = FakePlayAuthGateway(user = sampleUser(lastSignInMs = NOW_MS))
        val repo = createAuthRepo(gateway)
        assertTrue(repo.accountState.value is AccountState.SignedIn)

        repo.signOut()

        assertTrue(gateway.signOutCalled)
        assertEquals(AccountState.SignedOut, repo.accountState.value)
    }

    @Test
    fun deleteAccount_staleLogin_returnsRequiresRecentLoginWithoutWipingCloudData() = runBlocking {
        val gateway = FakePlayAuthGateway(user = sampleUser(lastSignInMs = NOW_MS - FIVE_MINUTES_MS))
        val repo = createAuthRepo(gateway)
        var beforeAuthDeleteCalled = false

        val result =
            repo.deleteAccount {
                beforeAuthDeleteCalled = true
                Result.success(Unit)
            }

        assertTrue(result is DeleteAccountResult.RequiresRecentLogin)
        assertFalse(beforeAuthDeleteCalled)
        assertFalse(gateway.deleteCurrentUserCalled)
    }

    @Test
    fun deleteAccount_recentLoginRequiredException_returnsRequiresRecentLogin() = runBlocking {
        val gateway =
            FakePlayAuthGateway(
                user = sampleUser(lastSignInMs = NOW_MS - ONE_MINUTE_MS),
                deleteError =
                FirebaseAuthRecentLoginRequiredException(
                    "ERROR_REQUIRES_RECENT_LOGIN",
                    "Please verify sign-in again",
                ),
            )
        val repo = createAuthRepo(gateway)
        var beforeAuthDeleteCalled = false

        val result =
            repo.deleteAccount {
                beforeAuthDeleteCalled = true
                Result.success(Unit)
            }

        assertTrue(beforeAuthDeleteCalled)
        assertTrue(result is DeleteAccountResult.RequiresRecentLogin)
    }

    @Test
    fun deleteAccount_validRecentLogin_deletesCloudBeforeAuthAndClearsState() = runBlocking {
        val events = mutableListOf<String>()
        val gateway =
            FakePlayAuthGateway(
                user = sampleUser(lastSignInMs = NOW_MS - ONE_MINUTE_MS),
                onDeleteUser = { events += "deleteCurrentUser" },
            )
        val repo = createAuthRepo(gateway)

        val result =
            repo.deleteAccount { uid ->
                events += "beforeAuthDelete:$uid"
                Result.success(Unit)
            }

        assertEquals(DeleteAccountResult.Success, result)
        assertEquals(listOf("beforeAuthDelete:uid-123", "deleteCurrentUser"), events)
        assertEquals(AccountState.SignedOut, repo.accountState.value)
        assertTrue(gateway.signOutCalled)
    }

    @Test
    fun cloudSync_mergesRemoteBackupAndNewerPrefsAndWritesBoundedPayload() = runBlocking {
        val benchRepo = BenchRepository(db.savedCalculationDao(), db.bomItemDao())
        benchRepo.saveCalculation(
            category = "Resistor",
            title = "10 kΩ ±5%",
            summary = "Local bench entry",
            timestampMs = 1_000L,
        )

        val gateway =
            FakePlayFirestoreGateway(
                remoteBackupJson = sampleRemoteBackupJson(),
                remotePrefs =
                mapOf(
                    "updatedAtMs" to 5_000L,
                    "themeMode" to ThemeMode.DARK.name,
                    "dynamicColor" to true,
                    "hapticsEnabled" to false,
                    "defaultBandCount" to BandCount.FIVE.name,
                    "defaultESeries" to ESeries.E96.name,
                ),
            )
        val userPrefsRepo = createUserPrefsRepo()
        val syncRepo = createSyncRepo(benchRepo, userPrefsRepo, gateway)

        val result = syncRepo.syncNow("uid-123")

        assertTrue(result.isSuccess)
        assertEquals(CloudSyncStatus.SYNCED, syncRepo.syncState.value.status)
        assertEquals(3, syncRepo.syncState.value.syncedItemCount)
        assertEquals(2, benchRepo.calculations.first().size)
        assertEquals(1, benchRepo.bomItems.first().size)

        val appliedPrefs = userPrefsRepo.snapshot()
        assertEquals(ThemeMode.DARK, appliedPrefs.themeMode)
        assertTrue(appliedPrefs.dynamicColor)
        assertFalse(appliedPrefs.hapticsEnabled)
        assertEquals(BandCount.FIVE, appliedPrefs.defaultBandCount)
        assertEquals(ESeries.E96, appliedPrefs.defaultESeries)

        assertEquals(1, gateway.writtenBackups.size)
        val (backupUid, backupDocId, backupMap) = gateway.writtenBackups.single()
        assertEquals("uid-123", backupUid)
        assertEquals("ohmbench-snapshot", backupDocId)
        assertEquals(NOW_MS, backupMap["updatedAtMs"])
        assertEquals(3, backupMap["itemCount"])
        val writtenJson = backupMap["payloadJson"] as String
        assertTrue(writtenJson.toByteArray(StandardCharsets.UTF_8).size <= MAX_PAYLOAD_BYTES)
        assertEquals(2, BackupCodec.decode(writtenJson).calculations.size)
        assertEquals(1, BackupCodec.decode(writtenJson).bomItems.size)

        assertEquals(1, gateway.writtenPrefs.size)
        val (prefsUid, prefsDocId, prefsMap) = gateway.writtenPrefs.single()
        assertEquals("uid-123", prefsUid)
        assertEquals("app-prefs", prefsDocId)
        assertEquals(NOW_MS, prefsMap["updatedAtMs"])
        assertEquals(ThemeMode.DARK.name, prefsMap["themeMode"])
        assertEquals(true, prefsMap["dynamicColor"])
        assertEquals(false, prefsMap["hapticsEnabled"])
        assertEquals(BandCount.FIVE.name, prefsMap["defaultBandCount"])
        assertEquals(ESeries.E96.name, prefsMap["defaultESeries"])
    }

    @Test
    fun cloudSync_boundsOversizedBackupPayloadWithin500Kb() = runBlocking {
        val benchRepo = BenchRepository(db.savedCalculationDao(), db.bomItemDao())
        val bulkyDetail = """{"trace":"${"A".repeat(1_500)}"}"""
        repeat(380) { idx ->
            benchRepo.saveCalculation(
                category = "Filter",
                title = "Calc #$idx",
                summary = "RC low-pass response",
                detailJson = bulkyDetail,
                timestampMs = 1_000L + idx,
            )
        }
        val gateway = FakePlayFirestoreGateway()
        val syncRepo = createSyncRepo(benchRepo, createUserPrefsRepo(), gateway)

        val result = syncRepo.syncNow("uid-123")

        assertTrue(result.isSuccess)
        val writtenPayload = gateway.writtenBackups.single().third["payloadJson"] as String
        val byteSize = writtenPayload.toByteArray(StandardCharsets.UTF_8).size
        assertTrue("Expected <= $MAX_PAYLOAD_BYTES UTF-8 bytes, got $byteSize", byteSize <= MAX_PAYLOAD_BYTES)
        assertTrue(BackupCodec.decode(writtenPayload).calculations.isNotEmpty())
    }

    @Test
    fun cloudSync_deleteCloudData_deletesBackupsAndPreferences() = runBlocking {
        val benchRepo = BenchRepository(db.savedCalculationDao(), db.bomItemDao())
        val gateway = FakePlayFirestoreGateway()
        val syncRepo = createSyncRepo(benchRepo, createUserPrefsRepo(), gateway)

        assertTrue(syncRepo.syncNow("uid-123").isSuccess)
        assertEquals(CloudSyncStatus.SYNCED, syncRepo.syncState.value.status)

        val deleteResult = syncRepo.deleteCloudData("uid-123")

        assertTrue(deleteResult.isSuccess)
        assertEquals(listOf("uid-123" to listOf("backups", "preferences")), gateway.deletedRequests)
        assertEquals(CloudSyncStatus.IDLE, syncRepo.syncState.value.status)
        assertNull(syncRepo.syncState.value.lastSyncedAtMs)
    }

    private fun createAuthRepo(gateway: FakePlayAuthGateway): PlatformAccountAuthRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).also { scopes += it }
        return PlatformAccountAuthRepository(
            context = context,
            gateway = gateway,
            scope = scope,
            nowMs = { NOW_MS },
        )
    }

    private fun createUserPrefsRepo(): UserPrefsRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).also { scopes += it }
        val file = File(tempDir, "prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return UserPrefsRepository(dataStore)
    }

    private fun createSyncRepo(
        benchRepo: BenchRepository,
        userPrefsRepo: UserPrefsRepository,
        gateway: FakePlayFirestoreGateway,
    ): PlatformCloudSyncRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).also { scopes += it }
        val syncFile = File(tempDir, "sync_${System.nanoTime()}.preferences_pb")
        val metadataStore = PreferenceDataStoreFactory.create(scope = scope) { syncFile }
        return PlatformCloudSyncRepository(
            context = context,
            benchRepository = benchRepo,
            userPrefsRepository = userPrefsRepo,
            gateway = gateway,
            metadataStore = metadataStore,
            scope = scope,
            nowMs = { NOW_MS },
        )
    }

    private fun sampleRemoteBackupJson(): String = BackupCodec.encode(
        OhmBenchBackupSnapshot(
            schemaVersion = 1,
            exportedAtEpochMs = 2_000L,
            calculations =
            listOf(
                BackupCalculationDto(
                    category = "SMD",
                    title = "4.7 kΩ (472)",
                    summary = "Restored from cloud",
                    createdAtEpochMs = 2_000L,
                ),
            ),
            bomItems =
            listOf(
                BackupBomItemDto(
                    projectName = "Power Supply",
                    referenceDesignator = "R1",
                    componentValue = "4.7 kΩ",
                    packageType = "0805",
                    quantity = 3,
                    notes = "1% thin film",
                    createdAtEpochMs = 2_100L,
                ),
            ),
        ),
    )

    private fun sampleUser(
        lastSignInMs: Long,
        provider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ): FirebaseUserSnapshot = FirebaseUserSnapshot(
        uid = "uid-123",
        displayName = "Ada Maker",
        email = "ada@ohmbench.app",
        provider = provider,
        lastSignInMs = lastSignInMs,
    )

    private companion object {
        const val NOW_MS = 10_000_000L
        const val ONE_MINUTE_MS = 60_000L
        const val FIVE_MINUTES_MS = 5 * 60_000L
        const val MAX_PAYLOAD_BYTES = 500_000
    }
}
