package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Inspections of colonies. Reads return live (not deleted) records only. */
interface InspectionRepository {
    /** The colony's inspections, newest first (IN-10). */
    fun observeOfColony(colonyId: UUID): Flow<List<Inspection>>

    /** All live inspections, e.g. for the due overview (RM-37). */
    fun observeAll(): Flow<List<Inspection>>

    /** The newest live inspection of each colony, for lists and due items that need no more (LO-01). */
    fun observeLatestPerColony(): Flow<List<Inspection>>

    fun observe(id: UUID): Flow<Inspection?>

    /** Sets `hiveId` to the hive of the colony's placement on the inspection date (IN-06). */
    suspend fun create(input: InspectionInput): WriteResult<Inspection>

    /** Determines `hiveId` again from the (possibly changed) date (IN-06) and increases the version (IN-11). */
    suspend fun update(id: UUID, input: InspectionInput): WriteResult<Inspection>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
