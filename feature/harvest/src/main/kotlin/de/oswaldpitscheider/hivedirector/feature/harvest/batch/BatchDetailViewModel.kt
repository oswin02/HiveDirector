package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.format.formatKilograms
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/** Where the honey of an entry came from (HV-03, HV-09). */
sealed interface EntrySource {
    /** [apiaryName]: where the colony's hive stood on the batch date (WA-14); null when unknown. */
    data class Colony(val name: String?, val apiaryName: String? = null) : EntrySource

    data object WholeExtractor : EntrySource

    data object DeletedColony : EntrySource
}

data class EntryRow(val id: UUID, val source: EntrySource, val amount: Grams)

data class BatchContent(val batch: HarvestBatch, val total: Grams, val entries: List<EntryRow>)

/** The amount as typed; null colony means the whole extractor. */
data class EntryForm(val colonyId: UUID? = null, val amountKg: String = "")

data class EntryDialog(
    /** Null for a new entry. */
    val entryId: UUID?,
    val form: EntryForm,
    /** The whole extractor first, then the colonies by name. */
    val colonies: List<Pair<UUID?, String?>>,
    val error: ValidationError? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class BatchDetailState(
    val loading: Boolean = true,
    val content: BatchContent? = null,
    val dialog: EntryDialog? = null,
    /** The batch no longer exists, e.g. after it was deleted. */
    val closed: Boolean = false,
)

/** A batch with its total and entries; entries are added and changed in a dialog (HV-03–HV-06, HV-09). */
@HiltViewModel(assistedFactory = BatchDetailViewModel.Factory::class)
class BatchDetailViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val harvest: HarvestRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): BatchDetailViewModel
    }

    private val dialog = MutableStateFlow<EntryDialog?>(null)
    private var options: List<Pair<UUID?, String?>> = listOf(null to "")

    val state: StateFlow<BatchDetailState> = combine(
        harvest.observeBatch(id),
        harvest.observeEntries(id),
        combine(
            colonies.observeAll(),
            colonies.observeDisplayNames(),
            ApiaryOnDate.observe(colonies.observeAllPlacements(), hives.observeAllStays(), apiaries.observeAll()),
            ::Triple,
        ),
        dialog,
    ) { batch, entries, (colonyList, displayNames, apiaryOn), dialog ->
        val live = colonyList.map { it.meta.id }.toSet()
        // LO-07, LO-08: by display name in natural order, colonies without one last.
        options = listOf<Pair<UUID?, String?>>(null to "") +
            colonyList.map { it.meta.id to displayNames[it.meta.id] }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.second })
        if (batch == null) {
            BatchDetailState(loading = false, closed = true)
        } else {
            val rows = entries.map { entry ->
                val source = when (val colonyId = entry.colonyId) {
                    null -> EntrySource.WholeExtractor
                    else -> if (colonyId in live) EntrySource.Colony(displayNames[colonyId], apiaryOn.of(colonyId, batch.date)) else EntrySource.DeletedColony
                }
                EntryRow(entry.meta.id, source, entry.amount)
            }
            BatchDetailState(loading = false, content = BatchContent(batch, HarvestTotals.batchTotal(batch, entries), rows), dialog = dialog)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BatchDetailState())

    fun addEntry() = dialog.update { EntryDialog(entryId = null, form = EntryForm(), colonies = options) }

    fun openEntry(entryId: UUID) {
        viewModelScope.launch {
            val entry = harvest.observeEntries(id).first().find { it.meta.id == entryId } ?: return@launch
            dialog.value = EntryDialog(entryId, EntryForm(entry.colonyId, formatKilograms(entry.amount, Locale.getDefault())), options)
        }
    }

    fun updateEntry(form: EntryForm) = dialog.update { it?.copy(form = form) }

    fun dismissEntry() = dialog.update { null }

    /** With [next], the dialog stays open for the next colony in the list, as after an extraction of many colonies. */
    fun saveEntry(next: Boolean) {
        val current = dialog.value ?: return
        val input = HarvestEntryInput(id, current.form.colonyId, current.form.amountKg)
        viewModelScope.launch {
            val result = current.entryId?.let { harvest.updateEntry(it, input) } ?: harvest.createEntry(input)
            dialog.value = when (result) {
                is WriteResult.Rejected -> current.copy(error = result.errors.first())
                is WriteResult.Saved, WriteResult.NotFound ->
                    if (next) EntryDialog(null, EntryForm(colonyId = current.colonies.after(current.form.colonyId)), current.colonies) else null
            }
        }
    }

    fun requestDeleteEntry() = dialog.update { it?.copy(confirmingDelete = true) }

    fun dismissDeleteEntry() = dialog.update { it?.copy(confirmingDelete = false) }

    fun deleteEntry() {
        val entryId = dialog.value?.entryId ?: return
        viewModelScope.launch {
            harvest.deleteEntry(entryId)
            dialog.value = null
        }
    }
}

private fun List<Pair<UUID?, String?>>.after(colonyId: UUID?): UUID? {
    val index = indexOfFirst { it.first == colonyId }
    return getOrNull(index + 1)?.first
}
