package de.oswaldpitscheider.hivedirector.feature.time

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import java.util.UUID

/** The working time (TT-04), reached from the Business area. */
data object TimeRoute : NavKey

/**
 * A time entry; a null [id] records a new one (TT-01). [fromTimer] says the entry comes from a stopped timer (TT-03): then
 * [minutes] (null when the timer ran longer than 24 hours), [activity] and [apiaryId] fill the form.
 */
data class TimeEntryEditRoute(
    val id: UUID?,
    val fromTimer: Boolean = false,
    val minutes: Int? = null,
    val activity: String? = null,
    val apiaryId: UUID? = null,
) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.timeEntries(navigate: (NavKey) -> Unit, back: () -> Unit) {
    entry<TimeRoute> {
        TimeScreen(onBack = back, onAdd = { navigate(TimeEntryEditRoute(null)) }, onOpen = { navigate(TimeEntryEditRoute(it)) }, onTimerStopped = { navigate(it.toRoute()) })
    }
    entry<TimeEntryEditRoute> { route ->
        TimeEntryEditScreen(route = route, onClose = back)
    }
}

internal fun TimerPrefill.toRoute() = TimeEntryEditRoute(null, fromTimer = true, minutes = minutes, activity = activity.code, apiaryId = apiaryId)

internal fun TimeEntryEditRoute.prefill(): TimerPrefill? =
    if (!fromTimer) null else TimerPrefill(minutes, activity?.let(ActivityType::fromCode) ?: ActivityType.OTHER, apiaryId)
