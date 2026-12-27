package io.appfactory.ohmbench.data.repository

import androidx.room.withTransaction
import io.appfactory.ohmbench.data.export.BackupBomItemDto
import io.appfactory.ohmbench.data.export.BackupCalculationDto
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
        return runInDatabaseTransaction(database) {
            mergeSnapshotInTransaction(savedCalculationDao, bomItemDao, snapshot)
        }
    }

    suspend fun saveCalculation(
        category: String,
        title: String,
        summary: String,
        detailJson: String = "{}",
        timestampMs: Long = System.currentTimeMillis(),
    ): Long {
        val entity = sanitizeCalculationEntity(category, title, summary, detailJson, timestampMs) ?: return -1L
        return savedCalculationDao.insert(entity)
    }

    suspend fun deleteCalculation(id: Long) {
        savedCalculationDao.deleteById(id)
    }

    suspend fun clearCalculations() {
        savedCalculationDao.clearAll()
    }

    suspend fun addBomItem(item: BomItemEntity): Long {
        val sanitized = sanitizeBomItemEntity(item) ?: return -1L
        return bomItemDao.insert(sanitized)
    }

    suspend fun deleteBomItem(id: Long) {
        bomItemDao.deleteById(id)
    }

    suspend fun clearBomItems() {
        bomItemDao.clearAll()
    }

    suspend fun clearAllData() {
        runInDatabaseTransaction(database) {
            savedCalculationDao.clearAll()
            bomItemDao.clearAll()
        }
    }
}

private const val SUPPORTED_SCHEMA_VERSION = 1
private const val MAX_CATEGORY_LENGTH = 64
private const val MAX_TITLE_LENGTH = 128
private const val MAX_SUMMARY_LENGTH = 256
private const val MAX_DETAIL_JSON_LENGTH = 2048
private const val MAX_PROJECT_NAME_LENGTH = 80
private const val MAX_REF_DES_LENGTH = 24
private const val MAX_COMPONENT_VALUE_LENGTH = 64
private const val MAX_PACKAGE_TYPE_LENGTH = 24
private const val MAX_NOTES_LENGTH = 256
private const val MAX_BOM_QUANTITY = 100_000
private const val MAX_VALID_TIMESTAMP_MS = 4_102_444_800_000L

private suspend fun <R> runInDatabaseTransaction(database: OhmBenchDatabase?, block: suspend () -> R): R =
    if (database != null) {
        database.withTransaction { block() }
    } else {
        block()
    }

private suspend fun mergeSnapshotInTransaction(
    savedCalculationDao: SavedCalculationDao,
    bomItemDao: BomItemDao,
    snapshot: OhmBenchBackupSnapshot,
): Int {
    val existingCalcs =
        savedCalculationDao
            .observeAll()
            .first()
            .map { Triple(it.category, it.title, it.createdAtEpochMs) }
            .toHashSet()
    val existingBoms =
        bomItemDao
            .observeAll()
            .first()
            .map { Triple(it.projectName, it.referenceDesignator, it.createdAtEpochMs) }
            .toHashSet()

    val restoredCalcs =
        mergeCalculations(savedCalculationDao, existingCalcs, snapshot.calculations.take(BackupCodec.MAX_BACKUP_ITEMS))
    val restoredBoms =
        mergeBomItems(bomItemDao, existingBoms, snapshot.bomItems.take(BackupCodec.MAX_BACKUP_ITEMS))
    return restoredCalcs + restoredBoms
}

private suspend fun mergeCalculations(
    dao: SavedCalculationDao,
    existing: MutableSet<Triple<String, String, Long>>,
    incoming: List<BackupCalculationDto>,
): Int {
    val validEntities =
        incoming
            .asSequence()
            .filter { isValidTimestamp(it.createdAtEpochMs) }
            .mapNotNull { calc ->
                sanitizeCalculationEntity(
                    category = calc.category,
                    title = calc.title,
                    summary = calc.summary,
                    detailJson = calc.detailJson,
                    timestampMs = calc.createdAtEpochMs,
                )
            }
            .toList()
    var restored = 0
    for (entity in validEntities) {
        val key = Triple(entity.category, entity.title, entity.createdAtEpochMs)
        if (existing.add(key)) {
            dao.insert(entity)
            restored++
        }
    }
    return restored
}

private suspend fun mergeBomItems(
    dao: BomItemDao,
    existing: MutableSet<Triple<String, String, Long>>,
    incoming: List<BackupBomItemDto>,
): Int {
    val validEntities =
        incoming
            .asSequence()
            .filter { isValidTimestamp(it.createdAtEpochMs) }
            .mapNotNull { bom ->
                sanitizeBomItemEntity(
                    BomItemEntity(
                        projectName = bom.projectName,
                        referenceDesignator = bom.referenceDesignator,
                        componentValue = bom.componentValue,
                        packageType = bom.packageType,
                        quantity = bom.quantity,
                        notes = bom.notes,
                        createdAtEpochMs = bom.createdAtEpochMs,
                    ),
                )
            }
            .toList()
    var restored = 0
    for (entity in validEntities) {
        val key = Triple(entity.projectName, entity.referenceDesignator, entity.createdAtEpochMs)
        if (existing.add(key)) {
            dao.insert(entity)
            restored++
        }
    }
    return restored
}

private fun isValidTimestamp(timestampMs: Long): Boolean = timestampMs in 0L..MAX_VALID_TIMESTAMP_MS

private fun sanitizeCalculationEntity(
    category: String,
    title: String,
    summary: String,
    detailJson: String,
    timestampMs: Long,
): SavedCalculationEntity? {
    val safeCategory = category.trim().take(MAX_CATEGORY_LENGTH)
    val safeTitle = title.trim().take(MAX_TITLE_LENGTH)
    if (safeCategory.isBlank() || safeTitle.isBlank()) return null
    val safeTimestamp = if (isValidTimestamp(timestampMs)) timestampMs else System.currentTimeMillis()
    return SavedCalculationEntity(
        category = safeCategory,
        title = safeTitle,
        summary = summary.trim().take(MAX_SUMMARY_LENGTH),
        detailJson = detailJson.trim().take(MAX_DETAIL_JSON_LENGTH).ifBlank { "{}" },
        createdAtEpochMs = safeTimestamp,
    )
}

private fun sanitizeBomItemEntity(item: BomItemEntity): BomItemEntity? {
    val safeValue = item.componentValue.trim().take(MAX_COMPONENT_VALUE_LENGTH)
    if (safeValue.isBlank()) return null
    val safeTimestamp =
        if (isValidTimestamp(item.createdAtEpochMs)) item.createdAtEpochMs else System.currentTimeMillis()
    return item.copy(
        projectName = item.projectName.trim().take(MAX_PROJECT_NAME_LENGTH).ifBlank { "Bench Project" },
        referenceDesignator = item.referenceDesignator.trim().take(MAX_REF_DES_LENGTH).ifBlank { "R1" },
        componentValue = safeValue,
        packageType = item.packageType.trim().take(MAX_PACKAGE_TYPE_LENGTH).ifBlank { "0805" },
        quantity = item.quantity.coerceIn(1, MAX_BOM_QUANTITY),
        notes = item.notes.trim().take(MAX_NOTES_LENGTH),
        createdAtEpochMs = safeTimestamp,
    )
}
