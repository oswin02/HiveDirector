package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.feature.hives.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.feature.hives.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.feature.hives.apiary
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ApiaryEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repository = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private fun newApiary() = ApiaryEditViewModel(id = null, repository = repository)

    private val saved get() = repository.apiaries.value.orEmpty()

    @Test
    fun `HM-01 a new apiary with a name only is saved and the screen closes`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home"))
        viewModel.save()

        assertEquals(listOf("Home"), saved.map { it.name })
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-01 an apiary without a name is not saved and the name field shows why`() {
        val viewModel = newApiary()

        viewModel.save()

        assertEquals(mapOf(ApiaryField.NAME to ValidationError.NAME_MISSING), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `HM-02 a latitude without longitude is rejected at the longitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46.5"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LONGITUDE to ValidationError.COORDINATES_INCOMPLETE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `HM-02 a longitude without latitude is rejected at the latitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", longitude = "11.3"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.COORDINATES_INCOMPLETE), viewModel.state.value.errors)
    }

    @Test
    fun `HM-04 a latitude outside -90 to 90 is rejected at the latitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "91", longitude = "11"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.LATITUDE_OUT_OF_RANGE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `HM-04 a longitude outside -180 to 180 is rejected at the longitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46", longitude = "-181"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LONGITUDE to ValidationError.LONGITUDE_OUT_OF_RANGE), viewModel.state.value.errors)
    }

    @Test
    fun `coordinates with a decimal comma are saved`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46,4983", longitude = "11,3548"))
        viewModel.save()

        assertEquals(46.4983 to 11.3548, saved.single().let { it.latitude to it.longitude })
    }

    @Test
    fun `a coordinate that is not a number is rejected at its field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "north", longitude = "11"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.NUMBER_INVALID_FORMAT), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `an existing apiary is shown in the form and can be changed`() {
        val home = apiary("Home", locationText = "Behind the house").copy(latitude = 46.5, longitude = 11.25)
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, repository = repository)

        assertEquals(
            ApiaryForm(name = "Home", locationText = "Behind the house", latitude = "46.5", longitude = "11.25"),
            viewModel.state.value.form,
        )
        viewModel.update(viewModel.state.value.form.copy(name = "Garden"))
        viewModel.save()

        assertEquals(listOf("Garden"), saved.map { it.name })
        assertEquals(home.meta.id, saved.single().meta.id)
    }

    @Test
    fun `a missing apiary closes the screen`() {
        val viewModel = ApiaryEditViewModel(id = UUID.randomUUID(), repository = repository)

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-03 deleting asks for confirmation first`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, repository = repository)

        viewModel.requestDelete()

        assertTrue(viewModel.state.value.confirmingDelete)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `HM-03 a confirmed deletion deletes the apiary and closes the screen`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, repository = repository)

        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertEquals(listOf(home.meta.id), repository.deleted)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-03 a cancelled deletion keeps the apiary`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, repository = repository)

        viewModel.requestDelete()
        viewModel.dismissDelete()

        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(repository.deleted.isEmpty())
    }
}
