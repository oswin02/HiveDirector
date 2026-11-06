package de.oswaldpitscheider.hivedirector.feature.hives.hive

import org.junit.jupiter.api.Assertions.assertNull
import de.oswaldpitscheider.hivedirector.core.testing.ownType
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.hive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class HiveEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private val types = FakeOwnHiveTypeRepository(hives)

    private val colonies = FakeColonyRepository()

    private val typeSettings = FakeHiveTypeSettingRepository()

    private fun newHive() = HiveEditViewModel(id = null, hives = hives, apiaries = apiaries, types = types, typeSettings = typeSettings, colonies = colonies)

    private fun edit(id: UUID) = HiveEditViewModel(id = id, hives = hives, apiaries = apiaries, types = types, typeSettings = typeSettings, colonies = colonies)

    private val saved get() = hives.hives.value.orEmpty()

    @Test
    fun `HM-10 a new hive with a number only is saved as active and opened`() {
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "V-014"))
        viewModel.save()

        val hive = saved.single()
        assertEquals("V-014", hive.number.value)
        assertEquals(HiveStatus.ACTIVE, hive.status)
        assertEquals(hive.meta.id, viewModel.state.value.createdId)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-11 a number with a pipe is rejected at the number field`() {
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "V|014"))
        viewModel.save()

        assertEquals(mapOf(HiveField.NUMBER to ValidationError.HIVE_NUMBER_CONTAINS_PIPE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `HM-12 a number another hive uses, ignoring case, is rejected at the number field`() {
        hives.hives.value = listOf(hive("V-014"))
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "v-014"))
        viewModel.save()

        assertEquals(mapOf(HiveField.NUMBER to ValidationError.HIVE_NUMBER_TAKEN), viewModel.state.value.errors)
        assertEquals(1, saved.size)
    }

    @Test
    fun `HM-17 an empty number is rejected at the number field`() {
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "   "))
        viewModel.save()

        assertEquals(mapOf(HiveField.NUMBER to ValidationError.HIVE_NUMBER_MISSING), viewModel.state.value.errors)
    }

    @Test
    fun `HM-17 a number longer than 32 characters is rejected at the number field`() {
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "V".repeat(33)))
        viewModel.save()

        assertEquals(mapOf(HiveField.NUMBER to ValidationError.HIVE_NUMBER_TOO_LONG), viewModel.state.value.errors)
    }

    @Test
    fun `HM-17 the number is saved trimmed`() {
        val viewModel = newHive()

        viewModel.update(HiveForm(number = "  V-014 "))
        viewModel.save()

        assertEquals("V-014", saved.single().number.value)
    }

    @Test
    fun `HM-16 retiring an occupied hive is rejected at the status field`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        hives.occupied += v1.meta.id
        val viewModel = edit(v1.meta.id)

        viewModel.update(viewModel.state.value.form.copy(status = HiveStatus.RETIRED))
        viewModel.save()

        assertEquals(mapOf(HiveField.STATUS to ValidationError.HIVE_OCCUPIED), viewModel.state.value.errors)
        assertEquals(HiveStatus.ACTIVE, saved.single().status)
    }

    @Test
    fun `WA-13 an existing hive is shown in the form and can be changed, but not its apiary`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v1 = hive("V-1", name = "Big blue")
        hives.hives.value = listOf(v1)
        val viewModel = edit(v1.meta.id)

        assertEquals(HiveForm(number = "V-1", name = "Big blue"), viewModel.state.value.form)
        viewModel.update(viewModel.state.value.form.copy(apiaryId = orchard.meta.id, status = HiveStatus.RETIRED))
        viewModel.save()

        val hive = saved.single()
        assertEquals(null, hive.apiaryId)
        assertEquals(HiveStatus.RETIRED, hive.status)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `the apiaries are offered by name`() {
        val forest = apiary("Waldrand")
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(forest, orchard)

        val viewModel = newHive()

        assertEquals(
            listOf(ApiaryOption(orchard.meta.id, "Obstwiese"), ApiaryOption(forest.meta.id, "Waldrand")),
            viewModel.state.value.apiaries,
        )
    }

    @Test
    fun `a missing hive closes the screen`() {
        val viewModel = edit(UUID.randomUUID())

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HT-01 HT-03 the type is picked from the predefined types, the own types and no type, a new hive has none`() {
        val warre = ownType("Warré")
        types.types.value = listOf(warre)
        val viewModel = newHive()

        assertEquals(HiveType.entries.size + 2, viewModel.state.value.typeChoices.size)
        assertEquals(HiveTypeChoice.Own(warre.meta.id, "Warré"), viewModel.state.value.typeChoices[HiveType.entries.size])
        assertEquals(HiveTypeChoice.None, viewModel.state.value.form.type)
        viewModel.update(HiveForm(number = "V-1", type = HiveTypeChoice.Own(warre.meta.id, "Warré")))
        viewModel.save()

        assertEquals(warre.meta.id, saved.single().ownTypeId)
        assertNull(saved.single().type)
    }

    @Test
    fun `HT-01 the type of a hive is changed, also to no type`() {
        val v1 = hive("V-1", type = HiveType.ZANDER)
        hives.hives.value = listOf(v1)
        val viewModel = edit(v1.meta.id)

        assertEquals(HiveTypeChoice.Predefined(HiveType.ZANDER), viewModel.state.value.form.type)
        viewModel.update(viewModel.state.value.form.copy(type = HiveTypeChoice.None))
        viewModel.save()

        assertNull(saved.single().type)
    }

    @Test
    fun `HT-06 a hive whose own type was deleted keeps it until another type is picked`() {
        val gone = java.util.UUID.randomUUID()
        val v1 = hive("V-1", ownTypeId = gone)
        hives.hives.value = listOf(v1)
        val viewModel = edit(v1.meta.id)

        assertTrue(viewModel.state.value.form.deletedType)
        viewModel.update(viewModel.state.value.form.copy(name = "Blau"))
        viewModel.save()
        assertEquals(gone, saved.single().ownTypeId)

        val again = edit(v1.meta.id)
        again.update(again.state.value.form.copy(type = HiveTypeChoice.Predefined(HiveType.DADANT), deletedType = false))
        again.save()
        assertEquals(HiveType.DADANT, saved.single().type)
        assertNull(saved.single().ownTypeId)
    }

    @Test
    fun `HM-16 and LF-13 an occupied hive cannot be deleted from its edit form, and the app explains why`() {
        val v1 = hive("V-1")
        val linde = colony("Linde")
        hives.hives.value = listOf(v1)
        hives.occupied += v1.meta.id
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        val viewModel = edit(v1.meta.id)

        viewModel.requestDelete()

        assertTrue(viewModel.state.value.deleteBlocked)
        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(hives.deleted.isEmpty())
    }

    @Test
    fun `HM-18 and LF-13 an empty hive is deleted from its edit form after confirmation, and the form closes`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = edit(v1.meta.id)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertEquals(listOf(v1.meta.id), hives.deleted)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `LF-13 a cancelled deletion keeps the hive`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = edit(v1.meta.id)

        viewModel.requestDelete()
        viewModel.dismissDialog()

        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(hives.deleted.isEmpty())
    }

    @Test
    fun `HT-11 the picker offers the changed name of a predefined type`() {
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.ZANDER, name = "Zander 2"))

        val choices = newHive().state.value.typeChoices

        assertEquals(HiveTypeChoice.Predefined(HiveType.ZANDER, "Zander 2"), choices[1])
    }
}
