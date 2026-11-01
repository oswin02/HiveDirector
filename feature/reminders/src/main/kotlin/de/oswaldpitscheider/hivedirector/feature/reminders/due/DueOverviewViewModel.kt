package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

enum class DueKind { INSPECTION, WITHDRAWAL, REMINDER }

/**
 * One line of the due overview. [title] is the colony's name for an inspection, the product for a
 * withdrawal end and the reminder's title for a reminder; [colonyName] is the colony it belongs to.
 */
data class DueRow(
    /** Unique in the list: the record the row comes from. */
    val key: String,
    val kind: DueKind,
    val date: LocalDate,
    val overdue: Boolean,
    val title: String,
    val colonyId: UUID?,
    val colonyName: String?,
    val reminderId: UUID? = null,
)

data class DoneRow(val id: UUID, val title: String, val dueDate: LocalDate)

data class DueOverviewState(
    val loading: Boolean = true,
    /** By date, so overdue items come first (RM-37). */
    val due: List<DueRow> = emptyList(),
    /** LF-06: [due] grouped into overdue, this week and later; groups without rows are left out. */
    val groups: List<DueGroupRows> = emptyList(),
    /** Done reminders, listed separately (RM-21). */
    val done: List<DoneRow> = emptyList(),
)

/** The Due tab: everything due, grouped by urgency, and the done reminders (RM-21, RM-37, LF-06). */
@HiltViewModel
class DueOverviewViewModel @Inject constructor(
    source: DueItemsSource,
    private val reminders: ReminderRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    val state: StateFlow<DueOverviewState> = combine(source.items(today), reminders.observeDone()) { items, done ->
        val due = items.map { it.toRow(today) }
        DueOverviewState(
            loading = false,
            due = due,
            groups = due.groupBy { DueGroup.of(it.date, today) }.toSortedMap().map { (group, rows) -> DueGroupRows(group, rows) },
            done = done.map { DoneRow(it.meta.id, it.title, it.dueDate) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DueOverviewState())

    /** RM-21: done reminders no longer notify; marking them not done brings them back. */
    fun setDone(reminderId: UUID, done: Boolean) {
        viewModelScope.launch { reminders.setDone(reminderId, done) }
    }
}

private fun DueItem.toRow(today: LocalDate): DueRow {
    val overdue = date < today
    return when (this) {
        is DueItem.InspectionDue -> DueRow("inspection/${colony.meta.id}", DueKind.INSPECTION, date, overdue, colony.name, colony.meta.id, colony.name)
        is DueItem.WithdrawalEnds -> DueRow("treatment/${treatment.meta.id}", DueKind.WITHDRAWAL, date, overdue, treatment.product, treatment.colonyId, colony?.name)
        is DueItem.ReminderDue -> DueRow("reminder/${reminder.meta.id}", DueKind.REMINDER, date, overdue, reminder.title, reminder.colonyId, colony?.name, reminder.meta.id)
    }
}
