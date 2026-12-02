package io.appfactory.ohmbench.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseException
import io.appfactory.ohmbench.data.export.BackupCodec
import io.appfactory.ohmbench.data.export.OhmBenchBackupSnapshot
import io.appfactory.ohmbench.data.local.ThemeMode
import io.appfactory.ohmbench.data.local.UserPrefs
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.repository.BenchRepository
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.charset.StandardCharsets

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_cloud_sync",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor CloudSyncRepository strictly isolated to OhmBench's named Firestore database
 * (`BuildConfig.FIRESTORE_DATABASE_ID` = `"ohm-bench"`).
 */
class PlatformCloudSyncRepository internal constructor(
    context: Context,
    private val benchRepository: BenchRepository,
    private val userPrefsRepository: UserPrefsRepository,
    private val gateway: PlayFirestoreGateway,
    private val metadataStore: DataStore<Preferences> = context.applicationContext.playCloudSyncStore,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val nowMs: () -> Long = System::currentTimeMillis,
) : CloudSyncRepository,
    AutoCloseable {
    constructor(
        context: Context,
        benchRepository: BenchRepository,
        userPrefsRepository: UserPrefsRepository,
    ) : this(
        context = context,
        benchRepository = benchRepository,
        userPrefsRepository = userPrefsRepository,
        gateway = LivePlayFirestoreGateway(context.applicationContext),
    )

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    init {
        scope.launch {
            readCloudSyncMetadata(metadataStore)?.let { _syncState.value = it }
        }
    }

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            Result.failure(IllegalArgumentException("Sign in to sync your bench data."))
        } else {
            _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
            if (!gateway.isReady() || uid.startsWith("preview-")) {
                runLocalPreviewSync()
            } else {
                executeLiveSync(uid)
            }
        }
    }

    override suspend fun deleteCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || !gateway.isReady() || uid.startsWith("preview-")) {
            clearLocalSyncMetadata()
            Result.success(Unit)
        } else {
            try {
                gateway.deleteUserDocuments(uid, listOf("backups", "preferences"))
                clearLocalSyncMetadata()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseException) {
                Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e)))
            } catch (e: IllegalStateException) {
                Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e)))
            }
        }
    }

    override suspend fun clearLocalSyncMetadata() {
        runCatching { metadataStore.edit { it.clear() } }
        _syncState.value = CloudSyncState()
    }

    override fun close() {
        scope.cancel()
    }

    private suspend fun executeLiveSync(uid: String): Result<CloudSyncState> = try {
        val remoteJson = gateway.fetchBackupPayload(uid, BACKUP_DOC_ID)
        val remotePrefs = gateway.fetchPreferences(uid, PREFS_DOC_ID)

        val mergedCount = mergeRemoteBackup(benchRepository, remoteJson)
        applyRemotePrefsIfNewer(userPrefsRepository, remotePrefs, _syncState.value.lastSyncedAtMs ?: 0L)

        val localSnapshot = benchRepository.snapshot()
        val totalItems = localSnapshot.calculations.size + localSnapshot.bomItems.size
        val currentMs = nowMs()
        val boundedJson = encodeBoundedBackupJson(localSnapshot)
        val backupPayload =
            mapOf(
                "updatedAtMs" to currentMs,
                "payloadJson" to boundedJson,
                "itemCount" to totalItems.coerceIn(0, MAX_ITEM_COUNT),
            )
        gateway.writeBackupPayload(uid, BACKUP_DOC_ID, backupPayload)

        val prefs = userPrefsRepository.snapshot()
        gateway.writePreferences(uid, PREFS_DOC_ID, buildCloudPreferencesMap(prefs, currentMs))

        saveCloudSyncMetadata(metadataStore, currentMs, totalItems)
        val msg =
            if (mergedCount > 0) {
                "Synced $totalItems items ($mergedCount restored)"
            } else {
                "Synced $totalItems bench items to cloud"
            }
        val nextState =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = currentMs,
                syncedItemCount = totalItems,
                message = msg,
            )
        _syncState.value = nextState
        Result.success(nextState)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseException) {
        failSync(PlayAuthErrorMapper.map(e))
    } catch (e: IllegalStateException) {
        failSync(PlayAuthErrorMapper.map(e))
    } catch (e: IOException) {
        failSync("Unable to reach cloud backup right now. Your local bench data stays safe.")
    }

    private suspend fun runLocalPreviewSync(): Result<CloudSyncState> {
        val localSnapshot = benchRepository.snapshot()
        val totalItems = localSnapshot.calculations.size + localSnapshot.bomItems.size
        val currentMs = nowMs()
        saveCloudSyncMetadata(metadataStore, currentMs, totalItems)
        val nextState =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = currentMs,
                syncedItemCount = totalItems,
                message = "Preview sync complete ($totalItems items ready)",
            )
        _syncState.value = nextState
        return Result.success(nextState)
    }

    private fun failSync(friendlyMessage: String): Result<CloudSyncState> {
        _syncState.value =
            _syncState.value.copy(
                status = CloudSyncStatus.ERROR,
                message = friendlyMessage,
            )
        return Result.failure(IllegalStateException(friendlyMessage))
    }

    private companion object {
        const val BACKUP_DOC_ID = "ohmbench-snapshot"
        const val PREFS_DOC_ID = "app-prefs"
        const val MAX_ITEM_COUNT = 100_000
    }
}

private const val MAX_PAYLOAD_BYTES = 500_000
private val LAST_SYNCED_MS_KEY = longPreferencesKey("last_synced_at_ms")
private val SYNCED_COUNT_KEY = intPreferencesKey("synced_item_count")

private suspend fun mergeRemoteBackup(benchRepository: BenchRepository, remoteJson: String?): Int {
    val snapshot =
        if (remoteJson.isNullOrBlank()) {
            null
        } else {
            try {
                BackupCodec.decode(remoteJson)
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    return if (snapshot == null) 0 else benchRepository.mergeRemoteBackup(snapshot)
}

private suspend fun applyRemotePrefsIfNewer(
    userPrefsRepository: UserPrefsRepository,
    remotePrefs: Map<String, Any>?,
    lastSyncedAtMs: Long,
) {
    val updatedAt = (remotePrefs?.get("updatedAtMs") as? Number)?.toLong() ?: 0L
    if (remotePrefs != null && updatedAt > lastSyncedAtMs) {
        val current = userPrefsRepository.snapshot()
        val theme =
            runCatching { ThemeMode.valueOf(remotePrefs["themeMode"] as? String ?: current.themeMode.name) }
                .getOrDefault(current.themeMode)
        val dynamicColor = remotePrefs["dynamicColor"] as? Boolean ?: current.dynamicColor
        val haptics = remotePrefs["hapticsEnabled"] as? Boolean ?: current.hapticsEnabled
        val bandCount =
            runCatching {
                BandCount.valueOf(remotePrefs["defaultBandCount"] as? String ?: current.defaultBandCount.name)
            }.getOrDefault(current.defaultBandCount)
        val eSeries =
            runCatching {
                ESeries.valueOf(remotePrefs["defaultESeries"] as? String ?: current.defaultESeries.name)
            }.getOrDefault(current.defaultESeries)
        userPrefsRepository.applyCloudPrefs(
            themeMode = theme,
            dynamicColor = dynamicColor,
            hapticsEnabled = haptics,
            defaultBandCount = bandCount,
            defaultESeries = eSeries,
        )
    }
}

private fun buildCloudPreferencesMap(prefs: UserPrefs, updatedAtMs: Long): Map<String, Any> = mapOf(
    "updatedAtMs" to updatedAtMs,
    "themeMode" to prefs.themeMode.name,
    "dynamicColor" to prefs.dynamicColor,
    "hapticsEnabled" to prefs.hapticsEnabled,
    "defaultBandCount" to prefs.defaultBandCount.name,
    "defaultESeries" to prefs.defaultESeries.name,
)

private fun encodeBoundedBackupJson(snapshot: OhmBenchBackupSnapshot): String {
    var calcs = snapshot.calculations
    var boms = snapshot.bomItems
    var encoded = BackupCodec.encode(snapshot)
    while (
        encoded.toByteArray(StandardCharsets.UTF_8).size > MAX_PAYLOAD_BYTES &&
        (calcs.isNotEmpty() || boms.isNotEmpty())
    ) {
        if (calcs.size >= boms.size && calcs.isNotEmpty()) {
            calcs = calcs.dropLast(1)
        } else if (boms.isNotEmpty()) {
            boms = boms.dropLast(1)
        }
        encoded = BackupCodec.encode(snapshot.copy(calculations = calcs, bomItems = boms))
    }
    return encoded
}

private suspend fun readCloudSyncMetadata(metadataStore: DataStore<Preferences>): CloudSyncState? = try {
    val prefs = metadataStore.data.first()
    val ts = prefs[LAST_SYNCED_MS_KEY]
    if (ts == null) {
        null
    } else {
        CloudSyncState(
            status = CloudSyncStatus.SYNCED,
            lastSyncedAtMs = ts,
            syncedItemCount = prefs[SYNCED_COUNT_KEY] ?: 0,
        )
    }
} catch (_: IOException) {
    null
} catch (_: SQLiteException) {
    null
}

private suspend fun saveCloudSyncMetadata(metadataStore: DataStore<Preferences>, timestampMs: Long, count: Int) {
    runCatching {
        metadataStore.edit { prefs ->
            prefs[LAST_SYNCED_MS_KEY] = timestampMs
            prefs[SYNCED_COUNT_KEY] = count
        }
    }
}
