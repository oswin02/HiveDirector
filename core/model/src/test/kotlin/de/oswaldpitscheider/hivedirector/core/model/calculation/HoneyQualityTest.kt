package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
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
}
