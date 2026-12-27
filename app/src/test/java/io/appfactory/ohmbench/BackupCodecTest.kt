package io.appfactory.ohmbench

import io.appfactory.ohmbench.data.export.BackupCodec
import io.appfactory.ohmbench.data.local.db.BomItemEntity
import io.appfactory.ohmbench.data.local.db.SavedCalculationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    @Test
    fun fromEntities_mapsCalculationsAndBomItems() {
        val calculations =
            listOf(
                SavedCalculationEntity(
                    id = 42L,
                    category = "Resistor",
                    title = "10 kΩ ±5%",
                    summary = "Brown • Black • Orange • Gold",
                    detailJson = """{"ohms":10000,"tolerance":5.0}""",
                    createdAtEpochMs = 1_700_000_000_100L,
                ),
            )
        val bomItems =
            listOf(
                BomItemEntity(
                    id = 7L,
                    projectName = "555 Blinker",
                    referenceDesignator = "R1",
                    componentValue = "10 kΩ 1%",
                    packageType = "0805",
                    quantity = 4,
                    notes = "Yageo RC0805",
                    createdAtEpochMs = 1_700_000_000_200L,
                ),
            )

        val snapshot =
            BackupCodec.fromEntities(
                calculations = calculations,
                bomItems = bomItems,
                exportedAtEpochMs = 1_700_000_001_000L,
            )

        assertEquals(1, snapshot.schemaVersion)
        assertEquals(1_700_000_001_000L, snapshot.exportedAtEpochMs)
        assertEquals(1, snapshot.calculations.size)
        assertEquals("Resistor", snapshot.calculations.first().category)
        assertEquals("10 kΩ ±5%", snapshot.calculations.first().title)
        assertEquals("Brown • Black • Orange • Gold", snapshot.calculations.first().summary)
        assertEquals("""{"ohms":10000,"tolerance":5.0}""", snapshot.calculations.first().detailJson)
        assertEquals(1_700_000_000_100L, snapshot.calculations.first().createdAtEpochMs)

        assertEquals(1, snapshot.bomItems.size)
        assertEquals("555 Blinker", snapshot.bomItems.first().projectName)
        assertEquals("R1", snapshot.bomItems.first().referenceDesignator)
        assertEquals("10 kΩ 1%", snapshot.bomItems.first().componentValue)
        assertEquals("0805", snapshot.bomItems.first().packageType)
        assertEquals(4, snapshot.bomItems.first().quantity)
        assertEquals("Yageo RC0805", snapshot.bomItems.first().notes)
        assertEquals(1_700_000_000_200L, snapshot.bomItems.first().createdAtEpochMs)
    }

    @Test
    fun encodeAndDecode_roundtrip_preservesCalculationsAndBomItems() {
        val calculations =
            listOf(
                SavedCalculationEntity(
                    id = 1L,
                    category = "SMD",
                    title = "4.7 kΩ (472)",
                    summary = "3-Digit standard code",
                    detailJson = """{"code":"472","ohms":4700}""",
                    createdAtEpochMs = 1_700_000_001_100L,
                ),
                SavedCalculationEntity(
                    id = 2L,
                    category = "Divider",
                    title = "5V -> 3.3V",
                    summary = "R1=1.8 kΩ, R2=3.6 kΩ",
                    detailJson = """{"vin":5.0,"vout":3.333}""",
                    createdAtEpochMs = 1_700_000_001_200L,
                ),
            )
        val bomItems =
            listOf(
                BomItemEntity(
                    id = 10L,
                    projectName = "Buck Regulator",
                    referenceDesignator = "R_FB1",
                    componentValue = "100 kΩ 1%",
                    packageType = "0603",
                    quantity = 2,
                    notes = "Top feedback",
                    createdAtEpochMs = 1_700_000_001_300L,
                ),
                BomItemEntity(
                    id = 11L,
                    projectName = "Buck Regulator",
                    referenceDesignator = "C_IN",
                    componentValue = "10 µF 25V",
                    packageType = "1206",
                    quantity = 1,
                    notes = "X7R ceramic",
                    createdAtEpochMs = 1_700_000_001_400L,
                ),
            )

        val snapshot =
            BackupCodec.fromEntities(
                calculations = calculations,
                bomItems = bomItems,
                exportedAtEpochMs = 1_700_000_002_000L,
            )

        val encoded = BackupCodec.encode(snapshot)
        val decoded = BackupCodec.decode(encoded)

        assertEquals(snapshot, decoded)
    }

    @Test
    fun encodeAndDecode_emptySnapshot_roundtripsCleanly() {
        val empty =
            BackupCodec.fromEntities(
                calculations = emptyList(),
                bomItems = emptyList(),
                exportedAtEpochMs = 123_456L,
            )

        val decoded = BackupCodec.decode(BackupCodec.encode(empty))

        assertEquals(empty, decoded)
        assertTrue(decoded.calculations.isEmpty())
        assertTrue(decoded.bomItems.isEmpty())
    }

    @Test
    fun decode_withUnknownJsonKeys_ignoresExtrasAndAppliesDefaults() {
        val rawJson =
            """
            {
              "schemaVersion": 2,
              "exportedAtEpochMs": 1710000000000,
              "unknownTopLevel": "future-metadata",
              "calculations": [
                {
                  "category": "LED",
                  "title": "330 Ω E24",
                  "summary": "5V supply, 2V red LED @ 10mA",
                  "extraCalcField": 99
                }
              ],
              "bomItems": [
                {
                  "projectName": "Status Panel",
                  "referenceDesignator": "R2",
                  "componentValue": "330 Ω",
                  "futureBomTag": true
                }
              ]
            }
            """.trimIndent()

        val decoded = BackupCodec.decode(rawJson)

        assertEquals(2, decoded.schemaVersion)
        assertEquals(1_710_000_000_000L, decoded.exportedAtEpochMs)
        assertEquals(1, decoded.calculations.size)
        assertEquals("LED", decoded.calculations.first().category)
        assertEquals("{}", decoded.calculations.first().detailJson)
        assertEquals(0L, decoded.calculations.first().createdAtEpochMs)

        assertEquals(1, decoded.bomItems.size)
        assertEquals("Status Panel", decoded.bomItems.first().projectName)
        assertEquals("R2", decoded.bomItems.first().referenceDesignator)
        assertEquals("330 Ω", decoded.bomItems.first().componentValue)
        assertEquals("0805", decoded.bomItems.first().packageType)
        assertEquals(1, decoded.bomItems.first().quantity)
        assertEquals("", decoded.bomItems.first().notes)
    }

    @Test
    fun decodeOrNull_rejectsOversizedJsonPayload() {
        val oversized = "{" + "\"x\":\"" + "a".repeat(520_000) + "\"}"
        assertEquals(null, BackupCodec.decodeOrNull(oversized))
    }
}
