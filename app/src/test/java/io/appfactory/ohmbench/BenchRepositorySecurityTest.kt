package io.appfactory.ohmbench

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.ohmbench.data.export.BackupBomItemDto
import io.appfactory.ohmbench.data.export.BackupCalculationDto
import io.appfactory.ohmbench.data.export.OhmBenchBackupSnapshot
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.OhmBenchDatabase
import io.appfactory.ohmbench.data.repository.BenchRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BenchRepositorySecurityTest {
    private lateinit var db: OhmBenchDatabase
    private lateinit var repo: BenchRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db =
            Room
                .inMemoryDatabaseBuilder(context, OhmBenchDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repo = BenchRepository(db.savedCalculationDao(), db.bomItemDao(), db)
    }

    @After
    fun tearDown() {
        runCatching { db.close() }
    }

    @Test
    fun saveCalculation_boundsOversizedStringsAndRejectsBlankFields() = runBlocking {
        assertEquals(-1L, repo.saveCalculation(category = "   ", title = "Valid", summary = "Summary"))
        assertEquals(-1L, repo.saveCalculation(category = "Resistor", title = "", summary = "Summary"))
        assertTrue(repo.calculations.first().isEmpty())

        val insertedId =
            repo.saveCalculation(
                category = "C".repeat(200),
                title = "T".repeat(300),
                summary = "S".repeat(600),
                detailJson = "J".repeat(5_000),
                timestampMs = -100L,
            )
        assertTrue(insertedId > 0L)
        val saved = repo.calculations.first().single()
        assertEquals(64, saved.category.length)
        assertEquals(128, saved.title.length)
        assertEquals(256, saved.summary.length)
        assertEquals(2048, saved.detailJson.length)
        assertTrue(saved.createdAtEpochMs > 0L)
    }

    @Test
    fun addBomItem_boundsOversizedStringsClampsQuantityAndRejectsBlankValue() = runBlocking {
        val blankId =
            repo.addBomItem(
                BomItemEntity(
                    projectName = "Project",
                    referenceDesignator = "R1",
                    componentValue = "   ",
                    packageType = "0805",
                    quantity = 2,
                    notes = "",
                    createdAtEpochMs = 1_000L,
                ),
            )
        assertEquals(-1L, blankId)

        repo.addBomItem(
            BomItemEntity(
                projectName = "P".repeat(200),
                referenceDesignator = "R".repeat(100),
                componentValue = "V".repeat(200),
                packageType = "K".repeat(100),
                quantity = 9_999_999,
                notes = "N".repeat(600),
                createdAtEpochMs = 2_000L,
            ),
        )
        repo.addBomItem(
            BomItemEntity(
                projectName = "ClampMin",
                referenceDesignator = "R2",
                componentValue = "100 Ω",
                packageType = "0603",
                quantity = -5,
                notes = "",
                createdAtEpochMs = 3_000L,
            ),
        )

        val items = repo.bomItems.first().associateBy { it.createdAtEpochMs }
        val bounded = items.getValue(2_000L)
        assertEquals(80, bounded.projectName.length)
        assertEquals(24, bounded.referenceDesignator.length)
        assertEquals(64, bounded.componentValue.length)
        assertEquals(24, bounded.packageType.length)
        assertEquals(100_000, bounded.quantity)
        assertEquals(256, bounded.notes.length)

        val minClamped = items.getValue(3_000L)
        assertEquals(1, minClamped.quantity)
    }

    @Test
    fun mergeRemoteBackup_rejectsMalformedJsonAndInvalidSchemaAndEntries() = runBlocking {
        assertEquals(0, repo.mergeRemoteBackupJson("{not-valid-json"))
        assertEquals(0, repo.mergeRemoteBackupJson(""))

        val wrongSchema =
            OhmBenchBackupSnapshot(
                schemaVersion = 2,
                calculations = listOf(BackupCalculationDto("Resistor", "10k", "Summary", createdAtEpochMs = 1_000L)),
            )
        assertEquals(0, repo.mergeRemoteBackup(wrongSchema))
        assertTrue(repo.calculations.first().isEmpty())

        val mixedSnapshot =
            OhmBenchBackupSnapshot(
                schemaVersion = 1,
                calculations =
                listOf(
                    BackupCalculationDto("  ", "MissingCat", "S", createdAtEpochMs = 1_000L),
                    BackupCalculationDto("Resistor", "   ", "S", createdAtEpochMs = 1_001L),
                    BackupCalculationDto("Resistor", "BadTs", "S", createdAtEpochMs = -5L),
                    BackupCalculationDto("Resistor", "Valid", "OK", createdAtEpochMs = 5_000L),
                ),
                bomItems =
                listOf(
                    BackupBomItemDto("Proj", "R1", "   ", quantity = 2, createdAtEpochMs = 1_000L),
                    BackupBomItemDto("Proj", "R2", "10k", quantity = 2, createdAtEpochMs = -1L),
                    BackupBomItemDto("Proj", "R3", "4.7k", quantity = 500_000, createdAtEpochMs = 6_000L),
                ),
            )
        val restored = repo.mergeRemoteBackup(mixedSnapshot)
        assertEquals(2, restored)
        assertEquals(1, repo.calculations.first().size)
        assertEquals("Valid", repo.calculations.first().single().title)
        assertEquals(1, repo.bomItems.first().size)
        assertEquals(100_000, repo.bomItems.first().single().quantity)
    }
}
