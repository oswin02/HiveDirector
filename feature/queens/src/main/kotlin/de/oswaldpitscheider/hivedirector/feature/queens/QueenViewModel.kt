package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.RemovalYield
import de.oswaldpitscheider.hivedirector.core.model.calculation.RemovalYields
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** A colony the queen headed, with the dates (QN-11). */
data class QueenColonyRow(val colonyId: UUID, val colonyName: String?, val from: LocalDate, val to: LocalDate?)

/** BT-06: an assessment of a colony in a year she headed it. */
data class QueenAssessmentRow(val colonyId: UUID, val colonyName: String?, val row: AssessmentRow)

/** BT-08: a yield of a colony in a year she headed it. */
data class QueenYieldRow(val colonyId: UUID, val colonyName: String?, val yield: RemovalYield)

/** What the page of a queen shows (QN-01 to QN-08, QN-11). */
data class QueenPage(
    val queen: Queen,
    val colour: QueenColour?,
    /** QN-05: the own queen that is her mother, or null. */
    val mother: QueenOption?,
    /** QN-06: the own queen named as the father's source, or null. */
    val fatherQueen: QueenOption?,
    /** QN-08: mother, grandmother and so on, as far as they are known. */
    val pedigree: List<QueenOption>,
    /** QN-08: the mother from outside that ends the pedigree, or null. */
    val pedigreeEnd: String?,
    val colonies: List<QueenColonyRow>,
    /** QN-12, QN-13: the colony she heads, or null. */
    val currentColonyId: UUID?,
    /** BT-11: her tests of the colonies, from the days she headed them, newest first. */
    val varroa: List<VarroaRow> = emptyList(),
    /** BT-12: why the colony she heads is excluded from breeding, or null. */
    val exclusion: BreedingExclusion? = null,
    /** BT-08: the yield of the colonies she headed, in the years she headed them, newest first. */
    val yields: List<QueenYieldRow> = emptyList(),
    /** BT-06, BT-07: the assessments of the colonies she headed, in the years she headed them, newest first. */
    val assessments: List<QueenAssessmentRow> = emptyList(),
    /** QN-09: the queens that have her as their mother, oldest first. */
    val daughters: List<QueenOption> = emptyList(),
) {
    val status: QueenStatus get() = queen.status
}

/** QN-13: the end of her assignment while the dialog shows; [status] null keeps her status. */
data class QueenEnding(val on: LocalDate, val status: QueenStatus?, val error: ValidationError? = null, val latest: LocalDate = on)

data class QueenState(val loading: Boolean = true, val page: QueenPage? = null, val ending: QueenEnding? = null, val closed: Boolean = false)

/** QN-01 to QN-13: a queen with her pedigree and her colonies; ends her assignment with the status that follows. */
@HiltViewModel(assistedFactory = QueenViewModel.Factory::class)
class QueenViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val queens: QueenRepository,
    colonies: ColonyRepository,
    tests: VarroaTestRepository,
    removals: HarvestRemovalRepository,
    assessments: BreedingAssessmentRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): QueenViewModel
    }

    private val ending = MutableStateFlow<QueenEnding?>(null)

    // Eagerly: the page stays current while the form is on top of it.
    /** What the page reads from the repositories, in one value so [state] combines two flows. */
    private data class Sources(
        val queens: List<Queen>,
        val assignments: List<QueenAssignment>,
        val names: Map<UUID, String>,
        val colonies: List<Colony>,
        val needleTests: List<NeedleTest>,
        val sugarTests: List<SugarTest>,
        val removals: List<HarvestRemoval>,
        val assessments: List<BreedingAssessment>,
    )

    private val sources = combine(
        queens.observeAll(),
        queens.observeAssignments(),
        colonies.observeDisplayNames(),
        combine(
            colonies.observeAll(), tests.observeNeedleTests(), tests.observeSugarTests(), removals.observeAll(), assessments.observeAll(),
        ) { colonyList, needles, sugars, removed, assessed ->
            listOf(colonyList, needles, sugars, removed, assessed)
        },
    ) { queenList, assignments, names, rest ->
        @Suppress("UNCHECKED_CAST")
        Sources(queenList, assignments, names, rest[0] as List<Colony>, rest[1] as List<NeedleTest>, rest[2] as List<SugarTest>, rest[3] as List<HarvestRemoval>, rest[4] as List<BreedingAssessment>)
    }

    val state: StateFlow<QueenState> = combine(sources, ending) { (queenList, assignments, names, colonyList, needles, sugars, removed, assessed), ending ->
        val queen = queenList.firstOrNull { it.meta.id == id } ?: return@combine QueenState(loading = false, closed = true)
        val byId = queenList.associateBy { it.meta.id }
        val pedigree = Queens.pedigree(queen, queenList)
        val page = QueenPage(
            queen = queen,
            colour = QueenColour.forYear(queen.year),
            mother = queen.motherId?.let(byId::get)?.option(),
            fatherQueen = queen.fatherQueenId?.let(byId::get)?.option(),
            pedigree = pedigree.map { it.option() },
            pedigreeEnd = (pedigree.lastOrNull() ?: queen).motherText.takeIf { pedigree.size < Queens.PEDIGREE_GENERATIONS },
            colonies = assignments.filter { it.queenId == id && !it.meta.isDeleted }.sortedByDescending { it.from }
                .map { QueenColonyRow(it.colonyId, names[it.colonyId], it.from, it.to) },
            currentColonyId = Queens.currentOfQueen(id, assignments)?.colonyId,
            daughters = queenList.filter { it.motherId == id }.sortedWith(compareBy({ it.year ?: Int.MAX_VALUE }, { it.studbookNumber })).map { it.option() },
            varroa = varroaRows(needles, sugars, assignments, queenList).filter { it.queen?.id == id },
            assessments = assessmentsOf(id, assignments, assessed, names, today().year),
            yields = yieldsOf(id, assignments, removed, names, today().year),
            exclusion = Queens.currentOfQueen(id, assignments)?.let { current -> colonyList.firstOrNull { it.meta.id == current.colonyId }?.breedingExclusion },
        )
        QueenState(loading = false, page = page, ending = ending)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QueenState())

    /** QN-13: asks for the day and what became of her; dead is the most common reason. */
    fun requestEnd() {
        val today = today()
        ending.value = QueenEnding(on = today, status = QueenStatus.DEAD, latest = today)
    }

    fun updateEnd(value: QueenEnding) {
        ending.value = value.copy(error = null)
    }

    fun dismissEnd() {
        ending.value = null
    }

    fun confirmEnd() {
        val value = ending.value ?: return
        val colonyId = state.value.page?.currentColonyId ?: return dismissEnd()
        viewModelScope.launch {
            when (val result = queens.end(colonyId, value.on, value.status)) {
                is WriteResult.Rejected -> ending.update { it?.copy(error = result.errors.first()) }
                is WriteResult.Saved, WriteResult.NotFound -> ending.value = null
            }
        }
    }

    /** BT-08: for each colony she headed, its yields in the years from her start to her end, newest year first. */
    private fun yieldsOf(queenId: UUID, assignments: List<QueenAssignment>, removed: List<HarvestRemoval>, names: Map<UUID, String>, thisYear: Int): List<QueenYieldRow> =
        assignments.filter { it.queenId == queenId && !it.meta.isDeleted }.flatMap { assignment ->
            val years = assignment.from.year..(assignment.to?.year ?: thisYear)
            RemovalYields.ofColony(assignment.colonyId, removed).filter { it.year in years }.map { QueenYieldRow(assignment.colonyId, names[assignment.colonyId], it) }
        }.sortedWith(compareByDescending<QueenYieldRow> { it.yield.year }.thenBy { it.colonyName })

    /** BT-06, BT-07: for each colony she headed, its assessments of the years from her start to her end, newest year first. */
    private fun assessmentsOf(queenId: UUID, assignments: List<QueenAssignment>, assessed: List<BreedingAssessment>, names: Map<UUID, String>, thisYear: Int): List<QueenAssessmentRow> =
        assignments.filter { it.queenId == queenId && !it.meta.isDeleted }.flatMap { assignment ->
            val years = assignment.from.year..(assignment.to?.year ?: thisYear)
            assessed.filter { it.colonyId == assignment.colonyId && it.year in years }.map { QueenAssessmentRow(assignment.colonyId, names[assignment.colonyId], it.toRow(thisYear)) }
        }.sortedWith(compareByDescending<QueenAssessmentRow> { it.row.assessment.year }.thenBy { it.colonyName })

    private fun today(): LocalDate = clock.now().atZone(zones.zone()).toLocalDate()
}
