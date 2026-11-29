package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentMessage
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.testing.FakeKoerungRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.koerungResult
import de.oswaldpitscheider.hivedirector.core.testing.queen
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// KO-01 to KO-04: the form of a Körung result.
class KoerungEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val results = FakeKoerungRepository()
    private val adder = FakeAttachmentAdder()
    private val sync = FakeSyncService()
    private val captured = CapturedPhotos()
    private val view = FakeViewMode()
    private val q = queen(2024)

    private fun viewModel(id: UUID?, queenId: UUID?) =
        KoerungEditViewModel(id, queenId, results, adder, adder.repository, adder.files, sync, captured, view, TEST_CLOCK, TEST_ZONE)

    private fun newForm() = viewModel(null, q.meta.id)

    private fun uris(count: Int, base: String = "content://paper/") = (1..count).map { "$base$it" }

    @Test
    fun `KO-01 a new form proposes today and the full Körung, and saves with the samples, the means and the counts`() {
        val viewModel = newForm()
        assertEquals(TODAY, viewModel.state.value.form.date)
        assertEquals(KoerungKind.FULL, viewModel.state.value.form.kind)

        viewModel.update(
            viewModel.state.value.form.copy(
                workers = "50", drones = "25", cubital = "2.35", hantel = "4.1", discoidal = "-0.35",
                counts = mapOf(KoerungCount.HAIR_SHORT to "35", KoerungCount.HAIR_MEDIUM to "15"),
            ),
        )
        viewModel.save()

        val saved = results.results.value.single()
        assertTrue(viewModel.state.value.closed)
        assertEquals(q.meta.id, saved.queenId)
        assertEquals(50, saved.workers)
        assertEquals(25, saved.drones)
        assertEquals(235, saved.cubitalIndexHundredths)
        assertEquals(410, saved.hantelIndexHundredths)
        assertEquals(-35, saved.discoidalShiftHundredths)
        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15), saved.counts)
    }

    @Test
    fun `KO-04 KO-03 the shares and the limit checks show while the counts are typed`() {
        val viewModel = newForm()

        viewModel.update(viewModel.state.value.form.copy(counts = mapOf(KoerungCount.HAIR_SHORT to "35", KoerungCount.HAIR_MEDIUM to "15")))

        val shares = viewModel.state.value.shares.getValue(KoerungTrait.HAIR_LENGTH)
        assertEquals(listOf(70.0, 30.0, 0.0), shares.map { it.percent })
        assertEquals(true, viewModel.state.value.withinLimits)

        viewModel.update(viewModel.state.value.form.copy(counts = mapOf(KoerungCount.HAIR_SHORT to "35", KoerungCount.HAIR_LONG to "15")))

        assertEquals(false, viewModel.state.value.withinLimits)
        assertFalse(viewModel.state.value.checks.first { it.count == KoerungCount.HAIR_LONG }.within)
    }

    @Test
    fun `KO-02 a number that is no number is shown at its field and nothing is saved`() {
        val viewModel = newForm()

        viewModel.update(viewModel.state.value.form.copy(workers = "abc", cubital = "2,3x"))
        viewModel.save()

        assertEquals(setOf(KoerungField.SAMPLE, KoerungField.MEANS), viewModel.state.value.errors.keys)
        assertTrue(results.results.value.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `KO-02 counts above the sample are rejected at the counts`() {
        val viewModel = newForm()

        viewModel.update(viewModel.state.value.form.copy(workers = "10", counts = mapOf(KoerungCount.HAIR_SHORT to "11")))
        viewModel.save()

        assertEquals(ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE, viewModel.state.value.errors[KoerungField.COUNTS])
        assertTrue(results.results.value.isEmpty())
    }

    @Test
    fun `KO-01 a saved result is loaded into the form, can be changed and deleted after a confirmation`() {
        val saved = koerungResult(q, "2026-06-01")
        results.results.value = listOf(saved)
        val viewModel = viewModel(saved.meta.id, null)
        assertEquals("50", viewModel.state.value.form.workers)
        assertEquals("35", viewModel.state.value.form.counts[KoerungCount.HAIR_SHORT])

        viewModel.update(viewModel.state.value.form.copy(workers = "60"))
        viewModel.save()
        assertEquals(60, results.results.value.single().workers)

        val second = viewModel(saved.meta.id, null)
        second.requestDelete()
        assertTrue(second.state.value.confirmingDelete)
        second.confirmDelete()
        assertTrue(results.results.value.isEmpty())
        assertTrue(second.state.value.closed)
    }

    // The tests run in German (build-logic), so the decimal separator is the comma.
    @Test
    fun `KO-01 the means of a saved result are filled in with the decimal separator of the language and read back`() {
        val saved = koerungResult(q, "2026-06-01").copy(cubitalIndexHundredths = 235, hantelIndexHundredths = 410, discoidalShiftHundredths = -35)
        results.results.value = listOf(saved)
        val viewModel = viewModel(saved.meta.id, null)

        val form = viewModel.state.value.form
        assertEquals(listOf("2,35", "4,1", "-0,35"), listOf(form.cubital, form.hantel, form.discoidal))

        viewModel.save()

        val kept = results.results.value.single()
        assertEquals(listOf(235, 410, -35), listOf(kept.cubitalIndexHundredths, kept.hantelIndexHundredths, kept.discoidalShiftHundredths))
    }

    @Test
    fun `KO-07 each trait shows how many individuals are counted against the sample`() {
        val viewModel = newForm()

        viewModel.update(viewModel.state.value.form.copy(workers = "50", counts = mapOf(KoerungCount.HAIR_SHORT to "35", KoerungCount.HAIR_MEDIUM to "15", KoerungCount.DRONE_MARK_E to "4")))

        val counted = viewModel.state.value.counted
        assertEquals(KoerungCounted(counted = 50, sample = 50), counted.getValue(KoerungTrait.HAIR_LENGTH))
        // The drones have no sample size typed: the count stands alone.
        assertEquals(KoerungCounted(counted = 4, sample = null), counted.getValue(KoerungTrait.DRONE_MARKS))
        assertNull(counted[KoerungTrait.FELT_BAND])
    }

    @Test
    fun `KO-07 the verdict names the classes outside the limits and none when all are within`() {
        val viewModel = newForm()

        viewModel.update(viewModel.state.value.form.copy(counts = mapOf(KoerungCount.HAIR_SHORT to "20", KoerungCount.HAIR_MEDIUM to "20", KoerungCount.FELT_NARROW to "1", KoerungCount.FELT_BROAD to "9")))
        assertEquals(listOf(KoerungCount.HAIR_MEDIUM, KoerungCount.FELT_NARROW), viewModel.state.value.outside)

        viewModel.update(viewModel.state.value.form.copy(counts = mapOf(KoerungCount.HAIR_SHORT to "40", KoerungCount.HAIR_MEDIUM to "10")))
        assertEquals(emptyList<KoerungCount>(), viewModel.state.value.outside)
    }

    @Test
    fun `KO-05 papers are added to a saved result, as images or PDFs, and shown with their file`() {
        val saved = koerungResult(q, "2026-06-01")
        results.results.value = listOf(saved)
        val edit = viewModel(saved.meta.id, null)

        edit.papers.add(uris(2))

        assertEquals(uris(2), adder.added)
        assertEquals(listOf(AttachmentKind.KOERUNG_PAPER, AttachmentKind.KOERUNG_PAPER), adder.repository.attachments.value.map { it.kind })
        assertEquals(setOf(saved.meta.id), adder.repository.attachments.value.mapNotNull { it.koerungId }.toSet())
        assertTrue(edit.papers.state.value.items.all { it.file == AttachmentFileState.LOADED })
    }

    @Test
    fun `KO-05 a fourth paper is refused with a message`() {
        val saved = koerungResult(q, "2026-06-01")
        results.results.value = listOf(saved)
        val edit = viewModel(saved.meta.id, null)
        edit.papers.add(uris(3))

        edit.papers.add(uris(1, "content://more/"))

        assertEquals(3, edit.papers.state.value.items.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.papers.state.value.message)
        edit.papers.messageShown()
        assertNull(edit.papers.state.value.message)
    }

    @Test
    fun `KO-05 papers of a new result are kept as pending and attached when it is saved, at most three`() {
        val edit = newForm()
        edit.papers.add(uris(5))
        assertEquals(uris(3), edit.papers.state.value.pending)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.papers.state.value.message)
        edit.papers.removePending("content://paper/1")
        assertTrue(adder.added.isEmpty())

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(listOf("content://paper/2", "content://paper/3"), adder.added)
        assertEquals(setOf(results.results.value.single().meta.id), adder.repository.attachments.value.mapNotNull { it.koerungId }.toSet())
    }

    @Test
    fun `KO-05 AT-08 a paper is removed after asking`() {
        val saved = koerungResult(q, "2026-06-01")
        results.results.value = listOf(saved)
        val edit = viewModel(saved.meta.id, null)
        edit.papers.add(uris(1))
        val id = edit.papers.state.value.items.single().attachment.meta.id

        edit.papers.requestRemove(id)
        assertEquals(id, edit.papers.state.value.removing)
        edit.papers.dismissRemove()
        assertEquals(1, edit.papers.state.value.items.size)
        edit.papers.requestRemove(id)
        edit.papers.confirmRemove()

        assertTrue(edit.papers.state.value.items.isEmpty())
        assertTrue(adder.repository.attachments.value.isEmpty())
    }

    @Test
    fun `KO-05 a file that cannot be used shows a message and a photo of the camera arrives while the form is open`() {
        val saved = koerungResult(q, "2026-06-01")
        results.results.value = listOf(saved)
        val edit = viewModel(saved.meta.id, null)

        adder.failure = ImportError.UNSUPPORTED_TYPE
        edit.papers.add(uris(1))
        assertEquals(AttachmentMessage.NOT_USABLE, edit.papers.state.value.message)

        adder.failure = null
        captured.add("content://camera/1")
        assertEquals(listOf("content://camera/1"), adder.added)
    }

    @Test
    fun `KO-05 QN-17 the simplified view keeps the papers in view and says that none can be added or removed`() {
        val edit = newForm()
        assertTrue(edit.state.value.extended)

        view.extended.value = false

        assertFalse(edit.state.value.extended)
    }
}
