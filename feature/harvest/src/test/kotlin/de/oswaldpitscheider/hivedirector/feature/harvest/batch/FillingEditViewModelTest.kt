package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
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

// HQ-07, HQ-08: the form of a filling with its label numbers.
class FillingEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val fillings = FakeHarvestFillingRepository(harvest)
    private val july = batch("L26A01", "2026-07-10")
    private val august = batch("L26A02", "2026-08-10")

    init {
        harvest.batches.value = listOf(july, august)
    }

    private fun editOf(id: UUID? = null, batchId: UUID = july.meta.id) = FillingEditViewModel(batchId, id, harvest, fillings, TEST_CLOCK, TEST_ZONE)

    private fun FillingEditViewModel.change(block: FillingForm.() -> FillingForm) = update(state.value.form.block())

    private fun existing(from: Int? = 1001, to: Int? = 1040, batchId: UUID = july.meta.id): HarvestFilling =
        HarvestFilling(testMeta(), batchId, TODAY, 40, from, to, 500, "alt").also { fillings.fillings.value = fillings.fillings.value + it }

    @Test
    fun `HQ-07 a new filling starts today and is saved with jars, label numbers and size`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)

        edit.change { copy(jars = "40", labelFrom = "1001", labelTo = "1040", jarGrams = "500", notes = "Sommer") }
        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = fillings.fillings.value.single()
        assertEquals(listOf(40, 1001, 1040, 500, "Sommer"), listOf(saved.jars, saved.labelFrom, saved.labelTo, saved.jarGrams, saved.notes))
    }

    @Test
    fun `HQ-07 wrong values show errors at their fields and save nothing`() {
        val edit = editOf()
        edit.change { copy(jars = "0", labelFrom = "20", labelTo = "10", jarGrams = "x") }

        edit.save()

        assertEquals(ValidationError.JARS_INVALID, edit.state.value.errors[FillingField.JARS])
        assertEquals(ValidationError.LABEL_NUMBERS_ORDER, edit.state.value.errors[FillingField.LABELS])
        assertEquals(ValidationError.JAR_SIZE_INVALID, edit.state.value.errors[FillingField.JAR_SIZE])
        assertFalse(edit.state.value.closed)
        assertTrue(fillings.fillings.value.isEmpty())
    }

    @Test
    fun `HQ-07 a count of label numbers that differs from the jars asks first, confirming saves`() {
        val edit = editOf()
        edit.change { copy(jars = "39", labelFrom = "1001", labelTo = "1040") }

        edit.save()

        val ask = edit.state.value.confirm
        assertEquals(40, ask?.labelCount)
        assertEquals(39, ask?.jars)
        assertTrue(fillings.fillings.value.isEmpty())
        assertFalse(edit.state.value.closed)

        edit.confirm()

        assertEquals(1, fillings.fillings.value.size)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `HQ-07 declining the question keeps the form open and saves nothing`() {
        val edit = editOf()
        edit.change { copy(jars = "39", labelFrom = "1001", labelTo = "1040") }
        edit.save()

        edit.dismissConfirm()

        assertNull(edit.state.value.confirm)
        assertFalse(edit.state.value.closed)
        assertTrue(fillings.fillings.value.isEmpty())
    }

    @Test
    fun `HQ-07 label numbers that match the jars or are not given ask nothing`() {
        val edit = editOf()
        edit.change { copy(jars = "40", labelFrom = "1001", labelTo = "1040") }
        edit.save()
        assertTrue(edit.state.value.closed)

        val plain = editOf()
        plain.change { copy(jars = "7") }
        plain.save()
        assertTrue(plain.state.value.closed)
        assertEquals(2, fillings.fillings.value.size)
    }

    @Test
    fun `HQ-08 label numbers shared with a filling of any batch name that batch and ask`() {
        existing(1030, 1060, batchId = august.meta.id)
        val edit = editOf()
        edit.change { copy(jars = "40", labelFrom = "1001", labelTo = "1040") }

        edit.save()

        assertEquals(listOf("L26A02"), edit.state.value.confirm?.overlapping)
        assertEquals(1, fillings.fillings.value.size)

        edit.confirm()

        assertEquals(2, fillings.fillings.value.size)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `HQ-08 a changed filling does not overlap itself`() {
        val own = existing(1001, 1040)
        val edit = editOf(own.meta.id)
        edit.change { copy(labelFrom = "1005", labelTo = "1044", jars = "40") }

        edit.save()

        assertNull(edit.state.value.confirm)
        assertEquals(1005, fillings.fillings.value.single().labelFrom)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `HQ-07 a filling is opened with its values, and deleted after asking`() {
        val own = existing()
        val edit = editOf(own.meta.id)
        assertEquals(listOf("40", "1001", "1040", "500", "alt"), edit.state.value.form.let { listOf(it.jars, it.labelFrom, it.labelTo, it.jarGrams, it.notes) })

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.dismissDelete()
        assertTrue(fillings.fillings.value.isNotEmpty())
        edit.requestDelete()
        edit.confirmDelete()

        assertTrue(fillings.fillings.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `ST-06 the items chosen for the jars, lids and labels are saved with the filling`() {
        val jar = UUID(0, 501)
        val lid = UUID(0, 502)
        val edit = editOf()

        edit.change { copy(jars = "40", items = FillingStockItems(jar, lid, null)) }
        edit.save()

        val saved = fillings.fillings.value.single()
        assertEquals(listOf(jar, lid, null), listOf(saved.jarItemId, saved.lidItemId, saved.labelItemId))
    }

    @Test
    fun `ST-06 a filling is opened with its items, and they can be taken away`() {
        val jar = UUID(0, 501)
        val filling = existing().copy(jarItemId = jar).also { fillings.fillings.value = listOf(it) }
        val edit = editOf(filling.meta.id)

        assertEquals(FillingStockItems(jar, null, null), edit.state.value.form.items)

        edit.change { copy(items = FillingStockItems(null, null, null)) }
        edit.save()

        assertEquals(null, fillings.fillings.value.single().jarItemId)
    }

    @Test
    fun `ST-06 a new filling has no items until some are chosen`() {
        assertEquals(FillingStockItems(null, null, null), editOf().state.value.form.items)
    }
}

