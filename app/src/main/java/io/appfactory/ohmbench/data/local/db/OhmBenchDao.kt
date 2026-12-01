package io.appfactory.ohmbench.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedCalculationDao {
    @Query("SELECT * FROM saved_calculations ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedCalculationEntity>>

    @Insert
    suspend fun insert(entity: SavedCalculationEntity): Long

    @Query("DELETE FROM saved_calculations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_calculations")
    suspend fun clearAll()
}

@Dao
interface BomItemDao {
    @Query("SELECT * FROM bom_items ORDER BY projectName ASC, referenceDesignator ASC")
    fun observeAll(): Flow<List<BomItemEntity>>

    @Insert
    suspend fun insert(item: BomItemEntity): Long

    @Query("DELETE FROM bom_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bom_items")
    suspend fun clearAll()
}
