package io.appfactory.ohmbench.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_calculations")
data class SavedCalculationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String,
    val title: String,
    val summary: String,
    val detailJson: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "bom_items")
data class BomItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectName: String,
    val referenceDesignator: String,
    val componentValue: String,
    val packageType: String,
    val quantity: Int,
    val notes: String,
    val createdAtEpochMs: Long,
)
