package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DueFilter
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.TaskGroups
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

enum class DueKind { INSPECTION, WITHDRAWAL, OUT_WINTERING, TASK }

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
    /** RM-40: the breeding assessment of an open out-wintering, which a tap opens. */
    val assessmentId: UUID? = null,
    /** RM-40: the year of the in-wintering of an open out-wintering. */
    val year: Int? = null,
    /** LO-09, LO-10: the apiary of the colony, or of a task about an apiary (WA-03), for grouping and filtering. */
    val apiaryId: UUID? = null,
    /** WA-03: the apiary a task is about. */
    val apiaryName: String? = null,
    /** WA-03: the person in charge of a task. */
    val personName: String? = null,
    /** HV-30: the container a task is about. */
    val container: ContainerLabel? = null,
    /** WA-17: tasks with the same key are one row; null for a row that is never grouped. */
    val groupKey: TaskGroups.Key? = null,
    /** RM-42: an inspection that is due or overdue can be skipped. */
    val canSkip: Boolean = false,
)

data class DueOverviewState(
    val loading: Boolean = true,
    /** By date, so overdue items come first (RM-37). */
    val due: List<DueRow> = emptyList(),
    /** LF-06: [due] grouped into overdue, this week and later; groups without rows are left out. */
    val groups: List<DueGroupRows> = emptyList(),
    /** WA-16: the tasks done in the last 14 days, most recently done first, grouped by WA-17 (RM-21). */
    val done: List<DoneEntry> = emptyList(),
    /** WA-16: older done tasks are left out; "Show all done" opens the list of all of them. */
    val moreDone: Boolean = false,
    /** LO-10: the apiaries to filter by, and the one chosen. */
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    val apiaryId: UUID? = null,
    /** WA-04: limited to this device's person, offered once there are people. */
    val onlyMine: Boolean = false,
    val canLimitToMine: Boolean = false,
    /** RM-44: the device switch; while off, no inspections are listed. */
    val inspectionReminders: Boolean = true,
    /** RM-46: the display period of this device: days ahead (null: all) and days of done tasks. */
    val dueAheadDays: Int? = null,
    val doneDays: Int = 14,
    /** RM-47: how many due items lie beyond [dueAheadDays] and are hidden. */
    val hiddenAhead: Int = 0,
)

/** The Due tab: everything due, grouped by urgency, and the done tasks (RM-21, RM-37, LF-06). */
@HiltViewModel
class DueOverviewViewModel @Inject constructor(
    source: DueItemsSource,
    private val tasks: TaskRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
    containers: HarvestContainerRepository,
    private val settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
    private val reminders: InspectionReminders,
    private val filter: DueFilter,
) : ViewModel() {

    private val zone = zones.zone()
    private val today = clock.now().atZone(zone).toLocalDate()

    private val expanded = MutableStateFlow<Set<String>>(emptySet())

    private val items = combine(source.items(today), source.apiaryOfColonies(), source.colonyNames(), ::Triple)

    private val lookups = combine(
        combine(apiaries.observeAll(), persons.observeAll(), settings.onlyMine, ::Triple),
        settings.inspectionReminders,
        combine(settings.dueAheadDays, settings.doneDays, ::Pair),
        ::Triple,
    )

    /** HV-30: the names of the live containers. */
    private val containerNames = containers.observeAll().map { list -> list.associate { it.meta.id to it.name } }

    val state: StateFlow<DueOverviewState> =
        combine(items, combine(tasks.observeDone(), containerNames, ::Pair), lookups, expanded, filter.apiaryId) { (items, apiaryOf, names), (done, containerNames), (lookup, remindersOn, period), open, filter ->
            val (aheadDays, doneDays) = period
            val (apiaryList, people, onlyMine) = lookup
            val apiaryNames = apiaryList.associate { it.meta.id to it.name }
            val personNames = people.associate { it.meta.id to it.name }
            val all = items.map { it.toRow(names, apiaryOf, apiaryNames, personNames, containerNames, zone) }
                .map { if (it.kind == DueKind.INSPECTION && it.date <= today) it.copy(canSkip = true) else it }
                .filter { filter == null || it.apiaryId == filter }
            // RM-47: only the display is limited; today and overdue items always stay.
            val (due, hidden) = aheadDays?.let { days -> all.partition { it.date <= today.plusDays(days.toLong()) } } ?: (all to emptyList())
            // WA-16: the tasks done in the last days; the rest is in the list of all done tasks.
            val recentlyDone = TaskGroups.recentlyDone(done, today, zone, doneDays)
            DueOverviewState(
                loading = false,
                due = due,
                groups = due.groupBy { DueGroup.of(it.date, today) }.toSortedMap()
                    .map { (group, rows) -> DueGroupRows(group, entries(group, rows, apiaryNames, open)) },
                done = doneEntries(recentlyDone, apiaryOf, apiaryNames, names, containerNames, zone, open),
                moreDone = recentlyDone.size < done.size,
                apiaries = apiaryList.map { it.meta.id to it.name },
                apiaryId = filter,
                onlyMine = onlyMine,
                canLimitToMine = people.isNotEmpty(),
                inspectionReminders = remindersOn,
                dueAheadDays = aheadDays,
                doneDays = doneDays,
                hiddenAhead = hidden.size,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, DueOverviewState())

    /** LO-09, WA-17: shows or hides the colonies of an apiary's row or the tasks of a group. */
    fun toggle(key: String) = expanded.update { if (key in it) it - key else it + key }

    /** WA-04: kept on this device; the daily notification follows it too. */
    fun setOnlyMine(on: Boolean) {
        viewModelScope.launch { settings.setOnlyMine(on) }
    }

    /** RM-42, RM-43: skips the inspections of [colonyIds]; only those due or overdue, the others keep their date. */
    fun skipInspections(colonyIds: List<UUID>) {
        val due = state.value.due.filter { it.canSkip }.mapNotNull { it.colonyId }.toSet()
        viewModelScope.launch { reminders.skip(colonyIds.filter { it in due }, today) }
    }

    /** RM-44, RM-45: the device switch; switching on acknowledges what was due. */
    fun setInspectionReminders(on: Boolean) {
        viewModelScope.launch { reminders.setOn(on, today) }
    }

    /** RM-46: kept on this device; null shows everything ahead. */
    fun setDueAheadDays(days: Int?) {
        viewModelScope.launch { settings.setDueAheadDays(days) }
    }

    /** RM-46, WA-16: kept on this device. */
    fun setDoneDays(days: Int) {
        viewModelScope.launch { settings.setDoneDays(days) }
    }

    /** LO-10: null shows all apiaries; the calendar follows (CA-14). */
    fun setApiary(apiaryId: UUID?) = filter.setApiary(apiaryId)

    /**
     * LO-09: the items of one kind (inspection, open out-wintering, end of a withdrawal period) at an apiary with more
     * than one in this group become one row, placed where its earliest item is. WA-17: tasks with the same group key
     * become one row where the first of them is. Everything else stays a row of its own, in the order of RM-37.
     */
    private fun entries(group: DueGroup, rows: List<DueRow>, apiaryNames: Map<UUID, String>, open: Set<String>): List<DueEntry> {
        val byApiary = rows.filter { it.kind in APIARY_KINDS }.groupBy { it.kind to it.apiaryId }.filterValues { it.size > 1 }
        val byTaskGroup = rows.filter { it.groupKey != null }.groupBy { it.groupKey }.filterValues { it.size > 1 }
        val shownApiaries = mutableSetOf<Pair<DueKind, UUID?>>()
        val shownTaskGroups = mutableSetOf<TaskGroups.Key?>()
        return rows.mapNotNull { row ->
            val apiaryKey = row.kind to row.apiaryId
            val items = byApiary[apiaryKey]
            val tasks = byTaskGroup[row.groupKey]
            when {
                tasks != null -> if (!shownTaskGroups.add(row.groupKey)) {
                    null
                } else {
                    val key = checkNotNull(row.groupKey)
                    val entry = DueEntry.Tasks(group, key.title, apiaryNames[key.apiaryId], tasks)
                    entry.copy(expanded = entry.key in open)
                }
                items == null -> DueEntry.Single(row)
                !shownApiaries.add(apiaryKey) -> null
                else -> {
                    val entry = DueEntry.ApiaryItems(group, row.kind, row.apiaryId, row.apiaryId?.let(apiaryNames::get), items)
                    entry.copy(expanded = entry.key in open)
                }
            }
        }
    }

    /** RM-21: done tasks no longer notify; marking them not done brings them back. */
    fun setDone(taskId: UUID, done: Boolean) = setDone(listOf(taskId), done)

    /** WA-17: all tasks of a row at once. */
    fun setDone(taskIds: List<UUID>, done: Boolean) {
        viewModelScope.launch { taskIds.forEach { tasks.setDone(it, done) } }
    }
}

/** [names] are the display names of the colonies (LO-08), [apiaryOf] where each colony stands (LO-09). */
private fun DueItem.toRow(
    names: Map<UUID, String>,
    apiaryOf: Map<UUID, UUID>,
    apiaryNames: Map<UUID, String>,
    personNames: Map<UUID, String>,
    containerNames: Map<UUID, String>,
    zone: ZoneId,
): DueRow = when (this) {
    is DueItem.InspectionDue ->
        DueRow("inspection/${colony.meta.id}", DueKind.INSPECTION, date, names[colony.meta.id], colony.meta.id, names[colony.meta.id], apiaryId = apiaryOf[colony.meta.id])
    is DueItem.WithdrawalEnds ->
        DueRow("treatment/${treatment.meta.id}", DueKind.WITHDRAWAL, date, treatment.product, treatment.colonyId, names[treatment.colonyId], apiaryId = apiaryOf[treatment.colonyId])
    is DueItem.OutWinteringOpen ->
        DueRow(
            "out-wintering/${assessment.meta.id}", DueKind.OUT_WINTERING, date, names[colony.meta.id], colony.meta.id, names[colony.meta.id],
            assessmentId = assessment.meta.id, year = assessment.year, apiaryId = apiaryOf[colony.meta.id],
        )
    is DueItem.TaskDue -> {
        val colonyId = task.colonyId
        DueRow(
            "task/${task.meta.id}", DueKind.TASK, date, task.title, colonyId, colonyId?.let(names::get), task.meta.id,
            apiaryId = task.apiaryId ?: colonyId?.let(apiaryOf::get),
            apiaryName = task.apiaryId?.let(apiaryNames::get),
            personName = task.personId?.let(personNames::get),
            container = containerOf(task, containerNames),
            groupKey = TaskGroups.key(task, apiaryOf, zone),
        )
    }
}

/** LO-09: the kinds of due items that are bundled per apiary. */
private val APIARY_KINDS = setOf(DueKind.INSPECTION, DueKind.OUT_WINTERING, DueKind.WITHDRAWAL)
