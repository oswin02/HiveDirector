package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestAnalysisInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestAnalysisRepositoryTest : DatabaseTest() {

    private val analyses by lazy { RoomHarvestAnalysisRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val extractions by lazy { RoomHarvestExtractionRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val attachments by lazy { RoomAttachmentRepository(db, clock, ids, devices) }

    private val day = LocalDate.of(2026, 6, 15)

    private suspend fun batch(code: String = "L26A01", mark: Boolean = true, cls: QualityClass? = null): HarvestBatch =
        (harvest.createBatch(HarvestBatchInput(code, day, qualityClass = cls, qualityMark = mark)) as WriteResult.Saved).value

    private fun input(batch: HarvestBatch, water: String = "17,2", hmf: String = "") =
        HarvestAnalysisInput(batch.meta.id, day, "Labor", mapOf(HoneyValue.WATER to water, HoneyValue.HMF to hmf))

    private var hashes = 0

    private fun report(analysis: HarvestAnalysis, mime: String = Attachment.MIME_PDF) = AttachmentInput(
        analysisId = analysis.meta.id, kind = AttachmentKind.LAB_REPORT, hash = "%064x".format(++hashes), mimeType = mime, sizeBytes = 10_000,
    )

    @Test
    fun `HQ-01 a batch keeps its quality class and the switch of the quality mark`() = runTest {
        val b = batch(cls = QualityClass.HEATHER)

        assertEquals(listOf(QualityClass.HEATHER, true), listOf(b.qualityClass, b.qualityMark))
        val changed = (harvest.updateBatch(b.meta.id, HarvestBatchInput(b.code, day, qualityClass = null, qualityMark = false)) as WriteResult.Saved).value
        assertEquals(listOf(null, false), listOf(changed.qualityClass, changed.qualityMark))
        assertEquals(changed, harvest.observeBatch(b.meta.id).first())
    }

    @Test
    fun `HQ-03 an analysis is saved with version 1 and listed newest first`() = runTest {
        val b = batch()

        val first = (analyses.create(input(b)) as WriteResult.Saved).value
        later()
        val second = (analyses.create(input(b, water = "18")).let { it as WriteResult.Saved }).value

        assertEquals(listOf(1, 17_200, "Labor"), listOf(first.meta.version, first.waterMilli, first.lab))
        assertEquals(listOf(second.meta.id, first.meta.id), analyses.observeOfBatch(b.meta.id).first().map { it.meta.id })
        assertEquals(2, analyses.observeAll().first().size)
    }

    @Test
    fun `HQ-03 an analysis is edited and its version grows`() = runTest {
        val b = batch()
        val saved = (analyses.create(input(b)) as WriteResult.Saved).value
        later()

        val changed = (analyses.update(saved.meta.id, input(b, water = "16,8", hmf = "4,5")) as WriteResult.Saved).value

        assertEquals(listOf(2, 16_800, 4_500), listOf(changed.meta.version, changed.waterMilli, changed.hmfMilli))
        assertEquals(changed, analyses.observeOfBatch(b.meta.id).first().single())
    }

    @Test
    fun `HQ-03 an analysis of a missing batch or without a value is rejected`() = runTest {
        val b = batch()

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)),
            analyses.create(HarvestAnalysisInput(UUID.randomUUID(), day, null, mapOf(HoneyValue.WATER to "17"))),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.ANALYSIS_EMPTY)), analyses.create(input(b, water = "")))
        assertEquals(WriteResult.NotFound, analyses.update(UUID.randomUUID(), input(b)))
    }

    @Test
    fun `HQ-12 deleting a batch deletes its analyses and their lab reports with the same time`() = runTest {
        val b = batch()
        val analysis = (analyses.create(input(b)) as WriteResult.Saved).value
        val lab = (attachments.add(report(analysis)) as WriteResult.Saved).value
        later()

        assertTrue(harvest.deleteBatch(b.meta.id) is WriteResult.Saved)

        assertTrue(analyses.observeOfBatch(b.meta.id).first().isEmpty())
        assertNull(attachments.find(lab.meta.id))
        val rows = db.attachmentDao().allIncludingDeleted().single()
        assertEquals(now.toEpochMilli(), rows.meta.deletedAt?.toEpochMilli())
        assertEquals(now.toEpochMilli(), db.harvestAnalysisDao().all().single().meta.deletedAt?.toEpochMilli())
    }

    @Test
    fun `HQ-06 deleting an analysis deletes its lab reports`() = runTest {
        val b = batch()
        val analysis = (analyses.create(input(b)) as WriteResult.Saved).value
        val lab = (attachments.add(report(analysis)) as WriteResult.Saved).value

        assertTrue(analyses.delete(analysis.meta.id) is WriteResult.Saved)

        assertNull(attachments.find(lab.meta.id))
        assertEquals(WriteResult.NotFound, analyses.delete(analysis.meta.id))
    }

    @Test
    fun `HQ-06 an analysis holds up to 3 lab reports, in the order they were added`() = runTest {
        val b = batch()
        val analysis = (analyses.create(input(b)) as WriteResult.Saved).value

        val added = (1..3).map { (attachments.add(report(analysis)) as WriteResult.Saved).value }

        assertEquals(listOf(0, 1, 2), added.map { it.position })
        assertEquals(added.map { it.meta.id }, attachments.observeReports(analysis.meta.id).first().map { it.meta.id })
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), attachments.add(report(analysis)))
        assertEquals(mapOf(analysis.meta.id to 3), attachments.observeReportCounts().first())
    }

    @Test
    fun `HQ-06 a lab report of a missing analysis is not saved`() = runTest {
        val ghost = HarvestAnalysis(de.oswaldpitscheider.hivedirector.core.model.RecordMeta.create(UUID.randomUUID(), now, device), UUID.randomUUID(), day)

        assertEquals(WriteResult.NotFound, attachments.add(report(ghost)))
    }

    @Test
    fun `HQ-17 an extraction keeps its water content`() = runTest {
        val b = batch()

        val saved = (extractions.record(HarvestExtractionInput(b.meta.id, day, null, "20", "17,25"), emptySet()) as WriteResult.Saved).value
        assertEquals(17_250, saved.waterMilli)
        later()
        val changed = (extractions.update(saved.meta.id, HarvestExtractionInput(b.meta.id, day, null, "20", ""), emptySet()) as WriteResult.Saved).value
        assertNull(changed.waterMilli)
        assertNull(extractions.observeOfBatch(b.meta.id).first().single().waterMilli)
    }
}
