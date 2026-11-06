package de.oswaldpitscheider.hivedirector.feature.settings.hivetypes

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.ownType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class OwnHiveTypesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val types = FakeOwnHiveTypeRepository(hives)
    private val settings = FakeHiveTypeSettingRepository()
    private val viewModel by lazy { OwnHiveTypesViewModel(types, settings) }

    private val warre = ownType("Warré")
    private val box10 = ownType("Box 10")
    private val box2 = ownType("Box 2")

    @Test
    fun `HT-04 the own types are listed in natural order with the number of hives that have them`() {
        types.types.value = listOf(warre, box10, box2)
        hives.hives.value = listOf(hive("V-1", ownTypeId = warre.meta.id), hive("V-2", ownTypeId = warre.meta.id))

        assertEquals(
            listOf(OwnTypeRow(box2.meta.id, "Box 2", 0, LabelColour.TEAL), OwnTypeRow(box10.meta.id, "Box 10", 0, LabelColour.TEAL), OwnTypeRow(warre.meta.id, "Warré", 2, LabelColour.TEAL)),
            viewModel.state.value.types,
        )
    }

    @Test
    fun `HT-04 a type is added and renamed, a taken or empty name is rejected with a message`() {
        types.types.value = listOf(warre)

        viewModel.startAdd()
        viewModel.edit(" warré ")
        viewModel.save()
        assertEquals(ValidationError.OWN_TYPE_NAME_TAKEN, viewModel.state.value.form?.error)
        viewModel.edit("")
        viewModel.save()
        assertEquals(ValidationError.NAME_MISSING, viewModel.state.value.form?.error)
        viewModel.edit("Box")
        viewModel.save()
        assertNull(viewModel.state.value.form)

        viewModel.startEdit(warre.meta.id)
        assertEquals("Warré", viewModel.state.value.form?.name)
        viewModel.edit("Warré flach")
        viewModel.save()
        assertEquals(listOf("Box", "Warré flach"), viewModel.state.value.types.map { it.name })
    }

    @Test
    fun `HT-06 a type a hive has is not deleted and the app says how many hives have it, an unused one is deleted`() {
        types.types.value = listOf(warre, box2)
        hives.hives.value = listOf(hive("V-1", ownTypeId = warre.meta.id), hive("V-2", ownTypeId = warre.meta.id))

        viewModel.startEdit(warre.meta.id)
        viewModel.requestDelete()
        assertEquals(2, viewModel.state.value.form?.inUseBy)
        assertEquals(false, viewModel.state.value.form?.confirmingDelete)
        assertEquals(2, viewModel.state.value.types.size)

        viewModel.startEdit(box2.meta.id)
        viewModel.requestDelete()
        viewModel.delete()
        assertNull(viewModel.state.value.form)
        assertEquals(listOf("Warré"), viewModel.state.value.types.map { it.name })
    }

    @Test
    fun `LF-13 deleting an own type asks first, and a cancelled deletion keeps it`() {
        types.types.value = listOf(box2)

        viewModel.startEdit(box2.meta.id)
        viewModel.requestDelete()

        assertEquals(true, viewModel.state.value.form?.confirmingDelete)
        assertEquals(1, viewModel.state.value.types.size)

        viewModel.dismissDelete()

        assertEquals(false, viewModel.state.value.form?.confirmingDelete)
        assertEquals(1, viewModel.state.value.types.size)
    }

    @Test
    fun `HT-10 a new type is offered the first free colour, the picked colour is saved and shown`() {
        types.types.value = listOf(OwnHiveType(warre.meta, "Warré", LabelColour.TEAL))

        viewModel.startAdd()
        assertEquals(LabelColour.BROWN, viewModel.state.value.form?.colour)
        viewModel.edit("Box")
        viewModel.pickColour(LabelColour.GREY)
        viewModel.save()

        assertEquals(LabelColour.GREY, types.types.value.single { it.name == "Box" }.colour)
        assertEquals(listOf(LabelColour.GREY, LabelColour.TEAL), viewModel.state.value.types.map { it.colour })
        viewModel.startEdit(warre.meta.id)
        assertEquals(LabelColour.TEAL, viewModel.state.value.form?.colour)
    }

    @Test
    fun `HT-11 the predefined types come in their order with their defaults, HT-12 without removal for nucleus box and mating nuc`() {
        val rows = viewModel.state.value.predefined

        assertEquals(HiveType.entries, rows.map { it.type })
        assertEquals(listOf(true, true, true, true, false, false), rows.map { it.removalAllowed })
        assertEquals(listOf(LabelColour.BLUE, LabelColour.GREEN, LabelColour.RED, LabelColour.PURPLE, LabelColour.ORANGE, LabelColour.PINK), rows.map { it.colour })
        assertEquals(listOf(null, null, null, null, null, null), rows.map { it.name })
        assertEquals(listOf(null, null, null, null, null, null), rows.map { it.combWeight })
    }

    @Test
    fun `HT-11 a predefined type keeps only what was changed, a name left empty and a colour like the default stay defaults`() {
        viewModel.startEditPredefined(HiveType.DADANT)
        viewModel.edit(" ")
        viewModel.pickColour(LabelColour.BLUE)
        viewModel.setRemovalAllowed(false)
        viewModel.editWeight("2,25")
        viewModel.save()

        val saved = settings.settings.value.single()
        assertEquals(listOf(HiveType.DADANT, null, null, false, Grams(2_250)), listOf(saved.code, saved.name, saved.colour, saved.removalAllowed, saved.combWeight))
        assertNull(viewModel.state.value.form)
        val row = viewModel.state.value.predefined.first { it.type == HiveType.DADANT }
        assertEquals(listOf(false, Grams(2_250)), listOf(row.removalAllowed, row.combWeight))
    }

    @Test
    fun `HT-11 a predefined type is renamed and recoloured, and its form shows the changed values`() {
        viewModel.startEditPredefined(HiveType.ZANDER)
        viewModel.edit("Zander 2")
        viewModel.pickColour(LabelColour.GREY)
        viewModel.save()

        viewModel.startEditPredefined(HiveType.ZANDER)
        assertEquals(listOf("Zander 2", LabelColour.GREY), listOf(viewModel.state.value.form?.name, viewModel.state.value.form?.colour))
    }

    @Test
    fun `HT-11 reset returns a predefined type to its defaults`() {
        viewModel.startEditPredefined(HiveType.ZANDER)
        viewModel.edit("Zander 2")
        viewModel.save()
        viewModel.startEditPredefined(HiveType.ZANDER)

        viewModel.reset()

        assertNull(viewModel.state.value.form)
        assertNull(viewModel.state.value.predefined.first { it.type == HiveType.ZANDER }.name)
    }

    @Test
    fun `HV-20 a bad weight is shown at the weight field and nothing is saved`() {
        viewModel.startEditPredefined(HiveType.DADANT)
        viewModel.editWeight("2,555")
        viewModel.save()

        assertEquals(ValidationError.WEIGHT_TOO_MANY_DECIMALS, viewModel.state.value.form?.weightError)
        assertNull(viewModel.state.value.form?.error)
        assertEquals(emptyList<Any>(), settings.settings.value)
    }

    @Test
    fun `HT-12 HV-20 an own type saves whether honey can be removed and the weight of its honey comb`() {
        viewModel.startAdd()
        viewModel.edit("Warré")
        viewModel.setRemovalAllowed(false)
        viewModel.editWeight("1.8")
        viewModel.save()

        val saved = types.types.value.single()
        assertEquals(listOf(false, Grams(1_800)), listOf(saved.removalAllowed, saved.combWeight))
        viewModel.startEdit(saved.meta.id)
        assertEquals(listOf(false, "1.8"), listOf(viewModel.state.value.form?.removalAllowed, viewModel.state.value.form?.combWeight))
    }

    @Test
    fun `HT-11 a predefined type cannot be deleted`() {
        viewModel.startEditPredefined(HiveType.DADANT)

        viewModel.requestDelete()

        assertEquals(false, viewModel.state.value.form?.confirmingDelete)
    }
}
