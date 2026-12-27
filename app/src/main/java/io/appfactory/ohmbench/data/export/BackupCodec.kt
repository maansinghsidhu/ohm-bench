package io.appfactory.ohmbench.data.export

import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupCalculationDto(
    val category: String,
    val title: String,
    val summary: String,
    val detailJson: String = "{}",
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class BackupBomItemDto(
    val projectName: String,
    val referenceDesignator: String,
    val componentValue: String,
    val packageType: String = "0805",
    val quantity: Int = 1,
    val notes: String = "",
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class OhmBenchBackupSnapshot(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val calculations: List<BackupCalculationDto> = emptyList(),
    val bomItems: List<BackupBomItemDto> = emptyList(),
)

object BackupCodec {
    private const val MAX_BACKUP_JSON_CHARS = 512_000
    const val MAX_BACKUP_ITEMS = 2_000

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun fromEntities(
        calculations: List<SavedCalculationEntity>,
        bomItems: List<BomItemEntity>,
        exportedAtEpochMs: Long = System.currentTimeMillis(),
    ): OhmBenchBackupSnapshot = OhmBenchBackupSnapshot(
        schemaVersion = 1,
        exportedAtEpochMs = exportedAtEpochMs,
        calculations =
        calculations.take(MAX_BACKUP_ITEMS).map {
            BackupCalculationDto(
                category = it.category,
                title = it.title,
                summary = it.summary,
                detailJson = it.detailJson,
                createdAtEpochMs = it.createdAtEpochMs,
            )
        },
        bomItems =
        bomItems.take(MAX_BACKUP_ITEMS).map {
            BackupBomItemDto(
                projectName = it.projectName,
                referenceDesignator = it.referenceDesignator,
                componentValue = it.componentValue,
                packageType = it.packageType,
                quantity = it.quantity,
                notes = it.notes,
                createdAtEpochMs = it.createdAtEpochMs,
            )
        },
    )

    fun encode(snapshot: OhmBenchBackupSnapshot): String = json.encodeToString(snapshot)

    fun decode(rawJson: String): OhmBenchBackupSnapshot = json.decodeFromString(rawJson)

    fun decodeOrNull(rawJson: String): OhmBenchBackupSnapshot? {
        if (rawJson.isBlank() || rawJson.length > MAX_BACKUP_JSON_CHARS) return null
        return try {
            val parsed = decode(rawJson)
            if (parsed.calculations.size > MAX_BACKUP_ITEMS || parsed.bomItems.size > MAX_BACKUP_ITEMS) {
                parsed.copy(
                    calculations = parsed.calculations.take(MAX_BACKUP_ITEMS),
                    bomItems = parsed.bomItems.take(MAX_BACKUP_ITEMS),
                )
            } else {
                parsed
            }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
