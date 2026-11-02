package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyApiaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItems
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** Everything due, recalculated from the current data on every change (RM-05, RM-35, RM-37). */
class DueItemsSource @Inject constructor(
    private val colonies: ColonyRepository,
    private val inspections: InspectionRepository,
    private val treatments: TreatmentRepository,
    private val reminders: ReminderRepository,
    private val settings: SettingsRepository,
    private val hives: HiveRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) {
    fun items(today: LocalDate): Flow<List<DueItem>> {
        val records = combine(colonies.observeAll(), colonies.observeAllPlacements(), inspections.observeAll(), ::Triple)
        return combine(records, treatments.observeAll(), reminders.observeOpen(), settings.seasonIntervals) { (colonyList, placements, inspectionList), treatmentList, open, seasons ->
            DueItems.list(colonyList, placements, inspectionList, treatmentList, open, seasons, today)
        }.flowOn(computation)
    }

    /** Colony id to the apiary its hive stands at (LO-09, LO-11). */
    fun apiaryOfColonies(): Flow<Map<UUID, UUID>> =
        combine(colonies.observeOpenPlacements(), hives.observeAll()) { open, hiveList -> ColonyApiaries.of(open, hiveList) }.flowOn(computation)

    /** LO-08: the display names of the colonies. */
    fun colonyNames(): Flow<Map<UUID, String>> = colonies.observeDisplayNames()
}
