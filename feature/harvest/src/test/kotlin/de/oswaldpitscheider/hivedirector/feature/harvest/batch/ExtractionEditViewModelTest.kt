package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ExtractionEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val removals = FakeHarvestRemovalRepository()
    private val extractions = FakeHarvestExtractionRepository(removals, harvest)
    private val colonies = FakeColonyRepository()
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val july = batch("2026-07-A", "2026-07-10")

    init {
        colonies.colonies.value = listOf(linde, akazie)
        harvest.batches.value = listOf(july)
    }

    private fun removal(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, grams: Int, honeyType: String? = null, date: String = "2026-07-09") =
        HarvestRemoval(testMeta(), colony.meta.id, java.time.LocalDate.parse(date), 5, Grams(grams), honeyType = honeyType)

    private fun form(id: UUID? = null) =
        ExtractionEditViewModel(july.meta.id, id, harvest, extractions, removals, colonies, persons, settings, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HV-22 a new extraction starts today with this device's person and lists the open removals`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        settings.myPerson.value = anna.meta.id
        val open = removal(linde, 10_000)
        val taken = removal(akazie, 8_000)
        removals.removals.value = listOf(open, taken)
        extractions.extractions.value = listOf(de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction(testMeta(), july.meta.id, TODAY, null, Grams(5_000)))
        removals.removals.value = listOf(open, taken.copy(extractionId = extractions.extractions.value.single().meta.id))

        val state = form().state.value

        assertEquals(listOf(TODAY, anna.meta.id), listOf(state.form.date, state.form.personId))
        assertEquals(listOf("Linde"), state.available.map { it.colonyName })
        assertEquals(emptySet<UUID>(), state.form.selected)
    }

    @Test
    fun `HV-22 choosing removals presets the amount with their estimated sum until it is typed`() {
        val a = removal(linde, 10_000)
        val b = removal(akazie, 8_500)
        removals.removals.value = listOf(a, b)
        val vm = form()

        vm.toggle(a.meta.id)
        assertEquals("10", vm.state.value.form.amountKg)
        vm.toggle(b.meta.id)
        assertEquals("18.5", vm.state.value.form.amountKg)
        assertEquals(Grams(18_500), vm.state.value.estimate)

        vm.update(vm.state.value.form.copy(amountKg = "17"))
        vm.toggle(a.meta.id)
        assertEquals("17", vm.state.value.form.amountKg)
    }

    @Test
    fun `HV-22 saving adds the extraction with the chosen removals and closes`() {
        val a = removal(linde, 10_000)
        val b = removal(akazie, 8_500)
        removals.removals.value = listOf(a, b)
        val vm = form()
        vm.toggle(a.meta.id)
        vm.update(vm.state.value.form.copy(amountKg = "9,75"))

        vm.save()

        val saved = extractions.extractions.value.single()
        assertEquals(listOf(july.meta.id, Grams(9_750)), listOf(saved.batchId, saved.amount))
        assertEquals(listOf(saved.meta.id), removals.removals.value.filter { it.meta.id == a.meta.id }.map { it.extractionId })
        assertNull(removals.removals.value.first { it.meta.id == b.meta.id }.extractionId)
        assertTrue(vm.state.value.closed)
    }

    @Test
    fun `HV-22 a missing amount and a date in the future are shown at their fields and save nothing`() {
        val vm = form()

        vm.save()
        assertEquals(ValidationError.AMOUNT_INVALID_FORMAT, vm.state.value.errors[ExtractionField.AMOUNT])
        vm.update(vm.state.value.form.copy(amountKg = "5", date = TODAY.plusDays(1)))
        vm.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, vm.state.value.errors[ExtractionField.DATE])
        assertEquals(emptyList<Any>(), extractions.extractions.value)
        assertFalse(vm.state.value.closed)
    }

    @Test
    fun `HV-22 an existing extraction is opened with its removals, changed, and deleted after asking`() {
        val a = removal(linde, 10_000)
        val b = removal(akazie, 8_500)
        removals.removals.value = listOf(a, b)
        val first = form()
        first.toggle(a.meta.id)
        first.save()
        val id = extractions.extractions.value.single().meta.id

        val vm = form(id)
        assertEquals(setOf(a.meta.id), vm.state.value.form.selected)
        assertEquals(setOf("Linde", "Akazie"), vm.state.value.available.map { it.colonyName }.toSet())
        vm.toggle(a.meta.id)
        vm.toggle(b.meta.id)
        vm.update(vm.state.value.form.copy(amountKg = "8"))
        vm.save()
        assertEquals(Grams(8_000), extractions.extractions.value.single().amount)
        assertEquals(listOf(null, id), removals.removals.value.sortedBy { it.colonyId == akazie.meta.id }.map { it.extractionId })

        val again = form(id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertEquals(emptyList<Any>(), extractions.extractions.value)
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `HV-23 a batch without a honey type takes the one type of its removals without asking`() {
        val a = removal(linde, 10_000, "Linden")
        val b = removal(akazie, 8_500, "linden")
        removals.removals.value = listOf(a, b)
        val vm = form()
        vm.toggle(a.meta.id)
        vm.toggle(b.meta.id)

        vm.save()

        assertNull(vm.state.value.question)
        assertEquals("Linden", harvest.batches.value.single().honeyType)
        assertEquals(1, extractions.extractions.value.size)
    }

    @Test
    fun `HV-23 removals of another honey type than the batch ask whether the type changes, keep is always offered`() {
        harvest.batches.value = listOf(july.copy(honeyType = "Raps"))
        val a = removal(linde, 10_000, "Linden")
        removals.removals.value = listOf(a)
        val vm = form()
        vm.toggle(a.meta.id)

        vm.save()

        assertEquals(listOf("Linden"), vm.state.value.question?.types)
        assertEquals(emptyList<Any>(), extractions.extractions.value)

        vm.answer("Linden")
        assertEquals("Linden", harvest.batches.value.single().honeyType)
        assertEquals(1, extractions.extractions.value.size)
        assertTrue(vm.state.value.closed)
    }

    @Test
    fun `HQ-01 changing the honey type with an extraction keeps the quality class and the mark`() {
        harvest.batches.value = listOf(july.copy(honeyType = "Raps", qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.LINDEN, qualityMark = true))
        val a = removal(linde, 10_000, "Linden")
        removals.removals.value = listOf(a)
        val vm = form()
        vm.toggle(a.meta.id)
        vm.save()

        vm.answer("Linden")

        val saved = harvest.batches.value.single()
        assertEquals(listOf("Linden", de.oswaldpitscheider.hivedirector.core.model.QualityClass.LINDEN, true), listOf(saved.honeyType, saved.qualityClass, saved.qualityMark))
    }

    @Test
    fun `HQ-17 the water content is saved with the extraction, empty is no value, a wrong one is rejected`() {
        val vm = form()
        vm.update(vm.state.value.form.copy(amountKg = "20", water = "17,25"))
        vm.save()

        assertEquals(17_250, extractions.extractions.value.single().waterMilli)
        val saved = extractions.extractions.value.single()
        val again = form(saved.meta.id)
        assertEquals("17.25", again.state.value.form.water)
        again.update(again.state.value.form.copy(water = ""))
        again.save()
        assertNull(extractions.extractions.value.single().waterMilli)

        val bad = form()
        bad.update(bad.state.value.form.copy(amountKg = "20", water = "50"))
        bad.save()
        assertEquals(ValidationError.WATER_OUT_OF_RANGE, bad.state.value.errors[ExtractionField.WATER])
        assertEquals(1, extractions.extractions.value.size)
    }

    @Test
    fun `HQ-18 the water content is judged by the class and the mark of the batch`() {
        harvest.batches.value = listOf(july.copy(qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.BLOSSOM, qualityMark = true))
        val vm = form()
        assertNull(vm.state.value.waterVerdict)

        vm.update(vm.state.value.form.copy(water = "18,5"))
        assertEquals(de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.WITHIN, vm.state.value.waterVerdict)
        vm.update(vm.state.value.form.copy(water = "18,6"))
        assertEquals(de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.TOO_HIGH, vm.state.value.waterVerdict)
        vm.update(vm.state.value.form.copy(water = "abc"))
        assertNull(vm.state.value.waterVerdict)

        harvest.batches.value = listOf(july.copy(qualityMark = false))
        val plain = form()
        plain.update(plain.state.value.form.copy(water = "18,6"))
        assertEquals(de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.WITHIN, plain.state.value.waterVerdict)
    }

    @Test
    fun `HV-23 keeping the type of the batch saves the extraction and leaves the type`() {
        harvest.batches.value = listOf(july.copy(honeyType = "Raps"))
        val a = removal(linde, 10_000, "Linden")
        removals.removals.value = listOf(a)
        val vm = form()
        vm.toggle(a.meta.id)
        vm.save()

        vm.answer(null)

        assertEquals("Raps", harvest.batches.value.single().honeyType)
        assertEquals(1, extractions.extractions.value.size)
    }

    @Test
    fun `HV-23 several types without a batch type are all offered, removals without a type ask nothing`() {
        val a = removal(linde, 10_000, "Linden")
        val b = removal(akazie, 8_500, "Raps")
        val plain = removal(akazie, 1_000, null)
        removals.removals.value = listOf(a, b, plain)
        val vm = form()
        vm.toggle(a.meta.id)
        vm.toggle(b.meta.id)
        vm.save()
        assertEquals(listOf("Linden", "Raps"), vm.state.value.question?.types)

        val quiet = form()
        quiet.toggle(plain.meta.id)
        quiet.save()
        assertNull(quiet.state.value.question)
    }
}
