package de.oswaldpitscheider.hivedirector.feature.settings.hivetypes

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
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
    private val viewModel by lazy { OwnHiveTypesViewModel(types) }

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
}
