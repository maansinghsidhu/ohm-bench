package io.appfactory.ohmbench.platform

import kotlinx.coroutines.flow.StateFlow

enum class CloudSyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
    OFFLINE_ONLY,
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val syncedItemCount: Int = 0,
    val message: String? = null,
)

/**
 * Optional cloud backup & sync contract.
 * `play` syncs `/users/{uid}/backups` and `/users/{uid}/preferences` to OhmBench's
 * isolated Named Firestore Database (`ohm-bench`); `foss` remains 100% offline.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(uid: String): Result<CloudSyncState>

    suspend fun deleteCloudData(uid: String): Result<Unit>

    suspend fun clearLocalSyncMetadata()
}
