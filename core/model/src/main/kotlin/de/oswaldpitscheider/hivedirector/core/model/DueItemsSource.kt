package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyApiaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItems
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** Everything due, recalculated from the current data on every change (RM-05, RM-35, RM-37). */
class DueItemsSource @Inject constructor(
    private val colonies: ColonyRepository,
    private val inspections: InspectionRepository,
    private val treatments: TreatmentRepository,
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val hives: HiveRepository,
    private val assessments: BreedingAssessmentRepository,
    private val view: ViewMode,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) {
    /** RM-44: without the inspections while the inspection reminders are off on this device. */
    fun items(today: LocalDate): Flow<List<DueItem>> =
        combine(all(today), settings.inspectionReminders) { list, on -> if (on) list else list.filter { it !is DueItem.InspectionDue } }

    /** RM-45: the colonies whose inspection is due or overdue on [today], whatever the switch says. */
    suspend fun inspectionsDue(today: LocalDate): List<UUID> =
        all(today).first().filterIsInstance<DueItem.InspectionDue>().filter { it.date <= today }.map { it.colony.meta.id }

    private fun all(today: LocalDate): Flow<List<DueItem>> {
        val records = combine(colonies.observeAll(), colonies.observeAllPlacements(), inspections.observeLatestPerColony(), ::Triple)
        // WA-04: limited to this device's person when chosen; the overview and the notification both use this list.
        val mine = combine(settings.onlyMine, settings.myPerson, ::Pair)
        // RM-40: in the simplified view the open out-winterings are left out, they lead into a breeding function (QN-17).
        val breeding = combine(assessments.observeAll(), view.extended) { list, open -> if (open) list else emptyList() }
        val extras = combine(mine, breeding, ::Pair)
        return combine(records, treatments.observeAll(), tasks.observeOpen(), settings.seasonIntervals, extras) {
                (colonyList, placements, inspectionList), treatmentList, open, seasons, (person, assessmentList) ->
            val (onlyMine, me) = person
            val all = DueItems.list(colonyList, placements, inspectionList, treatmentList, open, seasons, today, assessmentList)
            if (onlyMine) DueItems.mine(all, me) else all
        }.flowOn(computation)
    }

    /** Colony id to the apiary its hive stands at (LO-09, LO-11). */
    fun apiaryOfColonies(): Flow<Map<UUID, UUID>> =
        combine(colonies.observeOpenPlacements(), hives.observeAll()) { open, hiveList -> ColonyApiaries.of(open, hiveList) }.flowOn(computation)

    /** LO-08: the display names of the colonies. */
    fun colonyNames(): Flow<Map<UUID, String>> = colonies.observeDisplayNames()
}
