package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class HoneyQualityTest {

    private val day = LocalDate.of(2025, 7, 1)

    private fun batch(mark: Boolean = true, cls: QualityClass? = null, date: LocalDate = day) =
        HarvestBatch(testMeta(), "L25A01", date, qualityClass = cls, qualityMark = mark)

    private fun analysis(batch: HarvestBatch, date: LocalDate, water: Int? = null, hmf: Int? = null, at: String = "2026-05-01T08:00:00Z") =
        HarvestAnalysis(
            meta = testMeta().copy(updatedAt = Instant.parse(at)),
            batchId = batch.meta.id,
            date = date,
            waterMilli = water,
            hmfMilli = hmf,
        )

    private fun extraction(batch: HarvestBatch, grams: Int, water: Int?) =
        HarvestExtraction(testMeta(), batch.meta.id, day, null, Grams(grams), waterMilli = water)

    @Test
    fun `HQ-04 the latest analysis is the one with the latest date, then the latest change`() {
        val b = batch()
        val older = analysis(b, day)
        val newer = analysis(b, day.plusDays(3), at = "2026-05-01T08:00:00Z")
        val sameDayLater = analysis(b, day.plusDays(3), at = "2026-05-02T08:00:00Z")
        val deleted = analysis(b, day.plusDays(9)).let { it.copy(meta = it.meta.delete(Instant.parse("2026-06-01T00:00:00Z"), TEST_DEVICE)) }

        assertEquals(sameDayLater, HoneyQuality.latest(listOf(older, newer, sameDayLater, deleted)))
        assertNull(HoneyQuality.latest(emptyList()))
    }

    @Test
    fun `HQ-04 the verdict of an analysis counts the values outside the limits for the class and the mark`() {
        val b = batch(cls = QualityClass.BLOSSOM)
        val a = analysis(b, day, water = 19_000, hmf = 20_000)

        assertEquals(2, HoneyQuality.outsideLimits(a, b))
        assertEquals(0, HoneyQuality.outsideLimits(a, b.copy(qualityMark = false)))
        assertEquals(1, HoneyQuality.outsideLimits(a, b.copy(qualityClass = QualityClass.HEATHER)))
    }

    @Test
    fun `HQ-05 a batch with the mark and no analysis in its year shows a hint`() {
        val b = batch()
        val today = LocalDate.of(2026, 3, 1)

        assertTrue(HoneyQuality.analysisMissing(b, emptyList(), today))
        assertTrue(HoneyQuality.analysisMissing(b, listOf(analysis(b, LocalDate.of(2026, 1, 10))), today))
        assertFalse(HoneyQuality.analysisMissing(b, listOf(analysis(b, LocalDate.of(2025, 12, 31))), today))
        assertFalse(HoneyQuality.analysisMissing(batch(mark = false), emptyList(), today))
    }

    @Test
    fun `HQ-05 the hint waits until 1 October for a batch of the current year`() {
        val b = batch(date = LocalDate.of(2026, 6, 1))

        assertFalse(HoneyQuality.analysisMissing(b, emptyList(), LocalDate.of(2026, 9, 30)))
        assertTrue(HoneyQuality.analysisMissing(b, emptyList(), LocalDate.of(2026, 10, 1)))
    }

    @Test
    fun `HQ-19 the mean water content is weighted by the amounts`() {
        val b = batch()
        val mean = HoneyQuality.meanWater(listOf(extraction(b, 30_000, 17_000), extraction(b, 10_000, 19_000)))

        assertEquals(17_500, mean)
    }

    @Test
    fun `HQ-19 no mean with one extraction or a missing value`() {
        val b = batch()

        assertNull(HoneyQuality.meanWater(listOf(extraction(b, 30_000, 17_000))))
        assertNull(HoneyQuality.meanWater(listOf(extraction(b, 30_000, 17_000), extraction(b, 10_000, null))))
        assertNull(HoneyQuality.meanWater(emptyList()))
    }

    @Test
    fun `HQ-18 a water content is judged by the water limit of the batch`() {
        assertEquals(Verdict.TOO_HIGH, HoneyQuality.waterVerdict(18_600, batch(cls = QualityClass.BLOSSOM)))
        assertEquals(Verdict.WITHIN, HoneyQuality.waterVerdict(18_600, batch(cls = QualityClass.HEATHER)))
        assertEquals(Verdict.WITHIN, HoneyQuality.waterVerdict(19_900, batch(mark = false)))
        assertEquals(Verdict.TOO_HIGH, HoneyQuality.waterVerdict(20_100, batch(mark = false)))
    }

    private fun filling(batch: HarvestBatch, from: Int?, to: Int?, deleted: Boolean = false) =
        HarvestFilling(testMeta().let { if (deleted) it.delete(Instant.parse("2026-06-01T00:00:00Z"), TEST_DEVICE) else it }, batch.meta.id, day, 10, from, to)

    @Test
    fun `HQ-08 the fillings that share label numbers with another live filling are found`() {
        val b = batch()
        val other = filling(b, 100, 140)
        val mine = filling(b, 141, 180)

        assertEquals(emptyList<HarvestFilling>(), HoneyQuality.labelOverlaps(mine, listOf(mine, other)))
        assertEquals(listOf(other), HoneyQuality.labelOverlaps(mine.copy(labelFrom = 140, labelTo = 150), listOf(mine, other)))
        assertEquals(listOf(other), HoneyQuality.labelOverlaps(filling(b, 90, 100), listOf(other)))
        assertEquals(listOf(other), HoneyQuality.labelOverlaps(filling(b, 110, 120), listOf(other)))
        assertEquals(emptyList<HarvestFilling>(), HoneyQuality.labelOverlaps(filling(b, 141, 150), listOf(other)))
    }

    @Test
    fun `HQ-08 deleted fillings and fillings without label numbers overlap nothing`() {
        val b = batch()
        val gone = filling(b, 100, 140, deleted = true)
        val unnumbered = filling(b, null, null)

        assertEquals(emptyList<HarvestFilling>(), HoneyQuality.labelOverlaps(filling(b, 100, 140), listOf(gone, unnumbered)))
        assertEquals(emptyList<HarvestFilling>(), HoneyQuality.labelOverlaps(unnumbered, listOf(filling(b, 1, 500))))
    }

    private fun liquefaction(batch: HarvestBatch, celsius: Int, deleted: Boolean = false) =
        HarvestLiquefaction(testMeta().let { if (deleted) it.delete(Instant.parse("2026-06-01T00:00:00Z"), TEST_DEVICE) else it }, batch.meta.id, day, celsius)

    @Test
    fun `HQ-09 a batch with the mark is flagged when the honey was heated above 40 degrees`() {
        val b = batch()

        assertTrue(HoneyQuality.heatedTooHigh(b, listOf(liquefaction(b, 41))))
        assertFalse(HoneyQuality.heatedTooHigh(b, listOf(liquefaction(b, 40), liquefaction(b, 25))))
        assertFalse(HoneyQuality.heatedTooHigh(b, listOf(liquefaction(b, 60, deleted = true))))
        assertFalse(HoneyQuality.heatedTooHigh(batch(mark = false), listOf(liquefaction(b, 60))))
        assertTrue(HoneyQuality.aboveHeatLimit(41))
        assertFalse(HoneyQuality.aboveHeatLimit(40))
    }

    private fun extraction(batch: HarvestBatch, date: LocalDate) = HarvestExtraction(testMeta(), batch.meta.id, date, null, Grams(10_000))

    @Test
    fun `HQ-10 honey of the mark that waits in its container for more than two years is flagged`() {
        val b = batch(date = LocalDate.of(2024, 7, 1)).copy(containerId = java.util.UUID(0, 5))
        val today = LocalDate.of(2026, 7, 2)

        assertTrue(HoneyQuality.storedTooLong(b, emptyList(), today))
        assertFalse(HoneyQuality.storedTooLong(b, emptyList(), LocalDate.of(2026, 7, 1)))
    }

    @Test
    fun `HQ-10 the oldest extraction counts, not the date of the batch`() {
        val b = batch(date = LocalDate.of(2026, 1, 1)).copy(containerId = java.util.UUID(0, 5))
        val today = LocalDate.of(2026, 7, 2)

        assertTrue(HoneyQuality.storedTooLong(b, listOf(extraction(b, LocalDate.of(2024, 6, 1)), extraction(b, LocalDate.of(2026, 3, 1))), today))
        assertFalse(HoneyQuality.storedTooLong(b, listOf(extraction(b, LocalDate.of(2025, 6, 1))), today))
    }

    @Test
    fun `HQ-10 no hint without the mark, without a container or for an emptied container`() {
        val old = LocalDate.of(2020, 1, 1)
        val today = LocalDate.of(2026, 7, 2)
        val container = java.util.UUID(0, 5)

        assertFalse(HoneyQuality.storedTooLong(batch(mark = false, date = old).copy(containerId = container), emptyList(), today))
        assertFalse(HoneyQuality.storedTooLong(batch(date = old), emptyList(), today))
        assertFalse(HoneyQuality.storedTooLong(batch(date = old).copy(containerId = container, emptiedOn = LocalDate.of(2021, 1, 1)), emptyList(), today))
    }
}
