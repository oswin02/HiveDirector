package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// HQ-09: the form of a re-liquefying with the 40 degree warning.
class LiquefactionEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val liquefactions = FakeHarvestLiquefactionRepository(harvest)
    private val july = batch("L26A01", "2026-07-10")

    init {
        harvest.batches.value = listOf(july)
    }

    private fun editOf(id: UUID? = null) = LiquefactionEditViewModel(july.meta.id, id, harvest, liquefactions, TEST_CLOCK, TEST_ZONE)

    private fun LiquefactionEditViewModel.change(block: LiquefactionForm.() -> LiquefactionForm) = update(state.value.form.block())

    private fun existing(honey: Int = 38, device: String? = "Gerät A", date: LocalDate = TODAY): HarvestLiquefaction =
        HarvestLiquefaction(testMeta(), july.meta.id, date, honey, device, 45).also { liquefactions.liquefactions.value = liquefactions.liquefactions.value + it }

    @Test
    fun `HQ-09 a new re-liquefying starts today and is saved with the temperatures and the device`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)

        edit.change { copy(honeyCelsius = "38", device = "Gerät A", deviceCelsius = "45", notes = "langsam") }
        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = liquefactions.liquefactions.value.single()
        assertEquals(listOf(38, "Gerät A", 45, "langsam"), listOf(saved.honeyCelsius, saved.device, saved.deviceCelsius, saved.notes))
    }

    @Test
    fun `HQ-09 a wrong temperature shows an error at its field and saves nothing`() {
        val edit = editOf()
        edit.change { copy(honeyCelsius = "5", deviceCelsius = "150") }

        edit.save()

        assertEquals(ValidationError.TEMPERATURE_OUT_OF_RANGE, edit.state.value.errors[LiquefactionField.HONEY])
        assertEquals(ValidationError.TEMPERATURE_OUT_OF_RANGE, edit.state.value.errors[LiquefactionField.DEVICE])
        assertFalse(edit.state.value.closed)
        assertTrue(liquefactions.liquefactions.value.isEmpty())
    }

    @Test
    fun `HQ-09 above 40 degrees in the honey the form warns, saving stays possible`() {
        val edit = editOf()
        edit.change { copy(honeyCelsius = "40") }
        assertFalse(edit.state.value.aboveLimit)

        edit.change { copy(honeyCelsius = "41") }
        assertTrue(edit.state.value.aboveLimit)
        edit.change { copy(honeyCelsius = "abc") }
        assertFalse(edit.state.value.aboveLimit)

        edit.change { copy(honeyCelsius = "55") }
        edit.save()
        assertEquals(55, liquefactions.liquefactions.value.single().honeyCelsius)
    }

    @Test
    fun `HQ-09 the devices of earlier re-liquefyings are offered, the latest first, each once`() {
        existing(device = "Gerät A", date = LocalDate.of(2026, 5, 1))
        existing(device = "Gerät B", date = LocalDate.of(2026, 6, 1))
        existing(device = "gerät a", date = LocalDate.of(2026, 7, 1))
        existing(device = null, date = LocalDate.of(2026, 7, 2))

        assertEquals(listOf("gerät a", "Gerät B"), editOf().state.value.devices)
    }

    @Test
    fun `HQ-09 a re-liquefying is opened with its values, changed, and deleted after asking`() {
        val own = existing(honey = 38)
        val edit = editOf(own.meta.id)
        assertEquals(listOf("38", "Gerät A", "45"), edit.state.value.form.let { listOf(it.honeyCelsius, it.device, it.deviceCelsius) })

        edit.change { copy(honeyCelsius = "36") }
        edit.save()
        assertEquals(36, liquefactions.liquefactions.value.single().honeyCelsius)

        val again = editOf(own.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.dismissDelete()
        assertTrue(liquefactions.liquefactions.value.isNotEmpty())
        again.requestDelete()
        again.confirmDelete()
        assertTrue(liquefactions.liquefactions.value.isEmpty())
        assertTrue(again.state.value.closed)
    }
}
