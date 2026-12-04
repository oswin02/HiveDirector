package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingHints
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingHint
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingFigures
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationDays
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationHint
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

/** RS-01: the breeder queen of a series. */
sealed interface Breeder {
    data class Own(val id: UUID, val year: Int?, val number: String?) : Breeder

    data class Outside(val text: String) : Breeder

    /** SA-13: an own queen that is deleted. */
    data object Deleted : Breeder
}

/** A starter or finisher; [name] is null for a colony without a name and for a [deleted] one (SA-13). */
data class SeriesColony(val id: UUID, val name: String?, val deleted: Boolean)

/** RS-12: the numbers of a series, in their order. */
enum class CountKind { GRAFTED, ACCEPTED, CAPPED, HATCHED, LAYING }

/** A series with what the list and the page show of the records it refers to (RS-03, RS-04). */
data class SeriesSummary(
    val id: UUID,
    val name: String,
    val graftDate: LocalDate,
    val breeder: Breeder?,
    val starter: SeriesColony?,
    val finisher: SeriesColony?,
    /** The numbers that are entered. */
    val counts: List<Pair<CountKind, Int>>,
    /** RS-08. */
    val cancelled: LocalDate?,
    /** RS-12: in percent, null without both values. */
    val acceptanceRate: Int?,
    val successRate: Int?,
)

/** RS-29: what speaks against the days at the mating station; [wait] is the days after bringing the nucs should stay. */
data class StationNotice(val hint: StationHint, val wait: Int)

internal fun stationNotice(steps: List<RearingStepPlan>, days: StationDays?): StationNotice? = RearingSchedule.stationHint(steps, days)?.let { hint ->
    StationNotice(hint, steps.firstOrNull { it.step == RearingStep.FROM_STATION }?.day ?: RearingStep.FROM_STATION.day)
}

/** RS-31: the fee of the mating station for the mating nucs of a series. */
data class StationFee(val nucs: Int, val feeCents: Int) {
    val totalCents: Long get() = nucs.toLong() * feeCents
}

/** RS-27: the mating station of a series: its copies and, while it is not deleted (RS-26), the [record]. */
data class SeriesStation(val id: UUID, val name: String, val droneColony: String?, val record: MatingStation?)

/** RS-10: a treatment that falls into the days of a series. */
data class TreatedOn(val product: String, val date: LocalDate)

/** RS-10: what speaks against the starter or finisher; it blocks nothing. */
sealed interface SeriesHint {
    val role: StepColony
    val colony: SeriesColony

    data class NotActive(override val role: StepColony, override val colony: SeriesColony) : SeriesHint

    data class Treated(override val role: StepColony, override val colony: SeriesColony, val treatments: List<TreatedOn>) : SeriesHint
}

/** The queens and colonies a series may refer to. */
internal class RearingReferences(queens: List<Queen>, colonies: List<Colony>, private val names: Map<UUID, String>) {
    private val queens = queens.associateBy { it.meta.id }
    private val colonies = colonies.associateBy { it.meta.id }

    fun colony(id: UUID) = SeriesColony(id, names[id], deleted = id !in colonies)

    /** RS-10. */
    fun hints(graftDate: LocalDate, steps: List<RearingStepPlan>, starterId: UUID?, finisherId: UUID?, treatments: List<Treatment>): List<SeriesHint> =
        RearingHints.of(graftDate, steps, starterId, finisherId, colonies.values.toList(), treatments).map { hint ->
            when (hint) {
                is RearingHint.NotActive -> SeriesHint.NotActive(hint.role, colony(hint.colonyId))
                is RearingHint.Treated -> SeriesHint.Treated(hint.role, colony(hint.colonyId), hint.treatments.map { TreatedOn(it.product, it.date) })
            }
        }

    /** RS-11: why the colony [queenId] heads now is excluded from breeding (BT-12). */
    fun exclusionOfQueen(queenId: UUID, assignments: List<QueenAssignment>): BreedingExclusion? =
        Queens.currentOfQueen(queenId, assignments)?.let { colonies[it.colonyId]?.breedingExclusion }

    fun summary(series: RearingSeries) = SeriesSummary(
        id = series.meta.id,
        name = series.name,
        graftDate = series.graftDate,
        breeder = series.breederQueenId?.let { id -> queens[id]?.let { Breeder.Own(id, it.year, it.studbookNumber) } ?: Breeder.Deleted }
            ?: series.breederText?.let(Breeder::Outside),
        starter = series.starterColonyId?.let(::colony),
        finisher = series.finisherColonyId?.let(::colony),
        counts = entered(series.grafted, series.accepted, series.capped, series.hatched, series.laying),
        cancelled = series.cancelledDate,
        acceptanceRate = RearingFigures.acceptanceRate(series),
        successRate = RearingFigures.successRate(series),
    )
}

/** The numbers that are entered, in the order of [CountKind]. */
internal fun entered(grafted: Int?, accepted: Int?, capped: Int?, hatched: Int?, laying: Int?): List<Pair<CountKind, Int>> =
    CountKind.entries.zip(listOf(grafted, accepted, capped, hatched, laying)).mapNotNull { (kind, count) -> count?.let { kind to it } }

internal fun references(queens: QueenRepository, colonies: ColonyRepository): Flow<RearingReferences> =
    combine(queens.observeAll(), colonies.observeAll(), colonies.observeDisplayNames(), ::RearingReferences)
