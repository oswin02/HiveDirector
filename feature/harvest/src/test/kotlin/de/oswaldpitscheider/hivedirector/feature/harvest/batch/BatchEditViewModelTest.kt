package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.entry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class BatchEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()

    private fun editOf(id: UUID? = null) = BatchEditViewModel(id, harvest, TEST_CLOCK, TEST_ZONE)

    private fun BatchEditViewModel.change(block: BatchForm.() -> BatchForm) = update(state.value.form.block())

    private val saved: HarvestBatch get() = harvest.batches.value.single()

    @Test
    fun `HV-01 a batch is saved with a code and today's date, the rest is optional`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)
        edit.change { copy(code = "2026-10-A") }

        edit.save()

        assertEquals("2026-10-A", saved.code)
        assertEquals(TODAY, saved.date)
        assertNull(saved.extractorName)
        assertNull(saved.honeyType)
        // A new batch opens its detail, where the entries are added.
        assertEquals(saved.meta.id, edit.state.value.created)
    }

    @Test
    fun `HV-01 extractor, honey type and notes are saved when given`() {
        val edit = editOf()
        edit.change { copy(code = "A", extractorName = "Radial 9", honeyType = "Wald", notes = "dunkel") }

        edit.save()

        assertEquals("Radial 9", saved.extractorName)
        assertEquals("Wald", saved.honeyType)
        assertEquals("dunkel", saved.notes)
    }

    @Test
    fun `HV-01 a missing code is shown at the field`() {
        val edit = editOf()

        edit.save()

        assertEquals(ValidationError.BATCH_CODE_MISSING, edit.state.value.errors[BatchField.CODE])
        assertTrue(harvest.batches.value.isEmpty())
    }

    @Test
    fun `HV-02 a code already in use is shown at the field`() {
        harvest.batches.value = listOf(batch("2026-10-A", "2026-10-01"))
        val edit = editOf()
        edit.change { copy(code = "2026-10-a") }

        edit.save()

        assertEquals(ValidationError.BATCH_CODE_TAKEN, edit.state.value.errors[BatchField.CODE])
    }

    @Test
    fun `HV-11 an extraction date in the future is shown at the date`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.today)
        edit.change { copy(code = "A", date = TODAY.plusDays(1)) }

        edit.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, edit.state.value.errors[BatchField.DATE])
    }

    @Test
    fun `editing loads the batch and saves the change`() {
        val existing = batch("2026-09-A", "2026-09-05")
        harvest.batches.value = listOf(existing)
        val edit = editOf(existing.meta.id)
        assertFalse(edit.state.value.isNew)
        assertEquals("2026-09-A", edit.state.value.form.code)

        edit.change { copy(honeyType = "Blüte") }
        edit.save()

        assertEquals("Blüte", saved.honeyType)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `HV-08 deleting asks first and removes the batch with its entries`() {
        val existing = batch("2026-09-A", "2026-09-05")
        harvest.batches.value = listOf(existing)
        harvest.entries.value = listOf(entry(existing, 5_000))
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(harvest.batches.value.isEmpty())
        assertTrue(harvest.entries.value.isEmpty())
        assertTrue(edit.state.value.deleted)
    }
}
