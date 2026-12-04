package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.Colony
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
)

/** The queens and colonies a series may refer to. */
internal class RearingReferences(queens: List<Queen>, colonies: List<Colony>, private val names: Map<UUID, String>) {
    private val queens = queens.associateBy { it.meta.id }
    private val colonies = colonies.associateBy { it.meta.id }

    fun colony(id: UUID) = SeriesColony(id, names[id], deleted = id !in colonies)

    fun summary(series: RearingSeries) = SeriesSummary(
        id = series.meta.id,
        name = series.name,
        graftDate = series.graftDate,
        breeder = series.breederQueenId?.let { id -> queens[id]?.let { Breeder.Own(id, it.year, it.studbookNumber) } ?: Breeder.Deleted }
            ?: series.breederText?.let(Breeder::Outside),
        starter = series.starterColonyId?.let(::colony),
        finisher = series.finisherColonyId?.let(::colony),
        counts = listOf(
            CountKind.GRAFTED to series.grafted,
            CountKind.ACCEPTED to series.accepted,
            CountKind.CAPPED to series.capped,
            CountKind.HATCHED to series.hatched,
            CountKind.LAYING to series.laying,
        ).mapNotNull { (kind, count) -> count?.let { kind to it } },
        cancelled = series.cancelledDate,
    )
}

internal fun references(queens: QueenRepository, colonies: ColonyRepository): Flow<RearingReferences> =
    combine(queens.observeAll(), colonies.observeAll(), colonies.observeDisplayNames(), ::RearingReferences)
