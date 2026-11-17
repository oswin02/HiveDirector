package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.batchStock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// SA-10: a correction of the honey stock.
class HoneyCorrectionEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val honey = FakeHoneyStockRepository()
    private val july = batch("L26A01", "2026-07-10")

    init {
        honey.stocks.value = listOf(batchStock(july, looseGrams = 40_000, jars = mapOf(500 to 20)))
    }

    private fun viewModel(id: UUID? = null) = HoneyCorrectionEditViewModel(july.meta.id, id, honey, TEST_CLOCK, TEST_ZONE)

    private fun HoneyCorrectionEditViewModel.change(block: CorrectionForm.() -> CorrectionForm) = update(state.value.form.block())

    @Test
    fun `SA-10 a new correction is for today, in jars, as breakage, and knows the batch and the sizes with stock`() {
        val state = viewModel().state.value

        assertEquals(listOf(TODAY, false, HoneyCorrectionReason.BREAKAGE, "L26A01"), listOf(state.form.date, state.form.loose, state.form.reason, state.batchCode))
        assertEquals(listOf(500), state.jarSizes)
        assertEquals(500, state.form.jarGrams.toInt())
    }

    @Test
    fun `SA-10 jars of a size are saved and the screen closes`() {
        val edit = viewModel()

        edit.change { copy(jarGrams = "500", amount = "2", notes = "Karton gefallen") }
        edit.save()

        val saved = honey.corrections.value.single()
        assertEquals(listOf(500, 2, null, "Karton gefallen"), listOf(saved.jarGrams, saved.jars, saved.grams, saved.notes))
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-10 loose honey is typed in kilograms and saved in grams, a negative amount is allowed`() {
        val edit = viewModel()

        edit.change { copy(loose = true, amount = "1,25", reason = HoneyCorrectionReason.OWN_USE) }
        edit.save()
        edit.change { copy(amount = "-0,5") }
        edit.save()

        assertEquals(listOf(1_250, -500), honey.corrections.value.map { it.grams })
    }

    @Test
    fun `SA-10 an inventory enters the counted jars and books the difference`() {
        val fewer = viewModel()
        fewer.change { copy(jarGrams = "500", amount = "18", reason = HoneyCorrectionReason.INVENTORY) }
        fewer.save()
        val more = viewModel()
        more.change { copy(jarGrams = "500", amount = "22", reason = HoneyCorrectionReason.INVENTORY) }
        more.save()

        assertEquals(listOf(2, -2), honey.corrections.value.map { it.jars })
        assertEquals(listOf(HoneyCorrectionReason.INVENTORY, HoneyCorrectionReason.INVENTORY), honey.corrections.value.map { it.reason })
    }

    @Test
    fun `SA-10 an inventory of loose honey books the difference in grams`() {
        val edit = viewModel()

        edit.change { copy(loose = true, amount = "36,5", reason = HoneyCorrectionReason.INVENTORY) }
        edit.save()

        assertEquals(3_500, honey.corrections.value.single().grams)
    }

    @Test
    fun `SA-10 an inventory that agrees with the stock books nothing`() {
        val edit = viewModel()

        edit.change { copy(jarGrams = "500", amount = "20", reason = HoneyCorrectionReason.INVENTORY) }
        edit.save()

        assertEquals(mapOf(CorrectionField.AMOUNT to ValidationError.CORRECTION_AMOUNT_INVALID), edit.state.value.errors)
        assertTrue(honey.corrections.value.isEmpty())
        assertFalse(edit.state.value.closed)
    }

    @Test
    fun `SA-10 problems are shown at the fields and nothing is saved`() {
        val edit = viewModel()

        edit.change { copy(jarGrams = "", amount = "zwei") }
        edit.save()
        assertEquals(setOf(CorrectionField.AMOUNT, CorrectionField.JAR_SIZE), edit.state.value.errors.keys)

        edit.change { copy(jarGrams = "500", amount = "2", date = TODAY.plusDays(1)) }
        edit.save()
        assertEquals(mapOf(CorrectionField.DATE to ValidationError.DATE_IN_FUTURE), edit.state.value.errors)
        assertTrue(honey.corrections.value.isEmpty())
    }

    @Test
    fun `SA-10 a saved correction is shown as it was typed, changed and deleted`() {
        val saved = HoneyCorrection(de.oswaldpitscheider.hivedirector.core.testing.testMeta(), july.meta.id, TODAY, null, null, -1_500, HoneyCorrectionReason.GIFT, "Nachbar")
        honey.corrections.value = listOf(saved)

        val edit = viewModel(saved.meta.id)
        assertEquals(listOf(true, "-1,5", HoneyCorrectionReason.GIFT, "Nachbar"), edit.state.value.form.let { listOf(it.loose, it.amount, it.reason, it.notes) })

        edit.change { copy(amount = "2") }
        edit.save()
        assertEquals(2_000, honey.corrections.value.single().grams)
        assertTrue(edit.state.value.closed)

        val again = viewModel(saved.meta.id)
        again.requestDelete()
        again.confirmDelete()
        assertTrue(honey.corrections.value.isEmpty())
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `SA-10 a correction that does not exist any more closes the screen`() {
        assertTrue(viewModel(UUID.randomUUID()).state.value.closed)
    }
}
