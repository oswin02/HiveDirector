package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// MO-03: the own subcategories below the fixed categories.
class SubcategoriesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val bookings = FakeBookingRepository()
    private val viewModel by lazy { SubcategoriesViewModel(bookings) }
    private val state get() = viewModel.state.value

    private fun sub(category: BookingCategory, name: String) = BookingSubcategory(testMeta(), category, name)

    @Test
    fun `MO-03 the subcategories are listed by category and name`() {
        bookings.subcategories.value = listOf(sub(BookingCategory.FEED, "Sirup"), sub(BookingCategory.MATERIAL, "Gläser"), sub(BookingCategory.MATERIAL, "Deckel"))

        assertEquals(listOf("Deckel", "Gläser", "Sirup"), state.items.map { it.name })
        assertEquals(listOf(BookingCategory.MATERIAL, BookingCategory.MATERIAL, BookingCategory.FEED), state.items.map { it.category })
    }

    @Test
    fun `MO-03 a subcategory is added to a category, and the dialog closes`() {
        viewModel.startAdding(BookingCategory.MATERIAL)
        assertEquals(SubcategoryEdit(null, BookingCategory.MATERIAL, ""), state.editing)

        viewModel.save(BookingCategory.MATERIAL, " Gläser ")

        assertEquals("Gläser", bookings.subcategories.value.single().name)
        assertNull(state.editing)
        assertNull(state.error)
    }

    @Test
    fun `MO-03 an empty name, a name that is too long, a name in use and a missing category are refused with their message`() {
        bookings.subcategories.value = listOf(sub(BookingCategory.MATERIAL, "Gläser"))
        viewModel.startAdding(null)

        viewModel.save(BookingCategory.MATERIAL, " ")
        assertEquals(ValidationError.NAME_MISSING, state.error)

        viewModel.save(BookingCategory.MATERIAL, "a".repeat(41))
        assertEquals(ValidationError.NAME_TOO_LONG, state.error)

        viewModel.save(BookingCategory.MATERIAL, "gläser")
        assertEquals(ValidationError.SUBCATEGORY_NAME_TAKEN, state.error)

        viewModel.save(null, "Neu")
        assertEquals(ValidationError.CATEGORY_MISSING, state.error)
        assertEquals(1, bookings.subcategories.value.size)
    }

    @Test
    fun `MO-03 a subcategory is renamed, the category stays`() {
        val jars = sub(BookingCategory.MATERIAL, "Gläser")
        bookings.subcategories.value = listOf(jars)

        viewModel.startRenaming(jars.meta.id)
        assertEquals(SubcategoryEdit(jars.meta.id, BookingCategory.MATERIAL, "Gläser"), state.editing)

        viewModel.save(BookingCategory.MATERIAL, "Honiggläser")

        assertEquals(listOf("Honiggläser", BookingCategory.MATERIAL), bookings.subcategories.value.single().let { listOf(it.name, it.category) })
        assertNull(state.editing)
    }

    @Test
    fun `MO-03 cancelling closes the dialog and forgets the message`() {
        viewModel.startAdding(BookingCategory.MATERIAL)
        viewModel.save(BookingCategory.MATERIAL, " ")

        viewModel.cancel()

        assertNull(state.editing)
        assertNull(state.error)
    }

    @Test
    fun `MO-03 LF-13 LF-23 deleting is in the dialog of the subcategory, asks first, and the bookings keep their category`() {
        val jars = sub(BookingCategory.MATERIAL, "Gläser")
        bookings.subcategories.value = listOf(jars)
        viewModel.startRenaming(jars.meta.id)

        viewModel.requestDelete(jars.meta.id)
        assertEquals(jars.meta.id, state.confirmingDelete)
        viewModel.dismissDelete()
        assertNull(state.confirmingDelete)
        assertEquals(1, bookings.subcategories.value.size)

        viewModel.requestDelete(jars.meta.id)
        viewModel.confirmDelete()

        assertEquals(emptyList<BookingSubcategory>(), bookings.subcategories.value)
        assertNull(state.confirmingDelete)
        assertNull(state.editing)
    }
}
