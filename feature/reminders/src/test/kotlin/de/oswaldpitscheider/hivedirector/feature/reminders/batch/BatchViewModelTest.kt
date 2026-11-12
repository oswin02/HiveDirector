package de.oswaldpitscheider.hivedirector.feature.reminders.batch

import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentField
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class BatchViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiary = UUID.randomUUID()
    private val ids = listOf(colony("Linde"), colony("Akazie"), colony("Raps")).map { it.meta.id }
    private val selection = ColonySelection().apply { add(apiary, ids) }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val purchases = FakeMedicinePurchaseRepository()

    private fun treatmentsOf() = BatchTreatmentViewModel(ids, treatments, persons, settings, purchases, selection, TEST_CLOCK, TEST_ZONE)

    private fun tasksOf() = BatchTaskViewModel(ids, tasks, persons, settings, selection, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `WA-09 one form saves one treatment per colony with the same values, and says how many`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans)
        settings.myPerson.value = hans.meta.id
        val vm = treatmentsOf()
        assertEquals(3, vm.state.value.count)
        vm.update(vm.state.value.form.copy(product = "Oxalsäure", dose = "50 ml", withdrawalDays = "0", endDate = TODAY))

        vm.save()

        val saved = treatments.treatments.value
        assertEquals(ids.toSet(), saved.map { it.colonyId }.toSet())
        assertEquals(setOf("Oxalsäure"), saved.map { it.product }.toSet())
        assertEquals(setOf(0), saved.map { it.withdrawalDays }.toSet())
        assertEquals(setOf(hans.meta.id), saved.map { it.personId }.toSet())
        assertEquals(3, vm.state.value.saved)
        assertEquals(emptyList<UUID>(), selection.at(apiary))
    }

    @Test
    fun `WA-09 RM-11 the withdrawal days start empty and must be entered, nothing is saved without them`() {
        val vm = treatmentsOf()
        assertEquals("", vm.state.value.form.withdrawalDays)
        vm.update(vm.state.value.form.copy(product = "Oxalsäure"))

        vm.save()

        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, vm.state.value.errors[TreatmentField.WITHDRAWAL_DAYS])
        assertEquals(emptyList<Any>(), treatments.treatments.value)
        assertNull(vm.state.value.saved)
        assertEquals(ids, selection.at(apiary))
    }

    @Test
    fun `WA-10 one form creates a task per colony with the same title, due date and person`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        val vm = tasksOf()
        vm.update(vm.state.value.form.copy(title = "Honigraum aufsetzen", dueDate = TODAY.plusDays(3), personId = anna.meta.id))

        vm.save()

        val saved = tasks.tasks.value
        assertEquals(ids.toSet(), saved.map { it.colonyId }.toSet())
        assertEquals(setOf("Honigraum aufsetzen"), saved.map { it.title }.toSet())
        assertEquals(setOf(TODAY.plusDays(3)), saved.map { it.dueDate }.toSet())
        assertEquals(setOf(anna.meta.id), saved.map { it.personId }.toSet())
        assertEquals(3, vm.state.value.saved)
    }

    @Test
    fun `WA-10 a task without a title is not saved for any colony`() {
        val vm = tasksOf()

        vm.save()

        assertEquals(ValidationError.TITLE_MISSING, vm.state.value.error)
        assertEquals(emptyList<Any>(), tasks.tasks.value)
    }

    private fun purchase(product: String) = MedicinePurchase(testMeta(), product, batchNumber = "B-17", purchasedOn = java.time.LocalDate.parse("2026-06-01"))

    @Test
    fun `TR-09 the purchase is named once and every treatment of the batch gets it`() {
        val oxalic = purchase("Oxalsäure 3,5 %").also { purchases.purchases.value = listOf(it) }
        val vm = treatmentsOf()
        vm.update(vm.state.value.form.copy(dose = "50 ml", withdrawalDays = "0"))

        vm.pickPurchase(oxalic.meta.id)
        vm.save()

        assertEquals(setOf(oxalic.meta.id), treatments.treatments.value.map { it.purchaseId }.toSet())
        assertEquals(3, treatments.treatments.value.size)
        assertEquals(setOf("Oxalsäure 3,5 %"), treatments.treatments.value.map { it.product }.toSet())
    }

    @Test
    fun `TR-09 choosing a purchase keeps a product that was typed and never fills dose or withdrawal days`() {
        val oxalic = purchase("Oxalsäure 3,5 %").also { purchases.purchases.value = listOf(it) }
        val vm = treatmentsOf()
        vm.update(vm.state.value.form.copy(product = "Oxalsäure"))

        vm.pickPurchase(oxalic.meta.id)

        assertEquals("Oxalsäure", vm.state.value.form.product)
        assertEquals(listOf("", ""), listOf(vm.state.value.form.dose, vm.state.value.form.withdrawalDays))
    }

    @Test
    fun `TR-09 without a choice the treatments name no purchase, and the choice is offered only with purchases`() {
        val vm = treatmentsOf()
        assertEquals(emptyList<MedicinePurchase>(), vm.state.value.purchases)
        vm.update(vm.state.value.form.copy(product = "Oxalsäure", withdrawalDays = "0"))

        vm.save()

        assertEquals(setOf<java.util.UUID?>(null), treatments.treatments.value.map { it.purchaseId }.toSet())
    }
}
