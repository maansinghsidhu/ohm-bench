package io.appfactory.ohmbench.platform

import android.content.Context
import io.appfactory.ohmbench.data.local.UserPrefsRepository
import io.appfactory.ohmbench.data.repository.BenchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network FOSS storage status repository.
 * Calculations and BOMs stay strictly on-device with local JSON/CSV/PDF backup export.
 */
class PlatformCloudSyncRepository(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") benchRepository: BenchRepository,
    @Suppress("UNUSED_PARAMETER") userPrefsRepository: UserPrefsRepository,
) : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% offline FOSS edition — export JSON, CSV, or PDF anytime.",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = Result.success(_syncState.value)

    override suspend fun deleteCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun clearLocalSyncMetadata() {
        // No-op in offline FOSS edition
    }
}
