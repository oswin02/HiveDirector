package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeFeedingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.feeding
import de.oswaldpitscheider.hivedirector.core.testing.person
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class FeedingEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val feedings = FakeFeedingRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()

    private fun editOf(id: UUID? = null) = FeedingEditViewModel(linde.meta.id, id, feedings, colonies, persons, settings, TEST_CLOCK, TEST_ZONE)

    private fun FeedingEditViewModel.change(block: FeedingForm.() -> FeedingForm) = update(state.value.form.block())

    private val saved: Feeding get() = feedings.feedings.value.single()

    @Test
    fun `FD-04 a new feeding starts today without a feed and with this device's person, and is saved with its values`() {
        val hans = person("Hans").also { persons.persons.value = listOf(it) }
        settings.myPerson.value = hans.meta.id
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)
        assertNull(edit.state.value.form.feed)
        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals("Linde", edit.state.value.colonyName)

        edit.change { copy(feed = FeedKind.SYRUP_3_2, product = " Apiinvert ", amount = "5,25", notes = "Herbst") }
        edit.save(TASK)

        assertTrue(edit.state.value.closed)
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(FeedKind.SYRUP_3_2, saved.feed)
        assertEquals(FeedUnit.LITRE, saved.unit)
        assertEquals("Apiinvert", saved.product)
        assertEquals(5_250, saved.amountMilli)
        assertEquals("Herbst", saved.notes)
        assertEquals(hans.meta.id, saved.personId)
    }

    @Test
    fun `FD-04 a feeding without an amount is saved, a point works as the decimal separator`() {
        val edit = editOf()
        edit.change { copy(feed = FeedKind.FONDANT) }
        edit.save(TASK)
        assertNull(saved.amountMilli)

        val second = editOf()
        second.change { copy(feed = FeedKind.HONEY, amount = "2.5") }
        second.save(TASK)
        assertEquals(2_500, feedings.feedings.value.last().amountMilli)
    }

    @Test
    fun `FD-04 no feed is not saved and the form says so`() {
        val edit = editOf()

        edit.save(TASK)

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.FEED_MISSING, edit.state.value.errors[FeedingField.FEED])
        assertTrue(feedings.feedings.value.isEmpty())
    }

    @Test
    fun `FD-04 an amount that is no number, below 0,01, above 100 or with three decimals is rejected`() {
        listOf("x", "0", "100,01", "1,234", "-1").forEach { amount ->
            val edit = editOf()
            edit.change { copy(feed = FeedKind.SYRUP_1_1, amount = amount) }
            edit.save(TASK)
            assertEquals(ValidationError.FEEDING_AMOUNT_INVALID, edit.state.value.errors[FeedingField.AMOUNT], amount)
            assertFalse(edit.state.value.closed)
        }
        assertTrue(feedings.feedings.value.isEmpty())
    }

    @Test
    fun `FD-04 a product of more than 40 characters is rejected and a date in the future too`() {
        val edit = editOf()
        edit.change { copy(feed = FeedKind.OTHER, product = "x".repeat(41)) }
        edit.save(TASK)
        assertEquals(ValidationError.FEEDING_PRODUCT_TOO_LONG, edit.state.value.errors[FeedingField.PRODUCT])

        edit.change { copy(product = "", date = TODAY.plusDays(1)) }
        edit.save(TASK)
        assertEquals(ValidationError.DATE_IN_FUTURE, edit.state.value.errors[FeedingField.DATE])
    }

    @Test
    fun `FD-02 the unit follows from the feed and only other offers a choice, kilograms first`() {
        val edit = editOf()
        assertNull(edit.state.value.unit)

        edit.change { copy(feed = FeedKind.SYRUP_3_2, unit = FeedUnit.KILOGRAM) }
        assertEquals(FeedUnit.LITRE, edit.state.value.unit)
        assertFalse(edit.state.value.unitChoosable)

        edit.change { copy(feed = FeedKind.OTHER) }
        assertTrue(edit.state.value.unitChoosable)
        assertEquals(FeedUnit.KILOGRAM, edit.state.value.unit)
        edit.change { copy(unit = FeedUnit.LITRE, amount = "3") }
        edit.save(TASK)
        assertEquals(FeedUnit.LITRE, saved.unit)
    }

    @Test
    fun `FD-06 the reminder is offered for a new feeding, off, and in 7 days`() {
        val edit = editOf()

        assertTrue(edit.state.value.offersReminder)
        assertFalse(edit.state.value.form.remind)
        assertEquals("7", edit.state.value.form.remindDays)
    }

    @Test
    fun `FD-06 saving with the reminder on creates the task on the date plus the days, none when it is off`() {
        val edit = editOf()
        edit.change { copy(feed = FeedKind.SYRUP_3_2, date = TODAY.minusDays(2), remind = true, remindDays = "9") }

        edit.save(TASK)

        val task = feedings.followUps.single()
        assertEquals(linde.meta.id, task.colonyId)
        assertEquals(TODAY.plusDays(7), task.dueDate)
        assertEquals(TASK, task.title)

        val quiet = editOf()
        quiet.change { copy(feed = FeedKind.FONDANT) }
        quiet.save(TASK)
        assertEquals(1, feedings.followUps.size)
    }

    @Test
    fun `FD-06 days outside 1 to 60 are rejected with the reminder on, and ignored with it off`() {
        listOf("0", "61", "x").forEach { days ->
            val wrong = editOf()
            wrong.change { copy(feed = FeedKind.HONEY, remind = true, remindDays = days) }
            wrong.save(TASK)
            assertEquals(ValidationError.REMINDER_DAYS_OUT_OF_RANGE, wrong.state.value.errors[FeedingField.REMIND_DAYS], days)
            assertFalse(wrong.state.value.closed)
        }
        val off = editOf()
        off.change { copy(feed = FeedKind.HONEY, remind = false, remindDays = "x") }
        off.save(TASK)
        assertTrue(off.state.value.closed)
        assertEquals(1, feedings.feedings.value.size)
    }

    @Test
    fun `FD-07 an opened feeding shows its values, saving increases its version and offers no reminder`() {
        val record = feeding(linde, "2026-10-20", FeedKind.SYRUP_3_2, amountMilli = 5_250, product = "Apiinvert")
        feedings.feedings.value = listOf(record)
        val edit = editOf(record.meta.id)
        assertEquals(FeedKind.SYRUP_3_2, edit.state.value.form.feed)
        assertEquals("5,25", edit.state.value.form.amount)
        assertEquals("Apiinvert", edit.state.value.form.product)
        assertFalse(edit.state.value.offersReminder)

        edit.change { copy(amount = "7") }
        edit.save(TASK)

        assertEquals(2, saved.meta.version)
        assertEquals(7_000, saved.amountMilli)
        assertTrue(feedings.followUps.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `FD-07 delete asks first and then removes the feeding, a feeding that is gone closes the screen`() {
        val record = feeding(linde, "2026-10-20", FeedKind.FONDANT)
        feedings.feedings.value = listOf(record)
        val edit = editOf(record.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.dismissDelete()
        assertFalse(edit.state.value.confirmingDelete)
        edit.requestDelete()
        edit.confirmDelete()

        assertTrue(feedings.feedings.value.isEmpty())
        assertTrue(edit.state.value.closed)
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }

    private companion object {
        const val TASK = "Nachfüttern"
    }
}
