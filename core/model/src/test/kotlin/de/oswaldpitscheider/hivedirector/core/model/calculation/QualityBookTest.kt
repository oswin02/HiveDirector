package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// HQ-11: what the operation book of a year holds.
class QualityBookTest {

    private val batch = SyncFixtures.batch // 2026-07-01, heather, mark
    private val extraction = SyncFixtures.extraction // 2026-07-12, 38.5 kg
    private val removal = SyncFixtures.removal.copy(extractionId = extraction.meta.id)

    private fun input(
        batches: List<de.oswaldpitscheider.hivedirector.core.model.HarvestBatch> = listOf(batch),
        extractions: List<de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction> = listOf(extraction),
        entries: List<HarvestEntry> = listOf(SyncFixtures.entry),
        removals: List<de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval> = listOf(removal),
    ) = QualityBookInput(
        batches = batches,
        extractions = extractions,
        entries = entries,
        removals = removals,
        analyses = listOf(SyncFixtures.analysis),
        fillings = listOf(SyncFixtures.filling),
        liquefactions = listOf(SyncFixtures.liquefaction),
        cleanings = listOf(SyncFixtures.cleaning),
        treatments = listOf(SyncFixtures.treatment),
        colonies = listOf(SyncFixtures.colony),
        placements = listOf(SyncFixtures.placement),
        stays = listOf(SyncFixtures.stay),
        apiaries = listOf(SyncFixtures.apiary),
    )

    private fun deleted(meta: de.oswaldpitscheider.hivedirector.core.model.RecordMeta) = meta.delete(Instant.parse("2026-12-01T00:00:00Z"), TEST_DEVICE)

    @Test
    fun `HQ-11 the book of a year holds the batches of that year with their records, oldest first`() {
        val later = batch.copy(meta = testMeta(), code = "L26A02", date = LocalDate.of(2026, 8, 1), qualityMark = false)
        val otherYear = batch.copy(meta = testMeta(), code = "L25A01", date = LocalDate.of(2025, 8, 1))

        val report = QualityBook.of(2026, input(batches = listOf(later, batch, otherYear)))

        assertEquals(listOf("2026-07-A", "L26A02"), report.batches.map { it.batch.code })
        val first = report.batches.first()
        assertEquals(listOf(extraction), first.extractions)
        assertEquals(Grams(38_500 + 12_500), first.total)
        assertEquals(listOf(SyncFixtures.analysis), first.analyses)
        assertEquals(listOf(SyncFixtures.filling), first.fillings)
        assertEquals(listOf(SyncFixtures.liquefaction), first.liquefactions)
        assertEquals(emptyList<Any>(), report.batches.last().fillings)
        assertEquals(2026, report.year)
    }

    @Test
    fun `HQ-11 deleted records are left out`() {
        val report = QualityBook.of(
            2026,
            input().copy(
                extractions = listOf(extraction.copy(meta = deleted(extraction.meta))),
                analyses = listOf(SyncFixtures.analysis.copy(meta = deleted(SyncFixtures.analysis.meta))),
                cleanings = listOf(SyncFixtures.cleaning.copy(meta = deleted(SyncFixtures.cleaning.meta))),
            ),
        )

        assertEquals(emptyList<Any>(), report.batches.single().extractions)
        assertEquals(emptyList<Any>(), report.batches.single().analyses)
        assertEquals(emptyList<Any>(), report.cleanings)
    }

    @Test
    fun `HQ-11 the origin is the apiaries of the colonies on the day of the batch`() {
        val report = QualityBook.of(2026, input())

        assertEquals(listOf<BookOrigin>(BookOrigin.Apiary(SyncFixtures.apiary.meta.id)), report.batches.single().origin)
    }

    @Test
    fun `HQ-11 an amount of the whole extractor is not recorded, a colony without an apiary or a deleted one is unknown`() {
        val whole = HarvestEntry(testMeta(), batch.meta.id, null, Grams(1_000))
        val gone = HarvestEntry(testMeta(), batch.meta.id, UUID.randomUUID(), Grams(1_000))

        val report = QualityBook.of(2026, input(entries = listOf(SyncFixtures.entry, whole, gone)))

        assertEquals(
            listOf(BookOrigin.Apiary(SyncFixtures.apiary.meta.id), BookOrigin.Unknown, BookOrigin.NotRecorded),
            report.batches.single().origin,
        )
        val noApiary = QualityBook.of(2026, input().copy(apiaries = emptyList()))
        assertEquals(listOf<BookOrigin>(BookOrigin.Unknown), noApiary.batches.single().origin)
    }

    @Test
    fun `HQ-11 the removals of the extractions of the batch count for the origin, others do not`() {
        val strayExtraction = extraction.copy(meta = testMeta(), batchId = UUID.randomUUID())
        val stray = SyncFixtures.removal.copy(meta = testMeta(), colonyId = UUID.randomUUID(), extractionId = strayExtraction.meta.id)

        val report = QualityBook.of(2026, input(entries = emptyList(), removals = listOf(removal, stray), extractions = listOf(extraction, strayExtraction)))

        assertEquals(listOf<BookOrigin>(BookOrigin.Apiary(SyncFixtures.apiary.meta.id)), report.batches.single().origin)
    }

    @Test
    fun `HQ-11 the treatments and the cleanings of the year are listed by date`() {
        val old = SyncFixtures.treatment.copy(meta = testMeta(), date = LocalDate.of(2025, 7, 1))
        val early = SyncFixtures.treatment.copy(meta = testMeta(), date = LocalDate.of(2026, 3, 1))
        val earlyCleaning = SyncFixtures.cleaning.copy(meta = testMeta(), date = LocalDate.of(2026, 3, 2))

        val report = QualityBook.of(2026, input().copy(treatments = listOf(SyncFixtures.treatment, old, early), cleanings = listOf(SyncFixtures.cleaning, earlyCleaning)))

        assertEquals(listOf(early.date, SyncFixtures.treatment.date), report.treatments.map { it.date })
        assertEquals(listOf(earlyCleaning.date, SyncFixtures.cleaning.date), report.cleanings.map { it.date })
    }

    @Test
    fun `HQ-11 the colonies are counted on the day of the first extraction of the year`() {
        val report = QualityBook.of(2026, input())
        assertEquals(1, report.colonies)

        val before = QualityBook.of(2026, input(extractions = listOf(extraction.copy(date = LocalDate.of(2026, 4, 1)))))
        assertEquals(0, before.colonies)

        assertNull(QualityBook.of(2026, input(extractions = emptyList())).colonies)
    }

    @Test
    fun `HQ-11 a year without batches, cleanings and treatments has an empty book`() {
        val empty = QualityBook.of(2020, input())
        assertTrue(empty.isEmpty)
        assertFalse(QualityBook.of(2026, input()).isEmpty)
        assertFalse(QualityBook.of(2026, input(batches = emptyList())).isEmpty)
    }

    @Test
    fun `HQ-11 the years offered start with the current year, then the years with records, newest first, each once`() {
        val old = batch.copy(meta = testMeta(), date = LocalDate.of(2024, 5, 1))
        val offered = QualityBook.yearsOffered(input(batches = listOf(batch, old)), today = LocalDate.of(2027, 1, 10))

        assertEquals(listOf(2027, 2026, 2024), offered)
        assertEquals(listOf(2026), QualityBook.yearsOffered(input(), today = LocalDate.of(2026, 11, 1)))
    }
}
