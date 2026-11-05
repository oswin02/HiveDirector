package de.oswaldpitscheider.hivedirector.feature.templates.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class TemplateListState(val templates: List<Template> = emptyList(), val loading: Boolean = true)

/** TP-01: the templates in their order; TP-10: marking them as quick actions. */
@HiltViewModel
class TemplateListViewModel @Inject constructor(private val templates: TemplateRepository) : ViewModel() {
    val state: StateFlow<TemplateListState> = templates.observeAll()
        .map { TemplateListState(it, loading = false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TemplateListState())

    fun moveUp(id: UUID) = move(id, -1)

    fun moveDown(id: UUID) = move(id, +1)

    fun setQuickAction(id: UUID, quickAction: Boolean) {
        val template = state.value.templates.find { it.meta.id == id } ?: return
        viewModelScope.launch { templates.update(id, TemplateInput.of(template).copy(quickAction = quickAction)) }
    }

    private fun move(id: UUID, by: Int) {
        val ids = state.value.templates.map { it.meta.id }.toMutableList()
        val from = ids.indexOf(id)
        val to = from + by
        if (from < 0 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        viewModelScope.launch { templates.reorder(ids) }
    }
}
