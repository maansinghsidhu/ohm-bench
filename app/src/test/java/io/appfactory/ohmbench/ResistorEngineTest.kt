package io.appfactory.ohmbench

import io.appfactory.ohmbench.domain.engine.ResistorEngine
import io.appfactory.ohmbench.domain.model.BandCount
import io.appfactory.ohmbench.domain.model.ESeries
import io.appfactory.ohmbench.domain.model.ResistorColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ResistorEngineTest {
    @Test
    fun decode_fourBandDefault_returnsTenKilohmsFivePercent() {
        val bands = ResistorEngine.defaultBands(BandCount.FOUR)
        val result = ResistorEngine.decode(BandCount.FOUR, bands)

        assertEquals(10_000.0, result.ohms, 1e-6)
        assertEquals(5.0, result.tolerancePercent, 1e-6)
        assertEquals(9_500.0, result.minOhms, 1e-6)
        assertEquals(10_500.0, result.maxOhms, 1e-6)
        assertNull(result.tempCoPpm)
        assertEquals(10_000.0, result.nearestE12.standardOhms, 1e-6)
    }

    @Test
    fun decode_fourBandSubOhm_computesFractionalOhms() {
        val bands =
            listOf(
                ResistorColor.RED,
                ResistorColor.RED,
                ResistorColor.GOLD,
                ResistorColor.SILVER,
            )
        val result = ResistorEngine.decode(BandCount.FOUR, bands)

        assertEquals(2.2, result.ohms, 1e-6)
        assertEquals(10.0, result.tolerancePercent, 1e-6)
        assertEquals(1.98, result.minOhms, 1e-6)
        assertEquals(2.42, result.maxOhms, 1e-6)
    }

    @Test
    fun decode_fiveBand_returnsThreeSignificantDigits() {
        val bands =
            listOf(
                ResistorColor.YELLOW,
                ResistorColor.VIOLET,
                ResistorColor.BLACK,
                ResistorColor.BROWN,
                ResistorColor.BROWN,
            )
        val result = ResistorEngine.decode(BandCount.FIVE, bands)

        assertEquals(4_700.0, result.ohms, 1e-6)
        assertEquals(1.0, result.tolerancePercent, 1e-6)
        assertEquals(4_653.0, result.minOhms, 1e-6)
        assertEquals(4_747.0, result.maxOhms, 1e-6)
        assertNull(result.tempCoPpm)
    }

    @Test
    fun decode_sixBand_includesTempCoPpm() {
        val bands =
            listOf(
                ResistorColor.RED,
                ResistorColor.VIOLET,
                ResistorColor.GREEN,
                ResistorColor.ORANGE,
                ResistorColor.GREEN,
                ResistorColor.BLUE,
            )
        val result = ResistorEngine.decode(BandCount.SIX, bands)

        assertEquals(275_000.0, result.ohms, 1e-6)
        assertEquals(0.5, result.tolerancePercent, 1e-6)
        assertEquals(10, result.tempCoPpm)
    }

    @Test
    fun decode_wrongBandCount_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException::class.java) {
            ResistorEngine.decode(
                BandCount.FOUR,
                listOf(ResistorColor.BROWN, ResistorColor.BLACK),
            )
        }
    }

    @Test
    fun encodeFromOhms_roundTripsFourFiveAndSixBands() {
        val fourBands = ResistorEngine.encodeFromOhms(4_700.0, BandCount.FOUR)
        assertNotNull(fourBands)
        assertEquals(
            listOf(ResistorColor.YELLOW, ResistorColor.VIOLET, ResistorColor.RED, ResistorColor.GOLD),
            fourBands,
        )
        assertEquals(4_700.0, ResistorEngine.decode(BandCount.FOUR, fourBands!!).ohms, 1e-6)

        val fiveBands = ResistorEngine.encodeFromOhms(4_750.0, BandCount.FIVE, ResistorColor.BROWN)
        assertNotNull(fiveBands)
        assertEquals(4_750.0, ResistorEngine.decode(BandCount.FIVE, fiveBands!!).ohms, 1e-6)

        val sixBands =
            ResistorEngine.encodeFromOhms(
                targetOhms = 10_000.0,
                bandCount = BandCount.SIX,
                toleranceColor = ResistorColor.BROWN,
                tempCoColor = ResistorColor.BLUE,
            )
        assertNotNull(sixBands)
        val decodedSix = ResistorEngine.decode(BandCount.SIX, sixBands!!)
        assertEquals(10_000.0, decodedSix.ohms, 1e-6)
        assertEquals(10, decodedSix.tempCoPpm)
    }

    @Test
    fun encodeFromOhms_handlesLowerAndUpperBounds() {
        val minFour = ResistorEngine.encodeFromOhms(0.1, BandCount.FOUR)
        assertNotNull(minFour)
        assertEquals(0.1, ResistorEngine.decode(BandCount.FOUR, minFour!!).ohms, 1e-6)

        val maxFour = ResistorEngine.encodeFromOhms(99_000_000_000.0, BandCount.FOUR)
        assertNotNull(maxFour)
        assertEquals(99_000_000_000.0, ResistorEngine.decode(BandCount.FOUR, maxFour!!).ohms, 1.0)

        val maxFive = ResistorEngine.encodeFromOhms(999_000_000_000.0, BandCount.FIVE)
        assertNotNull(maxFive)
        assertEquals(999_000_000_000.0, ResistorEngine.decode(BandCount.FIVE, maxFive!!).ohms, 1.0)
    }

    @Test
    fun encodeFromOhms_invalidOrOutOfRange_returnsNull() {
        assertNull(ResistorEngine.encodeFromOhms(0.0, BandCount.FOUR))
        assertNull(ResistorEngine.encodeFromOhms(0.09, BandCount.FOUR))
        assertNull(ResistorEngine.encodeFromOhms(-47.0, BandCount.FOUR))
        assertNull(ResistorEngine.encodeFromOhms(1_000_000_000_000.0, BandCount.FIVE))
        assertNull(ResistorEngine.encodeFromOhms(Double.NaN, BandCount.FOUR))
        assertNull(ResistorEngine.encodeFromOhms(Double.POSITIVE_INFINITY, BandCount.FOUR))
        assertNull(ResistorEngine.encodeFromOhms(0.1, BandCount.FIVE))
    }

    @Test
    fun findNearestStandard_matchesE12E24E96AndDecadeBoundary() {
        val e12 = ResistorEngine.findNearestStandard(5_000.0, ESeries.E12)
        assertEquals(4_700.0, e12.standardOhms, 1e-6)
        assertEquals(6.0, e12.errorPercent, 1e-3)

        val e24 = ResistorEngine.findNearestStandard(5_000.0, ESeries.E24)
        assertEquals(5_100.0, e24.standardOhms, 1e-6)
        assertEquals(2.0, e24.errorPercent, 1e-3)

        val e96 = ResistorEngine.findNearestStandard(5_000.0, ESeries.E96)
        assertEquals(4_990.0, e96.standardOhms, 1e-6)
        assertEquals(0.2, e96.errorPercent, 1e-3)

        val crossDecade = ResistorEngine.findNearestStandard(990.0, ESeries.E12)
        assertEquals(1_000.0, crossDecade.standardOhms, 1e-6)
    }

    @Test
    fun findNearestStandard_invalidOhms_returnsZeroMatch() {
        val zeroMatch = ResistorEngine.findNearestStandard(0.0, ESeries.E24)
        assertEquals(0.0, zeroMatch.standardOhms, 1e-6)
        assertEquals(0.0, zeroMatch.errorPercent, 1e-6)

        val nanMatch = ResistorEngine.findNearestStandard(Double.NaN, ESeries.E96)
        assertEquals(0.0, nanMatch.standardOhms, 1e-6)

        val negativeMatch = ResistorEngine.findNearestStandard(-10.0, ESeries.E12)
        assertEquals(0.0, negativeMatch.standardOhms, 1e-6)
    }

    @Test
    fun validColorsForBand_excludesBlackOnFirstDigitAndProvidesRoleLabels() {
        val firstDigit = ResistorEngine.validColorsForBand(BandCount.FOUR, 0)
        assertFalse(firstDigit.contains(ResistorColor.BLACK))
        assertFalse(firstDigit.contains(ResistorColor.GOLD))
        assertTrue(firstDigit.contains(ResistorColor.BROWN))

        val sixBandTemp = ResistorEngine.validColorsForBand(BandCount.SIX, 5)
        assertTrue(sixBandTemp.all { it.tempCoPpm != null })
        assertEquals("Temp Coeff", ResistorEngine.bandRoleLabel(BandCount.SIX, 5))
    }
}
