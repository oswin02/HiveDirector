package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentMessage
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// HQ-03, HQ-04, HQ-06: the form of a lab analysis with its lab reports.
class AnalysisEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val analyses = FakeHarvestAnalysisRepository(harvest)
    private val adder = FakeAttachmentAdder()
    private val sync = FakeSyncService()
    private val captured = CapturedPhotos()
    private val july = batch("L26A01", "2026-07-10").copy(qualityClass = QualityClass.BLOSSOM, qualityMark = true)

    init {
        harvest.batches.value = listOf(july)
    }

    private fun editOf(id: UUID? = null) =
        AnalysisEditViewModel(july.meta.id, id, harvest, analyses, adder, adder.repository, adder.files, sync, captured, TEST_CLOCK, TEST_ZONE)

    private fun AnalysisEditViewModel.change(block: AnalysisForm.() -> AnalysisForm) = update(state.value.form.block())

    private fun AnalysisEditViewModel.value(value: HoneyValue, text: String) = change { copy(values = values + (value to text)) }

    private fun existing(): HarvestAnalysis =
        HarvestAnalysis(testMeta(), july.meta.id, TODAY, "Labor", waterMilli = 17_200, hmfMilli = 4_500).also { analyses.analyses.value = listOf(it) }

    private fun uris(count: Int, prefix: String = "content://report/") = (1..count).map { "$prefix$it" }

    @Test
    fun `HQ-03 a new analysis starts today and is saved with the values typed`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)

        edit.change { copy(lab = "Labor Laimburg") }
        edit.value(HoneyValue.WATER, "17,2")
        edit.value(HoneyValue.HMF, "4.5")
        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = analyses.analyses.value.single()
        assertEquals(listOf("Labor Laimburg", 17_200, 4_500), listOf(saved.lab, saved.waterMilli, saved.hmfMilli))
    }

    @Test
    fun `HQ-03 an analysis without a value shows an error and saves nothing`() {
        val edit = editOf()

        edit.save()

        assertEquals(ValidationError.ANALYSIS_EMPTY, edit.state.value.errors.analysis)
        assertFalse(edit.state.value.closed)
        assertTrue(analyses.analyses.value.isEmpty())
    }

    @Test
    fun `HQ-03 a value that is not a number shows an error at its field`() {
        val edit = editOf()
        edit.value(HoneyValue.HMF, "viel")

        edit.save()

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, edit.state.value.errors.values[HoneyValue.HMF])
        assertTrue(analyses.analyses.value.isEmpty())
    }

    @Test
    fun `HQ-03 an analysis is opened with its values, changed, and deleted after asking`() {
        val analysis = existing()
        val edit = editOf(analysis.meta.id)
        assertEquals(listOf("Labor", "17.2", "4.5"), listOf(edit.state.value.form.lab, edit.state.value.form.values[HoneyValue.WATER], edit.state.value.form.values[HoneyValue.HMF]))

        edit.value(HoneyValue.WATER, "16,8")
        edit.save()
        assertEquals(16_800, analyses.analyses.value.single().waterMilli)
        assertTrue(edit.state.value.closed)

        val again = editOf(analysis.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.dismissDelete()
        assertTrue(analyses.analyses.value.isNotEmpty())
        again.requestDelete()
        again.confirmDelete()
        assertTrue(analyses.analyses.value.isEmpty())
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `HQ-04 every typed value is judged by the class and the mark of the batch`() {
        val edit = editOf()
        edit.value(HoneyValue.WATER, "18,6")
        edit.value(HoneyValue.HMF, "10")
        edit.value(HoneyValue.DIASTASE, "7")
        edit.value(HoneyValue.CONDUCTIVITY, "abc")

        val verdicts = edit.state.value.verdicts

        assertEquals(
            mapOf(HoneyValue.WATER to Verdict.TOO_HIGH, HoneyValue.HMF to Verdict.WITHIN, HoneyValue.DIASTASE to Verdict.TOO_LOW),
            verdicts,
        )
    }

    @Test
    fun `HQ-04 a value without a limit for the class has no verdict mark`() {
        harvest.batches.value = listOf(july.copy(qualityClass = QualityClass.LINDEN))
        val edit = editOf()
        edit.value(HoneyValue.CONDUCTIVITY, "1,2")

        assertEquals(mapOf(HoneyValue.CONDUCTIVITY to Verdict.NO_LIMIT), edit.state.value.verdicts)
    }

    @Test
    fun `HQ-06 lab reports are added to a saved analysis`() {
        val analysis = existing()
        val edit = editOf(analysis.meta.id)

        edit.reports.add(uris(2))

        assertEquals(uris(2), adder.added)
        assertEquals(listOf(AttachmentKind.LAB_REPORT, AttachmentKind.LAB_REPORT), adder.repository.attachments.value.map { it.kind })
        assertTrue(edit.reports.state.value.items.all { it.file == AttachmentFileState.LOADED })
    }

    @Test
    fun `HQ-06 a fourth lab report is refused with a message`() {
        val analysis = existing()
        val edit = editOf(analysis.meta.id)
        edit.reports.add(uris(3))

        edit.reports.add(uris(1, "content://more/"))

        assertEquals(3, edit.reports.state.value.items.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.reports.state.value.message)
        edit.reports.messageShown()
        assertNull(edit.reports.state.value.message)
    }

    @Test
    fun `HQ-06 lab reports of a new analysis are kept as pending and attached when it is saved`() {
        val edit = editOf()
        edit.value(HoneyValue.WATER, "17")

        edit.reports.add(uris(2))
        assertEquals(uris(2), edit.reports.state.value.pending)
        assertTrue(adder.added.isEmpty())
        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(uris(2), adder.added)
        assertEquals(setOf(analyses.analyses.value.single().meta.id), adder.repository.attachments.value.mapNotNull { it.analysisId }.toSet())
    }

    @Test
    fun `HQ-06 a pending lab report can be taken back, and more than three are not kept`() {
        val edit = editOf()

        edit.reports.add(uris(5))
        assertEquals(uris(3), edit.reports.state.value.pending)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.reports.state.value.message)
        edit.reports.removePending("content://report/1")

        assertEquals(listOf("content://report/2", "content://report/3"), edit.reports.state.value.pending)
    }

    @Test
    fun `HQ-06 a lab report is removed after asking`() {
        val analysis = existing()
        val edit = editOf(analysis.meta.id)
        edit.reports.add(uris(1))
        val id = edit.reports.state.value.items.single().attachment.meta.id

        edit.reports.requestRemove(id)
        assertEquals(id, edit.reports.state.value.removing)
        edit.reports.dismissRemove()
        assertEquals(1, edit.reports.state.value.items.size)
        edit.reports.requestRemove(id)
        edit.reports.confirmRemove()

        assertTrue(edit.reports.state.value.items.isEmpty())
        assertNull(edit.reports.state.value.removing)
    }

    @Test
    fun `AT-07 the hint about missing sync closes a saved analysis only after it was read`() {
        adder.hintPending = true
        val edit = editOf()
        edit.value(HoneyValue.WATER, "17")
        edit.reports.add(uris(1))

        edit.save()

        assertTrue(edit.reports.state.value.noSyncHint)
        assertFalse(edit.state.value.closed)
        edit.dismissHint()
        assertTrue(edit.state.value.closed)
    }
}
