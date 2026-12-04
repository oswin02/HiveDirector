package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate
import java.util.UUID

/** RS-10: what speaks against the colony chosen as starter or finisher. It blocks nothing. */
sealed interface RearingHint {
    val role: StepColony
    val colonyId: UUID

    /** The colony is not active, or deleted. */
    data class NotActive(override val role: StepColony, override val colonyId: UUID) : RearingHint

    /** The dates or withdrawal periods of [treatments], oldest first, overlap the days of the series. */
    data class Treated(override val role: StepColony, override val colonyId: UUID, val treatments: List<Treatment>) : RearingHint
}

object RearingHints {
    /**
     * RS-10: the hints for the starter, then the finisher, of a series. The days of a colony reach from its preparation
     * step to [RearingStep.CELLS_OUT], as the days of [steps] say, also when a step is switched off. [colonies] are the
     * live ones.
     */
    fun of(
        graftDate: LocalDate,
        steps: List<RearingStepPlan>,
        starterId: UUID?,
        finisherId: UUID?,
        colonies: List<Colony>,
        treatments: List<Treatment>,
    ): List<RearingHint> {
        fun date(step: RearingStep) = RearingSchedule.date(graftDate, steps, step)
        val cellsOut = date(RearingStep.CELLS_OUT)
        return listOf(
            Triple(StepColony.STARTER, starterId, RearingStep.STARTER_PREPARE),
            Triple(StepColony.FINISHER, finisherId, RearingStep.FINISHER_PREPARE),
        ).flatMap { (role, colonyId, preparation) ->
            if (colonyId == null) return@flatMap emptyList()
            val prepared = date(preparation)
            val days = minOf(prepared, cellsOut)..maxOf(prepared, cellsOut)
            val active = colonies.any { it.meta.id == colonyId && it.status == ColonyStatus.ACTIVE }
            val treated = treatments.filter { it.colonyId == colonyId && !it.meta.isDeleted && it.overlaps(days) }.sortedBy { it.date }
            listOfNotNull(
                RearingHint.NotActive(role, colonyId).takeUnless { active },
                treated.takeIf { it.isNotEmpty() }?.let { RearingHint.Treated(role, colonyId, it) },
            )
        }
    }

    /** From the first day of the treatment to the later of its last day and the last day of its withdrawal period (RM-13). */
    private fun Treatment.overlaps(days: ClosedRange<LocalDate>): Boolean {
        val last = maxOf(endDate ?: date, DueDateCalculator.withdrawalEnd(this).minusDays(1))
        return date <= days.endInclusive && last >= days.start
    }
}
