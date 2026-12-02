package io.appfactory.ohmbench.data.repository

import io.appfactory.ohmbench.data.export.BackupCodec
import io.appfactory.ohmbench.data.export.OhmBenchBackupSnapshot
import io.appfactory.ohmbench.data.local.db.BomItemDao
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationDao
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BenchRepository(
    private val savedCalculationDao: SavedCalculationDao,
    private val bomItemDao: BomItemDao,
) {
    val calculations: Flow<List<SavedCalculationEntity>> = savedCalculationDao.observeAll()
    val bomItems: Flow<List<BomItemEntity>> = bomItemDao.observeAll()

    suspend fun snapshot(): OhmBenchBackupSnapshot = BackupCodec.fromEntities(
        calculations = calculations.first(),
        bomItems = bomItems.first(),
    )

    suspend fun mergeRemoteBackup(snapshot: OhmBenchBackupSnapshot): Int {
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
            val key = Triple(calc.category, calc.title, calc.createdAtEpochMs)
            if (existingCalcs.add(key)) {
                savedCalculationDao.insert(
                    SavedCalculationEntity(
                        category = calc.category.take(64),
                        title = calc.title.take(128),
                        summary = calc.summary.take(256),
                        detailJson = calc.detailJson.take(2048),
                        createdAtEpochMs = calc.createdAtEpochMs,
                    ),
                )
                restored++
            }
        }
        for (bom in snapshot.bomItems) {
            val key = Triple(bom.projectName, bom.referenceDesignator, bom.createdAtEpochMs)
            if (existingBoms.add(key) && bom.componentValue.isNotBlank()) {
                addBomItem(
                    BomItemEntity(
                        projectName = bom.projectName.take(80),
                        referenceDesignator = bom.referenceDesignator.take(24),
                        componentValue = bom.componentValue.take(64),
                        packageType = bom.packageType.take(24),
                        quantity = bom.quantity.coerceIn(1, 100_000),
                        notes = bom.notes.take(256),
                        createdAtEpochMs = bom.createdAtEpochMs,
                    ),
                )
                restored++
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
    ): Long = savedCalculationDao.insert(
        SavedCalculationEntity(
            category = category,
            title = title,
            summary = summary,
            detailJson = detailJson,
            createdAtEpochMs = timestampMs,
        ),
    )

    suspend fun deleteCalculation(id: Long) {
        savedCalculationDao.deleteById(id)
    }

    suspend fun clearCalculations() {
        savedCalculationDao.clearAll()
    }

    suspend fun addBomItem(item: BomItemEntity): Long = bomItemDao.insert(
        item.copy(
            projectName = item.projectName.trim().ifBlank { "Bench Project" },
            referenceDesignator = item.referenceDesignator.trim().ifBlank { "R1" },
            componentValue = item.componentValue.trim(),
            packageType = item.packageType.trim().ifBlank { "0805" },
            quantity = item.quantity.coerceAtLeast(1),
            notes = item.notes.trim(),
        ),
    )

    suspend fun deleteBomItem(id: Long) {
        bomItemDao.deleteById(id)
    }

    suspend fun clearBomItems() {
        bomItemDao.clearAll()
    }

    suspend fun clearAllData() {
        savedCalculationDao.clearAll()
        bomItemDao.clearAll()
    }
}
