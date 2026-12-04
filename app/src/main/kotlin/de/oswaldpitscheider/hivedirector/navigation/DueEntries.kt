package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.calendar.calendarEntries
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.queens.AssessmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.queens.AssessmentStep
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingSeriesLink
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingSeriesRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TaskEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.TreatmentEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.remindersEntries

/** The routes of the due overview and the calendar. */
internal fun EntryProviderScope<NavKey>.dueAreaEntries(backStack: AppBackStack, selected: () -> TopLevelDestination) {
    remindersEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openColony = { backStack.navigate(ColonyDetailRoute(it)) },
        // RM-40: an open out-wintering opens the breeding assessment of its colony and year.
        openAssessment = { colonyId, assessmentId -> backStack.navigate(AssessmentEditRoute(assessmentId, colonyId, AssessmentStep.OUT)) },
        dueSwitch = { DueViewSwitch(selected(), onSelect = backStack::select) },
        // RS-09, RS-20: a task of a rearing series opens it; the series shows only in the extended view.
        taskSeries = { seriesId -> ExtendedOnly { RearingSeriesLink(seriesId, onOpen = { backStack.navigate(RearingSeriesRoute(it)) }) } },
    )
    calendarEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        dueSwitch = { DueViewSwitch(selected(), onSelect = backStack::select) },
        openColony = { backStack.navigate(ColonyDetailRoute(it)) },
        // CA-13: a withdrawal end opens its treatment.
        openTreatment = { colonyId, treatmentId -> backStack.navigate(TreatmentEditRoute(colonyId, treatmentId)) },
        openAssessment = { colonyId, assessmentId -> backStack.navigate(AssessmentEditRoute(assessmentId, colonyId, AssessmentStep.OUT)) },
        openTask = { backStack.navigate(TaskEditRoute(it)) },
    )
}
