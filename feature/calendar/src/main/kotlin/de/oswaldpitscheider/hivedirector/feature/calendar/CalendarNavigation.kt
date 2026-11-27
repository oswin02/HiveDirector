package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.time.LocalDate
import java.util.UUID

/** Start screen of the switch "Calendar" in the area Due (CA-06). */
data object CalendarRoute : NavKey

/** An event; a null [id] adds a new one starting on [day] or else today (CA-02). */
data class EventEditRoute(val id: UUID?, val day: LocalDate? = null) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). The other features' screens that an entry
 * opens (CA-13) are given as functions.
 */
fun EntryProviderScope<NavKey>.calendarEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** The switch "Overview | Calendar" at the top of the calendar (CA-06). */
    dueSwitch: @Composable () -> Unit,
    openColony: (UUID) -> Unit,
    openTreatment: (colonyId: UUID, treatmentId: UUID) -> Unit,
    openAssessment: (colonyId: UUID, assessmentId: UUID) -> Unit,
    openTask: (UUID) -> Unit,
) {
    entry<CalendarRoute> {
        CalendarScreen(
            dueSwitch = dueSwitch,
            onAdd = { navigate(EventEditRoute(null, it)) },
            open = CalendarOpeners(
                event = { navigate(EventEditRoute(it)) },
                colony = openColony,
                treatment = openTreatment,
                assessment = openAssessment,
                task = openTask,
            ),
        )
    }
    entry<EventEditRoute> { route -> EventEditScreen(id = route.id, day = route.day, onClose = back) }
}
