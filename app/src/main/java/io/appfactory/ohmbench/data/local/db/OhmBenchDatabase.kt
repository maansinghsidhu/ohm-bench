package io.appfactory.ohmbench.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedCalculationEntity::class, BomItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class OhmBenchDatabase : RoomDatabase() {
    abstract fun savedCalculationDao(): SavedCalculationDao

    abstract fun bomItemDao(): BomItemDao

    companion object {
        private const val DATABASE_NAME = "ohm_bench.db"

        fun build(context: Context): OhmBenchDatabase =
            Room
                .databaseBuilder(
                    context.applicationContext,
                    OhmBenchDatabase::class.java,
                    DATABASE_NAME,
                ).build()
    }
}
