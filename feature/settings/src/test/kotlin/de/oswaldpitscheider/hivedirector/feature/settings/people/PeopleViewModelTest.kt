package de.oswaldpitscheider.hivedirector.feature.settings.people

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.person
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class PeopleViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val viewModel by lazy { PeopleViewModel(persons, settings) }

    @Test
    fun `WA-01 WA-02 people are listed in natural order, with inactive ones and this device's person marked`() {
        val hans = person("Hans")
        val anna = person("Anna 10")
        val old = person("Anna 2", active = false)
        persons.persons.value = listOf(hans, anna, old)
        settings.myPerson.value = hans.meta.id

        assertEquals(
            listOf(
                PersonRow(old.meta.id, "Anna 2", active = false, isMe = false),
                PersonRow(anna.meta.id, "Anna 10", active = true, isMe = false),
                PersonRow(hans.meta.id, "Hans", active = true, isMe = true),
            ),
            viewModel.state.value.people,
        )
    }

    @Test
    fun `WA-01 a person is added, and an empty name is rejected without saving`() {
        viewModel.startAdd()
        viewModel.edit { it.copy(name = " ") }
        viewModel.save()

        assertEquals(ValidationError.NAME_MISSING, viewModel.state.value.form?.error)
        assertEquals(emptyList<Any>(), persons.persons.value)

        viewModel.edit { it.copy(name = "Hans") }
        viewModel.save()

        assertNull(viewModel.state.value.form)
        assertEquals(listOf("Hans"), persons.persons.value.map { it.name })
    }

    @Test
    fun `WA-01 a person is renamed and marked inactive`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans)

        viewModel.startEdit(hans.meta.id)
        viewModel.edit { it.copy(name = "Hans M.", active = false) }
        viewModel.save()

        val saved = persons.persons.value.single()
        assertEquals("Hans M.", saved.name)
        assertEquals(false, saved.active)
    }

    @Test
    fun `WA-02 this is me makes the person the device's person, and unticking it clears the choice`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans)

        viewModel.startEdit(hans.meta.id)
        viewModel.edit { it.copy(isMe = true) }
        viewModel.save()
        assertEquals(hans.meta.id, settings.myPerson.value)

        viewModel.startEdit(hans.meta.id)
        assertEquals(true, viewModel.state.value.form?.isMe)
        viewModel.edit { it.copy(isMe = false) }
        viewModel.save()
        assertNull(settings.myPerson.value)
    }

    @Test
    fun `WA-02 a new person can be this device's person right away`() {
        viewModel.startAdd()
        viewModel.edit { it.copy(name = "Anna", isMe = true) }
        viewModel.save()

        assertEquals(persons.persons.value.single().meta.id, settings.myPerson.value)
    }
}
