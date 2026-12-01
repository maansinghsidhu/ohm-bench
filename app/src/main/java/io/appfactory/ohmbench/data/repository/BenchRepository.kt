package io.appfactory.ohmbench.data.repository

import io.appfactory.ohmbench.data.local.db.BomItemDao
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationDao
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import kotlinx.coroutines.flow.Flow

class BenchRepository(
    private val savedCalculationDao: SavedCalculationDao,
    private val bomItemDao: BomItemDao,
) {
    val calculations: Flow<List<SavedCalculationEntity>> = savedCalculationDao.observeAll()
    val bomItems: Flow<List<BomItemEntity>> = bomItemDao.observeAll()

    suspend fun saveCalculation(
        category: String,
        title: String,
        summary: String,
        detailJson: String = "{}",
        timestampMs: Long = System.currentTimeMillis(),
    ): Long =
        savedCalculationDao.insert(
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

    suspend fun addBomItem(item: BomItemEntity): Long =
        bomItemDao.insert(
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
}
