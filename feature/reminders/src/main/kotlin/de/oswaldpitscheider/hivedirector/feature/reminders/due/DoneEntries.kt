package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.calculation.TaskGroups
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** One done task; [colonyName] is the colony it was for, shown inside a group (WA-17). */
data class DoneRow(val id: UUID, val title: String, val dueDate: LocalDate, val colonyName: String? = null)

/** A line of the done tasks (RM-21, WA-16, WA-17). */
sealed interface DoneEntry {
    val key: String
    val title: String

    data class Single(val row: DoneRow) : DoneEntry {
        override val key: String get() = "done/${row.id}"
        override val title: String get() = row.title
    }

    /** WA-17: tasks for several colonies of one apiary, done on [doneOn]. */
    data class Tasks(
        override val title: String,
        val apiaryName: String?,
        val doneOn: LocalDate,
        val rows: List<DoneRow>,
        val expanded: Boolean = false,
    ) : DoneEntry {
        override val key: String get() = "done-group/${rows.first().id}"
    }
}

/** WA-17: the [done] tasks in their order, those of one group in one entry; [open] holds the keys of expanded groups. */
internal fun doneEntries(
    done: List<Task>,
    apiaryOf: Map<UUID, UUID>,
    apiaryNames: Map<UUID, String>,
    colonyNames: Map<UUID, String>,
    zone: ZoneId,
    open: Set<String>,
): List<DoneEntry> = TaskGroups.groupBy(done) { TaskGroups.key(it, apiaryOf, zone) }.flatMap { group ->
    val rows = group.map { DoneRow(it.meta.id, it.title, it.dueDate, it.colonyId?.let(colonyNames::get)) }
    val key = TaskGroups.key(group.first(), apiaryOf, zone)
    val doneOn = key?.doneOn
    if (group.size == 1 || doneOn == null) {
        rows.map { DoneEntry.Single(it) }
    } else {
        val entry = DoneEntry.Tasks(key.title, apiaryNames[key.apiaryId], doneOn, rows)
        listOf(entry.copy(expanded = entry.key in open))
    }
}
