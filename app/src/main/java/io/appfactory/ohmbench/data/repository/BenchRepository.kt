package io.appfactory.ohmbench.data.repository

import androidx.room.withTransaction
import io.appfactory.ohmbench.data.export.BackupCodec
import io.appfactory.ohmbench.data.export.OhmBenchBackupSnapshot
import io.appfactory.ohmbench.data.local.db.BomItemDao
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.OhmBenchDatabase
import io.appfactory.ohmbench.data.local.db.SavedCalculationDao
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BenchRepository(
    private val savedCalculationDao: SavedCalculationDao,
    private val bomItemDao: BomItemDao,
    private val database: OhmBenchDatabase? = null,
) {
    val calculations: Flow<List<SavedCalculationEntity>> = savedCalculationDao.observeAll()
    val bomItems: Flow<List<BomItemEntity>> = bomItemDao.observeAll()

    suspend fun snapshot(): OhmBenchBackupSnapshot = BackupCodec.fromEntities(
        calculations = calculations.first(),
        bomItems = bomItems.first(),
    )

    suspend fun mergeRemoteBackupJson(rawJson: String): Int {
        val snapshot = BackupCodec.decodeOrNull(rawJson) ?: return 0
        return mergeRemoteBackup(snapshot)
    }

    suspend fun mergeRemoteBackup(snapshot: OhmBenchBackupSnapshot): Int {
        if (snapshot.schemaVersion != SUPPORTED_SCHEMA_VERSION) return 0
        return runInTransaction {
            mergeSnapshotInTransaction(snapshot)
        }
    }

    private suspend fun mergeSnapshotInTransaction(snapshot: OhmBenchBackupSnapshot): Int {
        val existingCalcs =
            calculations
                .first()
                .map { Triple(it.category, it.title, it.createdAtEpochMs) }
                .toHashSet()
        val existingBoms =
            bomItems
                .first()
                .map { Triple(it.projectName, it.referenceDesignator, it.createdAtEpochMs) }
                .toHashSet()

        var restored = 0
        for (calc in snapshot.calculations) {
            val safeCategory = calc.category.trim().take(MAX_CATEGORY_LENGTH)
            val safeTitle = calc.title.trim().take(MAX_TITLE_LENGTH)
            if (safeCategory.isNotBlank() && safeTitle.isNotBlank() && isValidTimestamp(calc.createdAtEpochMs)) {
                val key = Triple(safeCategory, safeTitle, calc.createdAtEpochMs)
                if (existingCalcs.add(key)) {
                    savedCalculationDao.insert(
                        SavedCalculationEntity(
                            category = safeCategory,
                            title = safeTitle,
                            summary = calc.summary.trim().take(MAX_SUMMARY_LENGTH),
                            detailJson = calc.detailJson.trim().take(MAX_DETAIL_JSON_LENGTH).ifBlank { "{}" },
                            createdAtEpochMs = calc.createdAtEpochMs,
                        ),
                    )
                    restored++
                }
            }
        }
        for (bom in snapshot.bomItems) {
            val safeProject = bom.projectName.trim().take(MAX_PROJECT_NAME_LENGTH).ifBlank { "Bench Project" }
            val safeRefDes = bom.referenceDesignator.trim().take(MAX_REF_DES_LENGTH).ifBlank { "R1" }
            val safeValue = bom.componentValue.trim().take(MAX_COMPONENT_VALUE_LENGTH)
            if (safeValue.isNotBlank() && isValidTimestamp(bom.createdAtEpochMs)) {
                val key = Triple(safeProject, safeRefDes, bom.createdAtEpochMs)
                if (existingBoms.add(key)) {
                    bomItemDao.insert(
                        BomItemEntity(
                            projectName = safeProject,
                            referenceDesignator = safeRefDes,
                            componentValue = safeValue,
                            packageType = bom.packageType.trim().take(MAX_PACKAGE_TYPE_LENGTH).ifBlank { "0805" },
                            quantity = bom.quantity.coerceIn(1, MAX_BOM_QUANTITY),
                            notes = bom.notes.trim().take(MAX_NOTES_LENGTH),
                            createdAtEpochMs = bom.createdAtEpochMs,
                        ),
                    )
                    restored++
                }
            }
        }
        return restored
    }

    suspend fun saveCalculation(
        category: String,
        title: String,
        summary: String,
        detailJson: String = "{}",
        timestampMs: Long = System.currentTimeMillis(),
    ): Long {
        val safeCategory = category.trim().take(MAX_CATEGORY_LENGTH)
        val safeTitle = title.trim().take(MAX_TITLE_LENGTH)
        if (safeCategory.isBlank() || safeTitle.isBlank()) return -1L
        val safeTimestamp =
            if (isValidTimestamp(timestampMs)) timestampMs else System.currentTimeMillis()
        return savedCalculationDao.insert(
            SavedCalculationEntity(
                category = safeCategory,
                title = safeTitle,
                summary = summary.trim().take(MAX_SUMMARY_LENGTH),
                detailJson = detailJson.trim().take(MAX_DETAIL_JSON_LENGTH).ifBlank { "{}" },
                createdAtEpochMs = safeTimestamp,
            ),
        )
    }

    suspend fun deleteCalculation(id: Long) {
        savedCalculationDao.deleteById(id)
    }

    suspend fun clearCalculations() {
        savedCalculationDao.clearAll()
    }

    suspend fun addBomItem(item: BomItemEntity): Long {
        val safeValue = item.componentValue.trim().take(MAX_COMPONENT_VALUE_LENGTH)
        if (safeValue.isBlank()) return -1L
        val safeTimestamp =
            if (isValidTimestamp(item.createdAtEpochMs)) item.createdAtEpochMs else System.currentTimeMillis()
        return bomItemDao.insert(
            item.copy(
                projectName = item.projectName.trim().take(MAX_PROJECT_NAME_LENGTH).ifBlank { "Bench Project" },
                referenceDesignator = item.referenceDesignator.trim().take(MAX_REF_DES_LENGTH).ifBlank { "R1" },
                componentValue = safeValue,
                packageType = item.packageType.trim().take(MAX_PACKAGE_TYPE_LENGTH).ifBlank { "0805" },
                quantity = item.quantity.coerceIn(1, MAX_BOM_QUANTITY),
                notes = item.notes.trim().take(MAX_NOTES_LENGTH),
                createdAtEpochMs = safeTimestamp,
            ),
        )
    }

    suspend fun deleteBomItem(id: Long) {
        bomItemDao.deleteById(id)
    }

    suspend fun clearBomItems() {
        bomItemDao.clearAll()
    }

    suspend fun clearAllData() {
        runInTransaction {
            savedCalculationDao.clearAll()
            bomItemDao.clearAll()
        }
    }

    private suspend fun <R> runInTransaction(block: suspend () -> R): R = if (database != null) {
        database.withTransaction { block() }
    } else {
        block()
    }

    private fun isValidTimestamp(timestampMs: Long): Boolean = timestampMs in 0L..MAX_VALID_TIMESTAMP_MS

    private companion object {
        const val SUPPORTED_SCHEMA_VERSION = 1
        const val MAX_CATEGORY_LENGTH = 64
        const val MAX_TITLE_LENGTH = 128
        const val MAX_SUMMARY_LENGTH = 256
        const val MAX_DETAIL_JSON_LENGTH = 2048
        const val MAX_PROJECT_NAME_LENGTH = 80
        const val MAX_REF_DES_LENGTH = 24
        const val MAX_COMPONENT_VALUE_LENGTH = 64
        const val MAX_PACKAGE_TYPE_LENGTH = 24
        const val MAX_NOTES_LENGTH = 256
        const val MAX_BOM_QUANTITY = 100_000
        const val MAX_VALID_TIMESTAMP_MS = 4_102_444_800_000L
    }
}
