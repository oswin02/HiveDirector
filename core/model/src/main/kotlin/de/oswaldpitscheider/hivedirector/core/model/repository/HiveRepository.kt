package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/**
 * Hives on this device. Reads return live (not deleted) records only. A hive's `apiaryId` is the apiary of its open
 * stay (WA-11); it changes only by [migrate] (WA-13).
 */
interface HiveRepository {
    /** Live hives, sorted by number ignoring case. */
    fun observeAll(): Flow<List<Hive>>

    fun observe(id: UUID): Flow<Hive?>

    /** Rejects a number used by another live hive, ignoring case (HM-12). */
    /** [id] is the UUID of a label printed in advance (QR-25); a new one is made when it is null. */
    suspend fun create(input: HiveInput, id: UUID? = null): WriteResult<Hive>

    /** QR-24: true when a hive with this UUID existed and was deleted. */
    suspend fun isDeleted(id: UUID): Boolean

    /** WA-11: the stays of the hive, newest first. */
    fun observeStays(hiveId: UUID): Flow<List<HiveStay>>

    /** WA-11, WA-14, WA-15: the stays of all live hives. */
    fun observeAllStays(): Flow<List<HiveStay>>

    /** WA-12: moves the hives to the apiary on [date]; either all of them or none (see HiveStays.migrate). */
    suspend fun migrate(hiveIds: List<UUID>, apiaryId: UUID, date: LocalDate): WriteResult<Unit>

    /**
     * Rejects a taken number (HM-12) and retiring a hive with an open placement (HM-16). The apiary of [input] is only
     * used by [create], which opens a stay there from today; an edit leaves the apiary as it is (WA-13).
     */
    suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive>

    /**
     * HT-09: gives the hives the predefined [type] or the own type [ownTypeId], or removes it when both are null; either
     * all of them change or none. Returns how many hives changed; a hive that already has the type is left as it is.
     */
    suspend fun setType(hiveIds: List<UUID>, type: HiveType?, ownTypeId: UUID?): WriteResult<Int>

    /** Rejects a hive with an open placement (HM-16). Placements and inspections are kept (HM-18). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
