package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** CF-05: where the new colony goes: a hive without an open placement, or a new hive made in the same step. */
sealed interface FormationHive {
    data class Existing(val hiveId: UUID) : FormationHive

    data class New(val input: HiveInput) : FormationHive
}

/** CF-14: a task made with a formation for the new colony, for [personId] (the person of this device) or nobody. */
data class FormationFollowUp(val title: String, val dueDate: LocalDate, val personId: UUID? = null)

/**
 * Everything a formation makes in one step (CF-07). [formation] is what the record keeps; [colonyName] is the optional name of
 * the new colony; [newQueen] is a queen made in the step for the choice QUEEN without [ColonyFormationInput.queenId] (CF-06).
 */
data class ColonyFormationRequest(
    val formation: ColonyFormationInput,
    val colonyName: String? = null,
    val hive: FormationHive? = null,
    val newQueen: QueenInput? = null,
    val followUps: List<FormationFollowUp> = emptyList(),
)

/** CF-08: which queen continues in a merged colony. */
enum class MergeQueen { OF_STAYING, OF_MERGED }

/**
 * CF-08: a merge of two colonies. [formation] has the kind MERGE and the colony merged in as its mother colony;
 * [stayingColonyId] is the colony that stays; [continues] says which queen continues (one of them: when only one colony has a queen, hers).
 */
data class ColonyMergeRequest(
    val formation: ColonyFormationInput,
    val stayingColonyId: UUID,
    val continues: MergeQueen,
    val followUps: List<FormationFollowUp> = emptyList(),
)

/** The colony a formation made and the record of it. */
data class FormedColony(val colony: Colony, val formation: ColonyFormation)

/** The formations of the colonies (CF-07 to CF-13). Reads return live records only. "Today" is the device's local date. */
interface ColonyFormationRepository {
    /** All live formations, newest first. */
    fun observeAll(): Flow<List<ColonyFormation>>

    fun observe(id: UUID): Flow<ColonyFormation?>

    /** The formations of one colony, newest first. */
    fun observeOfColony(colonyId: UUID): Flow<List<ColonyFormation>>

    /**
     * Makes the new colony with its hive, its placement from the date of the formation, its queen, the formation and the
     * follow-up tasks, all or nothing. Changes nothing at the mother colony (CF-07). A merge is not formed here
     * (`Rejected(FORMATION_KIND_IS_MERGE)`).
     */
    suspend fun form(request: ColonyFormationRequest): WriteResult<FormedColony>

    /**
     * CF-08: the colony merged in gets the status `MERGED` (its placement closes, HM-24), the queen that does not continue ends her
     * assignment as `REPLACED` (QN-13), the queen of the merged colony who continues is assigned to the colony that stays (QN-12), and
     * the formation belongs to the colony that stays; all or nothing.
     */
    suspend fun merge(request: ColonyMergeRequest): WriteResult<ColonyFormation>

    /** CF-13: the date, the combs, the source and the notes change; kind, mother colony and queen are kept from the saved formation. */
    suspend fun update(id: UUID, input: ColonyFormationInput): WriteResult<ColonyFormation>

    /** CF-11: removes the record, not the colony. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
