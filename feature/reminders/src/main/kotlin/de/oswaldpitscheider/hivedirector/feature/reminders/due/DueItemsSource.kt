package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItems
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import javax.inject.Inject

/** Everything due, recalculated from the current data on every change (RM-05, RM-35, RM-37). */
class DueItemsSource @Inject constructor(
    private val colonies: ColonyRepository,
    private val inspections: InspectionRepository,
    private val treatments: TreatmentRepository,
    private val reminders: ReminderRepository,
    private val settings: SettingsRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) {
    fun items(today: LocalDate): Flow<List<DueItem>> {
        val records = combine(colonies.observeAll(), colonies.observeAllPlacements(), inspections.observeAll(), ::Triple)
        return combine(records, treatments.observeAll(), reminders.observeOpen(), settings.seasonIntervals) { (colonyList, placements, inspectionList), treatmentList, open, seasons ->
            DueItems.list(colonyList, placements, inspectionList, treatmentList, open, seasons, today)
        }.flowOn(computation)
    }
}
