package de.oswaldpitscheider.hivedirector.feature.reminders

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.reminders.batch.BatchTaskScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.batch.BatchTreatmentScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.due.DoneTasksScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.due.DueOverviewScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.task.TaskEditScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentEditScreen
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import java.util.UUID

/** Start screen of the Due tab (RM-37). */
data object DueOverviewRoute : NavKey

/** WA-16: all done tasks. */
data object DoneTasksRoute : NavKey

/** Treatment edit of a colony; a null [id] records a new treatment, filled from the template [templateId] when given (TP-11). */
data class TreatmentEditRoute(val colonyId: UUID, val id: UUID?, val templateId: UUID? = null) : NavKey

/** Task edit; a null [id] creates a new task, about [subject] if given (WA-22). */
data class TaskEditRoute(val id: UUID?, val subject: TaskSubject? = null) : NavKey

/** WA-09: one treatment for each of [colonyIds]. */
data class BatchTreatmentRoute(val colonyIds: List<UUID>) : NavKey

/** WA-10: one task for each of [colonyIds]. */
data class BatchTaskRoute(val colonyIds: List<UUID>) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [openColony] opens the
 * colony detail, which belongs to another feature.
 */
fun EntryProviderScope<NavKey>.remindersEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    openColony: (UUID) -> Unit,
    /** RM-40: opens the breeding assessment of an open out-wintering, which belongs to another feature. */
    openAssessment: (colonyId: UUID, assessmentId: UUID) -> Unit,
    /** The switch "Overview | Calendar" at the top of the due overview (CA-06). */
    dueSwitch: @Composable () -> Unit = {},
    /** RS-09: the link of a task to its rearing series, which belongs to another feature. */
    taskSeries: @Composable (seriesId: UUID) -> Unit = {},
) {
    entry<DueOverviewRoute> {
        DueOverviewScreen(
            dueSwitch = dueSwitch,
            onAdd = { navigate(TaskEditRoute(null)) },
            onOpenColony = openColony,
            onOpenTask = { navigate(TaskEditRoute(it)) },
            onOpenAssessment = openAssessment,
            onShowAllDone = { navigate(DoneTasksRoute) },
        )
    }
    entry<DoneTasksRoute> { DoneTasksScreen(onOpenTask = { navigate(TaskEditRoute(it)) }, onClose = back) }
    entry<TreatmentEditRoute> { route -> TreatmentEditScreen(colonyId = route.colonyId, id = route.id, templateId = route.templateId, onClose = back) }
    entry<TaskEditRoute> { route -> TaskEditScreen(id = route.id, subject = route.subject, onClose = back, series = taskSeries) }
    entry<BatchTreatmentRoute> { route -> BatchTreatmentScreen(route.colonyIds, onClose = back) }
    entry<BatchTaskRoute> { route -> BatchTaskScreen(route.colonyIds, onClose = back) }
}
