package de.oswaldpitscheider.hivedirector.feature.reminders.treatment

import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.template
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class TreatmentEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val treatments = FakeTreatmentRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }

    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val templates = FakeTemplateRepository()
    private val purchases = FakeMedicinePurchaseRepository()

    private fun editOf(id: UUID? = null, templateId: UUID? = null) =
        TreatmentEditViewModel(linde.meta.id, id, templateId, treatments, templates, colonies, persons, settings, purchases, TEST_CLOCK, TEST_ZONE)

    private fun TreatmentEditViewModel.change(block: TreatmentForm.() -> TreatmentForm) = update(state.value.form.block())

    private val saved: Treatment get() = treatments.treatments.value.single()

    @Test
    fun `RM-10 a treatment is saved with start date, product and withdrawal days`() {
        val edit = editOf()
        edit.change { copy(product = "Oxalsäure", withdrawalDays = "0") }

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(TODAY, saved.date)
        assertEquals("Oxalsäure", saved.product)
        assertEquals(0, saved.withdrawalDays)
        assertNull(saved.endDate)
        assertNull(saved.dose)
        assertNull(saved.notes)
    }

    @Test
    fun `RM-10 end date, dose and notes are saved when given`() {
        val edit = editOf()
        edit.change {
            copy(date = TODAY.minusDays(7), endDate = TODAY.plusDays(14), product = "Ameisensäure", dose = "60 %", withdrawalDays = "5", notes = "Nassenheider")
        }

        edit.save()

        assertEquals(TODAY.plusDays(14), saved.endDate)
        assertEquals("60 %", saved.dose)
        assertEquals("Nassenheider", saved.notes)
    }

    @Test
    fun `RM-10 a missing product is shown at the field`() {
        val edit = editOf()
        edit.change { copy(withdrawalDays = "0") }

        edit.save()

        assertEquals(ValidationError.PRODUCT_MISSING, edit.state.value.errors[TreatmentField.PRODUCT])
        assertTrue(treatments.treatments.value.isEmpty())
    }

    @Test
    fun `RM-11 the withdrawal days start empty and must be entered`() {
        val edit = editOf()
        assertEquals("", edit.state.value.form.withdrawalDays)
        edit.change { copy(product = "Oxalsäure") }

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, edit.state.value.errors[TreatmentField.WITHDRAWAL_DAYS])
    }

    @Test
    fun `RM-11 withdrawal days that are not a whole number are rejected`() {
        val edit = editOf()
        edit.change { copy(product = "Oxalsäure", withdrawalDays = "2,5") }

        edit.save()

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, edit.state.value.errors[TreatmentField.WITHDRAWAL_DAYS])
    }

    @Test
    fun `RM-14 a start date in the future is shown at the date`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.today)
        edit.change { copy(date = TODAY.plusDays(1), product = "Oxalsäure", withdrawalDays = "0") }

        edit.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, edit.state.value.errors[TreatmentField.DATE])
    }

    @Test
    fun `RM-15 an end date before the start is shown at the end date, and it can be cleared`() {
        val edit = editOf()
        edit.change { copy(endDate = TODAY.minusDays(1), product = "Oxalsäure", withdrawalDays = "0") }

        edit.save()
        assertEquals(ValidationError.END_BEFORE_START, edit.state.value.errors[TreatmentField.END_DATE])

        edit.change { copy(endDate = null) }
        edit.save()
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `RM-12 editing loads the treatment and saves the change`() {
        val existing = treatment(linde, "2026-10-01", withdrawalDays = 3, endDate = "2026-10-05")
        treatments.treatments.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        assertFalse(edit.state.value.isNew)
        assertEquals(LocalDate.parse("2026-10-05"), edit.state.value.form.endDate)
        assertEquals("3", edit.state.value.form.withdrawalDays)

        edit.change { copy(withdrawalDays = "10") }
        edit.save()

        assertEquals(10, saved.withdrawalDays)
        assertEquals(existing.meta.version + 1, saved.meta.version)
    }

    @Test
    fun `RM-12 deleting asks first and then removes the treatment`() {
        val existing = treatment(linde, "2026-10-01", withdrawalDays = 3)
        treatments.treatments.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(treatments.treatments.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `a treatment that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `WA-02 a new treatment gets this device's person, which can be changed`() {
        val hans = person("Hans")
        val anna = person("Anna")
        persons.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        val edit = editOf()
        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, anna.meta.id, hans.meta.id), edit.state.value.persons.map { it.first })

        edit.change { copy(product = "Oxalsäure", withdrawalDays = "0", personId = anna.meta.id) }
        edit.save()

        assertEquals(anna.meta.id, saved.personId)
    }

    @Test
    fun `WA-02 an edited treatment keeps its person`() {
        val otto = person("Otto", active = false)
        persons.persons.value = listOf(otto)
        settings.myPerson.value = person("Hans").meta.id
        val stored = treatment(linde, TODAY.toString(), withdrawalDays = 0).copy(personId = otto.meta.id)
        treatments.treatments.value = listOf(stored)

        val edit = editOf(stored.meta.id)

        assertEquals(otto.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, otto.meta.id), edit.state.value.persons.map { it.first })
    }

    @Test
    fun `TP-11 TP-22 a form opened from a template is filled from it, the withdrawal days stay empty`() {
        val me = UUID.randomUUID()
        settings.myPerson.value = me
        val formic = template("Formic", TemplateContent.Treatment("Formic acid", "60 %", lengthDays = 14, notes = "evening"), quickAction = true)
        templates.templates.value = listOf(formic)

        val edit = editOf(templateId = formic.meta.id)

        val form = edit.state.value.form
        assertEquals(TreatmentForm(TODAY, TODAY.plusDays(13), "Formic acid", "60 %", "", "evening", me), form)
        assertTrue(edit.state.value.isNew)
    }

    @Test
    fun `TP-11 a form from a template is an ordinary new treatment, saved with the withdrawal days the beekeeper enters`() {
        val formic = template("Formic", TemplateContent.Treatment("Formic acid"), quickAction = true)
        templates.templates.value = listOf(formic)
        val edit = editOf(templateId = formic.meta.id)

        edit.save()
        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, edit.state.value.errors[TreatmentField.WITHDRAWAL_DAYS])
        edit.change { copy(withdrawalDays = "21") }
        edit.save()

        assertEquals(21, saved.withdrawalDays)
        assertEquals("Formic acid", saved.product)
    }

    @Test
    fun `TP-11 a template that is gone leaves an empty form`() {
        val edit = editOf(templateId = UUID.randomUUID())

        assertEquals(TreatmentForm(TODAY), edit.state.value.form.copy(personId = null))
    }

    // "Medicine from" (TR-03)

    private fun purchase(product: String, date: String = "2026-06-01") =
        MedicinePurchase(testMeta(), product, batchNumber = "B-17", purchasedOn = java.time.LocalDate.parse(date))

    @Test
    fun `TR-03 the purchases to choose from are listed newest first`() {
        val old = purchase("Alt", "2026-01-01")
        val new = purchase("Neu", "2026-06-01")
        purchases.purchases.value = listOf(old, new)

        assertEquals(listOf("Neu", "Alt"), editOf().state.value.purchases.map { it.product })
    }

    @Test
    fun `TR-03 choosing a purchase fills an empty product, dose and withdrawal days stay empty`() {
        val oxalic = purchase("Oxalsäure 3,5 %").also { purchases.purchases.value = listOf(it) }
        val edit = editOf()

        edit.pickPurchase(oxalic.meta.id)

        assertEquals(oxalic.meta.id, edit.state.value.form.purchaseId)
        assertEquals("Oxalsäure 3,5 %", edit.state.value.form.product)
        assertEquals("", edit.state.value.form.dose)
        assertEquals("", edit.state.value.form.withdrawalDays)
    }

    @Test
    fun `TR-03 choosing a purchase keeps a product that was already typed`() {
        val oxalic = purchase("Oxalsäure 3,5 %").also { purchases.purchases.value = listOf(it) }
        val edit = editOf()
        edit.change { copy(product = "Oxalsäure") }

        edit.pickPurchase(oxalic.meta.id)

        assertEquals("Oxalsäure", edit.state.value.form.product)
        assertEquals(oxalic.meta.id, edit.state.value.form.purchaseId)
    }

    @Test
    fun `TR-03 the treatment is saved with its purchase and the choice can be cleared`() {
        val oxalic = purchase("Oxalsäure").also { purchases.purchases.value = listOf(it) }
        val edit = editOf()
        edit.pickPurchase(oxalic.meta.id)
        edit.change { copy(withdrawalDays = "0") }
        edit.save()

        assertEquals(oxalic.meta.id, saved.purchaseId)

        val again = editOf(saved.meta.id)
        assertEquals(oxalic.meta.id, again.state.value.form.purchaseId)
        again.pickPurchase(null)
        again.save()
        assertNull(saved.purchaseId)
    }

    @Test
    fun `TR-03 RM-11 choosing a purchase never suggests a withdrawal period`() {
        val oxalic = purchase("Oxalsäure").also { purchases.purchases.value = listOf(it) }
        val edit = editOf()

        edit.pickPurchase(oxalic.meta.id)
        edit.save()

        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, edit.state.value.errors[TreatmentField.WITHDRAWAL_DAYS])
    }
}
