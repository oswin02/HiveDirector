package de.oswaldpitscheider.hivedirector.feature.reminders

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.reminders.due.DueOverviewScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.reminder.ReminderEditScreen
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentEditScreen
import java.util.UUID

/** Start screen of the Due tab (RM-37). */
data object DueOverviewRoute : NavKey

/** Treatment edit of a colony; a null [id] records a new treatment. */
data class TreatmentEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** Reminder edit; a null [id] creates a new reminder, for [colonyId] if given. */
data class ReminderEditRoute(val id: UUID?, val colonyId: UUID? = null) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [openColony] opens the
 * colony detail, which belongs to another feature.
 */
fun EntryProviderScope<NavKey>.remindersEntries(navigate: (NavKey) -> Unit, back: () -> Unit, openColony: (UUID) -> Unit) {
    entry<DueOverviewRoute> {
        DueOverviewScreen(
            onAdd = { navigate(ReminderEditRoute(null)) },
            onOpenColony = openColony,
            onOpenReminder = { navigate(ReminderEditRoute(it)) },
        )
    }
    entry<TreatmentEditRoute> { route -> TreatmentEditScreen(colonyId = route.colonyId, id = route.id, onClose = back) }
    entry<ReminderEditRoute> { route -> ReminderEditScreen(id = route.id, colonyId = route.colonyId, onClose = back) }
}
