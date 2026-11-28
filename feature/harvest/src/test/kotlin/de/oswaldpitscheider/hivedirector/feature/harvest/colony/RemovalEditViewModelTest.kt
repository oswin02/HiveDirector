package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class RemovalEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val removals = FakeHarvestRemovalRepository()
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val ownTypes = FakeOwnHiveTypeRepository(hives)
    private val typeSettings = FakeHiveTypeSettingRepository()
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val harvest = FakeHarvestRepository()
    private val linde = colony("Linde")
    private val dadant = hive("V-1", type = HiveType.DADANT)

    init {
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, dadant, "2026-04-01"))
        hives.hives.value = listOf(dadant)
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.DADANT, combWeight = Grams(2_250)))
    }

    private fun form(id: UUID? = null) =
        RemovalEditViewModel(linde.meta.id, id, removals, harvest, colonies, hives, ownTypes, typeSettings, persons, settings, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HV-13 a new removal starts today with this device's person`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        settings.myPerson.value = anna.meta.id

        val state = form().state.value

        assertEquals(listOf(TODAY, anna.meta.id), listOf(state.form.date, state.form.personId))
        assertEquals("Linde", state.colonyName)
    }

    @Test
    fun `HV-13 HV-17 the combs are saved with the estimate of the hive type, the honey type trimmed`() {
        val form = form()

        form.update(form.state.value.form.copy(combs = "6", honeyType = " Linden "))
        form.save()

        val removal = removals.removals.value.single()
        assertEquals(listOf(6, Grams(13_500), false, "Linden"), listOf(removal.combs, removal.amount, removal.amountEntered, removal.honeyType))
        assertTrue(form.state.value.closed)
    }

    @Test
    fun `HV-17 without a weight the combs are saved and the form points to the settings`() {
        typeSettings.settings.value = emptyList()
        val form = form()
        assertNull(form.state.value.combWeight)

        form.update(form.state.value.form.copy(combs = "6"))
        form.save()

        assertNull(removals.removals.value.single().amount)
    }

    @Test
    fun `HV-13 the amount weighed in kg is saved as it is`() {
        val form = form()

        form.update(form.state.value.form.copy(amountKg = "11,5"))
        form.save()

        assertEquals(listOf(null, Grams(11_500), true), removals.removals.value.single().let { listOf(it.combs, it.amount, it.amountEntered) })
    }

    @Test
    fun `HV-13 a saved weighed amount is opened as the language writes it and saved unchanged`() {
        val first = form()
        first.update(first.state.value.form.copy(amountKg = "11,5"))
        first.save()

        val again = form(removals.removals.value.single().meta.id)
        assertEquals("11,5", again.state.value.form.amountKg)
        again.save()

        assertEquals(Grams(11_500), removals.removals.value.single().amount)
    }

    @Test
    fun `HV-13 neither combs nor kg, too many combs and a date in the future are shown at their fields and save nothing`() {
        val form = form()

        form.save()
        assertEquals(ValidationError.REMOVAL_AMOUNT_MISSING, form.state.value.errors[RemovalField.COMBS])
        form.update(form.state.value.form.copy(combs = "100"))
        form.save()
        assertEquals(ValidationError.COMBS_OUT_OF_RANGE, form.state.value.errors[RemovalField.COMBS])
        form.update(form.state.value.form.copy(combs = "5", date = TODAY.plusDays(1)))
        form.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, form.state.value.errors[RemovalField.DATE])
        assertEquals(emptyList<Any>(), removals.removals.value)
        assertFalse(form.state.value.closed)
    }

    @Test
    fun `HV-18 a colony in a hive of a type that forbids removal is told so`() {
        assertTrue(form().state.value.allowed)
        val nuc = hive("N-1", type = HiveType.NUCLEUS_BOX)
        hives.hives.value = listOf(nuc)
        colonies.placements.value = listOf(placement(linde, nuc, "2026-04-01"))

        assertFalse(form().state.value.allowed)
    }

    @Test
    fun `HV-23 the honey types used before are offered, each once`() {
        removals.removals.value = listOf(
            removal("Linden"), removal("Raps"), removal("linden"), removal(null),
        )
        harvest.batches.value = listOf(batch("2026-06-A", "2026-06-01").copy(honeyType = "Blüte"))

        assertEquals(listOf("Blüte", "Linden", "Raps"), form().state.value.honeyTypes)
    }

    @Test
    fun `HV-19 an existing removal is edited, the estimate follows the combs, and it is deleted after asking`() {
        val form0 = form()
        form0.update(form0.state.value.form.copy(combs = "6"))
        form0.save()
        val saved = removals.removals.value.single()
        val form = form(saved.meta.id)

        assertEquals("6", form.state.value.form.combs)
        form.update(form.state.value.form.copy(combs = "4"))
        form.save()
        assertEquals(Grams(9_000), removals.removals.value.single().amount)

        val again = form(saved.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertEquals(emptyList<Any>(), removals.removals.value)
        assertTrue(again.state.value.closed)
    }

    private fun removal(honeyType: String?) =
        de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval(testMeta(), linde.meta.id, TODAY, 3, honeyType = honeyType)
}
