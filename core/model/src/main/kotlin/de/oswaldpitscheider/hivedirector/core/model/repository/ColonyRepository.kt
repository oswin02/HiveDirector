package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** Colonies and where they live. Reads return live (not deleted) records only. "Today" is the device's local date. */
interface ColonyRepository {
    /** Live colonies, sorted by name. */
    fun observeAll(): Flow<List<Colony>>

    fun observe(id: UUID): Flow<Colony?>

    /** LO-08: the display name of every live colony: its name, else its hive's number; colonies with neither are missing. */
    fun observeDisplayNames(): Flow<Map<UUID, String>>

    /** The colony's placement history, newest first (HM-33). */
    fun observePlacements(colonyId: UUID): Flow<List<ColonyPlacement>>

    /** The hive's placement history, newest first (HM-34). */
    fun observePlacementsOfHive(hiveId: UUID): Flow<List<ColonyPlacement>>

    /** All live placements of all colonies, closed ones included, e.g. for due dates (RM-02). */
    fun observeAllPlacements(): Flow<List<ColonyPlacement>>

    /** Every live open placement: which colony lives in which hive today (HM-34). */
    fun observeOpenPlacements(): Flow<List<ColonyPlacement>>

    /** Creates the colony and, with [placing], places it in a hive in the same transaction (HM-21). */
    suspend fun create(input: ColonyInput, placing: Placing? = null): WriteResult<Colony>

    /** Leaving `ACTIVE` closes the open placement with today's date (HM-24); returning does not reopen it (HM-27). */
    suspend fun update(id: UUID, input: ColonyInput): WriteResult<Colony>

    /** BT-12: marks the colony as excluded from breeding with the reason, or removes the mark with null. */
    suspend fun setBreedingExclusion(id: UUID, exclusion: BreedingExclusion?): WriteResult<Colony>

    /** RM-42: dates the skipped inspection of each live colony of [ids] with [on]; unknown and deleted colonies are ignored. */
    suspend fun skipInspections(ids: List<UUID>, on: LocalDate)

    /** Deletes the colony with its placements, inspections, treatments and tasks, all with the same `deletedAt` (HM-25). */
    suspend fun delete(id: UUID): WriteResult<Unit>

    /** LF-21: deletes several colonies as [delete] does, all or none: one that is not there ends it with `NotFound`. */
    suspend fun deleteAll(ids: List<UUID>): WriteResult<Unit>

    /** Places a colony without an open placement in a hive (HM-31, HM-32, HM-36, HM-37). */
    suspend fun place(colonyId: UUID, placing: Placing): WriteResult<ColonyPlacement>

    /** Closes the open placement and opens one in [toHiveId] on the same date, both or neither (HM-30). */
    suspend fun move(colonyId: UUID, toHiveId: UUID, on: LocalDate): WriteResult<ColonyPlacement>
}

/** Put a colony into [hiveId] from [from]; null means today. */
data class Placing(val hiveId: UUID, val from: LocalDate? = null)
