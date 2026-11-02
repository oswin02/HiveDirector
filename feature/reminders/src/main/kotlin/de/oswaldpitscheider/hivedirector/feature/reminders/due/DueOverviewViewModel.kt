package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

enum class DueKind { INSPECTION, WITHDRAWAL, TASK }

/**
 * One line of the due overview. [title] is the colony's name for an inspection, the product for a
 * withdrawal end and the task's title for a task; [colonyName] is the colony it belongs to.
 */
data class DueRow(
    /** Unique in the list: the record the row comes from. */
    val key: String,
    val kind: DueKind,
    val date: LocalDate,
    /** The colony for an inspection, the product or the task's title; null for a colony without a display name (LO-08). */
    val title: String?,
    val colonyId: UUID?,
    val colonyName: String?,
    val taskId: UUID? = null,
    /** LO-09, LO-10: the apiary of the colony, or of a task about an apiary (WA-03), for grouping and filtering. */
    val apiaryId: UUID? = null,
    /** WA-03: the apiary a task is about. */
    val apiaryName: String? = null,
    /** WA-03: the person in charge of a task. */
    val personName: String? = null,
)

data class DoneRow(val id: UUID, val title: String, val dueDate: LocalDate)

data class DueOverviewState(
    val loading: Boolean = true,
    /** By date, so overdue items come first (RM-37). */
    val due: List<DueRow> = emptyList(),
    /** LF-06: [due] grouped into overdue, this week and later; groups without rows are left out. */
    val groups: List<DueGroupRows> = emptyList(),
    /** Done tasks, listed separately (RM-21). */
    val done: List<DoneRow> = emptyList(),
    /** LO-10: the apiaries to filter by, and the one chosen. */
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    val apiaryId: UUID? = null,
    /** WA-04: limited to this device's person, offered once there are people. */
    val onlyMine: Boolean = false,
    val canLimitToMine: Boolean = false,
)

/** The Due tab: everything due, grouped by urgency, and the done tasks (RM-21, RM-37, LF-06). */
@HiltViewModel
class DueOverviewViewModel @Inject constructor(
    source: DueItemsSource,
    private val tasks: TaskRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
    private val settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val expanded = MutableStateFlow<Set<String>>(emptySet())
    private val apiaryFilter = MutableStateFlow<UUID?>(null)

    private val items = combine(source.items(today), source.apiaryOfColonies(), source.colonyNames(), ::Triple)

    private val lookups = combine(apiaries.observeAll(), persons.observeAll(), settings.onlyMine, ::Triple)

    val state: StateFlow<DueOverviewState> =
        combine(items, tasks.observeDone(), lookups, expanded, apiaryFilter) { (items, apiaryOf, names), done, (apiaryList, people, onlyMine), open, filter ->
            val apiaryNames = apiaryList.associate { it.meta.id to it.name }
            val personNames = people.associate { it.meta.id to it.name }
            val due = items.map { it.toRow(names, apiaryOf, apiaryNames, personNames) }.filter { filter == null || it.apiaryId == filter }
            DueOverviewState(
                loading = false,
                due = due,
                groups = due.groupBy { DueGroup.of(it.date, today) }.toSortedMap()
                    .map { (group, rows) -> DueGroupRows(group, entries(group, rows, apiaryNames, open)) },
                done = done.map { DoneRow(it.meta.id, it.title, it.dueDate) },
                apiaries = apiaryList.map { it.meta.id to it.name },
                apiaryId = filter,
                onlyMine = onlyMine,
                canLimitToMine = people.isNotEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, DueOverviewState())

    /** LO-09: shows or hides the colonies of an apiary's row. */
    fun toggle(key: String) = expanded.update { if (key in it) it - key else it + key }

    /** WA-04: kept on this device; the daily notification follows it too. */
    fun setOnlyMine(on: Boolean) {
        viewModelScope.launch { settings.setOnlyMine(on) }
    }

    /** LO-10: null shows all apiaries. */
    fun setApiary(apiaryId: UUID?) {
        apiaryFilter.value = apiaryId
    }

    /**
     * LO-09: the inspections of an apiary with more than one in this group become one row, placed where its earliest
     * inspection is; everything else stays a row of its own, in the order of RM-37.
     */
    private fun entries(group: DueGroup, rows: List<DueRow>, apiaryNames: Map<UUID, String>, open: Set<String>): List<DueEntry> {
        val byApiary = rows.filter { it.kind == DueKind.INSPECTION }.groupBy { it.apiaryId }.filterValues { it.size > 1 }
        val shown = mutableSetOf<UUID?>()
        return rows.mapNotNull { row ->
            val inspections = if (row.kind == DueKind.INSPECTION) byApiary[row.apiaryId] else null
            when {
                inspections == null -> DueEntry.Single(row)
                row.apiaryId in shown -> null
                else -> {
                    shown += row.apiaryId
                    val entry = DueEntry.ApiaryInspections(group, row.apiaryId, row.apiaryId?.let(apiaryNames::get), inspections)
                    entry.copy(expanded = entry.key in open)
                }
            }
        }
    }

    /** RM-21: done tasks no longer notify; marking them not done brings them back. */
    fun setDone(taskId: UUID, done: Boolean) {
        viewModelScope.launch { tasks.setDone(taskId, done) }
    }
}

/** [names] are the display names of the colonies (LO-08), [apiaryOf] where each colony stands (LO-09). */
private fun DueItem.toRow(
    names: Map<UUID, String>,
    apiaryOf: Map<UUID, UUID>,
    apiaryNames: Map<UUID, String>,
    personNames: Map<UUID, String>,
): DueRow = when (this) {
    is DueItem.InspectionDue ->
        DueRow("inspection/${colony.meta.id}", DueKind.INSPECTION, date, names[colony.meta.id], colony.meta.id, names[colony.meta.id], apiaryId = apiaryOf[colony.meta.id])
    is DueItem.WithdrawalEnds ->
        DueRow("treatment/${treatment.meta.id}", DueKind.WITHDRAWAL, date, treatment.product, treatment.colonyId, names[treatment.colonyId], apiaryId = apiaryOf[treatment.colonyId])
    is DueItem.TaskDue -> {
        val colonyId = task.colonyId
        DueRow(
            "task/${task.meta.id}", DueKind.TASK, date, task.title, colonyId, colonyId?.let(names::get), task.meta.id,
            apiaryId = task.apiaryId ?: colonyId?.let(apiaryOf::get),
            apiaryName = task.apiaryId?.let(apiaryNames::get),
            personName = task.personId?.let(personNames::get),
        )
    }
}
