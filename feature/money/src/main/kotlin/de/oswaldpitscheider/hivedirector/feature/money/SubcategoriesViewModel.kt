package de.oswaldpitscheider.hivedirector.feature.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SubcategoryRow(val id: UUID, val category: BookingCategory, val name: String)

/** The dialog that adds a subcategory, or renames the one with [id]; [category] is null until chosen for a new one. */
data class SubcategoryEdit(val id: UUID?, val category: BookingCategory?, val name: String)

data class SubcategoriesState(
    val items: List<SubcategoryRow> = emptyList(),
    val editing: SubcategoryEdit? = null,
    val error: ValidationError? = null,
    /** The subcategory a delete was asked for, until it is confirmed or dismissed. */
    val confirmingDelete: UUID? = null,
)

/** MO-03: adds, renames and deletes the own subcategories of the fixed categories. */
@HiltViewModel
class SubcategoriesViewModel @Inject constructor(private val bookings: BookingRepository) : ViewModel() {

    private data class Dialog(val editing: SubcategoryEdit? = null, val error: ValidationError? = null, val confirmingDelete: UUID? = null)

    private val dialog = MutableStateFlow(Dialog())

    val state: StateFlow<SubcategoriesState> = combine(bookings.observeSubcategories(), dialog) { list, d ->
        SubcategoriesState(list.map { SubcategoryRow(it.meta.id, it.category, it.name) }, d.editing, d.error, d.confirmingDelete)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SubcategoriesState())

    fun startAdding(category: BookingCategory?) = dialog.update { Dialog(editing = SubcategoryEdit(null, category, "")) }

    fun startRenaming(id: UUID) {
        val row = state.value.items.find { it.id == id } ?: return
        dialog.update { Dialog(editing = SubcategoryEdit(id, row.category, row.name)) }
    }

    fun cancel() = dialog.update { Dialog() }

    fun save(category: BookingCategory?, name: String) {
        val editing = dialog.value.editing ?: return
        if (category == null) {
            dialog.update { it.copy(error = ValidationError.CATEGORY_MISSING) }
            return
        }
        viewModelScope.launch {
            val result = if (editing.id == null) {
                bookings.createSubcategory(de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput(category, name))
            } else {
                bookings.renameSubcategory(editing.id, name)
            }
            dialog.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(error = result.errors.first())
                    else -> Dialog()
                }
            }
        }
    }

    fun requestDelete(id: UUID) = dialog.update { it.copy(confirmingDelete = id) }

    fun dismissDelete() = dialog.update { it.copy(confirmingDelete = null) }

    fun confirmDelete() {
        val id = dialog.value.confirmingDelete ?: return
        viewModelScope.launch {
            bookings.deleteSubcategory(id)
            // LF-13: deleting happens in the dialog of the subcategory, which closes with it.
            dialog.update { Dialog() }
        }
    }
}
